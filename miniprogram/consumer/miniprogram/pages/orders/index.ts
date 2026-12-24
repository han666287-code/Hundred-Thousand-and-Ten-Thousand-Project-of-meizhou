import { request } from '../../services/request'
Page({
  data: { orders: [] as Array<{ orderNo: string; payAmount: string; orderStatus: string }> },
  async onShow() {
    try { this.setData({ orders: await request('/orders?limit=50') }) }
    catch { wx.showToast({ title: '订单加载失败', icon: 'none' }) }
  },
})
