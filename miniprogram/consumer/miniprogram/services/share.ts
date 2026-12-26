import { request } from './request'

export interface PublicShare {
  shareCode: string
  targetType: 'PRODUCT'
  targetId: number
  targetNo: string
  targetName: string
  villageId: number
  source: string
  status: 'ACTIVE'
  createdAt: string
}

export function createProductShare(targetId: number): Promise<PublicShare> {
  return request<PublicShare>('/shares', {
    method: 'POST',
    data: {
      targetType: 'PRODUCT',
      targetId,
      source: 'MINI_PROGRAM_CATALOG',
    },
  })
}

export function resolveShare(shareCode: string): Promise<PublicShare> {
  return request<PublicShare>(
    `/shares/${encodeURIComponent(shareCode)}`,
    { authenticated: false },
  )
}

export function recordShareVisit(
  shareCode: string,
): Promise<{ visitNo: string; visitedAt: string }> {
  return request(`/shares/${encodeURIComponent(shareCode)}/visits`, {
    method: 'POST',
    authenticated: false,
  })
}
