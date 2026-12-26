<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  createCampaign,
  getAdminCampaign,
  listAdminCampaigns,
  listAdminModels,
  listCampaignRegistrations,
  offShelfCampaign,
  publishCampaign,
  updateCampaign,
  type CampaignRegistrationView,
  type CampaignView,
  type ModelSummaryView,
} from '../automobile-api'
import {
  campaignStatusLabel,
  campaignStatusType,
  isJsonObject,
} from '../automobile-model'

const session = useSessionStore()
const canManage = computed(() =>
  hasPermission(session.permissions, 'automobile:manage'),
)
const rows = ref<CampaignView[]>([])
const total = ref(0)
const models = ref<ModelSummaryView[]>([])
const loading = ref(false)
const error = ref('')
const filters = reactive({
  keyword: '',
  status: '',
  page: 1,
  pageSize: 20,
})

const dialogVisible = ref(false)
const editingNo = ref<string | null>(null)
const saving = ref(false)
const form = reactive({
  title: '',
  summary: '',
  modelId: null as number | null,
  ruleJson: '{"registrationNote":""}',
  registrationEnabled: false,
})

const registrationVisible = ref(false)
const registrationLoading = ref(false)
const registrationTitle = ref('')
const registrations = ref<CampaignRegistrationView[]>([])
const registrationTotal = ref(0)
const registrationPage = ref(1)
const registrationCampaignNo = ref('')

async function loadModels() {
  try {
    models.value = (await listAdminModels({
      page: 1,
      pageSize: 100,
    })).items
  } catch {
    models.value = []
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const page = await listAdminCampaigns({
      keyword: filters.keyword.trim() || undefined,
      status: filters.status || undefined,
      page: filters.page,
      pageSize: filters.pageSize,
    })
    rows.value = page.items
    total.value = page.total
  } catch (requestError) {
    rows.value = []
    error.value = apiErrorMessage(
      requestError,
      '活动列表加载失败，请检查 automobile:read 权限',
    )
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.title = ''
  form.summary = ''
  form.modelId = null
  form.ruleJson = '{"registrationNote":""}'
  form.registrationEnabled = false
}

function openCreate() {
  editingNo.value = null
  resetForm()
  dialogVisible.value = true
}

async function openEdit(row: CampaignView) {
  editingNo.value = row.campaignNo
  try {
    const detail = await getAdminCampaign(row.campaignNo)
    form.title = detail.title
    form.summary = detail.summary ?? ''
    form.modelId = detail.modelId
    form.ruleJson = detail.ruleJson
    form.registrationEnabled = detail.registrationEnabled
    dialogVisible.value = true
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '活动详情加载失败'))
  }
}

async function save() {
  if (!form.title.trim() || !isJsonObject(form.ruleJson.trim())) {
    ElMessage.warning('请填写活动标题，并确保规则为 JSON 对象')
    return
  }
  saving.value = true
  try {
    const payload = {
      title: form.title.trim(),
      summary: form.summary.trim() || undefined,
      modelId: form.modelId,
      ruleJson: form.ruleJson.trim(),
      registrationEnabled: form.registrationEnabled,
    }
    if (editingNo.value) {
      await updateCampaign(editingNo.value, payload)
      ElMessage.success('活动草稿已更新，并追加新规则版本')
    } else {
      await createCampaign(payload)
      ElMessage.success('活动草稿已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(
      requestError,
      '活动保存失败，请检查规则 JSON 和 automobile:manage 权限',
    ))
  } finally {
    saving.value = false
  }
}

async function publish(row: CampaignView) {
  try {
    await ElMessageBox.confirm(
      `确认发布“${row.title}”？报名开启状态为 ${row.registrationEnabled ? '开启' : '关闭'}。`,
      '发布广汽活动',
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await publishCampaign(row.campaignNo)
    ElMessage.success('活动已发布')
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '活动发布失败'))
  }
}

async function offShelf(row: CampaignView) {
  try {
    await ElMessageBox.confirm(
      '下架后停止新报名，历史报名和规则版本保留。',
      '下架广汽活动',
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await offShelfCampaign(row.campaignNo)
    ElMessage.success('活动已下架')
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '活动下架失败'))
  }
}

async function openRegistrations(row: CampaignView) {
  registrationCampaignNo.value = row.campaignNo
  registrationTitle.value = row.title
  registrationPage.value = 1
  registrationVisible.value = true
  await loadRegistrations()
}

async function loadRegistrations() {
  registrationLoading.value = true
  try {
    const page = await listCampaignRegistrations(
      registrationCampaignNo.value,
      registrationPage.value,
      20,
    )
    registrations.value = page.items
    registrationTotal.value = page.total
  } catch (requestError) {
    registrations.value = []
    registrationTotal.value = 0
    ElMessage.error(apiErrorMessage(requestError, '报名记录加载失败'))
  } finally {
    registrationLoading.value = false
  }
}

onMounted(async () => {
  await loadModels()
  await load()
})
</script>

