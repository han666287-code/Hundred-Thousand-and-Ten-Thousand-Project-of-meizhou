<script setup lang="ts">
import { ElMessage, ElMessageBox, type UploadRequestOptions } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { uploadImageFile } from '../../../services/file-upload'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  addModelColor,
  addModelVersion,
  createBrand,
  createModel,
  getAdminModel,
  listAdminBrands,
  listAdminModels,
  listModelPrices,
  offShelfModel,
  publishModel,
  recordModelPrice,
  replaceModelMedia,
  updateBrand,
  updateModel,
  updateModelColor,
  updateModelVersion,
  type BrandView,
  type ModelDetailView,
  type ModelSummaryView,
} from '../automobile-api'
import {
  automobileStatusLabel,
  automobileStatusType,
  isJsonObject,
} from '../automobile-model'

const session = useSessionStore()
const canManage = computed(() =>
  hasPermission(session.permissions, 'automobile:manage'),
)
const brands = ref<BrandView[]>([])
const models = ref<ModelSummaryView[]>([])
const total = ref(0)
const loading = ref(false)
const error = ref('')
const filters = reactive({
  keyword: '',
  brandId: null as number | null,
  status: '',
  page: 1,
  pageSize: 20,
})

const brandDialog = ref(false)
const editingBrandNo = ref<string | null>(null)
const brandForm = reactive({
  brandName: '',
  sortOrder: 0,
  status: 'ACTIVE' as 'ACTIVE' | 'DISABLED',
})
const brandSaving = ref(false)

const modelDialog = ref(false)
const editingModelNo = ref<string | null>(null)
const modelForm = reactive({
  brandId: null as number | null,
  categoryCode: '',
  modelName: '',
  summary: '',
  description: '',
  parametersJson: '',
  sortOrder: 0,
})
const modelSaving = ref(false)

const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<ModelDetailView | null>(null)
const priceHistory = ref<Awaited<ReturnType<typeof listModelPrices>>>([])
const mediaWorking = ref(false)
const colorWorking = ref(false)
const versionWorking = ref(false)
const priceWorking = ref(false)
const colorForm = reactive({
  colorName: '',
  colorHex: '',
  sortOrder: 0,
})
const versionForm = reactive({
  versionName: '',
  versionYear: null as number | null,
  sortOrder: 0,
})
const priceForm = reactive({
  priceType: 'GUIDE_PRICE' as 'GUIDE_PRICE' | 'DEALER_QUOTE',
  amount: 0,
  sourceName: '',
  sourceReference: '',
  quotedAt: new Date() as Date | null,
})

async function loadBrands() {
  try {
    brands.value = await listAdminBrands()
  } catch {
    brands.value = []
  }
}

async function loadModels() {
  loading.value = true
  error.value = ''
  try {
    const page = await listAdminModels({
      keyword: filters.keyword.trim() || undefined,
      brandId: filters.brandId ?? undefined,
      status: filters.status || undefined,
      page: filters.page,
      pageSize: filters.pageSize,
    })
    models.value = page.items
    total.value = page.total
  } catch (requestError) {
    models.value = []
    error.value = apiErrorMessage(
      requestError,
      '车型目录加载失败，请检查 automobile:read 权限',
    )
  } finally {
    loading.value = false
  }
}

function openBrand(row?: BrandView) {
  editingBrandNo.value = row?.brandNo ?? null
  brandForm.brandName = row?.brandName ?? ''
  brandForm.sortOrder = row?.sortOrder ?? 0
  brandForm.status = row?.status ?? 'ACTIVE'
  brandDialog.value = true
}

async function saveBrand() {
  if (!brandForm.brandName.trim()) {
    ElMessage.warning('请填写品牌名称')
    return
  }
  brandSaving.value = true
  try {
    const payload = {
      brandName: brandForm.brandName.trim(),
      sortOrder: brandForm.sortOrder,
      status: brandForm.status,
    }
    if (editingBrandNo.value) {
      await updateBrand(editingBrandNo.value, payload)
      ElMessage.success('品牌已更新')
    } else {
      await createBrand(payload)
      ElMessage.success('品牌已创建')
    }
    brandDialog.value = false
    await loadBrands()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '品牌保存失败'))
  } finally {
    brandSaving.value = false
  }
}

