export const MAX_TRANSIENT_RETRIES = 2
export const RETRY_BASE_DELAY_MS = 200

const SAFE_RETRY_METHODS = new Set(['GET', 'HEAD', 'OPTIONS'])

export function shouldRetryTransient(
  method: string | undefined,
  idempotencyKey: string | undefined,
  retryCount: number,
  status: number | null,
): boolean {
  if (retryCount >= MAX_TRANSIENT_RETRIES) {
    return false
  }
  const normalizedMethod = (method ?? 'GET').toUpperCase()
  const replayable = SAFE_RETRY_METHODS.has(normalizedMethod)
    || Boolean(idempotencyKey?.trim())
  if (!replayable) {
    return false
  }
  return status === null
    || status === 408
    || status === 429
    || status >= 500
}

export function retryDelayMs(retryNumber: number): number {
  return RETRY_BASE_DELAY_MS * (2 ** Math.max(retryNumber - 1, 0))
}
