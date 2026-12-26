export function toUtcInstant(value: Date | null): string | undefined {
  return value ? value.toISOString() : undefined
}

export function toUtcLocalDateTime(value: Date | null): string | null {
  return value ? value.toISOString().slice(0, 19) : null
}

export function formatUtcDateTime(value: string | null | undefined): string {
  if (!value) {
    return '-'
  }
  const normalized = /(?:Z|[+-]\d{2}:\d{2})$/.test(value)
    ? value
    : `${value}Z`
  const date = new Date(normalized)
  return Number.isNaN(date.getTime())
    ? value
    : date.toLocaleString('zh-CN', { hour12: false })
}

export function currentMonthRange(reference = new Date()): {
  from: Date
  to: Date
} {
  const from = new Date(Date.UTC(
    reference.getUTCFullYear(),
    reference.getUTCMonth(),
    1,
  ))
  const to = new Date(Date.UTC(
    reference.getUTCFullYear(),
    reference.getUTCMonth() + 1,
    1,
  ))
  return { from, to }
}

export function currentUtcDate(): string {
  return new Date().toISOString().slice(0, 10)
}

export function currentUtcMonth(): string {
  return new Date().toISOString().slice(0, 7)
}
