import httpClient from '../../services/http-client'
import {
  withIdempotency,
} from '../../services/idempotency-key'

export type DecimalValue = number | string

export interface WalletAccount {
  accountNo: string | null
  teacherId: number
  organizationId: number
  currencyCode: string
  availableBalance: DecimalValue
  frozenBalance: DecimalValue
  totalBalance: DecimalValue
  version: number
  status: string
}

export interface WalletLedgerEntry {
  id: number
  ledgerNo: string
  accountId: number
  teacherId: number
  organizationId: number
  businessType: string
  businessNo: string
  entryType: string
  deltaAvailable: DecimalValue
  deltaFrozen: DecimalValue
  availableBefore: DecimalValue
  availableAfter: DecimalValue
  frozenBefore: DecimalValue
  frozenAfter: DecimalValue
  reason: string
  operatorUserId: number | null
  occurredAt: string
}

export interface WalletReconciliation {
  teacherId: number
  accountAvailableBalance: DecimalValue
  accountFrozenBalance: DecimalValue
  ledgerAvailableBalance: DecimalValue
  ledgerFrozenBalance: DecimalValue
  ledgerEntryCount: number
  balanced: boolean
}

export interface WalletLedgerReportQuery {
  organizationId: number
  teacherId?: number
  businessType?: string
  entryType?: string
  fromTime?: string
  toTime?: string
  limit?: number
}

export interface WalletIssueRow {
  teacherId: number
  amount: string
}

export interface WalletIssuePreviewPayload {
  organizationId: number
  reason: string
  rows: WalletIssueRow[]
}

export interface WalletIssueBatch {
  id: number
  batchNo: string
  organizationId: number
  idempotencyKey: string
  requestDigest: string
  reason: string
  status: string
  totalRows: number
  validRows: number
  invalidRows: number
  successRows: number
  failedRows: number
  createdBy: number
  confirmedBy: number | null
  createdAt: string
  confirmedAt: string | null
}

export interface WalletIssueItem {
  id: number
  batchId: number
  rowNo: number
  teacherId: number | null
  amount: DecimalValue | null
  validationStatus: string
  validationCode: string | null
  validationMessage: string | null
  resultStatus: string
  ledgerNo: string | null
  failureReason: string | null
}

export interface WalletIssueBatchView {
  batch: WalletIssueBatch
  items: WalletIssueItem[]
}

export interface WalletMigrationPayload {
  sourceTeacherId: number
  targetTeacherId: number
  amount: string
  migrationNo: string
  reason: string
}

export interface WalletTransfer {
  id: number
  transferNo: string
  migrationNo: string
  sourceTeacherId: number
  targetTeacherId: number
  organizationId: number
  amount: DecimalValue
  reason: string
  status: string
  outLedgerNo: string
  inLedgerNo: string
  operatedBy: number
  createdAt: string
}

export interface WalletMigrationResult {
  transfer: WalletTransfer
  replayed: boolean
}

export interface WalletCorrection {
  id: number
  correctionNo: string
  idempotencyKey: string
  requestDigest: string
  teacherId: number
  organizationId: number
  direction: string
  amount: DecimalValue
  reason: string
  status: string
  requestedBy: number
  reviewedBy: number | null
  reviewReason: string | null
  ledgerNo: string | null
  createdAt: string
  reviewedAt: string | null
}

export interface WalletCorrectionRequest {
  teacherId: number
  direction: 'CREDIT' | 'DEBIT'
  amount: string
  reason: string
}

export interface WalletCorrectionReviewResult {
  correction: WalletCorrection
  replayed: boolean
}

export interface WalletException {
  id: number
  exceptionNo: string
  businessType: string
  businessNo: string
  organizationId: number
  teacherId: number | null
  amount: DecimalValue | null
  exceptionCode: string
  message: string
  status: string
  resolution: string | null
  resolvedBy: number | null
  createdAt: string
  resolvedAt: string | null
}

export async function getWallet(teacherId: number): Promise<WalletAccount> {
  const response = await httpClient.get<{ data: WalletAccount }>(
    `/admin/teacher-wallets/${teacherId}`,
  )
  return response.data.data
}

