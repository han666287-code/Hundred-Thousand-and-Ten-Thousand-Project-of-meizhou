import { defineStore } from 'pinia'
import httpClient from '../services/http-client'
import { clearIdempotencyKeys } from '../services/idempotency-key'
import {
  listVillages,
  type VillageRecord,
} from '../services/administration-api'

interface AuthTokens {
  accessToken: string
  refreshToken: string
}

export interface WorkspaceOption {
  code: 'PLATFORM' | 'VILLAGE' | 'AUTOMOBILE'
  label: string
  path: string
}

export const useSessionStore = defineStore('session', {
  state: () => ({
    authenticated: Boolean(localStorage.getItem('cloud-dongshi-access-token')),
    permissions: [] as string[],
    accessibleVillages: [] as VillageRecord[],
    activeVillageId: readStoredVillageId(),
  }),
  getters: {
    workspaces: (state): WorkspaceOption[] => {
      const options: WorkspaceOption[] = []
      if (state.permissions.includes('organization:read')) {
        options.push({
          code: 'PLATFORM',
          label: '平台管理工作台',
          path: '/platform',
        })
      }
      if (state.permissions.includes('village:read')) {
        options.push({
          code: 'VILLAGE',
          label: '村级管理工作台',
          path: '/village',
        })
      }
      if (state.permissions.includes('gac:access')) {
        options.push({
          code: 'AUTOMOBILE',
          label: '广汽管理工作台',
          path: '/gac',
        })
      }
      return options
    },
    defaultWorkspacePath: (state): string => {
      if (state.permissions.includes('organization:read')) {
        return '/platform'
      }
      if (state.permissions.includes('village:read')) {
        return '/village'
      }
      if (state.permissions.includes('gac:access')) {
        return '/gac'
      }
      return '/login'
    },
  },
  actions: {
    async login(username: string, password: string) {
      const response = await httpClient.post<{ data: AuthTokens }>(
        '/auth/admin/login',
        { username, password },
      )
      this.setTokens(response.data.data)
      try {
        await this.loadPermissions()
      } catch (error) {
        this.clear()
        throw error
      }
    },
    async loadPermissions() {
      const response = await httpClient.get<{ data: string[] }>('/users/me/permissions')
      this.permissions = response.data.data
    },
    async loadAccessibleVillages() {
      const villages = await listVillages()
      this.accessibleVillages = villages
      if (!villages.some((village) => village.id === this.activeVillageId)) {
        this.setActiveVillageId(villages[0]?.id ?? 0)
      }
    },
    setActiveVillageId(villageId: number) {
      this.activeVillageId = villageId
      if (villageId > 0) {
        localStorage.setItem(
          'cloud-dongshi-active-village-id',
          String(villageId),
        )
      } else {
        localStorage.removeItem('cloud-dongshi-active-village-id')
      }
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
      localStorage.removeItem('cloud-dongshi-active-village-id')
      clearIdempotencyKeys()
      this.authenticated = false
      this.permissions = []
      this.accessibleVillages = []
      this.activeVillageId = 0
    },
  },
})

function readStoredVillageId(): number {
  const value = Number(localStorage.getItem('cloud-dongshi-active-village-id'))
  return Number.isInteger(value) && value > 0 ? value : 0
}
