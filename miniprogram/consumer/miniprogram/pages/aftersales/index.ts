import { request } from '../../services/request'
import { mimeTypeForFile, upload } from '../../services/upload'

interface Aftersale {
  id: number
  aftersaleNo: string
  orderNo: string
  orderItemId: number
  aftersaleType: string
  reason: string
  status: string
  userConfirmed: boolean | null
  resolutionSummary: string | null
  compensationAmount: string | null
  evidenceExempt: boolean
  duplicateRiskStatus: string
  disputeStatus: string
}

interface OrderItem {
  id: number
  productName: string
  salePrice: string
  quantity: number
  subtotal: string
}

const TYPES = ['RETURN_REFUND', 'EXCHANGE', 'REISSUE', 'COMPENSATION']

interface SelectedMedia {
  tempFilePath: string
  fileType: 'image' | 'video'
  size: number
}

function chooseOneMedia(): Promise<SelectedMedia> {
  return new Promise((resolve, reject) => {
    wx.chooseMedia({
      count: 1,
      mediaType: ['image', 'video'],
      sourceType: ['album', 'camera'],
      success: (result) => {
        if (!result.tempFiles.length) {
          reject(new Error('未选择文件'))
          return
        }
        resolve(result.tempFiles[0] as SelectedMedia)
      },
      fail: reject,
    })
  })
}

function isCancelError(error: unknown): boolean {
  if (error === 'cancel' || error === 'close') {
    return true
  }
  if (typeof error === 'object' && error !== null && 'errMsg' in error) {
    const message = (error as { errMsg?: unknown }).errMsg
    return typeof message === 'string' && message.includes('cancel')
  }
  return false
}

function uploadErrorMessage(error: unknown, fallback: string): string {
  if (typeof error === 'object' && error !== null) {
    if ('body' in error) {
      const body = (error as { body?: { message?: unknown } }).body
      if (body && typeof body.message === 'string' && body.message) {
        return body.message
      }
    }
    if ('message' in error) {
      const message = (error as { message?: unknown }).message
      if (typeof message === 'string' && message) {
        return `${fallback}（${message}）`
      }
    }
    if ('errMsg' in error) {
      const errMsg = (error as { errMsg?: unknown }).errMsg
      if (typeof errMsg === 'string' && errMsg) {
        return `${fallback}（${errMsg}）`
      }
    }
    if ('statusCode' in error) {
      const statusCode = (error as { statusCode?: unknown }).statusCode
      if (typeof statusCode === 'number') {
        return `${fallback}（HTTP ${statusCode}）`
      }
    }
  }
  return fallback
}

