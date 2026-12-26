export interface TourismPage<T> {
  total: number
  page: number
  pageSize: number
  items: T[]
}

export interface TourismCategory {
  categoryId: number
  categoryCode: string
  categoryName: string
  sortOrder: number
  status: string
}

export interface TourismContentSummary {
  contentNo: string
  scopeType: string
  villageId: number | null
  villageName: string | null
  categoryCode: string
  categoryName: string
  revisionNo: number
  title: string
  summary: string | null
  coverImageUrl: string | null
  sourceName: string
  validFrom: string | null
  validUntil: string | null
  publishedAt: string | null
}

export interface TourismContentDetail extends Omit<TourismContentSummary, 'revisionNo'> {
  revisionNo: number
  bodyText: string
  sourceReference: string | null
  sourcePublishedAt: string | null
}

export function tourismScopeLabel(
  scopeType: string,
  villageName: string | null,
): string {
  if (scopeType === 'VILLAGE') {
    return villageName ? `${villageName}推荐` : '村级文旅'
  }
  return '平远文旅'
}

export function tourismValidityText(
  validFrom: string | null,
  validUntil: string | null,
): string {
  if (!validFrom && !validUntil) return '长期有效'
  const from = validFrom ? validFrom.slice(0, 10) : '即日起'
  const until = validUntil ? validUntil.slice(0, 10) : '长期'
  return `${from} 至 ${until}`
}
