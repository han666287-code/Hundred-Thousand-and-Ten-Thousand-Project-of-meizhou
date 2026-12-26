import { getAutomobileModel } from '../../services/automobile'
import {
  formatMoney,
  isValidMainlandMobile,
  priceSummary,
  type AutomobileModelDetail,
  type AutomobilePrice,
} from '../../services/automobile-model'
import {
  createAutomobileConsultation,
  createAutomobileTestDrive,
} from '../../services/automobile'

interface InputEvent {
  detail: { value: string }
}

Page({
  data: {
    modelNo: '',
    model: null as AutomobileModelDetail | null,
    prices: [] as Array<AutomobilePrice & { amountText: string; typeLabel: string }>,
    description: '',
    loading: false,
    error: '',
    showConsultation: false,
    showTestDrive: false,
    submitting: false,
    contactName: '',
    contactMobile: '',
    consultationContent: '',
    preferredTimeSlot: '',
    testDriveNote: '',
    successMessage: '',
  },

  onLoad(options: { modelNo?: string }) {
    this.setData({ modelNo: options.modelNo || '' })
    this.load()
  },

  async load() {
    if (!this.data.modelNo) {
      this.setData({ error: '缺少车型编号' })
      return
    }
    this.setData({ loading: true, error: '', successMessage: '' })
    try {
      const model = await getAutomobileModel(this.data.modelNo)
      this.setData({
        model,
        prices: model.latestPrices.map((price) => ({
          ...price,
          amountText: formatMoney(price.amount),
          typeLabel: price.priceType === 'GUIDE_PRICE'
            ? '指导价'
            : '经销商报价',
        })),
        description: model.description || model.summary || '暂无详细介绍',
      })
    } catch {
      this.setData({
        model: null,
        error: '车型详情加载失败，请返回重试',
      })
    } finally {
      this.setData({ loading: false })
    }
  },

  onContactNameInput(event: InputEvent) {
    this.setData({ contactName: event.detail.value })
  },

  onContactMobileInput(event: InputEvent) {
    this.setData({ contactMobile: event.detail.value })
  },

  onConsultationInput(event: InputEvent) {
    this.setData({ consultationContent: event.detail.value })
  },

  onTimeSlotInput(event: InputEvent) {
    this.setData({ preferredTimeSlot: event.detail.value })
  },

  onTestDriveNoteInput(event: InputEvent) {
    this.setData({ testDriveNote: event.detail.value })
  },

  openConsultation() {
    this.setData({
      showConsultation: true,
      showTestDrive: false,
      successMessage: '',
    })
  },

  closeConsultation() {
    this.setData({ showConsultation: false })
  },

  openTestDrive() {
    this.setData({
      showConsultation: false,
      showTestDrive: true,
      successMessage: '',
    })
  },

  closeTestDrive() {
    this.setData({ showTestDrive: false })
  },

  async submitConsultation() {
    if (this.data.submitting || !this.data.model) return
    if (!this.data.contactName.trim()
      || !isValidMainlandMobile(this.data.contactMobile)
      || !this.data.consultationContent.trim()) {
      wx.showToast({
        title: '请填写姓名、正确手机号和咨询内容',
        icon: 'none',
      })
      return
    }
    this.setData({ submitting: true })
    try {
      const result = await createAutomobileConsultation({
        modelId: this.data.model.modelId,
        contactName: this.data.contactName.trim(),
        contactMobile: this.data.contactMobile.trim(),
        content: this.data.consultationContent.trim(),
      })
      this.setData({
        showConsultation: false,
        consultationContent: '',
        successMessage: `咨询已提交，编号 ${result.consultationNo}`,
      })
      wx.showToast({ title: '咨询已提交', icon: 'success' })
    } catch {
      wx.showToast({
        title: '提交失败，请登录后重试',
        icon: 'none',
      })
    } finally {
      this.setData({ submitting: false })
    }
  },

  async submitTestDrive() {
    if (this.data.submitting || !this.data.model) return
    if (!this.data.contactName.trim()
      || !isValidMainlandMobile(this.data.contactMobile)
      || !this.data.preferredTimeSlot.trim()) {
      wx.showToast({
        title: '请填写姓名、手机号和意向时段',
        icon: 'none',
      })
      return
    }
    this.setData({ submitting: true })
    try {
      const result = await createAutomobileTestDrive({
        modelId: this.data.model.modelId,
        contactName: this.data.contactName.trim(),
        contactMobile: this.data.contactMobile.trim(),
        preferredTimeSlot: this.data.preferredTimeSlot.trim(),
        note: this.data.testDriveNote.trim() || undefined,
      })
      this.setData({
        showTestDrive: false,
        preferredTimeSlot: '',
        testDriveNote: '',
        successMessage: `试驾意向已提交，状态 ${result.status}，工作人员将后续联系确认`,
      })
      wx.showToast({ title: '试驾意向已提交', icon: 'success' })
    } catch {
      wx.showToast({
        title: '提交失败，请登录后重试',
        icon: 'none',
      })
    } finally {
      this.setData({ submitting: false })
    }
  },
})
