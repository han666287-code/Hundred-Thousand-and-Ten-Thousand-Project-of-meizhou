import test from 'node:test'
import assert from 'node:assert/strict'
import { apiErrorMessage } from '../src/services/api-error.ts'
import {
  currentUtcDate,
  currentUtcMonth,
  currentMonthRange,
  formatUtcDateTime,
  toUtcInstant,
  toUtcLocalDateTime,
} from '../src/services/date-time.ts'
import {
  hasAnyPermission,
  hasPermission,
} from '../src/services/permissions.ts'

test('separates read and sensitive write permissions', () => {
  const permissions = ['teacher:wallet:read', 'finance:report:read']

  assert.equal(hasPermission(permissions, 'teacher:wallet:read'), true)
  assert.equal(
    hasPermission(permissions, 'teacher:wallet:issue:confirm'),
    false,
  )
  assert.equal(
    hasAnyPermission(permissions, ['finance:report:export', 'finance:report:read']),
    true,
  )
  assert.equal(
    hasAnyPermission(permissions, ['village:supervision:read']),
    false,
  )
})

test('uses backend business messages and falls back without leaking errors', () => {
  assert.equal(
    apiErrorMessage(
      {
        response: {
          data: {
            code: 'CONFLICT',
            message: '纠正申请人与审批人不能相同',
          },
        },
      },
      '通用失败',
    ),
    '纠正申请人与审批人不能相同',
  )
  assert.equal(apiErrorMessage(new Error('internal stack'), '通用失败'), '通用失败')
  assert.equal(
    apiErrorMessage({ response: { data: { message: '  ' } } }, '通用失败'),
    '通用失败',
  )
})

test('normalizes UTC query and local API time boundaries', () => {
  const value = new Date('2026-12-26T01:02:03.456Z')

  assert.equal(toUtcInstant(value), '2026-12-26T01:02:03.456Z')
  assert.equal(toUtcLocalDateTime(value), '2026-12-26T01:02:03')
  assert.equal(toUtcInstant(null), undefined)
  assert.equal(toUtcLocalDateTime(null), null)
  assert.equal(formatUtcDateTime('not-a-date'), 'not-a-date')
})

test('builds current UTC month ranges and default date values', () => {
  const range = currentMonthRange(new Date('2026-12-26T01:02:03Z'))

  assert.equal(range.from.toISOString(), '2026-12-01T00:00:00.000Z')
  assert.equal(range.to.toISOString(), '2027-01-01T00:00:00.000Z')
  assert.match(currentUtcDate(), /^\d{4}-\d{2}-\d{2}$/)
  assert.match(currentUtcMonth(), /^\d{4}-\d{2}$/)
})
