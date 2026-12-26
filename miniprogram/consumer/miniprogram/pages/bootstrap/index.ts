import { request } from '../../services/request'
import { saveTokens } from '../../services/session'
import { clearIdempotencyKeys } from '../../services/idempotency'

Page({
  data: {
    ready: true,
    devMode: false,
    username: '',
    password: '',
    loggingIn: false,
    loginError: '',
  },
  onLoad() {
    try {
      const envVersion = wx.getAccountInfoSync().miniProgram.envVersion
      this.setData({ devMode: envVersion === 'develop' })
    } catch {
      this.setData({ devMode: false })
    }
  },
  onUsernameInput(event: { detail: { value: string } }) {
    this.setData({ username: event.detail.value })
  },
  onPasswordInput(event: { detail: { value: string } }) {
    this.setData({ password: event.detail.value })
  },
  async previewLogin() {
    if (this.data.loggingIn) {
      return
    }
    this.setData({ loggingIn: true, loginError: '' })
    try {
      const result = await request<{ accessToken: string; refreshToken: string }>(
        '/auth/admin/login',
        {
          method: 'POST',
          data: { username: this.data.username, password: this.data.password },
          authenticated: false,
        },
      )
      clearIdempotencyKeys()
      saveTokens(result.accessToken, result.refreshToken)
      wx.navigateTo({ url: '/pages/catalog/index' })
    } catch {
      this.setData({ loginError: '登录失败，请检查账号密码和本地后端服务' })
    } finally {
      this.setData({ loggingIn: false })
    }
  },
  openCatalog() {
    wx.navigateTo({ url: '/pages/catalog/index' })
  },
  openGovernment() {
    wx.navigateTo({ url: '/pages/government/index' })
  },
  openAutomobile() {
    wx.navigateTo({ url: '/pages/automobile/index' })
  },
  openTourism() {
    wx.navigateTo({ url: '/pages/tourism/index' })
  },
  openMessages() {
    wx.navigateTo({ url: '/pages/messages/index?villageId=1' })
  },
  openCart() {
    wx.navigateTo({ url: '/pages/cart/index' })
  },
  openOrders() {
    wx.navigateTo({ url: '/pages/orders/index' })
  },
  openLogistics() {
    wx.navigateTo({ url: '/pages/logistics/index' })
  },
  openAftersales() {
    wx.navigateTo({ url: '/pages/aftersales/index' })
  },
})
