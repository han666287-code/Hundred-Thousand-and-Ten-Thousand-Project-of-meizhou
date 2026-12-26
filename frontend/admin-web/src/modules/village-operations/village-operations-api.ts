import httpClient from '../../services/http-client'

export type DecimalValue = number | string

export interface VillageOperationsVillage {
  id: number
  villageCode: string
  villageName: string
  organizationId: number | null
  province: string | null
  city: string | null
  district: string | null
  town: string | null
  status: string
}

export interface VillageOperationsMetrics {
  orderCount: number
  paidOrderCount: number
  paidAmount: DecimalValue
  pendingShipmentCount: number
  pendingAftersaleCount: number
  openLogisticsExceptionCount: number
  openLogisticsUrgeCount: number
  inventoryWarningCount: number
  pendingCancellationCount: number
  activeManagerCount: number
}

export interface VillageOperationsDashboard {
  village: VillageOperationsVillage
  fromInclusive: string
  toExclusive: string
  generatedAt: string
  accessMode: 'OPERATIONS' | 'SUPERVISION'
  metrics: VillageOperationsMetrics
}

export async function getVillageOperationsDashboard(
  villageId: number,
  params: { fromInclusive: string; toExclusive: string },
): Promise<VillageOperationsDashboard> {
  const response = await httpClient.get<{
    data: VillageOperationsDashboard
  }>(`/admin/villages/${villageId}/operations-dashboard`, { params })
  return response.data.data
}
