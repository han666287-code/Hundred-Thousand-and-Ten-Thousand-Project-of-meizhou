import type { InboxPage } from './message-center-model'
import { request } from './request'

export async function listInbox(
  scene: string,
  villageId: number,
  page = 1,
  pageSize = 50,
): Promise<InboxPage> {
  const query = [
    `scene=${encodeURIComponent(scene)}`,
    `page=${page}`,
    `pageSize=${pageSize}`,
  ]
  if (villageId > 0) {
    query.push(`villageId=${villageId}`)
  }
  return request<InboxPage>(`/messages?${query.join('&')}`)
}

export async function unreadCount(
  scene: string,
  villageId: number,
): Promise<number> {
  const query = [`scene=${encodeURIComponent(scene)}`]
  if (villageId > 0) {
    query.push(`villageId=${villageId}`)
  }
  const result = await request<{ unreadCount: number }>(
    `/messages/unread-count?${query.join('&')}`,
  )
  return result.unreadCount
}
