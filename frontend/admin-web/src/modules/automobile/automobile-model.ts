export function automobileStatusLabel(status: string): string {
  if (status === 'ON_SHELF') return '已上架'
  if (status === 'OFF_SHELF') return '已下架'
  return '草稿'
}

export function automobileStatusType(status: string): 'success' | 'info' | 'warning' {
  if (status === 'ON_SHELF') return 'success'
  if (status === 'OFF_SHELF') return 'info'
  return 'warning'
}

export function assignmentStatusLabel(status: string): string {
  return status === 'ASSIGNED' ? '已分配' : '待分配'
}

export function campaignStatusLabel(status: string): string {
  if (status === 'PUBLISHED') return '已发布'
  if (status === 'OFF_SHELF') return '已下架'
  return '草稿'
}

export function campaignStatusType(status: string): 'success' | 'info' | 'warning' {
  if (status === 'PUBLISHED') return 'success'
  if (status === 'OFF_SHELF') return 'info'
  return 'warning'
}

export function isJsonObject(value: string): boolean {
  try {
    const parsed = JSON.parse(value)
    return typeof parsed === 'object'
      && parsed !== null
      && !Array.isArray(parsed)
  } catch {
    return false
  }
}
