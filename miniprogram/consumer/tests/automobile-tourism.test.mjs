import test from 'node:test'
import assert from 'node:assert/strict'
import {
  campaignRuleSummary,
  formatMoney,
  isValidMainlandMobile,
  priceSummary,
} from '../miniprogram/services/automobile-model.ts'
import {
  tourismScopeLabel,
  tourismValidityText,
} from '../miniprogram/services/tourism-model.ts'

test('formats automobile prices and keeps unconfirmed rules as display text', () => {
  assert.equal(formatMoney('18.90'), '18.90')
  assert.equal(
    priceSummary([
      {
        id: 1,
        priceType: 'GUIDE_PRICE',
        amount: '18.90',
        sourceName: '官方',
        sourceReference: null,
        quotedAt: '2026-12-20T00:00:00',
      },
      {
        id: 2,
        priceType: 'DEALER_QUOTE',
        amount: 17.5,
        sourceName: '经销商',
        sourceReference: null,
        quotedAt: '2026-12-20T00:00:00',
      },
    ]),
    '指导价 ¥18.90 · 经销商报价 ¥17.50',
  )
  assert.equal(
    campaignRuleSummary('{"registrationNote":"以现场登记为准"}'),
    '以现场登记为准',
  )
  assert.equal(
    campaignRuleSummary('not-json'),
    '活动规则以页面展示和工作人员说明为准',
  )
  assert.equal(isValidMainlandMobile('13800000001'), true)
  assert.equal(isValidMainlandMobile('12800000001'), false)
})

test('describes tourism scope and validity without inventing review rules', () => {
  assert.equal(tourismScopeLabel('VILLAGE', '东石村'), '东石村推荐')
  assert.equal(tourismScopeLabel('PUBLIC', null), '平远文旅')
  assert.equal(
    tourismValidityText(null, null),
    '长期有效',
  )
  assert.equal(
    tourismValidityText('2026-12-01T00:00:00', '2027-01-01T00:00:00'),
    '2026-12-01 至 2027-01-01',
  )
})
