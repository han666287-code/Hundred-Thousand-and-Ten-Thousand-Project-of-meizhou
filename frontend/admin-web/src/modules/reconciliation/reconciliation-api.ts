import httpClient from '../../services/http-client'

export type DecimalValue = number | string

export interface ReconciliationBatch {
  id: number
  batchNo: string
  batchType: string
  businessDate: string
  channel: string
  merchantConfigNo: string | null
  sourceType: string
  runKey: string
  sourceDigest: string
  platformDigest: string
  status: string
  channelPaymentCount: number
  platformPaymentCount: number
  matchedPaymentCount: number
  channelRefundCount: number
  platformRefundCount: number
  matchedRefundCount: number
  discrepancyCount: number
  operatorUserId: number | null
  createdAt: string
  completedAt: string | null
}

export interface ReconciliationItem {
  id: number
  itemNo: string
  batchId: number
  batchNo: string
  businessDate: string
  channel: string
  merchantConfigNo: string | null
  reconciliationType: string
  businessNo: string
  channelRecordNo: string | null
  platformRecordNo: string | null
  channelAmount: DecimalValue | null
  platformAmount: DecimalValue | null
  channelStatus: string | null
  platformStatus: string | null
  differenceType: string
  differenceSummary: string
  status: string
  resolution: string | null
  resolvedBy: number | null
  resolvedAt: string | null
  createdAt: string
}

export interface DailyReconciliationView {
  batch: ReconciliationBatch
  items: ReconciliationItem[]
  currentOpenCount: number
  replayed: boolean
}

export interface ReconciliationResolutionResult {
  item: ReconciliationItem
  replayed: boolean
}

export async function runDailyReconciliation(payload: {
  businessDate: string
  channel: string
  merchantConfigNo?: string
}): Promise<DailyReconciliationView> {
  const response = await httpClient.post<{ data: DailyReconciliationView }>(
    '/admin/payments/reconciliation/daily',
    payload,
  )
  return response.data.data
}

export async function getReconciliationBatch(
  batchNo: string,
): Promise<DailyReconciliationView> {
  const response = await httpClient.get<{ data: DailyReconciliationView }>(
    `/admin/payments/reconciliation/batches/${encodeURIComponent(batchNo)}`,
  )
  return response.data.data
}

export async function listReconciliationItems(params: {
  status?: string
  reconciliationType?: string
  limit?: number
}): Promise<ReconciliationItem[]> {
  const response = await httpClient.get<{ data: ReconciliationItem[] }>(
    '/admin/payments/reconciliation/items',
    { params },
  )
  return response.data.data
}

export async function resolveReconciliationItem(
  itemNo: string,
  resolution: string,
): Promise<ReconciliationResolutionResult> {
  const response = await httpClient.post<{
    data: ReconciliationResolutionResult
  }>(
    `/admin/payments/reconciliation/items/${encodeURIComponent(itemNo)}/resolve`,
    { resolution },
  )
  return response.data.data
}
