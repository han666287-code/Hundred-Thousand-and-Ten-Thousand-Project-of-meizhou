import test from 'node:test'
import assert from 'node:assert/strict'
import {
  beginIdempotency,
  clearIdempotencyKeys,
  completeIdempotency,
  withIdempotency,
} from '../src/services/idempotency-key.ts'

class MemoryStorage {
  #values = new Map()

  get length() {
    return this.#values.size
  }

  key(index) {
    return [...this.#values.keys()][index] ?? null
  }

  getItem(key) {
    return this.#values.get(key) ?? null
  }

  setItem(key, value) {
    this.#values.set(key, String(value))
  }

  removeItem(key) {
    this.#values.delete(key)
  }
}

Object.defineProperty(globalThis, 'localStorage', {
  value: new MemoryStorage(),
  configurable: true,
})

test('reuses a key for the same payload until completion', () => {
  const scope = 'test:refund:one'
  const first = beginIdempotency(scope, { amount: 10 })
  const second = beginIdempotency(scope, { amount: 10 })
  const changed = beginIdempotency(scope, { amount: 11 })

  assert.equal(first, second)
  assert.notEqual(second, changed)

  completeIdempotency(scope, second)
  assert.equal(beginIdempotency(scope, { amount: 11 }), changed)
})

test('clears only pending keys on account change', () => {
  beginIdempotency('test:user-one', { orderNo: 'O-1' })
  localStorage.setItem('unrelated-setting', 'keep')
  clearIdempotencyKeys()

  assert.equal(localStorage.getItem('unrelated-setting'), 'keep')
  assert.equal(localStorage.length, 1)
})

test('keeps the key after failure and clears it after success', async () => {
  const scope = 'test:keyed-command'
  const payload = { teacherId: 1, amount: 10 }
  const failedKeys = []

  await assert.rejects(
    withIdempotency(scope, payload, async (key) => {
      failedKeys.push(key)
      throw new Error('network')
    }),
  )
  assert.equal(failedKeys.length, 1)
  assert.ok(localStorage.getItem(`cloud-dongshi-idempotency:${scope}`))

  const retried = await withIdempotency(scope, payload, async (key) => {
    assert.equal(key, failedKeys[0])
    return 'ok'
  })
  assert.equal(retried, 'ok')
  assert.equal(localStorage.getItem(`cloud-dongshi-idempotency:${scope}`), null)
})