function openModel(row?: ModelSummaryView) {
  editingModelNo.value = row?.modelNo ?? null
  modelForm.brandId = row?.brandId ?? brands.value[0]?.id ?? null
  modelForm.categoryCode = row?.categoryCode ?? ''
  modelForm.modelName = row?.modelName ?? ''
  modelForm.summary = row?.summary ?? ''
  modelForm.description = ''
  modelForm.parametersJson = ''
  modelForm.sortOrder = row?.sortOrder ?? 0
  if (row) {
    void getAdminModel(row.modelNo).then((value) => {
      if (editingModelNo.value === row.modelNo) {
        modelForm.description = value.description ?? ''
        modelForm.parametersJson = value.parametersJson ?? ''
      }
    })
  }
  modelDialog.value = true
}

async function saveModel() {
  if (!modelForm.brandId || !modelForm.categoryCode.trim()
    || !modelForm.modelName.trim()) {
    ElMessage.warning('请填写品牌、车型分类和车型名称')
    return
  }
  if (
    modelForm.parametersJson.trim()
    && !isJsonObject(modelForm.parametersJson)
  ) {
    ElMessage.warning('车型参数必须为 JSON 对象')
    return
  }
  modelSaving.value = true
  try {
    const payload = {
      brandId: modelForm.brandId,
      categoryCode: modelForm.categoryCode.trim(),
      modelName: modelForm.modelName.trim(),
      summary: modelForm.summary.trim() || undefined,
      description: modelForm.description.trim() || undefined,
      parametersJson: modelForm.parametersJson.trim() || undefined,
      sortOrder: modelForm.sortOrder,
    }
    if (editingModelNo.value) {
      await updateModel(editingModelNo.value, payload)
      ElMessage.success('车型已更新')
    } else {
      const created = await createModel(payload)
      editingModelNo.value = created.modelNo
      ElMessage.success('车型草稿已创建，可继续维护图片和价格')
      modelDialog.value = false
      await openDetail(created.modelNo)
    }
    if (editingModelNo.value && !detailVisible.value) {
      modelDialog.value = false
    }
    await loadBrands()
    await loadModels()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '车型保存失败'))
  } finally {
    modelSaving.value = false
  }
}

async function openDetail(modelNo: string) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    const [model, prices] = await Promise.all([
      getAdminModel(modelNo),
      listModelPrices(modelNo),
    ])
    detail.value = model
    priceHistory.value = prices
    colorForm.colorName = ''
    colorForm.colorHex = ''
    colorForm.sortOrder = model.colors.length
    versionForm.versionName = ''
    versionForm.versionYear = null
    versionForm.sortOrder = model.versions.length
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '车型详情加载失败'))
    detailVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

async function refreshDetail() {
  if (!detail.value) {
    return
  }
  const modelNo = detail.value.modelNo
  const [model, prices] = await Promise.all([
    getAdminModel(modelNo),
    listModelPrices(modelNo),
  ])
  detail.value = model
  priceHistory.value = prices
  await loadModels()
}

async function uploadMedia(options: UploadRequestOptions) {
  if (!detail.value || !canManage.value) {
    return
  }
  mediaWorking.value = true
  try {
    const fileNo = await uploadImageFile(
      options.file,
      'AUTOMOBILE_MODEL_IMAGE',
    )
    const fileNos = [
      ...detail.value.images.map((image) => image.fileNo),
      fileNo,
    ]
    await replaceModelMedia(detail.value.modelNo, fileNos)
    options.onSuccess({ fileNo })
    ElMessage.success('车型图片已上传')
    await refreshDetail()
  } catch (requestError) {
    options.onError(requestError as never)
    ElMessage.error(apiErrorMessage(requestError, '车型图片上传失败'))
  } finally {
    mediaWorking.value = false
  }
}

async function removeMedia(fileNo: string) {
  if (!detail.value || !canManage.value) {
    return
  }
  try {
    await ElMessageBox.confirm('确认从当前车型移除该图片？', '移除图片', {
      type: 'warning',
    })
  } catch {
    return
  }
  mediaWorking.value = true
  try {
    await replaceModelMedia(
      detail.value.modelNo,
      detail.value.images
        .map((image) => image.fileNo)
        .filter((value) => value !== fileNo),
    )
    ElMessage.success('图片已移除')
    await refreshDetail()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '图片移除失败'))
  } finally {
    mediaWorking.value = false
  }
}

