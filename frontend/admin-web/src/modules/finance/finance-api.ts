import httpClient from '../../services/http-client'

export type DecimalValue = number | string

export interface CommissionRule {
  id: number
  ruleCode: string
  ruleName: string
  scopeType: string
  scopeId: number
  status: string
  createdBy: number
  createdAt: string
}

export interface CommissionRuleVersion {
  id: number
  ruleId: number
  versionNo: number
  rate: DecimalValue
  status: string
  effectiveFrom: string
  effectiveTo: string | null
  reason: string
  createdBy: number
  activatedBy: number | null
  createdAt: string
  activatedAt: string | null
}

export interface CommissionRuleView {
  rule: CommissionRule
  versions: CommissionRuleVersion[]
}

export interface CommissionAccrual {
  id: number
  accrualNo: string
  orderNo: string
  villageId: number
  ruleVersionId: number | null
  commissionRate: DecimalValue | null
  productWechatAmount: DecimalValue | null
  productVirtualAmount: DecimalValue | null
  commissionBase: DecimalValue | null
  accruedAmount: DecimalValue | null
  status: string
  roundingStatus: string
  settlementStatus: string
  createdAt: string
}

export interface CommissionAdjustment {
  id: number
  adjustmentNo: string
  accrualId: number
  orderNo: string
  refundNo: string
  adjustmentType: string
  refundAmount: DecimalValue
  baseReduction: DecimalValue | null
  adjustmentAmount: DecimalValue | null
  reason: string
  status: string
  confirmedBy: number | null
  confirmReason: string | null
  createdAt: string
  confirmedAt: string | null
}

export interface CommissionAdjustmentResult {
  adjustment: CommissionAdjustment
  replayed: boolean
}

export interface FinanceReportSummary {
  orderCount: number
  paidOrderCount: number
  goodsAmount: DecimalValue
  freightAmount: DecimalValue
  orderPayableAmount: DecimalValue
  paidAmount: DecimalValue
  paidWechatAmount: DecimalValue
  paidVirtualAmount: DecimalValue
  refundAmount: DecimalValue
  refundWechatAmount: DecimalValue
  refundVirtualAmount: DecimalValue
  commissionBase: DecimalValue
  accruedCommissionAmount: DecimalValue
  confirmedCommissionAdjustmentAmount: DecimalValue
  pendingCommissionAdjustmentCount: number
}

export interface FinanceReportRow {
  orderNo: string
  villageId: number
  orderStatus: string
  paymentStatus: string
  deliveryStatus: string
  createdAt: string
  paidAt: string | null
  goodsAmount: DecimalValue
  freightAmount: DecimalValue
  orderPayableAmount: DecimalValue
  paidAmount: DecimalValue
  paidWechatAmount: DecimalValue
  paidVirtualAmount: DecimalValue
  refundAmount: DecimalValue
  refundWechatAmount: DecimalValue
  refundVirtualAmount: DecimalValue
  accrualStatus: string | null
  commissionRate: DecimalValue | null
  commissionBase: DecimalValue | null
  accruedCommissionAmount: DecimalValue | null
  confirmedCommissionAdjustmentAmount: DecimalValue
  pendingCommissionAdjustmentCount: number
}

export interface FinanceReport {
  fromInclusive: string
  toExclusive: string
  requestedVillageId: number | null
  allVillages: boolean
  effectiveVillageIds: number[]
  effectiveScope: string
  page: number
  pageSize: number
  totalRows: number
  returnedRows: number
  summary: FinanceReportSummary
  rows: FinanceReportRow[]
}

export interface FinanceReportQuery {
  fromInclusive: string
  toExclusive: string
  villageId?: number
  page?: number
  pageSize?: number
}

export interface FinanceExport {
  blob: Blob
  fileName: string
  exportNo: string | null
}

export interface MonthlyCommissionSummary {
  villageId: number | null
  accrualCount: number
  calculatedCount: number
  rateUnconfiguredCount: number
  commissionBase: DecimalValue
  accruedCommissionAmount: DecimalValue
  confirmedBaseReduction: DecimalValue
  confirmedAdjustmentAmount: DecimalValue
  pendingAdjustmentCount: number
  missingAccrualCount: number
  issueCount: number
}

