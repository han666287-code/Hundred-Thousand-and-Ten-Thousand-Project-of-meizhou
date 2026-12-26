import httpClient from '../../services/http-client'

export interface PageResult<T> {
  total: number
  page: number
  pageSize: number
  items: T[]
}

export interface TourismCategory {
  categoryId: number
  categoryCode: string
  categoryName: string
  sortOrder: number
  status: 'ACTIVE' | 'DISABLED'
}

export interface TourismContentSummary {
  contentNo: string
  scopeType: 'PUBLIC' | 'VILLAGE'
  villageId: number | null
  villageName: string | null
  categoryCode: string
  categoryName: string
  status: 'DRAFT' | 'PUBLISHED' | 'OFF_SHELF'
  revisionNo: number | null
  title: string
  reviewStatus: string | null
  publishedAt: string | null
  offShelfAt: string | null
  offShelfSource: string | null
  createdAt: string
  updatedAt: string
}

export interface TourismRevision {
  revisionId: number
  revisionNo: number
  title: string
  summary: string | null
  bodyText: string
  coverFileNo: string | null
  sourceName: string
  sourceReference: string | null
  sourcePublishedAt: string | null
  validFrom: string | null
  validUntil: string | null
  reviewStatus: string
  reviewedBy: number | null
  reviewedAt: string | null
  reviewReason: string | null
  createdBy: number
  createdAt: string
  publishedAt: string | null
}

export interface TourismReview {
  reviewNo: string
  revisionId: number
  actionCode: string
  operatorUserId: number
  reason: string | null
  createdAt: string
}

export interface TourismContentDetail {
  summary: TourismContentSummary
  currentRevisionId: number | null
  publishedRevisionId: number | null
  currentRevision: TourismRevision | null
  publishedRevision: TourismRevision | null
  revisions: TourismRevision[]
  reviews: TourismReview[]
}

export interface TourismContentInput {
  scopeType: 'PUBLIC' | 'VILLAGE'
  villageId?: number
  categoryId: number
  title: string
  summary?: string
  bodyText: string
  coverFileNo?: string
  sourceName: string
  sourceReference?: string
  sourcePublishedAt?: string
  validFrom?: string
  validUntil?: string
}

export async function listAdminCategories(): Promise<TourismCategory[]> {
  const response = await httpClient.get<{ data: TourismCategory[] }>(
    '/admin/tourism/categories',
  )
  return response.data.data
}

export async function createCategory(payload: {
  categoryCode: string
  categoryName: string
  sortOrder: number
  status: 'ACTIVE' | 'DISABLED'
}): Promise<TourismCategory> {
  const response = await httpClient.post<{ data: TourismCategory }>(
    '/admin/tourism/categories',
    payload,
  )
  return response.data.data
}

export async function updateCategory(
  categoryCode: string,
  payload: {
    categoryName: string
    sortOrder: number
    status: 'ACTIVE' | 'DISABLED'
  },
): Promise<TourismCategory> {
  const response = await httpClient.put<{ data: TourismCategory }>(
    `/admin/tourism/categories/${encodeURIComponent(categoryCode)}`,
    payload,
  )
  return response.data.data
}

export async function listAdminContents(params: {
  keyword?: string
  scopeType?: string
  status?: string
  categoryCode?: string
  villageId?: number
  page?: number
  pageSize?: number
}): Promise<PageResult<TourismContentSummary>> {
  const response = await httpClient.get<{
    data: PageResult<TourismContentSummary>
  }>('/admin/tourism/contents', { params })
  return response.data.data
}

export async function getAdminContent(
  contentNo: string,
): Promise<TourismContentDetail> {
  const response = await httpClient.get<{ data: TourismContentDetail }>(
    `/admin/tourism/contents/${encodeURIComponent(contentNo)}`,
  )
  return response.data.data
}

export async function createContent(
  payload: TourismContentInput,
): Promise<TourismContentDetail> {
  const response = await httpClient.post<{ data: TourismContentDetail }>(
    '/admin/tourism/contents',
    payload,
  )
  return response.data.data
}

export async function updateContent(
  contentNo: string,
  payload: TourismContentInput,
): Promise<TourismContentDetail> {
  const response = await httpClient.put<{ data: TourismContentDetail }>(
    `/admin/tourism/contents/${encodeURIComponent(contentNo)}`,
    payload,
  )
  return response.data.data
}

export async function submitContentReview(
  contentNo: string,
): Promise<TourismContentDetail> {
  const response = await httpClient.post<{ data: TourismContentDetail }>(
    `/admin/tourism/contents/${encodeURIComponent(contentNo)}/submit-review`,
  )
  return response.data.data
}

export async function reviewContent(
  contentNo: string,
  payload: { approved: boolean; reason?: string },
): Promise<TourismContentDetail> {
  const response = await httpClient.post<{ data: TourismContentDetail }>(
    `/admin/tourism/contents/${encodeURIComponent(contentNo)}/review`,
    payload,
  )
  return response.data.data
}

export async function publishContent(
  contentNo: string,
): Promise<TourismContentDetail> {
  const response = await httpClient.post<{ data: TourismContentDetail }>(
    `/admin/tourism/contents/${encodeURIComponent(contentNo)}/publish`,
  )
  return response.data.data
}

export async function offShelfContent(
  contentNo: string,
  reason: string,
): Promise<TourismContentDetail> {
  const response = await httpClient.post<{ data: TourismContentDetail }>(
    `/admin/tourism/contents/${encodeURIComponent(contentNo)}/off-shelf`,
    { reason },
  )
  return response.data.data
}
