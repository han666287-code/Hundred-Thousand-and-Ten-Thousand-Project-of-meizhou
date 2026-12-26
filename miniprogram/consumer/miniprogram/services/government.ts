import { request } from './request'
import type { GovernmentColumn } from './government-model'

export * from './government-model'

export async function listGovernmentColumns(): Promise<GovernmentColumn[]> {
  return request<GovernmentColumn[]>('/government/columns', {
    authenticated: false,
  })
}
