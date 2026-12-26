import {
  inboxReadPath,
  internalMessageLink,
  itemTypeLabel,
  type InboxItem,
} from '../../services/message-center-model'
import { listInbox, unreadCount } from '../../services/messages'
import { request } from '../../services/request'

interface ItemTapEvent {
  currentTarget: {
    dataset: {
      itemNo?: string
    }
  }
}

Page({
  data: {
    scene: 'GENERAL',
    villageId: 0,
    items: [] as Array<InboxItem & { typeLabel: string }>,
    unreadCount: 0,
    loading: false,
    error: '',
  },

  onLoad(options: { villageId?: string }) {
    const villageId = Number(options.villageId)
    this.setData({
      villageId: Number.isInteger(villageId) && villageId > 0
        ? villageId
        : 0,
    })
  },

  onShow() {
    this.load()
  },

  async load() {
    this.setData({ loading: true, error: '' })
    try {
      const [page, unread] = await Promise.all([
        listInbox(this.data.scene, this.data.villageId),
        unreadCount(this.data.scene, this.data.villageId),
      ])
      this.setData({
        items: page.items.map((item) => ({
          ...item,
          typeLabel: itemTypeLabel(item.itemType),
        })),
        unreadCount: unread,
      })
    } catch {
      this.setData({
        items: [],
        unreadCount: 0,
        error: '消息加载失败，请登录后重试',
      })
    } finally {
      this.setData({ loading: false })
    }
  },

  async onItemTap(event: ItemTapEvent) {
    const itemNo = event.currentTarget.dataset.itemNo
    const item = this.data.items.find((row) => row.itemNo === itemNo)
    if (!item) {
      return
    }
    if (item.readStatus === 'UNREAD') {
      try {
        await request(
          inboxReadPath(
            item.itemType,
            item.itemNo,
            this.data.scene,
            this.data.villageId,
          ),
          { method: 'POST' },
        )
        this.setData({
          items: this.data.items.map((row) =>
            row.itemNo === item.itemNo
              ? { ...row, readStatus: 'READ' as const }
              : row,
          ),
          unreadCount: Math.max(this.data.unreadCount - 1, 0),
        })
      } catch {
        wx.showToast({ title: '标记已读失败', icon: 'none' })
      }
    }
    const link = internalMessageLink(item)
    wx.showModal({
      title: item.title,
      content: `${item.publisherName}\n\n${item.content}`.slice(0, 600),
      showCancel: Boolean(link),
      confirmText: link ? '查看详情' : '知道了',
      cancelText: '关闭',
      success: (result) => {
        if (result.confirm && link) {
          wx.navigateTo({ url: link })
        }
      },
    })
  },
})
