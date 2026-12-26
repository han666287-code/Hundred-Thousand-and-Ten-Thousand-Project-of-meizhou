import httpClient from '../../services/http-client'

export interface ShareView {
  shareCode: string
  sharerUserId: number
  targetType: 'PRODUCT'
  targetId: number
  targetNo: string
  targetName: string
  villageId: number
  source: string
  status: 'ACTIVE' | 'DISABLED'
  disabledAt: string | null
  createdAt: string
  visitCount: number
  attributionCount: number
}

export interface ShareVisit {
  visitNo: string
  visitorUserId: number | null
  visitedAt: string
}

export interface ShareAttribution {
  attributionNo: string
  orderNo: string
  orderUserId: number
  shareCode: string
  sharerUserId: number
  targetType: string
  targetId: number
  targetNo: string
  source: string
  attributedAt: string
}

export interface ShareDetail {
  share: ShareView
  visits: ShareVisit[]
  attributions: ShareAttribution[]
}

export interface SharePage {
  total: number
  page: number
  pageSize: number
  items: ShareView[]
}

export async function listShares(params: {
  targetType?: string
  targetId?: number
  villageId?: number
  status?: string
  page?: number
  pageSize?: number
}): Promise<SharePage> {
  const response = await httpClient.get<{ data: SharePage }>(
    '/admin/shares',
    { params },
  )
  return response.data.data
}

export async function getShareDetail(shareCode: string): Promise<ShareDetail> {
  const response = await httpClient.get<{ data: ShareDetail }>(
    `/admin/shares/${encodeURIComponent(shareCode)}`,
  )
  return response.data.data
}
