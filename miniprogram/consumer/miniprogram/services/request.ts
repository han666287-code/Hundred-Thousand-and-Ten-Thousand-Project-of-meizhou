import { accessToken, clearSession, refreshToken, saveTokens } from './session'
import {
  retryDelayMs,
  shouldRetryTransient,
} from './retry-policy'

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
  const requestId = headerValue(options.header, 'X-Request-Id')
    || `mini-${Date.now()}-${Math.random().toString(16).slice(2, 12)}`
  try {
    return await sendWithRetry<T>(path, options, requestId)
  } catch (error) {
    if (isUnauthorized(error) && refreshToken() && !path.includes('/auth/')) {
      await refreshAccessToken()
      return sendWithRetry<T>(path, options, requestId)
    }
    throw error
  }
}

async function sendWithRetry<T>(
  path: string,
  options: RequestOptions,
  requestId: string,
): Promise<T> {
  let retry = 0
  while (true) {
    try {
      return await send<T>(path, options, requestId)
    } catch (error) {
      if (!canRetryTransient(error, options, retry)) {
        throw error
      }
      await wait(retryDelayMs(retry + 1))
      retry += 1
    }
  }
}

function send<T>(
  path: string,
  options: RequestOptions,
  requestId: string,
): Promise<T> {
  return new Promise((resolve, reject) => {
    const authenticated = options.authenticated !== false
    wx.request<ApiEnvelope<T>>({
      url: `${API_BASE_URL}${path}`,
      method: options.method ?? 'GET',
      data: options.data,
      timeout: 15_000,
      header: {
        'Content-Type': 'application/json',
        'X-Client-Version': '0.2.0',
        'X-Request-Id': requestId,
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

function canRetryTransient(
  error: unknown,
  options: RequestOptions,
  retryCount: number,
): boolean {
  const statusCode = errorStatus(error)
  return shouldRetryTransient(
    options.method,
    headerValue(options.header, 'Idempotency-Key') || undefined,
    retryCount,
    statusCode,
  )
}

function errorStatus(error: unknown): number | null {
  if (typeof error === 'object' && error !== null && 'statusCode' in error) {
    const statusCode = (error as { statusCode?: unknown }).statusCode
    if (typeof statusCode === 'number') {
      return statusCode
    }
  }
  return null
}

function headerValue(
  headers: Record<string, string> | undefined,
  name: string,
): string {
  if (!headers) {
    return ''
  }
  const target = name.toLowerCase()
  const matched = Object.entries(headers)
    .find(([key]) => key.toLowerCase() === target)
  return matched?.[1]?.trim() ?? ''
}

function wait(milliseconds: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, milliseconds)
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

