<script setup lang="ts">
import { ElMessage, ElMessageBox, type UploadRequestOptions } from 'element-plus'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { listVillages } from '../../../services/administration-api'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { uploadImageFile } from '../../../services/file-upload'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import TourismCategoriesPanel from '../components/TourismCategoriesPanel.vue'
import {
  createContent,
  getAdminContent,
  listAdminCategories,
  listAdminContents,
  offShelfContent,
  publishContent,
  reviewContent,
  submitContentReview,
  updateContent,
  type TourismCategory,
  type TourismContentInput,
  type TourismContentSummary,
} from '../tourism-api'
import {
  reviewStatusLabel,
  scopeTypeLabel,
  tourismStatusLabel,
  tourismStatusType,
} from '../tourism-model'

const props = defineProps<{
  workspace: 'PLATFORM' | 'VILLAGE'
}>()
const session = useSessionStore()
const activeTab = ref('contents')
const canManage = computed(() =>
  hasPermission(session.permissions, 'tourism:manage'),
)
const canVillageManage = computed(() =>
  hasPermission(session.permissions, 'tourism:village:manage'),
)
const canReview = computed(() =>
  hasPermission(session.permissions, 'tourism:review'),
)
const canCreate = computed(() =>
  props.workspace === 'PLATFORM'
    ? canManage.value
    : canVillageManage.value && session.activeVillageId > 0,
)

const categories = ref<TourismCategory[]>([])
const villages = ref<Array<{ id: number; villageName: string }>>([])
const rows = ref<TourismContentSummary[]>([])
const total = ref(0)
const loading = ref(false)
const error = ref('')
const filters = reactive({
  keyword: '',
  scopeType: props.workspace === 'VILLAGE' ? 'VILLAGE' : '',
  status: '',
  categoryCode: '',
  villageId: null as number | null,
  page: 1,
  pageSize: 20,
})

const dialogVisible = ref(false)
const editingNo = ref<string | null>(null)
const saving = ref(false)
const uploadingCover = ref(false)
const form = reactive({
  categoryId: null as number | null,
  title: '',
  summary: '',
  bodyText: '',
  coverFileNo: '',
  sourceName: '',
  sourceReference: '',
  sourcePublishedAt: null as Date | null,
  validFrom: null as Date | null,
  validUntil: null as Date | null,
})

async function loadCategories() {
  try {
    categories.value = await listAdminCategories()
  } catch {
    categories.value = []
  }
}

async function loadVillages() {
  if (props.workspace !== 'PLATFORM'
    || !hasPermission(session.permissions, 'village:read')) {
    return
  }
  try {
    villages.value = (await listVillages()).map((item) => ({
      id: item.id,
      villageName: item.villageName,
    }))
  } catch {
    villages.value = []
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const page = await listAdminContents({
      keyword: filters.keyword.trim() || undefined,
      scopeType: props.workspace === 'VILLAGE'
        ? 'VILLAGE'
        : filters.scopeType || undefined,
      status: filters.status || undefined,
      categoryCode: filters.categoryCode || undefined,
      villageId: props.workspace === 'VILLAGE'
        ? session.activeVillageId || undefined
        : filters.villageId ?? undefined,
      page: filters.page,
      pageSize: filters.pageSize,
    })
    rows.value = page.items
    total.value = page.total
  } catch (requestError) {
    rows.value = []
    error.value = apiErrorMessage(
      requestError,
      '文旅内容加载失败，请检查 tourism:read 权限和村庄范围',
    )
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.categoryId = categories.value.find((item) => item.status === 'ACTIVE')
    ?.categoryId ?? null
  form.title = ''
  form.summary = ''
  form.bodyText = ''
  form.coverFileNo = ''
  form.sourceName = ''
  form.sourceReference = ''
  form.sourcePublishedAt = null
  form.validFrom = null
  form.validUntil = null
}

function openCreate() {
  editingNo.value = null
  resetForm()
  dialogVisible.value = true
}

async function openEdit(row: TourismContentSummary) {
  try {
    const detail = await getAdminContent(row.contentNo)
    const revision = detail.currentRevision
    if (!revision) {
      ElMessage.warning('内容缺少当前版本')
      return
    }
    editingNo.value = row.contentNo
    form.categoryId = categories.value.find(
      (item) => item.categoryCode === row.categoryCode,
    )?.categoryId ?? null
    form.title = revision.title
    form.summary = revision.summary ?? ''
    form.bodyText = revision.bodyText
    form.coverFileNo = revision.coverFileNo ?? ''
    form.sourceName = revision.sourceName
    form.sourceReference = revision.sourceReference ?? ''
    form.sourcePublishedAt = parseUtc(revision.sourcePublishedAt)
    form.validFrom = parseUtc(revision.validFrom)
    form.validUntil = parseUtc(revision.validUntil)
    dialogVisible.value = true
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '文旅内容详情加载失败'))
  }
}

