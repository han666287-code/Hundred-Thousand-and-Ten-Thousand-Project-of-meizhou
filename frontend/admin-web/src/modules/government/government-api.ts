import httpClient from '../../services/http-client'

export type GovernmentAccessType = 'INFORMATION' | 'EXTERNAL_REDIRECT'
export type GovernmentColumnStatus = 'ENABLED' | 'DISABLED'

export interface GovernmentColumn {
  columnNo: string
  title: string
  summary: string | null
  accessType: GovernmentAccessType
  information: string | null
  externalUrl: string | null
  jumpNotice: string | null
  sourceName: string
  responsibleSubject: string
  status: GovernmentColumnStatus
  sortOrder: number
  handlingAvailable: boolean
  createdBy: number
  updatedBy: number
  createdAt: string
  updatedAt: string
}

export interface GovernmentColumnInput {
  title: string
  summary?: string
  accessType: GovernmentAccessType
  information?: string
  externalUrl?: string
  jumpNotice?: string
  sourceName: string
  responsibleSubject: string
  status: GovernmentColumnStatus
  sortOrder: number
}

export async function listGovernmentColumns(): Promise<GovernmentColumn[]> {
  const response = await httpClient.get<{ data: GovernmentColumn[] }>(
    '/admin/government/columns',
  )
  return response.data.data
}

export async function createGovernmentColumn(
  input: GovernmentColumnInput,
): Promise<GovernmentColumn> {
  const response = await httpClient.post<{ data: GovernmentColumn }>(
    '/admin/government/columns',
    input,
  )
  return response.data.data
}

export async function updateGovernmentColumn(
  columnNo: string,
  input: GovernmentColumnInput,
): Promise<GovernmentColumn> {
  const response = await httpClient.put<{ data: GovernmentColumn }>(
    `/admin/government/columns/${encodeURIComponent(columnNo)}`,
    input,
  )
  return response.data.data
}
