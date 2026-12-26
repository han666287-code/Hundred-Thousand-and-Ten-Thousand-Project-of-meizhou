import httpClient from '../../services/http-client'

export interface ConfigBoundaryItem {
  domain: string
  gapCode: string
  name: string
  configKey: string | null
  configType: string | null
  configValue: string | null
  version: number
  configured: boolean
  executionEnabled: boolean
  editable: boolean
  status: string
  message: string
}

export interface ExternalReadiness {
  domain: string
  gapCode: string
  provider: string
  configured: boolean
  productionEnabled: boolean
  status: string
  message: string
}

export interface ConfigBoundaryView {
  generatedAt: string
  items: ConfigBoundaryItem[]
  externalReadiness: ExternalReadiness[]
}

export async function getConfigBoundaries(): Promise<ConfigBoundaryView> {
  const response = await httpClient.get<{ data: ConfigBoundaryView }>(
    '/admin/config-boundaries',
  )
  return response.data.data
}
