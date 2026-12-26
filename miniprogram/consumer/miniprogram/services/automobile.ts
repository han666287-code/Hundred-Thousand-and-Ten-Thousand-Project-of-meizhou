import {
  type AutomobileBrand,
  type AutomobileCampaign,
  type AutomobileModelDetail,
  type AutomobileModelSummary,
  type AutomobilePage,
} from './automobile-model'
import { request } from './request'

function queryString(params: Record<string, string | number | undefined>): string {
  const values = Object.entries(params)
    .filter(([, value]) => value !== undefined && value !== '')
    .map(([key, value]) => `${encodeURIComponent(key)}=${encodeURIComponent(String(value))}`)
  return values.length ? `?${values.join('&')}` : ''
}

export function listAutomobileBrands(): Promise<AutomobileBrand[]> {
  return request<AutomobileBrand[]>('/automobile/brands', {
    authenticated: false,
  })
}

export function listAutomobileCategories(): Promise<string[]> {
  return request<string[]>('/automobile/categories', {
    authenticated: false,
  })
}

export function listAutomobileModels(params: {
  keyword?: string
  brandId?: number
  categoryCode?: string
  page?: number
  pageSize?: number
}): Promise<AutomobilePage<AutomobileModelSummary>> {
  return request<AutomobilePage<AutomobileModelSummary>>(
    `/automobile/models${queryString(params)}`,
    { authenticated: false },
  )
}

export function getAutomobileModel(
  modelNo: string,
): Promise<AutomobileModelDetail> {
  return request<AutomobileModelDetail>(
    `/automobile/models/${encodeURIComponent(modelNo)}`,
    { authenticated: false },
  )
}

export function listAutomobileCampaigns(params: {
  keyword?: string
  modelId?: number
  page?: number
  pageSize?: number
} = {}): Promise<AutomobilePage<AutomobileCampaign>> {
  return request<AutomobilePage<AutomobileCampaign>>(
    `/automobile/campaigns${queryString(params)}`,
    { authenticated: false },
  )
}

export function getAutomobileCampaign(
  campaignNo: string,
): Promise<AutomobileCampaign> {
  return request<AutomobileCampaign>(
    `/automobile/campaigns/${encodeURIComponent(campaignNo)}`,
    { authenticated: false },
  )
}

export function createAutomobileConsultation(payload: {
  modelId?: number
  contactName: string
  contactMobile: string
  content: string
}): Promise<{ consultationNo: string; leadNo: string }> {
  return request('/automobile/consultations', {
    method: 'POST',
    data: payload,
  })
}

export function createAutomobileTestDrive(payload: {
  modelId: number
  contactName: string
  contactMobile: string
  preferredTimeSlot: string
  note?: string
}): Promise<{ testDriveNo: string; leadNo: string; status: string }> {
  return request('/automobile/test-drives', {
    method: 'POST',
    data: payload,
  })
}

export function registerAutomobileCampaign(
  campaignNo: string,
  payload: {
    contactName: string
    contactMobile: string
    registrationData?: Record<string, unknown>
  },
): Promise<{ registrationNo: string; status: string }> {
  return request(
    `/automobile/campaigns/${encodeURIComponent(campaignNo)}/registrations`,
    {
      method: 'POST',
      data: payload,
    },
  )
}