function parseUtc(value: string | null): Date | null {
  if (!value) return null
  const normalized = /(?:Z|[+-]\d{2}:\d{2})$/.test(value)
    ? value
    : `${value}Z`
  const date = new Date(normalized)
  return Number.isNaN(date.getTime()) ? null : date
}

function toInput(): TourismContentInput {
  return {
    scopeType: props.workspace === 'PLATFORM' ? 'PUBLIC' : 'VILLAGE',
    villageId: props.workspace === 'VILLAGE'
      ? session.activeVillageId
      : undefined,
    categoryId: form.categoryId as number,
    title: form.title.trim(),
    summary: form.summary.trim() || undefined,
    bodyText: form.bodyText.trim(),
    coverFileNo: form.coverFileNo.trim() || undefined,
    sourceName: form.sourceName.trim(),
    sourceReference: form.sourceReference.trim() || undefined,
    sourcePublishedAt: form.sourcePublishedAt?.toISOString(),
    validFrom: form.validFrom?.toISOString(),
    validUntil: form.validUntil?.toISOString(),
  }
}

async function save() {
  if (!form.categoryId || !form.title.trim() || !form.bodyText.trim()
    || !form.sourceName.trim()) {
    ElMessage.warning('请填写分类、标题、正文和来源')
    return
  }
  if (form.validFrom && form.validUntil
    && form.validFrom.getTime() >= form.validUntil.getTime()) {
    ElMessage.warning('有效期结束时间必须晚于开始时间')
    return
  }
  saving.value = true
  try {
    if (editingNo.value) {
      await updateContent(editingNo.value, toInput())
      ElMessage.success('已追加新的内容版本')
    } else {
      await createContent(toInput())
      ElMessage.success(
        props.workspace === 'PLATFORM'
          ? '公共内容草稿已创建'
          : '村级内容草稿已创建',
      )
    }
    dialogVisible.value = false
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(
      requestError,
      '文旅内容保存失败，请检查权限、来源和所属范围',
    ))
  } finally {
    saving.value = false
  }
}

async function uploadCover(options: UploadRequestOptions) {
  uploadingCover.value = true
  try {
    form.coverFileNo = await uploadImageFile(
      options.file,
      'TOURISM_CONTENT_COVER',
      props.workspace === 'VILLAGE' ? session.activeVillageId : null,
    )
    options.onSuccess({ fileNo: form.coverFileNo })
    ElMessage.success('封面已上传')
  } catch (requestError) {
    options.onError(requestError as never)
    ElMessage.error(apiErrorMessage(requestError, '封面上传失败'))
  } finally {
    uploadingCover.value = false
  }
}

async function submitReview(row: TourismContentSummary) {
  try {
    await submitContentReview(row.contentNo)
    ElMessage.success('已提交平台审核')
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '提交审核失败'))
  }
}

