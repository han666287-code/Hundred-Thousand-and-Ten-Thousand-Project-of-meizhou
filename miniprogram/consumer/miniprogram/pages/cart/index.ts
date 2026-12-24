import { request } from '../../services/request'
Page({
  data: { villageId: 1, items: [] as Array<{ id: number; productId: number; quantity: number }> },
  async onShow() {
    try { this.setData({ items: await request(`/cart?villageId=${this.data.villageId}`) }) }
    catch { wx.showToast({ title: '购物车加载失败', icon: 'none' }) }
  },
})
