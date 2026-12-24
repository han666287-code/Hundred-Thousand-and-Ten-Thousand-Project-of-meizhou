import axios, { AxiosError } from 'axios'
import type { InternalAxiosRequestConfig } from 'axios'

const baseURL = import.meta.env.VITE_API_BASE_URL ?? '/api/v1'

export const httpClient = axios.create({ baseURL, timeout: 15_000 })

httpClient.interceptors.request.use((config) => {
  const token = localStorage.getItem('cloud-dongshi-access-token')
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  config.headers.set('X-Client-Version', '0.2.0')
  return config
})

type RetryConfig = InternalAxiosRequestConfig & { _retried?: boolean }
let refreshRequest: Promise<string> | null = null

httpClient.interceptors.response.use(
  (response) => response,
  async (error: AxiosError) => {
    const config = error.config as RetryConfig | undefined
    const refreshToken = localStorage.getItem('cloud-dongshi-refresh-token')
    if (
      error.response?.status !== 401
      || !config
      || config._retried
      || !refreshToken
      || config.url?.includes('/auth/admin/')
    ) {
      return Promise.reject(error)
    }

    config._retried = true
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
  },
)

export default httpClient
