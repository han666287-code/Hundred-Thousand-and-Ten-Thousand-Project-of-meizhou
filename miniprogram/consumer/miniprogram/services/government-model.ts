export type GovernmentAccessType =
  | 'INFORMATION'
  | 'EXTERNAL_REDIRECT'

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
  sortOrder: number
  handlingAvailable: boolean
}

export function accessTypeLabel(type: GovernmentAccessType): string {
  return type === 'INFORMATION' ? '公开信息' : '外部入口'
}

export function externalJumpMessage(column: GovernmentColumn): string {
  return [
    column.jumpNotice || '即将前往外部政务平台。',
    `来源：${column.sourceName}`,
    `责任主体：${column.responsibleSubject}`,
    '本平台仅提供入口提示，不在此页面办理业务。',
  ].join('\n')
}
