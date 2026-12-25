import { request } from '../../services/request'

interface Tracking {
  status: string
  summary: string
  queriedAt: string
}

interface PackageView {
  packageNo: string
  orderNo: string
  carrierCode: string
  trackingNo: string
  status: string
  tracking: Tracking[]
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
  data: {
    orderNo: '',
    packages: [] as PackageView[],
    loading: false,
    message: '',
  },
  onLoad(options: { orderNo?: string }) {
    if (options.orderNo) {
      this.setData({ orderNo: options.orderNo })
    }
  },
  async onShow() {
    if (!this.data.orderNo) {
      try {
        const orders = await request<Array<{ orderNo: string }>>('/orders?limit=50')
        if (orders.length) {
          this.setData({ orderNo: orders[0].orderNo })
        }
      } catch {
        this.setData({ message: '订单加载失败，请先登录' })
        return
      }
    }
    if (this.data.orderNo) {
      await this.loadPackages()
    }
  },
  onOrderNoInput(event: { detail: { value: string } }) {
    this.setData({ orderNo: event.detail.value })
  },
  async urgePackage(event: { currentTarget: { dataset: { packageNo: string } } }) {
    try {
      await request(`/orders/${this.data.orderNo}/urges`, {
        method: 'POST',
        data: { packageNo: event.currentTarget.dataset.packageNo },
      })
      wx.showToast({ title: '已催件', icon: 'success' })
    } catch (error) {
      wx.showToast({ title: errorMessage(error, '催件失败'), icon: 'none' })
    }
  },
  async loadPackages() {
    if (!this.data.orderNo) {
      this.setData({ message: '请输入订单号' })
      return
    }
    this.setData({ loading: true, message: '' })
    try {
      const packages = await request<PackageView[]>(`/orders/${this.data.orderNo}/packages`)
      this.setData({ packages, message: packages.length ? '' : '该订单暂无包裹' })
    } catch {
      this.setData({ packages: [], message: '物流信息加载失败，请检查订单号' })
    } finally {
      this.setData({ loading: false })
    }
  },
})

