export function tourismStatusLabel(status: string): string {
  if (status === 'PUBLISHED') return '已发布'
  if (status === 'OFF_SHELF') return '已下架'
  return '草稿'
}

export function tourismStatusType(status: string): 'success' | 'info' | 'warning' {
  if (status === 'PUBLISHED') return 'success'
  if (status === 'OFF_SHELF') return 'info'
  return 'warning'
}

export function reviewStatusLabel(status: string | null): string {
  if (status === 'APPROVED') return '审核通过'
  if (status === 'REJECTED') return '审核驳回'
  if (status === 'PENDING_REVIEW') return '待审核'
  if (status === 'DRAFT') return '草稿'
  if (status === 'SUPERSEDED') return '历史版本'
  return '-'
}

export function scopeTypeLabel(scopeType: string): string {
  return scopeType === 'VILLAGE' ? '村级内容' : '公共内容'
}
