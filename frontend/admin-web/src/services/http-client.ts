import axios from 'axios'

const httpClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL ?? '/api/v1',
  timeout: 15_000,
})

httpClient.interceptors.request.use((config) => {
  config.headers.set('X-Client-Version', '0.1.0')
  return config
})

export default httpClient
