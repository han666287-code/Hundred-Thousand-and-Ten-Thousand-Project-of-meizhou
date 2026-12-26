import { getTourismContent } from '../../services/tourism'
import {
  tourismScopeLabel,
  tourismValidityText,
  type TourismContentDetail,
} from '../../services/tourism-model'

Page({
  data: {
    contentNo: '',
    content: null as TourismContentDetail | null,
    scopeText: '',
    validityText: '',
    loading: false,
    error: '',
  },

  onLoad(options: { contentNo?: string }) {
    this.setData({ contentNo: options.contentNo || '' })
    this.load()
  },

  async load() {
    if (!this.data.contentNo) {
      this.setData({ error: '缺少内容编号' })
      return
    }
    this.setData({ loading: true, error: '' })
    try {
      const content = await getTourismContent(this.data.contentNo)
      this.setData({
        content,
        scopeText: tourismScopeLabel(content.scopeType, content.villageName),
        validityText: tourismValidityText(content.validFrom, content.validUntil),
      })
    } catch {
      this.setData({
        content: null,
        error: '内容不存在、已下架或已超过有效期',
      })
    } finally {
      this.setData({ loading: false })
    }
  },
})
