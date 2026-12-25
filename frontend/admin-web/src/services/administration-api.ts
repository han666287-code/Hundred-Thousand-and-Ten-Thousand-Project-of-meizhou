import httpClient from './http-client'

export interface OrganizationRecord {
  id: number
  organizationCode: string
  organizationName: string
  organizationType: string
  parentId: number | null
  status: string
}

export interface VillageRecord {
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

export interface VillageManagerAssignment {
  id: number
  villageId: number
  assignmentNo: string
  userId: number
  roleId: number
  roleCode: string
  effectiveFrom: string
  effectiveTo: string | null
  status: 'ACTIVE' | 'REPLACED' | 'REVOKED'
  changedBy: number
  changeReason: string
  createdAt: string
}

export interface UserOption {
  id: number
  userNo: string
  nickname: string
  status: string
}

export interface CreateVillagePayload {
  villageCode: string
  villageName: string
  organizationId: number
  province: string | null
  city: string | null
  district: string | null
  town: string | null
}

export interface ManagerAssignPayload {
  userId: number
  effectiveFrom: string | null
  effectiveTo: string | null
  reason: string
}

export async function listOrganizations(): Promise<OrganizationRecord[]> {
  const response = await httpClient.get<{ data: OrganizationRecord[] }>(
    '/admin/organizations',
  )
  return response.data.data
}

export async function listVillages(
  organizationId?: number,
): Promise<VillageRecord[]> {
  const response = await httpClient.get<{ data: VillageRecord[] }>('/villages', {
    params: { organizationId },
  })
  return response.data.data
}

export async function createVillage(
  payload: CreateVillagePayload,
): Promise<VillageRecord> {
  const response = await httpClient.post<{ data: VillageRecord }>(
    '/villages',
    payload,
  )
  return response.data.data
}

export async function changeVillageStatus(
  villageId: number,
  status: 'PENDING_REVIEW' | 'ENABLED' | 'DISABLED',
): Promise<void> {
  await httpClient.patch(`/villages/${villageId}/status`, { status })
}

export async function listVillageManagers(
  villageId: number,
): Promise<VillageManagerAssignment[]> {
  const response = await httpClient.get<{ data: VillageManagerAssignment[] }>(
    `/admin/villages/${villageId}/managers`,
  )
  return response.data.data
}

export async function assignVillageManager(
  villageId: number,
  payload: ManagerAssignPayload,
): Promise<VillageManagerAssignment> {
  const response = await httpClient.post<{ data: VillageManagerAssignment }>(
    `/admin/villages/${villageId}/managers`,
    payload,
  )
  return response.data.data
}

export async function replaceVillageManager(
  assignmentNo: string,
  payload: ManagerAssignPayload,
): Promise<VillageManagerAssignment> {
  const response = await httpClient.post<{ data: VillageManagerAssignment }>(
    `/admin/village-managers/${encodeURIComponent(assignmentNo)}/replace`,
    payload,
  )
  return response.data.data
}

export async function revokeVillageManager(
  assignmentNo: string,
  reason: string,
): Promise<void> {
  await httpClient.post(
    `/admin/village-managers/${encodeURIComponent(assignmentNo)}/revoke`,
    { reason },
  )
}

export async function searchUsers(keyword = ''): Promise<UserOption[]> {
  const response = await httpClient.get<{ data: UserOption[] }>('/admin/users', {
    params: {
      keyword: keyword.trim() || undefined,
      limit: 50,
    },
  })
  return response.data.data
}