async function review(row: TourismContentSummary, approved: boolean) {
  let reason = ''
  if (!approved) {
    try {
      const result = await ElMessageBox.prompt(
        '请填写驳回原因',
        '驳回文旅内容',
        {
          inputPattern: /\S+/,
          inputErrorMessage: '驳回原因不能为空',
        },
      )
      reason = result.value.trim()
    } catch {
      return
    }
  } else {
    try {
      await ElMessageBox.confirm('确认该版本内容合规并审核通过？', '审核通过', {
        type: 'warning',
      })
    } catch {
      return
    }
  }
  try {
    await reviewContent(row.contentNo, { approved, reason })
    ElMessage.success(approved ? '审核已通过' : '内容已驳回')
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '内容审核失败'))
  }
}

async function publish(row: TourismContentSummary) {
  try {
    await ElMessageBox.confirm(
      '发布后公开端仅展示当前有效版本，确认发布？',
      '发布文旅内容',
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await publishContent(row.contentNo)
    ElMessage.success('内容已发布')
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(
      requestError,
      '内容发布失败，请检查审核状态、村庄负责人授权和内容状态',
    ))
  }
}

async function offShelf(row: TourismContentSummary) {
  let reason = ''
  try {
    const result = await ElMessageBox.prompt(
      '请填写下架原因',
      '下架文旅内容',
      {
        inputPattern: /\S+/,
        inputErrorMessage: '下架原因不能为空',
      },
    )
    reason = result.value.trim()
  } catch {
    return
  }
  try {
    await offShelfContent(row.contentNo, reason)
    ElMessage.success('内容已下架，历史版本保留')
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '内容下架失败'))
  }
}

function canEdit(row: TourismContentSummary) {
  if (props.workspace === 'PLATFORM') {
    return row.scopeType === 'PUBLIC' && canManage.value
  }
  return row.scopeType === 'VILLAGE'
    && row.villageId === session.activeVillageId
    && canVillageManage.value
}

function canSubmit(row: TourismContentSummary) {
  return canEdit(row)
    && row.scopeType === 'PUBLIC'
    && row.status === 'DRAFT'
    && ['DRAFT', 'REJECTED'].includes(row.reviewStatus ?? '')
}

function canReviewRow(row: TourismContentSummary) {
  if (!canReview.value || row.reviewStatus !== 'PENDING_REVIEW') {
    return false
  }
  return row.scopeType === 'PUBLIC'
    || (row.scopeType === 'VILLAGE'
      && row.status === 'OFF_SHELF'
      && row.offShelfSource === 'PLATFORM')
}

function canPublishRow(row: TourismContentSummary) {
  if (row.status === 'PUBLISHED') {
    return false
  }
  if (props.workspace === 'VILLAGE') {
    return row.scopeType === 'VILLAGE'
      && row.villageId === session.activeVillageId
      && canVillageManage.value
  }
  if (row.scopeType === 'PUBLIC') {
    return canManage.value && row.reviewStatus === 'APPROVED'
  }
  return canReview.value
    && row.scopeType === 'VILLAGE'
    && row.status === 'OFF_SHELF'
    && row.offShelfSource === 'PLATFORM'
    && row.reviewStatus === 'APPROVED'
}

function canOffShelfRow(row: TourismContentSummary) {
  if (row.status !== 'PUBLISHED') {
    return false
  }
  if (props.workspace === 'PLATFORM') {
    return canReview.value
  }
  return row.villageId === session.activeVillageId
    && canVillageManage.value
}

watch(
  () => session.activeVillageId,
  async () => {
    if (props.workspace === 'VILLAGE') {
      filters.page = 1
      await load()
    }
  },
)

