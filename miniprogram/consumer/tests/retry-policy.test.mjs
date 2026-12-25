import test from 'node:test'
import assert from 'node:assert/strict'
import {
  MAX_TRANSIENT_RETRIES,
  retryDelayMs,
  shouldRetryTransient,
} from '../miniprogram/services/retry-policy.ts'

test('retries safe requests on timeout, 429 and 5xx', () => {
  for (const status of [null, 408, 429, 500, 503]) {
    assert.equal(shouldRetryTransient(undefined, undefined, 0, status), true)
    assert.equal(shouldRetryTransient('POST', undefined, 0, status), false)
  }
})

test('retries only idempotency-keyed write commands', () => {
  assert.equal(shouldRetryTransient('POST', 'cancel-key', 0, 503), true)
  assert.equal(shouldRetryTransient('POST', '', 0, 503), false)
  assert.equal(shouldRetryTransient('PUT', undefined, 0, 503), false)
  assert.equal(shouldRetryTransient('POST', 'cancel-key', 0, 409), false)
  assert.equal(
    shouldRetryTransient('GET', undefined, MAX_TRANSIENT_RETRIES, 503),
    false,
  )
})

test('uses bounded exponential delays', () => {
  assert.equal(retryDelayMs(1), 200)
  assert.equal(retryDelayMs(2), 400)
})
