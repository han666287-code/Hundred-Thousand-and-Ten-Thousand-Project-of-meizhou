export function dateOnlyToUtcInstant(
  value: string,
  endExclusive = false,
): string {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) {
    throw new Error('日期格式必须为 YYYY-MM-DD')
  }
  const parsed = new Date(`${value}T00:00:00.000Z`)
  if (Number.isNaN(parsed.getTime())) {
    throw new Error('日期不合法')
  }
  if (!endExclusive) {
    return parsed.toISOString()
  }
  parsed.setUTCDate(parsed.getUTCDate() + 1)
  return parsed.toISOString()
}

export function currentUtcMonthDateRange(reference = new Date()): {
  fromDate: string
  toDateExclusive: string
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
  return {
    fromDate: from.toISOString().slice(0, 10),
    toDateExclusive: to.toISOString().slice(0, 10),
  }
}

export function currentUtcDateEndExclusive(reference = new Date()): string {
  const to = new Date(Date.UTC(
    reference.getUTCFullYear(),
    reference.getUTCMonth(),
    reference.getUTCDate() + 1,
  ))
  return to.toISOString().slice(0, 10)
}