onMounted(async () => {
  await Promise.all([loadCategories(), loadVillages()])
  await load()
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="page-header">
        <div>
          <strong>
            {{ workspace === 'PLATFORM' ? '文旅内容审核与监督' : '本村文旅内容' }}
          </strong>
          <span>{{ workspace === 'PLATFORM'
            ? '公共内容送审发布，村级内容只读监督'
            : '由当前有效负责人维护本村内容' }}</span>
        </div>
      </div>
    </template>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="内容管理" name="contents">
        <div class="panel-stack">
          <el-alert
            title="内容修改追加不可覆盖版本；公开端只展示已发布且在有效期内的版本。"
            type="info"
            :closable="false"
          />
          <el-form inline @submit.prevent="filters.page = 1; load()">
            <el-form-item label="关键词">
              <el-input
                v-model="filters.keyword"
                clearable
                placeholder="标题或编号"
                style="width: 200px"
              />
            </el-form-item>
            <el-form-item v-if="workspace === 'PLATFORM'" label="范围">
              <el-select v-model="filters.scopeType" clearable placeholder="全部" style="width: 130px">
                <el-option label="公共内容" value="PUBLIC" />
                <el-option label="村级内容" value="VILLAGE" />
              </el-select>
            </el-form-item>
            <el-form-item label="状态">
              <el-select v-model="filters.status" clearable placeholder="全部" style="width: 130px">
                <el-option label="草稿" value="DRAFT" />
                <el-option label="已发布" value="PUBLISHED" />
                <el-option label="已下架" value="OFF_SHELF" />
              </el-select>
            </el-form-item>
            <el-form-item label="分类">
              <el-select v-model="filters.categoryCode" clearable placeholder="全部分类" style="width: 160px">
                <el-option
                  v-for="category in categories"
                  :key="category.categoryCode"
                  :label="category.categoryName"
                  :value="category.categoryCode"
                />
              </el-select>
            </el-form-item>
            <el-form-item
              v-if="workspace === 'PLATFORM' && villages.length"
              label="村庄"
            >
              <el-select
                v-model="filters.villageId"
                clearable
                filterable
                placeholder="全部村庄"
                style="width: 170px"
              >
                <el-option
                  v-for="village in villages"
                  :key="village.id"
                  :label="village.villageName"
                  :value="village.id"
                />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="loading" @click="filters.page = 1; load()">
                查询
              </el-button>
              <el-button
                type="primary"
                plain
                :disabled="!canCreate"
                @click="openCreate"
              >
                新建内容
              </el-button>
            </el-form-item>
          </el-form>
          <el-alert v-if="error" :title="error" type="error" :closable="false" />
          <div class="table-wrap">
            <el-table
              v-loading="loading"
              :data="rows"
              style="min-width: 1160px"
              empty-text="暂无文旅内容"
            >
              <el-table-column label="内容" min-width="230">
                <template #default="{ row }">
                  <div class="stack-cell">
                    <strong>{{ row.title }}</strong>
                    <span>{{ row.contentNo }} · {{ row.categoryName }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="范围" width="140">
                <template #default="{ row }">
                  <div class="stack-cell">
                    <span>{{ scopeTypeLabel(row.scopeType) }}</span>
                    <span v-if="row.villageId">
                      {{ row.villageName || `村庄 #${row.villageId}` }}
                    </span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="tourismStatusType(row.status)" effect="plain">
                    {{ tourismStatusLabel(row.status) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="审核" width="100">
                <template #default="{ row }">
                  {{ reviewStatusLabel(row.reviewStatus) }}
                </template>
              </el-table-column>
              <el-table-column prop="revisionNo" label="版本" width="75" />
              <el-table-column label="发布时间" width="180">
                <template #default="{ row }">{{ formatUtcDateTime(row.publishedAt) }}</template>
              </el-table-column>
              <el-table-column label="操作" width="300" fixed="right">
                <template #default="{ row }">
                  <el-button
                    v-if="canEdit(row)"
                    link
                    type="primary"
                    @click="openEdit(row)"
                  >
                    编辑
                  </el-button>
                  <el-button
                    v-if="canSubmit(row)"
                    link
                    type="primary"
                    @click="submitReview(row)"
                  >
                    提交审核
                  </el-button>
                  <el-button
                    v-if="canReviewRow(row)"
                    link
                    type="success"
                    @click="review(row, true)"
                  >
                    通过
                  </el-button>
                  <el-button
                    v-if="canReviewRow(row)"
                    link
                    type="danger"
                    @click="review(row, false)"
                  >
                    驳回
                  </el-button>
                  <el-button
                    v-if="canPublishRow(row)"
                    link
                    type="success"
                    @click="publish(row)"
                  >
                    发布
                  </el-button>
                  <el-button
                    v-if="canOffShelfRow(row)"
                    link
                    type="warning"
                    @click="offShelf(row)"
                  >
                    下架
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
            @current-change="load"
          />
        </div>
      </el-tab-pane>

      <el-tab-pane
        v-if="workspace === 'PLATFORM'"
        label="分类配置"
        name="categories"
      >
        <TourismCategoriesPanel v-if="canManage" />
        <el-result
          v-else
          icon="warning"
          title="无文旅分类管理权限"
          sub-title="当前账号未授予 tourism:manage 权限"
        />
      </el-tab-pane>
    </el-tabs>

    <el-dialog
      v-model="dialogVisible"
      :title="editingNo ? '编辑并追加内容版本' : '新建文旅内容'"
      width="min(820px, 94vw)"
      destroy-on-close
    >
      <el-form label-position="top">
        <div class="form-grid">
          <el-form-item label="内容分类" required>
            <el-select v-model="form.categoryId" style="width: 100%">
              <el-option
                v-for="category in categories.filter((item) => item.status === 'ACTIVE')"
                :key="category.categoryId"
                :label="category.categoryName"
                :value="category.categoryId"
              />
            </el-select>
          </el-form-item>
          <el-form-item label="所属范围">
            <el-input
              :model-value="workspace === 'PLATFORM'
                ? '公共内容（需人工审核）'
                : `村级内容（当前村庄 #${session.activeVillageId}）`"
              disabled
            />
          </el-form-item>
        </div>
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="200" />
        </el-form-item>
        <el-form-item label="摘要">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="2"
            maxlength="1000"
          />
        </el-form-item>
        <el-form-item label="正文" required>
          <el-input
            v-model="form.bodyText"
            type="textarea"
            :rows="9"
            maxlength="100000"
          />
        </el-form-item>
        <el-form-item label="封面图片">
          <div class="cover-row">
            <el-input
              v-model="form.coverFileNo"
              placeholder="上传后自动填入文件编号"
              readonly
            />
            <el-upload
              :show-file-list="false"
              :http-request="uploadCover"
              accept="image/*"
            >
              <el-button :loading="uploadingCover">上传封面</el-button>
            </el-upload>
          </div>
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="来源名称" required>
            <el-input v-model="form.sourceName" maxlength="200" />
          </el-form-item>
          <el-form-item label="来源引用">
            <el-input v-model="form.sourceReference" maxlength="500" />
          </el-form-item>
        </div>
        <div class="form-grid three">
          <el-form-item label="来源发布时间">
            <el-date-picker
              v-model="form.sourcePublishedAt"
              type="datetime"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="有效期开始">
            <el-date-picker
              v-model="form.validFrom"
              type="datetime"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="有效期结束（不含）">
            <el-date-picker
              v-model="form.validUntil"
              type="datetime"
              style="width: 100%"
            />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="!canCreate"
          @click="save"
        >
          保存
        </el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.page-header span {
  margin-left: 12px;
  color: #909399;
  font-size: 13px;
}

.panel-stack {
  display: grid;
  gap: 16px;
}

.table-wrap {
  width: 100%;
  overflow-x: auto;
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

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.form-grid.three {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.cover-row {
  display: flex;
  width: 100%;
  gap: 10px;
}

@media (max-width: 720px) {
  .page-header span {
    display: block;
    margin: 4px 0 0;
  }

  .form-grid,
  .form-grid.three {
    grid-template-columns: 1fr;
  }

  .cover-row {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
