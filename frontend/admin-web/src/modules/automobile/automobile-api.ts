import httpClient from '../../services/http-client'

export type DecimalValue = number | string

export interface PageResult<T> {
  total: number
  page: number
  pageSize: number
  items: T[]
}

export interface BrandView {
  id: number
  brandNo: string
  brandName: string
  brandGroup: string
  sortOrder: number
  status: 'ACTIVE' | 'DISABLED'
}

export interface ModelImage {
  fileNo: string
  url: string | null
  sortOrder: number
}

export interface ModelColor {
  id: number
  colorName: string
  colorHex: string | null
  sortOrder: number
  status: 'ACTIVE' | 'DISABLED'
}

export interface ModelVersion {
  id: number
  versionName: string
  versionYear: number | null
  sortOrder: number
  status: 'ACTIVE' | 'DISABLED'
}

export interface PriceView {
  id: number
  priceType: 'GUIDE_PRICE' | 'DEALER_QUOTE'
  amount: DecimalValue
  sourceName: string
  sourceReference: string | null
  quotedAt: string
}

export interface ModelSummaryView {
  modelNo: string
  modelId: number
  brandId: number
  brandNo: string
  brandName: string
  categoryCode: string
  modelName: string
  summary: string | null
  status: 'DRAFT' | 'ON_SHELF' | 'OFF_SHELF'
  sortOrder: number
  images: ModelImage[]
  colors: ModelColor[]
  versions: ModelVersion[]
  latestPrices: PriceView[]
}

export interface ModelDetailView extends ModelSummaryView {
  description: string | null
  parametersJson: string | null
  priceHistory: PriceView[]
  publishedAt: string | null
  offShelfAt: string | null
  createdAt: string
  updatedAt: string
}

export interface LeadSummaryView {
  leadNo: string
  userId: number
  contactName: string
  mobileLast4: string
  assignedUserId: number | null
  assignmentStatus: string
  assignedAt: string | null
  lastFollowUpAt: string | null
  consultationCount: number
  testDriveCount: number
  createdAt: string
  updatedAt: string
}

export interface ConsultationAdminView {
  consultationNo: string
  leadNo: string
  userId: number
  modelId: number | null
  brandName: string | null
  modelName: string | null
  contactName: string
  contactMobile: string
  mobileLast4: string
  content: string
  createdAt: string
}

export interface TestDriveAdminView {
  testDriveNo: string
  leadNo: string
  userId: number
  modelId: number
  brandName: string
  modelName: string
  contactName: string
  contactMobile: string
  mobileLast4: string
  preferredTimeSlot: string
  note: string | null
  status: 'REQUESTED'
  createdAt: string
}

export interface FollowUpView {
  followUpNo: string
  operatorUserId: number
  content: string
  nextFollowUpAt: string | null
  createdAt: string
}

export interface LeadDetailView {
  leadNo: string
  userId: number
  contactName: string
  contactMobile: string
  mobileLast4: string
  assignedUserId: number | null
  assignedBy: number | null
  assignedAt: string | null
  lastFollowUpAt: string | null
  createdAt: string
  updatedAt: string
  consultationCount: number
  testDriveCount: number
  consultations: ConsultationAdminView[]
  testDrives: TestDriveAdminView[]
  followUps: FollowUpView[]
}

export interface ReminderConfigView {
  configCode: string
  enabled: boolean
  unfollowedHours: number | null
  automaticDispatch: false
  updatedBy: number | null
  updatedAt: string
}

export interface CampaignView {
  campaignNo: string
  title: string
  summary: string | null
  modelId: number | null
  modelName: string | null
  status: 'DRAFT' | 'PUBLISHED' | 'OFF_SHELF'
  currentVersionNo: number
  ruleJson: string
  registrationEnabled: boolean
  publishedAt: string | null
  offShelfAt: string | null
  createdAt: string
  updatedAt: string
}

