const STORAGE_PREFIX = 'cloud-dongshi-idempotency:'

interface StoredIdempotency {
  fingerprint: string
  key: string
}

export function beginIdempotency(scope: string, payload: unknown): string {
  const storageKey = STORAGE_PREFIX + scope
  const fingerprint = payloadFingerprint(payload)
  const stored = readStored(storageKey)
  if (stored?.fingerprint === fingerprint) {
    return stored.key
  }
  const key = createKey()
  localStorage.setItem(storageKey, JSON.stringify({ fingerprint, key }))
  return key
}

export function completeIdempotency(scope: string, key: string): void {
  const storageKey = STORAGE_PREFIX + scope
  const stored = readStored(storageKey)
  if (!stored || stored.key === key) {
    localStorage.removeItem(storageKey)
  }
}

export async function withIdempotency<T>(
  scope: string,
  payload: unknown,
  operation: (key: string) => Promise<T>,
): Promise<T> {
  const key = beginIdempotency(scope, payload)
  const result = await operation(key)
  completeIdempotency(scope, key)
  return result
}

export function clearIdempotencyKeys(): void {
  for (let index = localStorage.length - 1; index >= 0; index -= 1) {
    const key = localStorage.key(index)
    if (key?.startsWith(STORAGE_PREFIX)) {
      localStorage.removeItem(key)
    }
  }
}

function readStored(storageKey: string): StoredIdempotency | null {
  try {
    const raw = localStorage.getItem(storageKey)
    if (!raw) {
      return null
    }
    const parsed = JSON.parse(raw) as Partial<StoredIdempotency>
    if (typeof parsed.fingerprint !== 'string' || typeof parsed.key !== 'string') {
      return null
    }
    return { fingerprint: parsed.fingerprint, key: parsed.key }
  } catch {
    return null
  }
}

function createKey(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `idem-${Date.now()}-${Math.random().toString(16).slice(2, 12)}`
}

function payloadFingerprint(payload: unknown): string {
  const serialized = JSON.stringify(payload ?? null)
  let hash = 2166136261
  for (let index = 0; index < serialized.length; index += 1) {
    hash ^= serialized.charCodeAt(index)
    hash = Math.imul(hash, 16777619)
  }
  return `${serialized.length}:${(hash >>> 0).toString(16)}`
}