export async function getWalletLedger(
  teacherId: number,
  limit = 100,
): Promise<WalletLedgerEntry[]> {
  const response = await httpClient.get<{ data: WalletLedgerEntry[] }>(
    `/admin/teacher-wallets/${teacherId}/ledger`,
    { params: { limit } },
  )
  return response.data.data
}

export async function getWalletReconciliation(
  teacherId: number,
): Promise<WalletReconciliation> {
  const response = await httpClient.get<{ data: WalletReconciliation }>(
    `/admin/teacher-wallets/${teacherId}/reconciliation`,
  )
  return response.data.data
}

export async function getWalletLedgerReport(
  query: WalletLedgerReportQuery,
): Promise<WalletLedgerEntry[]> {
  const response = await httpClient.get<{ data: WalletLedgerEntry[] }>(
    '/admin/teacher-wallet-reports/ledger',
    { params: query },
  )
  return response.data.data
}

export async function previewWalletIssueBatch(
  payload: WalletIssuePreviewPayload,
): Promise<WalletIssueBatchView> {
  return withIdempotency(
    'teacher-wallet:issue-preview',
    payload,
    async (key) => {
      const response = await httpClient.post<{ data: WalletIssueBatchView }>(
        '/admin/teacher-wallet-issues/preview',
        payload,
        { headers: { 'Idempotency-Key': key } },
      )
      return response.data.data
    },
  )
}

export async function getWalletIssueBatch(
  batchNo: string,
): Promise<WalletIssueBatchView> {
  const response = await httpClient.get<{ data: WalletIssueBatchView }>(
    `/admin/teacher-wallet-issues/${encodeURIComponent(batchNo)}`,
  )
  return response.data.data
}

export async function confirmWalletIssueBatch(
  batchNo: string,
): Promise<WalletIssueBatchView> {
  const response = await httpClient.post<{ data: WalletIssueBatchView }>(
    `/admin/teacher-wallet-issues/${encodeURIComponent(batchNo)}/confirm`,
  )
  return response.data.data
}

export async function migrateWallet(
  payload: WalletMigrationPayload,
): Promise<WalletMigrationResult> {
  const response = await httpClient.post<{ data: WalletMigrationResult }>(
    '/admin/teacher-wallet-migrations',
    payload,
  )
  return response.data.data
}

export async function listWalletCorrections(params: {
  organizationId: number
  teacherId?: number
  status?: string
  limit?: number
}): Promise<WalletCorrection[]> {
  const response = await httpClient.get<{ data: WalletCorrection[] }>(
    '/admin/teacher-wallet-corrections',
    { params },
  )
  return response.data.data
}

export async function requestWalletCorrection(
  payload: WalletCorrectionRequest,
): Promise<WalletCorrection> {
  return withIdempotency(
    'teacher-wallet:correction-request',
    payload,
    async (key) => {
      const response = await httpClient.post<{ data: WalletCorrection }>(
        '/admin/teacher-wallet-corrections',
        payload,
        { headers: { 'Idempotency-Key': key } },
      )
      return response.data.data
    },
  )
}

export async function reviewWalletCorrection(
  correctionNo: string,
  payload: { decision: 'APPROVE' | 'REJECT'; reason: string },
): Promise<WalletCorrectionReviewResult> {
  const response = await httpClient.post<{
    data: WalletCorrectionReviewResult
  }>(
    `/admin/teacher-wallet-corrections/${encodeURIComponent(correctionNo)}/review`,
    payload,
  )
  return response.data.data
}

export async function listWalletExceptions(params: {
  organizationId: number
  status?: string
  limit?: number
}): Promise<WalletException[]> {
  const response = await httpClient.get<{ data: WalletException[] }>(
    '/admin/teacher-wallet-exceptions',
    { params },
  )
  return response.data.data
}

export async function resolveWalletException(
  exceptionNo: string,
  resolution: string,
): Promise<WalletException> {
  const response = await httpClient.post<{ data: WalletException }>(
    `/admin/teacher-wallet-exceptions/${encodeURIComponent(exceptionNo)}/resolve`,
    { resolution },
  )
  return response.data.data
}
