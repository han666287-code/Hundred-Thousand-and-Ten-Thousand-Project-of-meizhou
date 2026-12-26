import test from 'node:test'
import assert from 'node:assert/strict'
import {
  assignmentStatusLabel,
  automobileStatusLabel,
  campaignStatusLabel,
  isJsonObject,
} from '../src/modules/automobile/automobile-model.ts'
import {
  analyticsDomainLabel,
  analyticsScopeLabel,
  formatAnalyticsValue,
} from '../src/modules/analytics/analytics-model.ts'
import {
  reviewStatusLabel,
  scopeTypeLabel,
  tourismStatusLabel,
} from '../src/modules/tourism/tourism-model.ts'
import {
  currentUtcMonthDateRange,
  dateOnlyToUtcInstant,
} from '../src/services/utc-date.ts'

test('maps P5 automobile, tourism and analytics states to stable UI labels', () => {
  assert.equal(automobileStatusLabel('ON_SHELF'), '已上架')
  assert.equal(automobileStatusLabel('OFF_SHELF'), '已下架')
  assert.equal(assignmentStatusLabel('ASSIGNED'), '已分配')
  assert.equal(campaignStatusLabel('DRAFT'), '草稿')
  assert.equal(tourismStatusLabel('PUBLISHED'), '已发布')
  assert.equal(reviewStatusLabel('PENDING_REVIEW'), '待审核')
  assert.equal(scopeTypeLabel('VILLAGE'), '村级内容')
  assert.equal(analyticsDomainLabel('SHARE'), '分享')
  assert.equal(analyticsScopeLabel('GAC', 0), '广汽')
  assert.equal(formatAnalyticsValue('123.45', 'CNY'), '¥123.45')
})

test('validates campaign JSON and UTC date-only boundaries', () => {
  assert.equal(isJsonObject('{"registrationNote":"现场确认"}'), true)
  assert.equal(isJsonObject('[]'), false)
  assert.equal(isJsonObject('not-json'), false)
  assert.equal(
    dateOnlyToUtcInstant('2026-12-20'),
    '2026-12-20T00:00:00.000Z',
  )
  assert.equal(
    dateOnlyToUtcInstant('2026-12-20', true),
    '2026-12-21T00:00:00.000Z',
  )
  const range = currentUtcMonthDateRange(new Date('2026-12-26T01:02:03Z'))
  assert.deepEqual(range, {
    fromDate: '2026-12-01',
    toDateExclusive: '2027-01-01',
  })
})
