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
  const key = `mini-${Date.now()}-${Math.random().toString(36).slice(2, 12)}`
  wx.setStorageSync(storageKey, { fingerprint, key })
  return key
}

export function completeIdempotency(scope: string, key: string): void {
  const storageKey = STORAGE_PREFIX + scope
  const stored = readStored(storageKey)
  if (!stored || stored.key === key) {
    wx.removeStorageSync(storageKey)
  }
}

export function clearIdempotencyKeys(): void {
  const keys = wx.getStorageInfoSync().keys
  for (const key of keys) {
    if (key.startsWith(STORAGE_PREFIX)) {
      wx.removeStorageSync(key)
    }
  }
}

function readStored(storageKey: string): StoredIdempotency | null {
  try {
    const value = wx.getStorageSync(storageKey) as Partial<StoredIdempotency> | string
    if (!value || typeof value === 'string') {
      return null
    }
    if (typeof value.fingerprint !== 'string' || typeof value.key !== 'string') {
      return null
    }
    return { fingerprint: value.fingerprint, key: value.key }
  } catch {
    return null
  }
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