export interface CampaignRegistrationView {
  registrationNo: string
  campaignNo: string
  campaignVersionNo: number
  userId: number
  modelId: number | null
  campaignTitle: string
  modelName: string | null
  contactName: string
  contactMobile: string
  mobileLast4: string
  ruleSnapshotJson: string
  registrationDataJson: string
  status: 'SUBMITTED'
  createdAt: string
}

export interface MetricDefinitionView {
  metricCode: string
  definition: string
  sourceTable: string
}

export interface ConversionReportView {
  metricVersion: string
  fromInclusive: string
  toExclusive: string
  modelId: number | null
  totals: {
    browseCount: number
    consultationCount: number
    testDriveRequestCount: number
    browseToConsultationRate: DecimalValue | null
    browseToTestDriveRate: DecimalValue | null
    consultationToTestDriveRate: DecimalValue | null
  }
  items: Array<{
    modelId: number
    modelNo: string
    modelName: string
    browseCount: number
    consultationCount: number
    testDriveRequestCount: number
    browseToConsultationRate: DecimalValue | null
    browseToTestDriveRate: DecimalValue | null
    consultationToTestDriveRate: DecimalValue | null
  }>
  generatedAt: string
  definitions: MetricDefinitionView[]
  sourceTables: string[]
}

export interface AutomobileExportFile {
  blob: Blob
  fileName: string
  exportNo: string | null
}

export async function listAdminBrands(): Promise<BrandView[]> {
  const response = await httpClient.get<{ data: BrandView[] }>(
    '/admin/automobile/brands',
  )
  return response.data.data
}

export async function createBrand(payload: {
  brandName: string
  sortOrder: number
  status: 'ACTIVE' | 'DISABLED'
}): Promise<BrandView> {
  const response = await httpClient.post<{ data: BrandView }>(
    '/admin/automobile/brands',
    payload,
  )
  return response.data.data
}

export async function updateBrand(
  brandNo: string,
  payload: {
    brandName: string
    sortOrder: number
    status: 'ACTIVE' | 'DISABLED'
  },
): Promise<BrandView> {
  const response = await httpClient.put<{ data: BrandView }>(
    `/admin/automobile/brands/${encodeURIComponent(brandNo)}`,
    payload,
  )
  return response.data.data
}

export async function listAdminModels(params: {
  keyword?: string
  brandId?: number
  categoryCode?: string
  status?: string
  page?: number
  pageSize?: number
}): Promise<PageResult<ModelSummaryView>> {
  const response = await httpClient.get<{ data: PageResult<ModelSummaryView> }>(
    '/admin/automobile/models',
    { params },
  )
  return response.data.data
}

export async function getAdminModel(modelNo: string): Promise<ModelDetailView> {
  const response = await httpClient.get<{ data: ModelDetailView }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}`,
  )
  return response.data.data
}

export async function createModel(payload: {
  brandId: number
  categoryCode: string
  modelName: string
  summary?: string
  description?: string
  parametersJson?: string
  sortOrder: number
}): Promise<ModelDetailView> {
  const response = await httpClient.post<{ data: ModelDetailView }>(
    '/admin/automobile/models',
    payload,
  )
  return response.data.data
}

export async function updateModel(
  modelNo: string,
  payload: {
    brandId: number
    categoryCode: string
    modelName: string
    summary?: string
    description?: string
    parametersJson?: string
    sortOrder: number
  },
): Promise<ModelDetailView> {
  const response = await httpClient.put<{ data: ModelDetailView }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}`,
    payload,
  )
  return response.data.data
}

export async function replaceModelMedia(
  modelNo: string,
  fileNos: string[],
): Promise<ModelImage[]> {
  const response = await httpClient.put<{ data: ModelImage[] }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/media`,
    { fileNos },
  )
  return response.data.data
}

export async function addModelColor(
  modelNo: string,
  payload: {
    colorName: string
    colorHex?: string
    sortOrder: number
    status: 'ACTIVE' | 'DISABLED'
  },
): Promise<ModelColor> {
  const response = await httpClient.post<{ data: ModelColor }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/colors`,
    payload,
  )
  return response.data.data
}