Page({
  data: {
    orderNo: '',
    items: [] as OrderItem[],
    itemIndex: 0,
    types: TYPES,
    typeIndex: 0,
    reason: '',
    evidenceFileNos: [] as string[],
    evidenceHasImage: false,
    uploadingEvidence: false,
    records: [] as Aftersale[],
    submitting: false,
    message: '',
  },
  onLoad(options: { orderNo?: string }) {
    if (options.orderNo) {
      this.setData({ orderNo: options.orderNo })
      this.loadItems()
    }
  },
  onShow() {
    this.loadRecords()
  },
  onOrderNoInput(event: { detail: { value: string } }) {
    this.setData({ orderNo: event.detail.value })
  },
  onItemChange(event: { detail: { value: number } }) {
    this.setData({ itemIndex: Number(event.detail.value) })
  },
  onTypeChange(event: { detail: { value: number } }) {
    this.setData({ typeIndex: Number(event.detail.value) })
  },
  onReasonInput(event: { detail: { value: string } }) {
    this.setData({ reason: event.detail.value })
  },
  async chooseEvidence() {
    this.setData({ uploadingEvidence: true, message: '' })
    try {
      const file = await chooseOneMedia()
      const mimeType = mimeTypeForFile(file.tempFilePath, file.fileType)
      const uploaded = await upload(
        file.tempFilePath,
        mimeType,
        file.size,
        'AFTERSALE_EVIDENCE',
        this.data.orderNo || undefined,
      )
      this.setData({
        evidenceFileNos: [...this.data.evidenceFileNos, uploaded.fileNo],
        evidenceHasImage: this.data.evidenceHasImage || file.fileType === 'image',
        message: '凭证已上传',
      })
    } catch (error) {
      if (isCancelError(error)) {
        this.setData({ message: '' })
      } else {
        this.setData({
          message: uploadErrorMessage(
            error,
            '凭证上传失败，请检查文件大小、网络或对象存储配置',
          ),
        })
      }
    } finally {
      this.setData({ uploadingEvidence: false })
    }
  },
  clearEvidence() {
    this.setData({ evidenceFileNos: [], evidenceHasImage: false, message: '' })
  },
  async loadItems() {
    if (!this.data.orderNo) {
      this.setData({ message: '请输入订单号' })
      return
    }
    try {
      const items = await request<OrderItem[]>(`/orders/${this.data.orderNo}/items`)
      this.setData({ items, itemIndex: 0, message: items.length ? '' : '该订单没有可申请售后的商品' })
    } catch {
      this.setData({ items: [], message: '订单明细加载失败，请检查订单号' })
    }
  },
  async loadRecords() {
    try {
      this.setData({ records: await request<Aftersale[]>('/aftersales?limit=50') })
    } catch {
      // 页面未登录时保持空列表
    }
  },
  async submitAftersale() {
    const item = this.data.items[this.data.itemIndex]
    if (!this.data.orderNo || !item || !this.data.reason.trim() || !this.data.evidenceHasImage) {
      this.setData({ message: '请先查询订单明细、填写原因并上传至少一张图片凭证' })
      return
    }
    this.setData({ submitting: true, message: '' })
    try {
      await request('/aftersales', {
        method: 'POST',
        data: {
          orderNo: this.data.orderNo,
          orderItemId: item.id,
          type: TYPES[this.data.typeIndex],
          reason: this.data.reason.trim(),
          evidenceFileNos: this.data.evidenceFileNos,
        },
      })
      this.setData({
        reason: '',
        evidenceFileNos: [],
        evidenceHasImage: false,
        message: '售后申请已提交',
      })
      await this.loadRecords()
    } catch {
      this.setData({ message: '售后申请失败，请检查订单归属、重复申请或参数' })
    } finally {
      this.setData({ submitting: false })
    }
  },
  async confirmResult(event: { currentTarget: { dataset: { aftersaleNo: string } } }) {
    try {
      await request(`/aftersales/${event.currentTarget.dataset.aftersaleNo}/confirm`, { method: 'POST' })
      wx.showToast({ title: '已确认处理结果', icon: 'success' })
      await this.loadRecords()
    } catch {
      wx.showToast({ title: '确认处理结果失败', icon: 'none' })
    }
  },
  async withdrawAftersale(event: { currentTarget: { dataset: { aftersaleNo: string } } }) {
    try {
      await request(`/aftersales/${event.currentTarget.dataset.aftersaleNo}/withdraw`, { method: 'POST' })
      wx.showToast({ title: '售后申请已撤销', icon: 'success' })
      await this.loadRecords()
    } catch {
      wx.showToast({ title: '撤销失败，售后可能已处理', icon: 'none' })
    }
  },
  async supplementEvidence(event: { currentTarget: { dataset: { aftersaleNo: string } } }) {
    try {
      const file = await chooseOneMedia()
      const mimeType = mimeTypeForFile(file.tempFilePath, file.fileType)
      const uploaded = await upload(
        file.tempFilePath,
        mimeType,
        file.size,
        'AFTERSALE_SUPPLEMENT',
        event.currentTarget.dataset.aftersaleNo,
      )
      await request(`/aftersales/${event.currentTarget.dataset.aftersaleNo}/supplements`, {
        method: 'POST',
        data: { fileNos: [uploaded.fileNo], note: '用户补充凭证' },
      })
      wx.showToast({ title: '补充凭证已提交', icon: 'success' })
      await this.loadRecords()
    } catch (error) {
      if (!isCancelError(error)) {
        wx.showToast({
          title: uploadErrorMessage(error, '补充凭证失败').slice(0, 40),
          icon: 'none',
        })
      }
    }
  },
})
