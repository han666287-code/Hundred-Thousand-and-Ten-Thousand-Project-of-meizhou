import {
  type TourismCategory,
  type TourismContentDetail,
  type TourismContentSummary,
  type TourismPage,
} from './tourism-model'
import { request } from './request'

function queryString(params: Record<string, string | number | undefined>): string {
  const values = Object.entries(params)
    .filter(([, value]) => value !== undefined && value !== '')
    .map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`)
  return values.length ? `?${values.join('&')}` : ''
}

export function listTourismCategories(): Promise<TourismCategory[]> {
  return request<TourismCategory[]>('/tourism/categories', {
    authenticated: false,
  })
}

export function listTourismContents(params: {
  keyword?: string
  categoryCode?: string
  villageId?: number
  page?: number
  pageSize?: number
}): Promise<TourismPage<TourismContentSummary>> {
  return request<TourismPage<TourismContentSummary>>(
    `/tourism/contents${queryString(params)}`,
    { authenticated: false },
  )
}

export function getTourismContent(
  contentNo: string,
): Promise<TourismContentDetail> {
  return request<TourismContentDetail>(
    `/tourism/contents/${encodeURIComponent(contentNo)}`,
    { authenticated: false },
  )
}
