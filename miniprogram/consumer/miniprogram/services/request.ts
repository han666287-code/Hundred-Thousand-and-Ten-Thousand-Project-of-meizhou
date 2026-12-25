import { accessToken, clearSession, refreshToken, saveTokens } from './session'

const API_BASE_URL = resolveApiBaseUrl()

function resolveApiBaseUrl(): string {
  try {
    if (wx.getAccountInfoSync().miniProgram.envVersion === 'develop') {
      return 'http://127.0.0.1:8080/api/v1'
    }
  } catch {
    // fall through to non-development placeholder
  }
  return 'https://api.example.invalid/api/v1'
}

interface ApiEnvelope<T> {
  code: string
  message: string
  data: T
  requestId: string
}

interface RequestOptions {
  method?: WechatMiniprogram.RequestOption['method']
  data?: WechatMiniprogram.IAnyObject
  header?: Record<string, string>
  authenticated?: boolean
}

export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  try {
    return await send<T>(path, options)
  } catch (error) {
    if (isUnauthorized(error) && refreshToken() && !path.includes('/auth/')) {
      await refreshAccessToken()
      return send<T>(path, options)
    }
    throw error
  }
}

function send<T>(path: string, options: RequestOptions): Promise<T> {
  return new Promise((resolve, reject) => {
    const authenticated = options.authenticated !== false
    wx.request<ApiEnvelope<T>>({
      url: `${API_BASE_URL}${path}`,
      method: options.method ?? 'GET',
      data: options.data,
      timeout: 15_000,
      header: {
        'Content-Type': 'application/json',
        ...(authenticated && accessToken()
          ? { Authorization: `Bearer ${accessToken()}` }
          : {}),
        ...options.header,
      },
      success(response) {
        if (response.statusCode >= 200 && response.statusCode < 300) {
          resolve(response.data.data)
        } else {
          reject({ statusCode: response.statusCode, body: response.data })
        }
      },
      fail: reject,
    })
  })
}

function isUnauthorized(error: unknown): boolean {
  return typeof error === 'object'
    && error !== null
    && 'statusCode' in error
    && error.statusCode === 401
}

async function refreshAccessToken(): Promise<void> {
  const result = await request<{ accessToken: string; refreshToken: string }>(
    '/auth/wechat/refresh',
    {
      method: 'POST',
      data: { refreshToken: refreshToken() },
      authenticated: false,
    },
  )
  saveTokens(result.accessToken, result.refreshToken)
}

export function logoutLocally(): void {
  clearSession()
}

