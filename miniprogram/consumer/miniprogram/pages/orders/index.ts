import { request } from '../../services/request'

interface Order {
  orderNo: string
  payAmount: string
  orderStatus: string
  paymentStatus: string
  deliveryStatus: string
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
})
