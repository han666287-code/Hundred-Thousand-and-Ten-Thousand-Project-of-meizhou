import httpClient from '../../services/http-client'

export type AnnouncementPublisher =
  | 'PLATFORM'
  | 'VILLAGE'
  | 'AUTOMOBILE'
export type AnnouncementTarget =
  | 'PLATFORM'
  | 'VILLAGE'
  | 'AUTOMOBILE'
export type AnnouncementStatus =
  | 'DRAFT'
  | 'PUBLISHED'
  | 'OFF_SHELF'

export interface AnnouncementView {
  announcementNo: string
  title: string
  summary: string | null
  content: string
  publisherType: AnnouncementPublisher
  publisherName: string
  targetScope: AnnouncementTarget
  targetVillageId: number | null
  targetVillageName: string | null
  status: AnnouncementStatus
  publishedAt: string | null
  offShelfAt: string | null
  offShelfByUserId: number | null
  offShelfReason: string | null
  createdBy: number
  updatedBy: number
  createdAt: string
  updatedAt: string
}

export interface AnnouncementPage {
  total: number
  page: number
  pageSize: number
  items: AnnouncementView[]
}

export interface AnnouncementInput {
  title: string
  summary?: string
  content: string
  publisherType: AnnouncementPublisher
  targetScope: AnnouncementTarget
  targetVillageId?: number
}

export interface DeliveryView {
  deliveryNo: string
  userId: number
  messageTitle: string
  businessType: string
  businessNo: string
  channel: string
  templateCode: string
  pagePath: string | null
  status: 'PENDING' | 'RETRY_WAIT' | 'SENT' | 'FAILED'
  attemptCount: number
  maxAttempts: number
  retrySequence: number
  lastErrorCode: string | null
  lastError: string | null
  sentAt: string | null
  createdAt: string
  updatedAt: string
}

export interface DeliveryPage {
  total: number
  page: number
  pageSize: number
  items: DeliveryView[]
}

export interface ChannelStatus {
  channel: string
  provider: string
  productionEnabled: boolean
  status: string
  message: string
}

export async function listAnnouncements(params: {
  keyword?: string
  status?: string
  page?: number
  pageSize?: number
}): Promise<AnnouncementPage> {
  const response = await httpClient.get<{ data: AnnouncementPage }>(
    '/admin/announcements',
    { params },
  )
  return response.data.data
}

export async function createAnnouncement(
  input: AnnouncementInput,
): Promise<AnnouncementView> {
  const response = await httpClient.post<{ data: AnnouncementView }>(
    '/admin/announcements',
    input,
  )
  return response.data.data
}

export async function updateAnnouncement(
  announcementNo: string,
  input: AnnouncementInput,
): Promise<AnnouncementView> {
  const response = await httpClient.put<{ data: AnnouncementView }>(
    `/admin/announcements/${encodeURIComponent(announcementNo)}`,
    input,
  )
  return response.data.data
}

export async function publishAnnouncement(
  announcementNo: string,
): Promise<AnnouncementView> {
  const response = await httpClient.post<{ data: AnnouncementView }>(
    `/admin/announcements/${encodeURIComponent(announcementNo)}/publish`,
  )
  return response.data.data
}

export async function offShelfAnnouncement(
  announcementNo: string,
  reason: string,
): Promise<AnnouncementView> {
  const response = await httpClient.post<{ data: AnnouncementView }>(
    `/admin/announcements/${encodeURIComponent(announcementNo)}/off-shelf`,
    { reason },
  )
  return response.data.data
}

export async function listDeliveries(params: {
  status?: string
  page?: number
  pageSize?: number
}): Promise<DeliveryPage> {
  const response = await httpClient.get<{ data: DeliveryPage }>(
    '/admin/messages/deliveries',
    { params },
  )
  return response.data.data
}

export async function retryDelivery(
  deliveryNo: string,
): Promise<DeliveryView> {
  const response = await httpClient.post<{ data: DeliveryView }>(
    `/admin/messages/deliveries/${encodeURIComponent(deliveryNo)}/retry`,
  )
  return response.data.data
}

export async function getChannelStatus(): Promise<ChannelStatus> {
  const response = await httpClient.get<{ data: ChannelStatus }>(
    '/admin/messages/channel-status',
  )
  return response.data.data
}
