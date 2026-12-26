export function analyticsDomainLabel(domain: string): string {
  const labels: Record<string, string> = {
    ORDER: '订单',
    PAYMENT: '支付',
    LOGISTICS: '物流',
    AUTOMOBILE: '广汽',
    MESSAGE: '消息',
    SHARE: '分享',
  }
  return labels[domain] ?? domain
}

export function analyticsScopeLabel(
  scopeType: string,
  scopeId: number,
): string {
  if (scopeType === 'VILLAGE') return `村庄 #${scopeId}`
  if (scopeType === 'GAC') return '广汽'
  return '平台'
}

export function formatAnalyticsValue(
  value: number | string,
  unit: string,
): string {
  const numberValue = Number(value)
  if (unit === 'CNY') {
    return `¥${numberValue.toLocaleString('zh-CN', {
      minimumFractionDigits: 2,
      maximumFractionDigits: 2,
    })}`
  }
  return numberValue.toLocaleString('zh-CN', {
    maximumFractionDigits: 4,
  })
}