export async function updateModelColor(
  modelNo: string,
  colorId: number,
  payload: {
    colorName: string
    colorHex?: string
    sortOrder: number
    status: 'ACTIVE' | 'DISABLED'
  },
): Promise<ModelColor> {
  const response = await httpClient.put<{ data: ModelColor }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/colors/${colorId}`,
    payload,
  )
  return response.data.data
}

export async function addModelVersion(
  modelNo: string,
  payload: {
    versionName: string
    versionYear?: number | null
    sortOrder: number
    status: 'ACTIVE' | 'DISABLED'
  },
): Promise<ModelVersion> {
  const response = await httpClient.post<{ data: ModelVersion }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/versions`,
    payload,
  )
  return response.data.data
}

export async function updateModelVersion(
  modelNo: string,
  versionId: number,
  payload: {
    versionName: string
    versionYear?: number | null
    sortOrder: number
    status: 'ACTIVE' | 'DISABLED'
  },
): Promise<ModelVersion> {
  const response = await httpClient.put<{ data: ModelVersion }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/versions/${versionId}`,
    payload,
  )
  return response.data.data
}

export async function listModelPrices(modelNo: string): Promise<PriceView[]> {
  const response = await httpClient.get<{ data: PriceView[] }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/prices`,
  )
  return response.data.data
}

export async function recordModelPrice(
  modelNo: string,
  payload: {
    priceType: 'GUIDE_PRICE' | 'DEALER_QUOTE'
    amount: number
    sourceName: string
    sourceReference?: string
    quotedAt: string
  },
): Promise<PriceView> {
  const response = await httpClient.post<{ data: PriceView }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/prices`,
    payload,
  )
  return response.data.data
}

export async function publishModel(modelNo: string): Promise<ModelDetailView> {
  const response = await httpClient.post<{ data: ModelDetailView }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/publish`,
  )
  return response.data.data
}

export async function offShelfModel(modelNo: string): Promise<ModelDetailView> {
  const response = await httpClient.post<{ data: ModelDetailView }>(
    `/admin/automobile/models/${encodeURIComponent(modelNo)}/off-shelf`,
  )
  return response.data.data
}

export async function listLeads(params: {
  keyword?: string
  assignmentStatus?: string
  assignedUserId?: number
  page?: number
  pageSize?: number
}): Promise<PageResult<LeadSummaryView>> {
  const response = await httpClient.get<{ data: PageResult<LeadSummaryView> }>(
    '/admin/automobile/leads',
    { params },
  )
  return response.data.data
}

export async function getLead(leadNo: string): Promise<LeadDetailView> {
  const response = await httpClient.get<{ data: LeadDetailView }>(
    `/admin/automobile/leads/${encodeURIComponent(leadNo)}`,
  )
  return response.data.data
}

export async function assignLead(
  leadNo: string,
  payload: { assignedUserId: number; reason: string },
): Promise<LeadSummaryView> {
  const response = await httpClient.post<{ data: LeadSummaryView }>(
    `/admin/automobile/leads/${encodeURIComponent(leadNo)}/assign`,
    payload,
  )
  return response.data.data
}

export async function addLeadFollowUp(
  leadNo: string,
  payload: { content: string; nextFollowUpAt?: string },
): Promise<FollowUpView> {
  const response = await httpClient.post<{ data: FollowUpView }>(
    `/admin/automobile/leads/${encodeURIComponent(leadNo)}/follow-ups`,
    payload,
  )
  return response.data.data
}

export async function listConsultations(params: {
  keyword?: string
  modelId?: number
  page?: number
  pageSize?: number
}): Promise<PageResult<ConsultationAdminView>> {
  const response = await httpClient.get<{
    data: PageResult<ConsultationAdminView>
  }>('/admin/automobile/consultations', { params })
  return response.data.data
}

export async function listTestDrives(params: {
  keyword?: string
  modelId?: number
  page?: number
  pageSize?: number
}): Promise<PageResult<TestDriveAdminView>> {
  const response = await httpClient.get<{
    data: PageResult<TestDriveAdminView>
  }>('/admin/automobile/test-drives', { params })
  return response.data.data
}

