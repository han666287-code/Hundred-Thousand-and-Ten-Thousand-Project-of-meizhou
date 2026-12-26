export interface AutomobilePage<T> {
  total: number
  page: number
  pageSize: number
  items: T[]
}

export interface AutomobileBrand {
  id: number
  brandNo: string
  brandName: string
  brandGroup: string
  sortOrder: number
  status: string
}

export interface AutomobileImage {
  fileNo: string
  url: string | null
  sortOrder: number
}

export interface AutomobilePrice {
  id: number
  priceType: 'GUIDE_PRICE' | 'DEALER_QUOTE'
  amount: number | string
  sourceName: string
  sourceReference: string | null
  quotedAt: string
}

export interface AutomobileModelSummary {
  modelNo: string
  modelId: number
  brandId: number
  brandNo: string
  brandName: string
  categoryCode: string
  modelName: string
  summary: string | null
  status: string
  sortOrder: number
  images: AutomobileImage[]
  colors: Array<{ id: number; colorName: string; colorHex: string | null; status: string }>
  versions: Array<{ id: number; versionName: string; versionYear: number | null; status: string }>
  latestPrices: AutomobilePrice[]
}

export interface AutomobileModelDetail extends AutomobileModelSummary {
  description: string | null
  parametersJson: string | null
  publishedAt: string | null
  offShelfAt: string | null
}

export interface AutomobileCampaign {
  campaignNo: string
  title: string
  summary: string | null
  modelId: number | null
  modelName: string | null
  status: string
  currentVersionNo: number
  ruleJson: string
  registrationEnabled: boolean
  publishedAt: string | null
}

export function formatMoney(value: number | string): string {
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })
}

export function priceSummary(
  prices: readonly AutomobilePrice[],
): string {
  if (!prices.length) return '价格待发布'
  return prices.map((price) => {
    const label = price.priceType === 'GUIDE_PRICE'
      ? '指导价'
      : '经销商报价'
    return `${label} ¥${formatMoney(price.amount)}`
  }).join(' · ')
}

export function campaignRuleSummary(ruleJson: string): string {
  try {
    const parsed = JSON.parse(ruleJson) as Record<string, unknown>
    const note = parsed.registrationNote
    return typeof note === 'string' && note.trim()
      ? note.trim()
      : '活动规则以页面展示和工作人员说明为准'
  } catch {
    return '活动规则以页面展示和工作人员说明为准'
  }
}

export function isValidMainlandMobile(value: string): boolean {
  return /^1[3-9]\d{9}$/.test(value.trim())
}
