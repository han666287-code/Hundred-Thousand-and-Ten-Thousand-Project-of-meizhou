import {
  recordShareVisit,
  resolveShare,
  type PublicShare,
} from '../../services/share'

Page({
  data: {
    shareCode: '',
    share: null as PublicShare | null,
    loading: false,
    error: '',
  },

  onLoad(options: { code?: string; shareCode?: string }) {
    this.setData({
      shareCode: options.code || options.shareCode || '',
    })
    this.load()
  },

  async load() {
    if (!this.data.shareCode) {
      this.setData({ error: '缺少分享码' })
      return
    }
    this.setData({ loading: true, error: '' })
    try {
      const share = await resolveShare(this.data.shareCode)
      this.setData({ share })
      try {
        await recordShareVisit(share.shareCode)
      } catch {
        // 访问记录失败不阻断分享目标展示
      }
    } catch {
      this.setData({
        share: null,
        error: '分享链接无效、已停用或目标商品已下架',
      })
    } finally {
      this.setData({ loading: false })
    }
  },

  copyShareCode() {
    if (!this.data.share) return
    wx.setClipboardData({
      data: this.data.share.shareCode,
      success: () => {
        wx.showToast({ title: '分享码已复制', icon: 'success' })
      },
    })
  },

  openCatalog() {
    wx.navigateTo({ url: '/pages/catalog/index' })
  },
})
