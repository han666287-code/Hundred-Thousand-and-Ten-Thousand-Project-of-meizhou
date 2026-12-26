import {
  listTourismCategories,
  listTourismContents,
} from '../../services/tourism'
import {
  tourismScopeLabel,
  tourismValidityText,
  type TourismCategory,
  type TourismContentSummary,
} from '../../services/tourism-model'

interface InputEvent {
  detail: { value: string }
}

interface TapEvent {
  currentTarget: { dataset: { categoryCode?: string; contentNo?: string } }
}

Page({
  data: {
    keyword: '',
    categoryCode: '',
    categories: [] as TourismCategory[],
    items: [] as Array<TourismContentSummary & {
      scopeText: string
      validityText: string
    }>,
    page: 1,
    pageSize: 20,
    total: 0,
    loading: false,
    loadingMore: false,
    error: '',
  },

  onLoad() {
    this.loadCategories()
    this.load(true)
  },

  onReachBottom() {
    if (!this.data.loading && !this.data.loadingMore
      && this.data.items.length < this.data.total) {
      this.load(false)
    }
  },

  async loadCategories() {
    try {
      this.setData({ categories: await listTourismCategories() })
    } catch {
      this.setData({ categories: [] })
    }
  },

  async load(reset: boolean) {
    const page = reset ? 1 : this.data.page + 1
    this.setData(reset
      ? { loading: true, error: '' }
      : { loadingMore: true })
    try {
      const result = await listTourismContents({
        keyword: this.data.keyword.trim() || undefined,
        categoryCode: this.data.categoryCode || undefined,
        page,
        pageSize: this.data.pageSize,
      })
      const mapped = result.items.map((item) => ({
        ...item,
        scopeText: tourismScopeLabel(item.scopeType, item.villageName),
        validityText: tourismValidityText(item.validFrom, item.validUntil),
      }))
      this.setData({
        items: reset ? mapped : [...this.data.items, ...mapped],
        page,
        total: result.total,
      })
    } catch {
      if (reset) {
        this.setData({
          items: [],
          total: 0,
          error: '文旅内容加载失败，请检查本地后端服务后重试',
        })
      } else {
        wx.showToast({ title: '加载更多失败', icon: 'none' })
      }
    } finally {
      this.setData({ loading: false, loadingMore: false })
    }
  },

  onKeywordInput(event: InputEvent) {
    this.setData({ keyword: event.detail.value })
  },

  onCategoryTap(event: TapEvent) {
    this.setData({
      categoryCode: event.currentTarget.dataset.categoryCode || '',
    })
    this.load(true)
  },

  onContentTap(event: TapEvent) {
    const contentNo = event.currentTarget.dataset.contentNo
    if (contentNo) {
      wx.navigateTo({
        url: `/pages/tourism-detail/index?contentNo=${encodeURIComponent(contentNo)}`,
      })
    }
  },
})