export interface MonthlyCommissionIssue {
  issueType: string
  orderNo: string
  villageId: number | null
  message: string
}

export interface MonthlyCommissionReconciliation {
  month: string
  fromInclusive: string
  toExclusive: string
  requestedVillageId: number | null
  allVillages: boolean
  effectiveVillageIds: number[]
  effectiveScope: string
  balanced: boolean
  totals: MonthlyCommissionSummary
  villages: MonthlyCommissionSummary[]
  issues: MonthlyCommissionIssue[]
  issuesTruncated: boolean
  message: string
}

export async function listCommissionRules(): Promise<CommissionRuleView[]> {
  const response = await httpClient.get<{ data: CommissionRuleView[] }>(
    '/admin/commission-rules',
  )
  return response.data.data
}

export async function createCommissionRule(payload: {
  ruleCode: string
  ruleName: string
  scopeType: 'PLATFORM' | 'VILLAGE'
  scopeId: number
}): Promise<CommissionRule> {
  const response = await httpClient.post<{ data: CommissionRule }>(
    '/admin/commission-rules',
    payload,
  )
  return response.data.data
}

export async function createCommissionVersion(
  ruleCode: string,
  payload: {
    rate: number
    effectiveFrom: string
    effectiveTo: string | null
    reason: string
  },
): Promise<CommissionRuleVersion> {
  const response = await httpClient.post<{ data: CommissionRuleVersion }>(
    `/admin/commission-rules/${encodeURIComponent(ruleCode)}/versions`,
    payload,
  )
  return response.data.data
}

export async function activateCommissionVersion(
  ruleCode: string,
  versionNo: number,
): Promise<CommissionRuleVersion> {
  const response = await httpClient.post<{ data: CommissionRuleVersion }>(
    `/admin/commission-rules/${encodeURIComponent(ruleCode)}/versions/${versionNo}/activate`,
  )
  return response.data.data
}

export async function getCommissionAccrual(
  orderNo: string,
): Promise<CommissionAccrual | null> {
  const response = await httpClient.get<{ data: CommissionAccrual | null }>(
    `/admin/commission-accruals/${encodeURIComponent(orderNo)}`,
  )
  return response.data.data
}

export async function listCommissionAdjustments(
  orderNo: string,
): Promise<CommissionAdjustment[]> {
  const response = await httpClient.get<{ data: CommissionAdjustment[] }>(
    `/admin/commission-accruals/${encodeURIComponent(orderNo)}/adjustments`,
  )
  return response.data.data
}

export async function confirmCommissionAdjustment(
  adjustmentNo: string,
  payload: {
    baseReduction: string
    adjustmentAmount: string
    reason: string
  },
): Promise<CommissionAdjustmentResult> {
  const response = await httpClient.post<{
    data: CommissionAdjustmentResult
  }>(
    `/admin/commission-accruals/adjustments/${encodeURIComponent(adjustmentNo)}/confirm`,
    payload,
  )
  return response.data.data
}

export async function getFinanceReport(
  query: FinanceReportQuery,
): Promise<FinanceReport> {
  const response = await httpClient.get<{ data: FinanceReport }>(
    '/admin/finance-reports',
    { params: query },
  )
  return response.data.data
}

export async function exportFinanceReport(
  query: Omit<FinanceReportQuery, 'page' | 'pageSize'>,
): Promise<FinanceExport> {
  const response = await httpClient.get<Blob>('/admin/finance-reports/export', {
    params: query,
    responseType: 'blob',
  })
  const disposition = response.headers['content-disposition']
  const matched = typeof disposition === 'string'
    ? disposition.match(/filename="?([^";]+)"?/i)
    : null
  const exportNo = response.headers['x-export-no']
  return {
    blob: response.data,
    fileName: matched?.[1] ?? `finance-report-${query.fromInclusive.slice(0, 10)}.xlsx`,
    exportNo: typeof exportNo === 'string' ? exportNo : null,
  }
}

export async function getMonthlyCommissionReconciliation(params: {
  month: string
  villageId?: number
}): Promise<MonthlyCommissionReconciliation> {
  const response = await httpClient.get<{
    data: MonthlyCommissionReconciliation
  }>('/admin/commission-reconciliations/monthly', { params })
  return response.data.data
}