async function saveColor() {
  if (!detail.value || !colorForm.colorName.trim()) {
    ElMessage.warning('请填写颜色名称')
    return
  }
  colorWorking.value = true
  try {
    await addModelColor(detail.value.modelNo, {
      colorName: colorForm.colorName.trim(),
      colorHex: colorForm.colorHex.trim() || undefined,
      sortOrder: colorForm.sortOrder,
      status: 'ACTIVE',
    })
    ElMessage.success('颜色已添加')
    await refreshDetail()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '颜色添加失败'))
  } finally {
    colorWorking.value = false
  }
}

async function toggleColor(row: ModelDetailView['colors'][number]) {
  if (!detail.value) return
  try {
    await updateModelColor(detail.value.modelNo, row.id, {
      colorName: row.colorName,
      colorHex: row.colorHex ?? undefined,
      sortOrder: row.sortOrder,
      status: row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE',
    })
    await refreshDetail()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '颜色状态更新失败'))
  }
}

async function saveVersion() {
  if (!detail.value || !versionForm.versionName.trim()) {
    ElMessage.warning('请填写版本名称')
    return
  }
  versionWorking.value = true
  try {
    await addModelVersion(detail.value.modelNo, {
      versionName: versionForm.versionName.trim(),
      versionYear: versionForm.versionYear ?? undefined,
      sortOrder: versionForm.sortOrder,
      status: 'ACTIVE',
    })
    ElMessage.success('版本已添加')
    await refreshDetail()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '版本添加失败'))
  } finally {
    versionWorking.value = false
  }
}

async function toggleVersion(row: ModelDetailView['versions'][number]) {
  if (!detail.value) return
  try {
    await updateModelVersion(detail.value.modelNo, row.id, {
      versionName: row.versionName,
      versionYear: row.versionYear,
      sortOrder: row.sortOrder,
      status: row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE',
    })
    await refreshDetail()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '版本状态更新失败'))
  }
}

async function savePrice() {
  if (!detail.value || !priceForm.sourceName.trim()
    || priceForm.amount <= 0 || !priceForm.quotedAt) {
    ElMessage.warning('请填写价格、来源和报价时间')
    return
  }
  priceWorking.value = true
  try {
    await recordModelPrice(detail.value.modelNo, {
      priceType: priceForm.priceType,
      amount: priceForm.amount,
      sourceName: priceForm.sourceName.trim(),
      sourceReference: priceForm.sourceReference.trim() || undefined,
      quotedAt: priceForm.quotedAt.toISOString(),
    })
    priceForm.sourceName = ''
    priceForm.sourceReference = ''
    priceForm.amount = 0
    priceForm.quotedAt = new Date()
    ElMessage.success('价格来源已追加')
    await refreshDetail()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '价格来源记录失败'))
  } finally {
    priceWorking.value = false
  }
}

async function changeShelfState(next: 'publish' | 'off-shelf') {
  if (!detail.value || !canManage.value) return
  try {
    await ElMessageBox.confirm(
      next === 'publish'
        ? '上架后车型将进入公开展示，确认操作？'
        : '下架后公开端立即隐藏，但历史关联保留，确认下架？',
      next === 'publish' ? '上架车型' : '下架车型',
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    if (next === 'publish') {
      await publishModel(detail.value.modelNo)
      ElMessage.success('车型已上架')
    } else {
      await offShelfModel(detail.value.modelNo)
      ElMessage.success('车型已下架')
    }
    await refreshDetail()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(
      requestError,
      next === 'publish' ? '车型上架失败' : '车型下架失败',
    ))
  }
}

function priceTypeLabel(value: string) {
  return value === 'GUIDE_PRICE' ? '指导价' : '经销商报价'
}

function formatPrice(value: number | string) {
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })
}

onMounted(async () => {
  await loadBrands()
  await loadModels()
})
</script>

