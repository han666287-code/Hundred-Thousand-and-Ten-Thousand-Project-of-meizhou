import { request } from '../../services/request'
import {
  beginIdempotency,
  completeIdempotency,
} from '../../services/idempotency'

interface Order {
  orderNo: string
  payAmount: string
  orderStatus: string
  paymentStatus: string
  deliveryStatus: string
}

function errorMessage(error: unknown, fallback: string): string {
  if (typeof error === 'object' && error !== null && 'body' in error) {
    const body = (error as { body?: { message?: unknown } }).body
    if (body && typeof body.message === 'string' && body.message) {
      return body.message
    }
  }
  return fallback
}

Page({
  data: { orders: [] as Order[] },
  async onShow() {
    try {
      this.setData({ orders: await request<Order[]>('/orders?limit=50') })
    } catch {
      wx.showToast({ title: '订单加载失败', icon: 'none' })
    }
  },
  openLogistics(event: { currentTarget: { dataset: { orderNo: string } } }) {
    wx.navigateTo({ url: `/pages/logistics/index?orderNo=${event.currentTarget.dataset.orderNo}` })
  },
  openAftersale(event: { currentTarget: { dataset: { orderNo: string } } }) {
    wx.navigateTo({ url: `/pages/aftersales/index?orderNo=${event.currentTarget.dataset.orderNo}` })
  },
  async confirmReceipt(event: { currentTarget: { dataset: { orderNo: string } } }) {
    try {
      await request(`/orders/${event.currentTarget.dataset.orderNo}/confirm-receipt`, { method: 'POST' })
      wx.showToast({ title: '已确认收货', icon: 'success' })
      await this.onShow()
    } catch {
      wx.showToast({ title: '确认收货失败', icon: 'none' })
    }
  },
  cancelPendingOrder(event: { currentTarget: { dataset: { orderNo: string } } }) {
    const orderNo = event.currentTarget.dataset.orderNo
    wx.showModal({
      title: '取消订单',
      editable: true,
      placeholderText: '请输入取消原因',
      success: (result) => {
        if (!result.confirm) {
          return
        }
        const reason = result.content.trim()
        if (!reason) {
          wx.showToast({ title: '请输入取消原因', icon: 'none' })
          return
        }
        void this.submitPendingCancel(orderNo, reason)
      },
    })
  },
  async submitPendingCancel(orderNo: string, reason: string) {
    try {
      await request(`/orders/${orderNo}/cancel`, { method: 'POST', data: { reason } })
      wx.showToast({ title: '订单已取消', icon: 'success' })
      await this.onShow()
    } catch (error) {
      wx.showToast({ title: errorMessage(error, '取消订单失败'), icon: 'none' })
    }
  },
  requestPaidCancellation(event: { currentTarget: { dataset: { orderNo: string } } }) {
    const orderNo = event.currentTarget.dataset.orderNo
    wx.showModal({
      title: '申请取消',
      editable: true,
      placeholderText: '请输入取消原因',
      success: (result) => {
        if (!result.confirm) {
          return
        }
        const reason = result.content.trim()
        if (!reason) {
          wx.showToast({ title: '请输入取消原因', icon: 'none' })
          return
        }
        void this.submitPaidCancellation(orderNo, reason)
      },
    })
  },
  async submitPaidCancellation(orderNo: string, reason: string) {
    const scope = `order-paid-cancel:${orderNo}`
    const idempotencyKey = beginIdempotency(scope, { orderNo, reason })
    try {
      await request(`/orders/${orderNo}/cancellation-requests`, {
        method: 'POST',
        data: { reason },
        header: { 'Idempotency-Key': idempotencyKey },
      })
      completeIdempotency(scope, idempotencyKey)
      wx.showToast({ title: '申请已提交', icon: 'success' })
      await this.onShow()
    } catch (error) {
      wx.showToast({ title: errorMessage(error, '取消申请失败'), icon: 'none' })
    }
  },
})
