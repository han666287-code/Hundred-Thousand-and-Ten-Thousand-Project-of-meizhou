import test from 'node:test'
import assert from 'node:assert/strict'
import {
  accessTypeLabel,
  externalJumpMessage,
} from '../miniprogram/services/government-model.ts'

test('labels information and external columns without implying online handling', () => {
  assert.equal(accessTypeLabel('INFORMATION'), '公开信息')
  assert.equal(accessTypeLabel('EXTERNAL_REDIRECT'), '外部入口')
})

test('external jump prompt includes notice, source and responsible subject', () => {
  const message = externalJumpMessage({
    columnNo: 'GOV-1',
    title: '外部入口',
    summary: null,
    accessType: 'EXTERNAL_REDIRECT',
    information: null,
    externalUrl: 'https://example.gov.cn',
    jumpNotice: '即将离开云上东石。',
    sourceName: '平远县政务公开资料',
    responsibleSubject: '平远县政务服务数据管理局',
    sortOrder: 1,
    handlingAvailable: false,
  })
  assert.match(message, /即将离开云上东石/)
  assert.match(message, /来源：平远县政务公开资料/)
  assert.match(message, /责任主体：平远县政务服务数据管理局/)
  assert.match(message, /仅提供入口提示/)
})