<template>
  <div class="panel-stack">
    <el-alert
      title="车型、颜色、版本和价格来源均为业务资料；当前不提供整车订单或线上支付。"
      type="info"
      :closable="false"
    />
    <el-form inline class="filter-form" @submit.prevent="filters.page = 1; loadModels()">
      <el-form-item label="关键词">
        <el-input
          v-model="filters.keyword"
          clearable
          placeholder="车型名称或摘要"
          style="width: 200px"
        />
      </el-form-item>
      <el-form-item label="品牌">
        <el-select
          v-model="filters.brandId"
          clearable
          placeholder="全部品牌"
          style="width: 180px"
        >
          <el-option
            v-for="brand in brands"
            :key="brand.id"
            :label="brand.brandName"
            :value="brand.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="filters.status" clearable placeholder="全部状态" style="width: 140px">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已上架" value="ON_SHELF" />
          <el-option label="已下架" value="OFF_SHELF" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="filters.page = 1; loadModels()">
          查询
        </el-button>
        <el-button
          type="primary"
          plain
          :disabled="!canManage"
          @click="openModel()"
        >
          新建车型
        </el-button>
      </el-form-item>
    </el-form>

    <div class="brand-strip">
      <span class="strip-label">广汽品牌</span>
      <el-tag
        v-for="brand in brands"
        :key="brand.id"
        :type="brand.status === 'ACTIVE' ? 'success' : 'info'"
        effect="plain"
      >
        {{ brand.brandName }}
      </el-tag>
      <el-button
        link
        type="primary"
        :disabled="!canManage"
        @click="openBrand()"
      >
        维护品牌
      </el-button>
    </div>

    <el-alert v-if="error" :title="error" type="error" :closable="false" />

    <div class="table-wrap">
      <el-table
        v-loading="loading"
        :data="models"
        style="min-width: 1120px"
        empty-text="暂无车型资料"
      >
        <el-table-column label="车型" min-width="230">
          <template #default="{ row }">
            <div class="model-cell">
              <el-image
                v-if="row.images[0]?.url"
                :src="row.images[0].url"
                fit="cover"
                class="model-thumb"
              />
              <div v-else class="model-thumb placeholder">广汽</div>
              <div class="stack-cell">
                <strong>{{ row.brandName }} {{ row.modelName }}</strong>
                <span>{{ row.modelNo }} · {{ row.categoryCode }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="automobileStatusType(row.status)" effect="plain">
              {{ automobileStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="最新价格" min-width="180">
          <template #default="{ row }">
            <div v-if="row.latestPrices.length" class="stack-cell">
              <span v-for="price in row.latestPrices" :key="price.id">
                {{ priceTypeLabel(price.priceType) }}：¥{{ formatPrice(price.amount) }}
              </span>
            </div>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="图片/颜色/版本" width="150">
          <template #default="{ row }">
            {{ row.images.length }} / {{ row.colors.length }} / {{ row.versions.length }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openDetail(row.modelNo)">
              详情
            </el-button>
            <el-button
              link
              type="primary"
              :disabled="!canManage"
              @click="openModel(row)"
            >
              编辑
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>
    <el-pagination
      v-if="total > filters.pageSize"
      v-model:current-page="filters.page"
      class="pagination"
      layout="prev, pager, next, total"
      :page-size="filters.pageSize"
      :total="total"
      @current-change="loadModels"
    />

    <el-dialog
      v-model="brandDialog"
      :title="editingBrandNo ? '编辑广汽品牌' : '新建广汽品牌'"
      width="min(520px, 92vw)"
    >
      <el-form label-position="top">
        <el-form-item label="品牌名称" required>
          <el-input v-model="brandForm.brandName" maxlength="100" />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="排序">
            <el-input-number v-model="brandForm.sortOrder" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="brandForm.status">
              <el-radio-button value="ACTIVE">启用</el-radio-button>
              <el-radio-button value="DISABLED">停用</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="brandDialog = false">取消</el-button>
        <el-button
          type="primary"
          :loading="brandSaving"
          :disabled="!canManage"
          @click="saveBrand"
        >
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="modelDialog"
      :title="editingModelNo ? '编辑车型' : '新建车型草稿'"
      width="min(760px, 94vw)"
      destroy-on-close
    >
      <el-form label-position="top">
        <div class="form-grid">
          <el-form-item label="品牌" required>
            <el-select v-model="modelForm.brandId" style="width: 100%">
              <el-option
                v-for="brand in brands"
                :key="brand.id"
                :label="brand.brandName"
                :value="brand.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="车型分类" required>
            <el-input
              v-model="modelForm.categoryCode"
              placeholder="由业务资料填写，如 SUV"
              maxlength="32"
            />
          </el-form-item>
        </div>
        <el-form-item label="车型名称" required>
          <el-input v-model="modelForm.modelName" maxlength="200" />
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="modelForm.summary" maxlength="500" />
        </el-form-item>
        <el-form-item label="详细介绍">
          <el-input v-model="modelForm.description" type="textarea" :rows="4" />
        </el-form-item>
        <el-form-item label="车型参数 JSON（可选）">
          <el-input
            v-model="modelForm.parametersJson"
            type="textarea"
            :rows="3"
            placeholder='{"seats":5}'
          />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="modelForm.sortOrder" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="modelDialog = false">取消</el-button>
        <el-button
          type="primary"
          :loading="modelSaving"
          :disabled="!canManage"
          @click="saveModel"
        >
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-drawer
      v-model="detailVisible"
      title="车型资料"
      size="min(980px, 96vw)"
      destroy-on-close
    >
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail">
          <div class="detail-head">
            <div>
              <h3>{{ detail.brandName }} {{ detail.modelName }}</h3>
              <p>{{ detail.modelNo }} · {{ detail.categoryCode }}</p>
            </div>
            <div class="detail-actions">
              <el-tag :type="automobileStatusType(detail.status)" effect="plain">
                {{ automobileStatusLabel(detail.status) }}
              </el-tag>
              <el-button
                v-if="detail.status !== 'ON_SHELF'"
                type="success"
                :disabled="!canManage"
                @click="changeShelfState('publish')"
              >
                上架
              </el-button>
              <el-button
                v-if="detail.status === 'ON_SHELF'"
                type="warning"
                :disabled="!canManage"
                @click="changeShelfState('off-shelf')"
              >
                下架
              </el-button>
            </div>
          </div>

          <el-alert
            v-if="!canManage"
            title="当前账号仅有 automobile:read 权限，车型资料为只读。"
            type="info"
            :closable="false"
          />

          <section class="detail-section">
            <h4>车型图片</h4>
            <div class="image-grid">
              <div v-for="image in detail.images" :key="image.fileNo" class="image-item">
                <el-image
                  v-if="image.url"
                  :src="image.url"
                  :preview-src-list="[image.url]"
                  preview-teleported
                  fit="cover"
                />
                <el-button
                  v-if="canManage"
                  link
                  type="danger"
                  :disabled="mediaWorking"
                  @click="removeMedia(image.fileNo)"
                >
                  移除
                </el-button>
              </div>
              <el-upload
                v-if="canManage"
                :show-file-list="false"
                :http-request="uploadMedia"
                accept="image/*"
              >
                <el-button :loading="mediaWorking">上传图片</el-button>
              </el-upload>
            </div>
          </section>

          <section class="detail-section">
            <h4>颜色</h4>
            <div class="inline-form">
              <el-input
                v-model="colorForm.colorName"
                placeholder="颜色名称"
                style="width: 160px"
              />
              <el-input
                v-model="colorForm.colorHex"
                placeholder="#RRGGBB"
                style="width: 130px"
              />
              <el-input-number v-model="colorForm.sortOrder" :min="0" />
              <el-button
                type="primary"
                :loading="colorWorking"
                :disabled="!canManage"
                @click="saveColor"
              >
                添加
              </el-button>
            </div>
            <el-table :data="detail.colors" size="small" empty-text="暂无颜色">
              <el-table-column prop="colorName" label="颜色" />
              <el-table-column prop="colorHex" label="色值" />
              <el-table-column prop="sortOrder" label="排序" width="80" />
              <el-table-column label="状态" width="90">
                <template #default="{ row }">
                  {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
                </template>
              </el-table-column>
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <el-button
                    link
                    :disabled="!canManage"
                    @click="toggleColor(row)"
                  >
                    {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
          </section>

          <section class="detail-section">
            <h4>版本</h4>
            <div class="inline-form">
              <el-input
                v-model="versionForm.versionName"
                placeholder="版本名称"
                style="width: 220px"
              />
              <el-input-number
                v-model="versionForm.versionYear"
                :min="2000"
                :max="2100"
                placeholder="年份"
              />
              <el-input-number v-model="versionForm.sortOrder" :min="0" />
              <el-button
                type="primary"
                :loading="versionWorking"
                :disabled="!canManage"
                @click="saveVersion"
              >
                添加
              </el-button>
            </div>
            <el-table :data="detail.versions" size="small" empty-text="暂无版本">
              <el-table-column prop="versionName" label="版本名称" />
              <el-table-column prop="versionYear" label="年份" width="90" />
              <el-table-column prop="sortOrder" label="排序" width="80" />
              <el-table-column label="状态" width="90">
                <template #default="{ row }">
                  {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
                </template>
              </el-table-column>
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <el-button
                    link
                    :disabled="!canManage"
                    @click="toggleVersion(row)"
                  >
                    {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
                  </el-button>
                </template>
              </el-table-column>
            </el-table>
          </section>

          <section class="detail-section">
            <h4>参考价格与来源</h4>
            <el-form label-position="top" class="price-form">
              <el-form-item label="价格类型">
                <el-select v-model="priceForm.priceType">
                  <el-option label="指导价" value="GUIDE_PRICE" />
                  <el-option label="经销商报价" value="DEALER_QUOTE" />
                </el-select>
              </el-form-item>
              <el-form-item label="金额">
                <el-input-number
                  v-model="priceForm.amount"
                  :min="0"
                  :precision="2"
                  style="width: 100%"
                />
              </el-form-item>
              <el-form-item label="来源名称">
                <el-input v-model="priceForm.sourceName" maxlength="200" />
              </el-form-item>
              <el-form-item label="来源引用">
                <el-input v-model="priceForm.sourceReference" maxlength="500" />
              </el-form-item>
              <el-form-item label="报价时间">
                <el-date-picker
                  v-model="priceForm.quotedAt"
                  type="datetime"
                  style="width: 100%"
                />
              </el-form-item>
              <el-form-item label="操作">
                <el-button
                  type="primary"
                  :loading="priceWorking"
                  :disabled="!canManage"
                  @click="savePrice"
                >
                  追加价格来源
                </el-button>
              </el-form-item>
            </el-form>
            <el-table :data="priceHistory" size="small" empty-text="暂无价格记录">
              <el-table-column label="类型" width="110">
                <template #default="{ row }">{{ priceTypeLabel(row.priceType) }}</template>
              </el-table-column>
              <el-table-column label="金额" width="110">
                <template #default="{ row }">¥{{ formatPrice(row.amount) }}</template>
              </el-table-column>
              <el-table-column prop="sourceName" label="来源" min-width="150" />
              <el-table-column prop="sourceReference" label="引用" min-width="180" />
              <el-table-column label="报价时间" width="180">
                <template #default="{ row }">{{ formatUtcDateTime(row.quotedAt) }}</template>
              </el-table-column>
            </el-table>
          </section>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.panel-stack,
.detail-body {
  display: grid;
  gap: 16px;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
}

.brand-strip {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.strip-label {
  color: #606266;
  font-size: 13px;
  font-weight: 600;
}

.table-wrap {
  width: 100%;
  overflow-x: auto;
}

.model-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.model-thumb {
  flex: none;
  width: 72px;
  height: 54px;
  border-radius: 6px;
}

.model-thumb.placeholder {
  display: grid;
  place-items: center;
  background: #f0f2f5;
  color: #909399;
  font-size: 12px;
}

.stack-cell {
  display: grid;
  gap: 4px;
}

.stack-cell span {
  color: #909399;
  font-size: 12px;
}

.pagination {
  justify-content: flex-end;
}

.form-grid,
.price-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.price-form {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.detail-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.detail-head h3 {
  margin: 0;
}

.detail-head p {
  margin: 6px 0 0;
  color: #909399;
}

.detail-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.detail-section {
  padding-top: 16px;
  border-top: 1px solid #ebeef5;
}

.detail-section h4 {
  margin: 0 0 12px;
}

.image-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.image-item {
  display: grid;
  gap: 6px;
  width: 150px;
}

.image-item :deep(.el-image) {
  width: 150px;
  height: 104px;
  border-radius: 6px;
}

.inline-form {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 12px;
}

@media (max-width: 720px) {
  .form-grid,
  .price-form {
    grid-template-columns: 1fr;
  }

  .detail-head {
    flex-direction: column;
  }
}
</style>
