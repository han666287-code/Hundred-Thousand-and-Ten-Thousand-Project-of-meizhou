export type InboxItemType = 'BUSINESS' | 'ANNOUNCEMENT'

export interface InboxItem {
  itemType: InboxItemType
  itemNo: string
  title: string
  content: string
  publisherName: string
  businessType: string
  businessNo: string
  linkPath: string | null
  readStatus: 'UNREAD' | 'READ'
  createdAt: string
  readAt: string | null
}

export interface InboxPage {
  total: number
  page: number
  pageSize: number
  items: InboxItem[]
}

export function itemTypeLabel(type: InboxItemType): string {
  return type === 'ANNOUNCEMENT' ? '公告' : '业务消息'
}

export function inboxReadPath(
  itemType: InboxItemType,
  itemNo: string,
  scene: string,
  villageId: number,
): string {
  const query = [`scene=${encodeURIComponent(scene)}`]
  if (villageId > 0) {
    query.push(`villageId=${villageId}`)
  }
  return `/messages/${encodeURIComponent(itemType)}/${encodeURIComponent(itemNo)}/read?${query.join('&')}`
}

export function internalMessageLink(item: InboxItem): string | null {
  return item.itemType === 'BUSINESS'
    && item.linkPath
    && item.linkPath.startsWith('/pages/')
    ? item.linkPath
    : null
}
