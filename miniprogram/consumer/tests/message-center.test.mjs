import test from 'node:test'
import assert from 'node:assert/strict'
import {
  inboxReadPath,
  internalMessageLink,
  itemTypeLabel,
} from '../miniprogram/services/message-center-model.ts'

test('message center read path carries type, item, scene and village context', () => {
  assert.equal(
    inboxReadPath('ANNOUNCEMENT', 'ANN-1', 'GENERAL', 12),
    '/messages/ANNOUNCEMENT/ANN-1/read?scene=GENERAL&villageId=12',
  )
  assert.equal(itemTypeLabel('BUSINESS'), '业务消息')
  assert.equal(itemTypeLabel('ANNOUNCEMENT'), '公告')
})

test('only business messages can link to internal miniprogram pages', () => {
  const base = {
    itemNo: 'X',
    title: '消息',
    content: '正文',
    publisherName: '来源',
    businessType: 'ORDER',
    businessNo: 'O-1',
    readStatus: 'UNREAD',
    createdAt: '2026-12-26T00:00:00',
    readAt: null,
  }
  assert.equal(internalMessageLink({
    ...base,
    itemType: 'BUSINESS',
    linkPath: '/pages/orders/index',
  }), '/pages/orders/index')
  assert.equal(internalMessageLink({
    ...base,
    itemType: 'ANNOUNCEMENT',
    linkPath: '/pages/orders/index',
  }), null)
  assert.equal(internalMessageLink({
    ...base,
    itemType: 'BUSINESS',
    linkPath: 'https://example.invalid',
  }), null)
})
