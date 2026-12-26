import {
  campaignRuleSummary,
  priceSummary,
  type AutomobileBrand,
  type AutomobileCampaign,
  type AutomobileModelSummary,
} from '../../services/automobile-model'
import {
  listAutomobileBrands,
  listAutomobileCampaigns,
  listAutomobileCategories,
  listAutomobileModels,
} from '../../services/automobile'

interface InputEvent {
  detail: { value: string }
}

interface PickerEvent {
  detail: { value: string }
}

interface TapEvent {
  currentTarget: { dataset: { modelNo?: string; campaignNo?: string } }
}

Page({
  data: {
    keyword: '',
    brandOptions: [{ id: 0, label: '全部品牌' }] as Array<{ id: number; label: string }>,
    categoryOptions: ['全部车型'],
    selectedBrandIndex: 0,
    selectedCategoryIndex: 0,
    models: [] as Array<AutomobileModelSummary & {
      coverUrl: string
      priceText: string
    }>,
    campaigns: [] as Array<AutomobileCampaign & { ruleText: string }>,
    loading: false,
    error: '',
  },

  onLoad() {
    this.loadFilters()
    this.load()
  },

  async loadFilters() {
    try {
      const [brands, categories] = await Promise.all([
        listAutomobileBrands(),
        listAutomobileCategories(),
      ])
      this.setData({
        brandOptions: [
          { id: 0, label: '全部品牌' },
          ...brands.map((brand: AutomobileBrand) => ({
            id: brand.id,
            label: brand.brandName,
          })),
        ],
        categoryOptions: ['全部车型', ...categories],
      })
    } catch {
      // 筛选条件失败时仍允许按默认条件查询车型
    }
  },

  async load() {
    this.setData({ loading: true, error: '' })
    try {
      const brand = this.data.brandOptions[this.data.selectedBrandIndex]
      const category = this.data.categoryOptions[
        this.data.selectedCategoryIndex
      ]
      const [models, campaigns] = await Promise.all([
        listAutomobileModels({
          keyword: this.data.keyword.trim() || undefined,
          brandId: brand?.id || undefined,
          categoryCode: category && category !== '全部车型'
            ? category
            : undefined,
          page: 1,
          pageSize: 50,
        }),
        listAutomobileCampaigns({ page: 1, pageSize: 5 }),
      ])
      this.setData({
        models: models.items.map((model) => ({
          ...model,
          coverUrl: model.images.find((image) => image.url)?.url ?? '',
          priceText: priceSummary(model.latestPrices),
        })),
        campaigns: campaigns.items.map((campaign) => ({
          ...campaign,
          ruleText: campaignRuleSummary(campaign.ruleJson),
        })),
      })
    } catch {
      this.setData({
        models: [],
        campaigns: [],
        error: '广汽车型加载失败，请检查本地后端服务后重试',
      })
    } finally {
      this.setData({ loading: false })
    }
  },

  onKeywordInput(event: InputEvent) {
    this.setData({ keyword: event.detail.value })
  },

  onBrandChange(event: PickerEvent) {
    this.setData({ selectedBrandIndex: Number(event.detail.value) })
    this.load()
  },

  onCategoryChange(event: PickerEvent) {
    this.setData({ selectedCategoryIndex: Number(event.detail.value) })
    this.load()
  },

  onModelTap(event: TapEvent) {
    const modelNo = event.currentTarget.dataset.modelNo
    if (modelNo) {
      wx.navigateTo({
        url: `/pages/automobile-detail/index?modelNo=${encodeURIComponent(modelNo)}`,
      })
    }
  },

  onCampaignTap(event: TapEvent) {
    const campaignNo = event.currentTarget.dataset.campaignNo
    if (campaignNo) {
      wx.navigateTo({
        url: `/pages/automobile-campaign/index?campaignNo=${encodeURIComponent(campaignNo)}`,
      })
    }
  },
})
