import { request } from '../../services/request'

interface Aftersale {
  id: number
  aftersaleNo: string
  orderNo: string
  orderItemId: number
  aftersaleType: string
  reason: string
  status: string
  userConfirmed: boolean | null
  resolutionSummary: string | null
  compensationAmount: string | null
}

interface OrderItem {
  id: number
  productName: string
  salePrice: string
  quantity: number
  subtotal: string
}

const TYPES = ['RETURN_REFUND', 'EXCHANGE', 'REISSUE', 'COMPENSATION']

Page({
  data: {
    orderNo: '',
    items: [] as OrderItem[],
    itemIndex: 0,
    types: TYPES,
    typeIndex: 0,
    reason: '',
    records: [] as Aftersale[],
    submitting: false,
    message: '',
  },
  onLoad(options: { orderNo?: string }) {
    if (options.orderNo) {
      this.setData({ orderNo: options.orderNo })
      this.loadItems()
    }
  },
  onShow() {
    this.loadRecords()
  },
  onOrderNoInput(event: { detail: { value: string } }) {
    this.setData({ orderNo: event.detail.value })
  },
  onItemChange(event: { detail: { value: number } }) {
    this.setData({ itemIndex: Number(event.detail.value) })
  },
  onTypeChange(event: { detail: { value: number } }) {
    this.setData({ typeIndex: Number(event.detail.value) })
  },
  onReasonInput(event: { detail: { value: string } }) {
    this.setData({ reason: event.detail.value })
  },
  async loadItems() {
    if (!this.data.orderNo) {
      this.setData({ message: '请输入订单号' })
      return
    }
    try {
      const items = await request<OrderItem[]>(`/orders/${this.data.orderNo}/items`)
      this.setData({ items, itemIndex: 0, message: items.length ? '' : '该订单没有可申请售后的商品' })
    } catch {
      this.setData({ items: [], message: '订单明细加载失败，请检查订单号' })
    }
  },
  async loadRecords() {
    try {
      this.setData({ records: await request<Aftersale[]>('/aftersales?limit=50') })
    } catch {
      // 页面未登录时保持空列表
    }
  },
  async submitAftersale() {
    const item = this.data.items[this.data.itemIndex]
    if (!this.data.orderNo || !item || !this.data.reason.trim()) {
      this.setData({ message: '请先查询订单明细并填写原因' })
      return
    }
    this.setData({ submitting: true, message: '' })
    try {
      await request('/aftersales', {
        method: 'POST',
        data: {
          orderNo: this.data.orderNo,
          orderItemId: item.id,
          type: TYPES[this.data.typeIndex],
          reason: this.data.reason.trim(),
        },
      })
      this.setData({ reason: '', message: '售后申请已提交' })
      await this.loadRecords()
    } catch {
      this.setData({ message: '售后申请失败，请检查订单归属、重复申请或参数' })
    } finally {
      this.setData({ submitting: false })
    }
  },
  async confirmResult(event: { currentTarget: { dataset: { aftersaleNo: string } } }) {
    try {
      await request(`/aftersales/${event.currentTarget.dataset.aftersaleNo}/confirm`, { method: 'POST' })
      wx.showToast({ title: '已确认处理结果', icon: 'success' })
      await this.loadRecords()
    } catch {
      wx.showToast({ title: '确认处理结果失败', icon: 'none' })
    }
  },
})
