import httpClient from '../../services/http-client'

export type AnalyticsDomain =
  | 'ORDER'
  | 'PAYMENT'
  | 'LOGISTICS'
  | 'AUTOMOBILE'
  | 'MESSAGE'
  | 'SHARE'

export interface AnalyticsMetricDefinition {
  metricCode: string
  metricVersion: string
  metricName: string
  domainCode: AnalyticsDomain
  scopeType: 'VILLAGE' | 'GAC' | 'PLATFORM'
  aggregationType: 'COUNT' | 'SUM'
  requiredPermission: string
  unit: string
  sourceTables: string
  definitionText: string
}

export interface AnalyticsProjectionRow {
  metricCode: string
  metricName: string
  metricVersion: string
  domainCode: AnalyticsDomain
  aggregationType: 'COUNT' | 'SUM'
  unit: string
  sourceTables: string
  scopeType: 'VILLAGE' | 'GAC' | 'PLATFORM'
  scopeId: number
  businessDate: string
  metricValue: number | string
  sampleCount: number
  sourceMaxId: number | null
  sourceDigest: string
  rebuiltAt: string
}

export interface AnalyticsProjectionRowPage {
  metricVersion: string
  fromDate: string
  toDateExclusive: string
  generatedAt: string
  total: number
  page: number
  pageSize: number
  items: AnalyticsProjectionRow[]
}

export interface AnalyticsProjectionSeries {
  metricCode: string
  metricName: string
  metricVersion: string
  domainCode: AnalyticsDomain
  aggregationType: 'COUNT' | 'SUM'
  unit: string
  sourceTables: string
  scopeType: 'VILLAGE' | 'GAC' | 'PLATFORM'
  scopeId: number
  metricValue: number | string
  sampleCount: number
  dayCount: number
}

export interface AnalyticsProjectionSummaryPage {
  metricVersion: string
  fromDate: string
  toDateExclusive: string
  generatedAt: string
  total: number
  page: number
  pageSize: number
  items: AnalyticsProjectionSeries[]
}

export interface AnalyticsRebuildResult {
  metricVersion: string
  fromDate: string
  toDateExclusive: string
  rowsWritten: number
  rebuiltAt: string
  sourceTables: string[]
}

export interface AnalyticsQuery {
  fromDate: string
  toDateExclusive: string
  domain?: string
  metricCode?: string
  villageId?: number
  page?: number
  pageSize?: number
}

export async function listMetricDefinitions(
  domain?: string,
): Promise<AnalyticsMetricDefinition[]> {
  const response = await httpClient.get<{
    data: AnalyticsMetricDefinition[]
  }>('/admin/analytics/definitions', {
    params: { domain: domain || undefined },
  })
  return response.data.data
}

export async function getProjectionSummary(
  query: AnalyticsQuery,
): Promise<AnalyticsProjectionSummaryPage> {
  const response = await httpClient.get<{
    data: AnalyticsProjectionSummaryPage
  }>('/admin/analytics/projection-summary', { params: query })
  return response.data.data
}

export async function getProjectionRows(
  query: AnalyticsQuery,
): Promise<AnalyticsProjectionRowPage> {
  const response = await httpClient.get<{
    data: AnalyticsProjectionRowPage
  }>('/admin/analytics/projection-rows', { params: query })
  return response.data.data
}

export async function rebuildProjection(payload: {
  fromDate: string
  toDateExclusive: string
}): Promise<AnalyticsRebuildResult> {
  const response = await httpClient.post<{ data: AnalyticsRebuildResult }>(
    '/admin/analytics/rebuild',
    payload,
  )
  return response.data.data
}