export async function getReminderConfig(): Promise<ReminderConfigView> {
  const response = await httpClient.get<{ data: ReminderConfigView }>(
    '/admin/automobile/reminder-config',
  )
  return response.data.data
}

export async function updateReminderConfig(payload: {
  enabled: boolean
  unfollowedHours?: number | null
}): Promise<ReminderConfigView> {
  const response = await httpClient.put<{ data: ReminderConfigView }>(
    '/admin/automobile/reminder-config',
    payload,
  )
  return response.data.data
}

export async function listAdminCampaigns(params: {
  keyword?: string
  status?: string
  modelId?: number
  page?: number
  pageSize?: number
}): Promise<PageResult<CampaignView>> {
  const response = await httpClient.get<{ data: PageResult<CampaignView> }>(
    '/admin/automobile/campaigns',
    { params },
  )
  return response.data.data
}

export async function getAdminCampaign(
  campaignNo: string,
): Promise<CampaignView> {
  const response = await httpClient.get<{ data: CampaignView }>(
    `/admin/automobile/campaigns/${encodeURIComponent(campaignNo)}`,
  )
  return response.data.data
}

export async function createCampaign(payload: {
  title: string
  summary?: string
  modelId?: number | null
  ruleJson: string
  registrationEnabled: boolean
}): Promise<CampaignView> {
  const response = await httpClient.post<{ data: CampaignView }>(
    '/admin/automobile/campaigns',
    payload,
  )
  return response.data.data
}

export async function updateCampaign(
  campaignNo: string,
  payload: {
    title: string
    summary?: string
    modelId?: number | null
    ruleJson: string
    registrationEnabled: boolean
  },
): Promise<CampaignView> {
  const response = await httpClient.put<{ data: CampaignView }>(
    `/admin/automobile/campaigns/${encodeURIComponent(campaignNo)}`,
    payload,
  )
  return response.data.data
}

export async function publishCampaign(
  campaignNo: string,
): Promise<CampaignView> {
  const response = await httpClient.post<{ data: CampaignView }>(
    `/admin/automobile/campaigns/${encodeURIComponent(campaignNo)}/publish`,
  )
  return response.data.data
}

export async function offShelfCampaign(
  campaignNo: string,
): Promise<CampaignView> {
  const response = await httpClient.post<{ data: CampaignView }>(
    `/admin/automobile/campaigns/${encodeURIComponent(campaignNo)}/off-shelf`,
  )
  return response.data.data
}

export async function listCampaignRegistrations(
  campaignNo: string,
  page = 1,
  pageSize = 20,
): Promise<PageResult<CampaignRegistrationView>> {
  const response = await httpClient.get<{
    data: PageResult<CampaignRegistrationView>
  }>(
    `/admin/automobile/campaigns/${encodeURIComponent(campaignNo)}/registrations`,
    { params: { page, pageSize } },
  )
  return response.data.data
}

export async function getConversionReport(params: {
  fromInclusive: string
  toExclusive: string
  modelId?: number
}): Promise<ConversionReportView> {
  const response = await httpClient.get<{ data: ConversionReportView }>(
    '/admin/automobile/reports/conversion',
    { params },
  )
  return response.data.data
}

export async function exportAutomobileReport(params: {
  reportType: string
  fromInclusive: string
  toExclusive: string
  modelId?: number
}): Promise<AutomobileExportFile> {
  const response = await httpClient.get<Blob>(
    '/admin/automobile/reports/export',
    { params, responseType: 'blob' },
  )
  const disposition = response.headers['content-disposition']
  const matched = typeof disposition === 'string'
    ? disposition.match(/filename="?([^";]+)"?/i)
    : null
  const exportNo = response.headers['x-export-no']
  return {
    blob: response.data,
    fileName: matched?.[1]
      ?? `gac-${params.reportType.toLowerCase()}-${params.fromInclusive.slice(0, 10)}.xlsx`,
    exportNo: typeof exportNo === 'string' ? exportNo : null,
  }
}
