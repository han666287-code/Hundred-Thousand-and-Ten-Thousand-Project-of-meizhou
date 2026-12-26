function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

export function apiErrorMessage(error: unknown, fallback: string): string {
  if (!isRecord(error) || !isRecord(error.response)) {
    return fallback
  }
  const data = error.response.data
  if (!isRecord(data) || typeof data.message !== 'string') {
    return fallback
  }
  const message = data.message.trim()
  return message || fallback
}
