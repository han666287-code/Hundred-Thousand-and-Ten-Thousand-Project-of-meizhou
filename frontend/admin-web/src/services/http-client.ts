import axios, { AxiosError } from 'axios'
import type { InternalAxiosRequestConfig } from 'axios'
import {
  retryDelayMs,
  shouldRetryTransient,
} from './retry-policy'

const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api/v1'

export const httpClient = axios.create({ baseURL, timeout: 15_000 })

httpClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('cloud-dongshi-access-token')
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  config.headers.set('X-Client-Version', '0.2.0')
  if (!config.headers.get('X-Request-Id')) {
    config.headers.set('X-Request-Id', createRequestId())
  }
  return config
})

type RetryConfig = InternalAxiosRequestConfig & {
  _authRetried?: boolean
  _transientRetries?: number
}
let refreshRequest: Promise<string> | null = null

httpClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const config = error.config as RetryConfig | undefined
    if (!config) {
      return Promise.reject(error)
    }

    const refreshToken = localStorage.getItem('cloud-dongshi-refresh-token')
    if (
      error.response?.status === 401
      && !config._authRetried
      && refreshToken
      && !config.url?.includes('/auth/admin/')
    ) {
      config._authRetried = true
      refreshRequest ??= axios
        .post<{ data: { accessToken: string; refreshToken: string } }>(
          `${baseURL}/auth/admin/refresh`,
          { refreshToken },
        )
        .then(({ data }) => {
          localStorage.setItem('cloud-dongshi-access-token', data.data.accessToken)
          localStorage.setItem('cloud-dongshi-refresh-token', data.data.refreshToken)
          return data.data.accessToken
        })
        .finally(() => {
          refreshRequest = null
        })

      const token = await refreshRequest
      config.headers.set('Authorization', `Bearer ${token}`)
      return httpClient.request(config)
    }

    if (canRetryTransient(error, config)) {
      const retries = (config._transientRetries ?? 0) + 1
      config._transientRetries = retries
      await wait(retryDelayMs(retries))
      return httpClient.request(config)
    }

    return Promise.reject(error)
  },
)

function canRetryTransient(
  error: AxiosError,
  config: RetryConfig,
): boolean {
  const key = config.headers.get('Idempotency-Key')
  return shouldRetryTransient(
    config.method,
    typeof key === 'string' ? key : null,
    config._transientRetries ?? 0,
    error.response?.status,
    error.code === 'ERR_CANCELED',
  )
}

function wait(milliseconds: number): Promise<void> {
  return new Promise((resolve) => {
    setTimeout(resolve, milliseconds)
  })
}

function createRequestId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `web-${Date.now()}-${Math.random().toString(16).slice(2, 12)}`
}

export default httpClient
