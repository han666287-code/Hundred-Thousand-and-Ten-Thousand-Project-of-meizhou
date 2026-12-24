import { request } from '../../services/request'

interface Product { id: number; name: string; salePrice: string; origin: string }
Page({
  data: { villageId: 1, products: [] as Product[], loading: false, error: '' },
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
})
