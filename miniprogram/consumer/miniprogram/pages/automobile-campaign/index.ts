import {
  campaignRuleSummary,
  isValidMainlandMobile,
  type AutomobileCampaign,
} from '../../services/automobile-model'
import {
  getAutomobileCampaign,
  registerAutomobileCampaign,
} from '../../services/automobile'

interface InputEvent {
  detail: { value: string }
}

Page({
  data: {
    campaignNo: '',
    campaign: null as AutomobileCampaign | null,
    ruleText: '',
    loading: false,
    error: '',
    submitting: false,
    contactName: '',
    contactMobile: '',
    note: '',
    successMessage: '',
  },

  onLoad(options: { campaignNo?: string }) {
    this.setData({ campaignNo: options.campaignNo || '' })
    this.load()
  },

  async load() {
    if (!this.data.campaignNo) {
      this.setData({ error: '缺少活动编号' })
      return
    }
    this.setData({ loading: true, error: '' })
    try {
      const campaign = await getAutomobileCampaign(this.data.campaignNo)
      this.setData({
        campaign,
        ruleText: campaignRuleSummary(campaign.ruleJson),
      })
    } catch {
      this.setData({
        campaign: null,
        error: '活动加载失败，活动可能已下架',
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

  onNoteInput(event: InputEvent) {
    this.setData({ note: event.detail.value })
  },

  async submit() {
    if (this.data.submitting || !this.data.campaign) return
    if (!this.data.contactName.trim()
      || !isValidMainlandMobile(this.data.contactMobile)) {
      wx.showToast({
        title: '请填写姓名和正确手机号',
        icon: 'none',
      })
      return
    }
    this.setData({ submitting: true, successMessage: '' })
    try {
      const result = await registerAutomobileCampaign(
        this.data.campaign.campaignNo,
        {
          contactName: this.data.contactName.trim(),
          contactMobile: this.data.contactMobile.trim(),
          registrationData: {
            note: this.data.note.trim(),
          },
        },
      )
      this.setData({
        successMessage: `报名已提交，编号 ${result.registrationNo}，状态 ${result.status}`,
        note: '',
      })
      wx.showToast({ title: '报名已提交', icon: 'success' })
    } catch {
      wx.showToast({
        title: '报名失败，请登录或检查活动状态',
        icon: 'none',
      })
    } finally {
      this.setData({ submitting: false })
    }
  },
})
