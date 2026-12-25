import test from 'node:test'
import assert from 'node:assert/strict'
import {
  beginIdempotency,
  clearIdempotencyKeys,
  completeIdempotency,
} from '../miniprogram/services/idempotency.ts'

const values = new Map()

globalThis.wx = {
  getStorageSync(key) {
    return values.get(key) ?? ''
  },
  setStorageSync(key, value) {
    values.set(key, value)
  },
  removeStorageSync(key) {
    values.delete(key)
  },
  getStorageInfoSync() {
    return { keys: [...values.keys()] }
  },
}

test('reuses a key for the same command payload', () => {
  const scope = 'test:cancel:one'
  const first = beginIdempotency(scope, { orderNo: 'O-1', reason: 'same' })
  const second = beginIdempotency(scope, { orderNo: 'O-1', reason: 'same' })
  const changed = beginIdempotency(scope, { orderNo: 'O-1', reason: 'changed' })

  assert.equal(first, second)
  assert.notEqual(second, changed)
  completeIdempotency(scope, changed)
  assert.notEqual(beginIdempotency(scope, { orderNo: 'O-1', reason: 'changed' }), changed)
})

test('clears pending keys without deleting session data', () => {
  beginIdempotency('test:user-one', { orderNo: 'O-1' })
  wx.setStorageSync('cloud-dongshi-access-token', 'keep')
  clearIdempotencyKeys()

  assert.equal(wx.getStorageSync('cloud-dongshi-access-token'), 'keep')
  assert.deepEqual(wx.getStorageInfoSync().keys, ['cloud-dongshi-access-token'])
})
