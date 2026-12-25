import { clearIdempotencyKeys } from './idempotency'

const ACCESS_TOKEN = 'cloud-dongshi-access-token'
const REFRESH_TOKEN = 'cloud-dongshi-refresh-token'

export function accessToken(): string {
  return wx.getStorageSync(ACCESS_TOKEN) || ''
}

export function refreshToken(): string {
  return wx.getStorageSync(REFRESH_TOKEN) || ''
}

export function saveTokens(access: string, refresh: string): void {
  wx.setStorageSync(ACCESS_TOKEN, access)
  wx.setStorageSync(REFRESH_TOKEN, refresh)
}

export function clearSession(): void {
  wx.removeStorageSync(ACCESS_TOKEN)
  wx.removeStorageSync(REFRESH_TOKEN)
  clearIdempotencyKeys()
}

export function isAuthenticated(): boolean {
  return Boolean(accessToken())
}
