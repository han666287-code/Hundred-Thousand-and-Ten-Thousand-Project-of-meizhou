import { defineStore } from 'pinia'
import httpClient from '../services/http-client'
import { clearIdempotencyKeys } from '../services/idempotency-key'

interface AuthTokens {
  accessToken: string
  refreshToken: string
}

export const useSessionStore = defineStore('session', {
  state: () => ({
    authenticated: Boolean(localStorage.getItem('cloud-dongshi-access-token')),
    permissions: [] as string[],
  }),
  actions: {
    async login(username: string, password: string) {
      const response = await httpClient.post<{ data: AuthTokens }>(
        '/auth/admin/login',
        { username, password },
      )
      this.setTokens(response.data.data)
      await this.loadPermissions()
    },
    async loadPermissions() {
      const response = await httpClient.get<{ data: string[] }>('/users/me/permissions')
      this.permissions = response.data.data
    },
    async logout() {
      try {
        await httpClient.post('/auth/admin/logout')
      } finally {
        this.clear()
      }
    },
    setTokens(tokens: AuthTokens) {
      clearIdempotencyKeys()
      localStorage.setItem('cloud-dongshi-access-token', tokens.accessToken)
      localStorage.setItem('cloud-dongshi-refresh-token', tokens.refreshToken)
      this.authenticated = true
    },
    clear() {
      localStorage.removeItem('cloud-dongshi-access-token')
      localStorage.removeItem('cloud-dongshi-refresh-token')
      clearIdempotencyKeys()
      this.authenticated = false
      this.permissions = []
    },
  },
})
