import test from 'node:test'
import assert from 'node:assert/strict'
import {
  MAX_TRANSIENT_RETRIES,
  retryDelayMs,
  shouldRetryTransient,
} from '../src/services/retry-policy.ts'

test('retries safe methods on transient network and HTTP failures', () => {
  for (const status of [undefined, 408, 429, 500, 503]) {
    assert.equal(shouldRetryTransient('GET', null, 0, status), true)
    assert.equal(shouldRetryTransient('HEAD', null, 0, status), true)
    assert.equal(shouldRetryTransient('OPTIONS', null, 0, status), true)
  }
})

test('retries keyed write commands but never unkeyed write commands', () => {
  assert.equal(shouldRetryTransient('POST', 'order-key', 0, 503), true)
  assert.equal(shouldRetryTransient('POST', ' ', 0, 503), false)
  assert.equal(shouldRetryTransient('POST', null, 0, undefined), false)
  assert.equal(shouldRetryTransient('PUT', null, 0, 503), false)
})

test('stops on business errors, cancellation and retry limit', () => {
  assert.equal(shouldRetryTransient('GET', null, 0, 400), false)
  assert.equal(shouldRetryTransient('GET', null, 0, 404), false)
  assert.equal(shouldRetryTransient('GET', null, 0, undefined, true), false)
  assert.equal(
    shouldRetryTransient('GET', null, MAX_TRANSIENT_RETRIES, 503),
    false,
  )
})

test('uses bounded exponential delays', () => {
  assert.equal(retryDelayMs(1), 200)
  assert.equal(retryDelayMs(2), 400)
})
