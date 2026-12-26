import {
  accessTypeLabel,
  externalJumpMessage,
  listGovernmentColumns,
  type GovernmentColumn,
} from '../../services/government'

interface ColumnTapEvent {
  currentTarget: {
    dataset: {
      columnNo?: string
    }
  }
}

Page({
  data: {
    columns: [] as Array<GovernmentColumn & { typeLabel: string }>,
    loading: false,
    error: '',
  },

  onShow() {
    this.load()
  },

  async load() {
    this.setData({ loading: true, error: '' })
    try {
      const rows = await listGovernmentColumns()
      this.setData({
        columns: rows.map((column) => ({
          ...column,
          typeLabel: accessTypeLabel(column.accessType),
        })),
      })
    } catch {
      this.setData({ error: '政务栏目加载失败，请重试' })
    } finally {
      this.setData({ loading: false })
    }
  },

  onColumnTap(event: ColumnTapEvent) {
    const columnNo = event.currentTarget.dataset.columnNo
    const column = this.data.columns.find(
      (item) => item.columnNo === columnNo,
    )
    if (!column) {
      return
    }
    if (column.accessType === 'INFORMATION') {
      wx.showModal({
        title: column.title,
        content: column.information || column.summary || '暂无信息',
        showCancel: false,
        confirmText: '知道了',
      })
      return
    }
    wx.showModal({
      title: '外部政务入口',
      content: externalJumpMessage(column),
      confirmText: '复制链接',
      cancelText: '取消',
      success: (result) => {
        if (result.confirm && column.externalUrl) {
          wx.setClipboardData({
            data: column.externalUrl,
            success: () => {
              wx.showToast({
                title: '链接已复制',
                icon: 'success',
              })
            },
          })
        }
      },
    })
  },
})