<template>
  <div class="panel-stack">
    <el-alert
      title="活动规则按版本追加保存；报名仅代表 SUBMITTED 提交事实，不代表资格通过、积分发放、名额占用或预约确认。"
      type="info"
      :closable="false"
    />
    <el-form inline @submit.prevent="filters.page = 1; load()">
      <el-form-item label="关键词">
        <el-input
          v-model="filters.keyword"
          clearable
          placeholder="活动标题或编号"
          style="width: 220px"
        />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="filters.status" clearable placeholder="全部" style="width: 130px">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已下架" value="OFF_SHELF" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="filters.page = 1; load()">
          查询
        </el-button>
        <el-button type="primary" plain :disabled="!canManage" @click="openCreate">
          新建活动
        </el-button>
      </el-form-item>
    </el-form>
    <el-alert v-if="error" :title="error" type="error" :closable="false" />
    <div class="table-wrap">
      <el-table
        v-loading="loading"
        :data="rows"
        style="min-width: 1080px"
        empty-text="暂无广汽活动"
      >
        <el-table-column label="活动" min-width="230">
          <template #default="{ row }">
            <div class="stack-cell">
              <strong>{{ row.title }}</strong>
              <span>{{ row.campaignNo }} · {{ row.summary || '无摘要' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="关联车型" min-width="150">
          <template #default="{ row }">{{ row.modelName || '通用活动' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="campaignStatusType(row.status)" effect="plain">
              {{ campaignStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="currentVersionNo" label="规则版本" width="95" />
        <el-table-column label="报名入口" width="100">
          <template #default="{ row }">
            {{ row.registrationEnabled ? '开启' : '关闭' }}
          </template>
        </el-table-column>
        <el-table-column label="发布时间" width="180">
          <template #default="{ row }">{{ formatUtcDateTime(row.publishedAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="270" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'DRAFT'"
              link
              type="primary"
              :disabled="!canManage"
              @click="openEdit(row)"
            >
              编辑
            </el-button>
            <el-button
              v-if="row.status === 'DRAFT'"
              link
              type="success"
              :disabled="!canManage"
              @click="publish(row)"
            >
              发布
            </el-button>
            <el-button
              v-if="row.status === 'PUBLISHED'"
              link
              type="warning"
              :disabled="!canManage"
              @click="offShelf(row)"
            >
              下架
            </el-button>
            <el-button link type="primary" @click="openRegistrations(row)">
              报名记录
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

    <el-dialog
      v-model="dialogVisible"
      :title="editingNo ? '编辑活动草稿' : '新建活动草稿'"
      width="min(720px, 94vw)"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="活动标题" required>
          <el-input v-model="form.title" maxlength="200" />
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="form.summary" maxlength="500" />
        </el-form-item>
        <el-form-item label="关联车型（可选）">
          <el-select
            v-model="form.modelId"
            clearable
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="model in models"
              :key="model.modelId"
              :label="`${model.brandName} ${model.modelName}`"
              :value="model.modelId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="规则 JSON（对象，版本化保存，不执行未确认规则）" required>
          <el-input
            v-model="form.ruleJson"
            type="textarea"
            :rows="8"
            maxlength="65536"
          />
        </el-form-item>
        <el-form-item label="开放报名">
          <el-switch v-model="form.registrationEnabled" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="!canManage"
          @click="save"
        >
          保存
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="registrationVisible"
      :title="`报名记录 · ${registrationTitle}`"
      width="min(980px, 96vw)"
    >
      <div class="table-wrap">
        <el-table
          v-loading="registrationLoading"
          :data="registrations"
          style="min-width: 980px"
          empty-text="暂无活动报名"
        >
          <el-table-column prop="registrationNo" label="报名编号" min-width="210" />
          <el-table-column prop="campaignVersionNo" label="规则版本" width="90" />
          <el-table-column prop="contactName" label="联系人" width="110" />
          <el-table-column prop="contactMobile" label="手机号" width="135" />
          <el-table-column prop="status" label="状态" width="110" />
          <el-table-column prop="modelName" label="车型" width="140" />
          <el-table-column label="报名数据" min-width="220">
            <template #default="{ row }">
              <span class="long-value">{{ row.registrationDataJson }}</span>
            </template>
          </el-table-column>
          <el-table-column label="时间" width="180">
            <template #default="{ row }">{{ formatUtcDateTime(row.createdAt) }}</template>
          </el-table-column>
        </el-table>
      </div>
      <el-pagination
        v-if="registrationTotal > 20"
        v-model:current-page="registrationPage"
        class="pagination"
        layout="prev, pager, next, total"
        :page-size="20"
        :total="registrationTotal"
        @current-change="loadRegistrations"
      />
    </el-dialog>
  </div>
</template>

<style scoped>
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

.long-value {
  display: -webkit-box;
  overflow: hidden;
  overflow-wrap: anywhere;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}

.pagination {
  justify-content: flex-end;
  margin-top: 14px;
}
</style>
