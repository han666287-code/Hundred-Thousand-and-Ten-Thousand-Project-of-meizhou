import { request } from '../../services/request'
import { createProductShare } from '../../services/share'

interface Product { id: number; name: string; salePrice: string; origin: string }
interface ShareTapEvent {
  currentTarget: { dataset: { productId?: number } }
}

Page({
  data: {
    villageId: 1,
    products: [] as Product[],
    loading: false,
    sharingId: 0,
    error: '',
  },
  async onShow() { await this.load() },
  async load() {
    this.setData({ loading: true, error: '' })
    try {
      const products = await request<Product[]>(`/products?villageId=${this.data.villageId}`)
      this.setData({ products })
    } catch {
      this.setData({ error: '商品加载失败，请重试' })
    } finally {
      this.setData({ loading: false })
    }
  },
  async shareProduct(event: ShareTapEvent) {
    const productId = Number(event.currentTarget.dataset.productId)
    if (!productId || this.data.sharingId) {
      return
    }
    this.setData({ sharingId: productId })
    try {
      const share = await createProductShare(productId)
      wx.showModal({
        title: '商品分享码已生成',
        content: `分享码：${share.shareCode}\n访问会单独记录，不会自动形成成交。`,
        confirmText: '复制分享码',
        cancelText: '关闭',
        success: (result) => {
          if (result.confirm) {
            wx.setClipboardData({ data: share.shareCode })
          }
        },
      })
    } catch {
      wx.showToast({
        title: '请先登录后再分享商品',
        icon: 'none',
      })
    } finally {
      this.setData({ sharingId: 0 })
    }
  },
})
