<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  createGovernmentColumn,
  listGovernmentColumns,
  updateGovernmentColumn,
  type GovernmentAccessType,
  type GovernmentColumn,
  type GovernmentColumnInput,
  type GovernmentColumnStatus,
} from '../government-api'

const session = useSessionStore()
const rows = ref<GovernmentColumn[]>([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const dialogVisible = ref(false)
const editingColumnNo = ref<string | null>(null)
const form = reactive({
  title: '',
  summary: '',
  accessType: 'INFORMATION' as GovernmentAccessType,
  information: '',
  externalUrl: '',
  jumpNotice: '',
  sourceName: '',
  responsibleSubject: '',
  status: 'DISABLED' as GovernmentColumnStatus,
  sortOrder: 0,
})

const canManage = computed(() =>
  hasPermission(session.permissions, 'government:manage'),
)
const dialogTitle = computed(() =>
  editingColumnNo.value ? '编辑政务栏目' : '新建政务栏目',
)
const isExternal = computed(() => form.accessType === 'EXTERNAL_REDIRECT')

async function load() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await listGovernmentColumns()
  } catch (requestError) {
    rows.value = []
    error.value = apiErrorMessage(
      requestError,
      '政务栏目加载失败，请检查 government:read 权限',
    )
  } finally {
    loading.value = false
  }
}

function resetForm() {
  form.title = ''
  form.summary = ''
  form.accessType = 'INFORMATION'
  form.information = ''
  form.externalUrl = ''
  form.jumpNotice = ''
  form.sourceName = ''
  form.responsibleSubject = ''
  form.status = 'DISABLED'
  form.sortOrder = 0
}

function openCreate() {
  editingColumnNo.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: GovernmentColumn) {
  editingColumnNo.value = row.columnNo
  form.title = row.title
  form.summary = row.summary ?? ''
  form.accessType = row.accessType
  form.information = row.information ?? ''
  form.externalUrl = row.externalUrl ?? ''
  form.jumpNotice = row.jumpNotice ?? ''
  form.sourceName = row.sourceName
  form.responsibleSubject = row.responsibleSubject
  form.status = row.status
  form.sortOrder = row.sortOrder
  dialogVisible.value = true
}

function onAccessTypeChange() {
  if (form.accessType === 'INFORMATION') {
    form.externalUrl = ''
    form.jumpNotice = ''
  } else {
    form.information = ''
  }
}

function validateForm(): boolean {
  if (!form.title.trim()) {
    ElMessage.warning('请填写栏目标题')
    return false
  }
  if (!form.sourceName.trim() || !form.responsibleSubject.trim()) {
    ElMessage.warning('来源名称和责任主体不能为空')
    return false
  }
  if (form.accessType === 'INFORMATION' && !form.information.trim()) {
    ElMessage.warning('信息展示栏目必须填写正文')
    return false
  }
  if (form.accessType === 'EXTERNAL_REDIRECT') {
    if (!/^https?:\/\//i.test(form.externalUrl.trim())) {
      ElMessage.warning('外部地址必须以 http:// 或 https:// 开头')
      return false
    }
    if (!form.jumpNotice.trim()) {
      ElMessage.warning('外部跳转栏目必须填写跳转提示')
      return false
    }
  }
  return true
}

function toInput(status = form.status): GovernmentColumnInput {
  return {
    title: form.title.trim(),
    summary: form.summary.trim() || undefined,
    accessType: form.accessType,
    information: form.accessType === 'INFORMATION'
      ? form.information.trim()
      : undefined,
    externalUrl: form.accessType === 'EXTERNAL_REDIRECT'
      ? form.externalUrl.trim()
      : undefined,
    jumpNotice: form.accessType === 'EXTERNAL_REDIRECT'
      ? form.jumpNotice.trim()
      : undefined,
    sourceName: form.sourceName.trim(),
    responsibleSubject: form.responsibleSubject.trim(),
    status,
    sortOrder: form.sortOrder,
  }
}

async function save() {
  if (!canManage.value || !validateForm()) {
    return
  }
  saving.value = true
  try {
    if (editingColumnNo.value) {
      await updateGovernmentColumn(editingColumnNo.value, toInput())
      ElMessage.success('栏目已更新')
    } else {
      await createGovernmentColumn(toInput())
      ElMessage.success('栏目已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(
      requestError,
      '政务栏目保存失败，请检查 government:manage 权限和字段',
    ))
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row: GovernmentColumn) {
  if (!canManage.value) {
    return
  }
  const nextStatus: GovernmentColumnStatus =
    row.status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  const action = nextStatus === 'ENABLED' ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(
      `确认${action}“${row.title}”？`,
      `${action}政务栏目`,
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await updateGovernmentColumn(row.columnNo, {
      title: row.title,
      summary: row.summary ?? undefined,
      accessType: row.accessType,
      information: row.information ?? undefined,
      externalUrl: row.externalUrl ?? undefined,
      jumpNotice: row.jumpNotice ?? undefined,
      sourceName: row.sourceName,
      responsibleSubject: row.responsibleSubject,
      status: nextStatus,
      sortOrder: row.sortOrder,
    })
    ElMessage.success(`栏目已${action}`)
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, `栏目${action}失败`))
  }
}

function accessTypeLabel(value: GovernmentAccessType) {
  return value === 'INFORMATION' ? '信息展示' : '外部跳转'
}

function effectiveContent(row: GovernmentColumn) {
  return row.accessType === 'INFORMATION'
    ? row.information ?? ''
    : row.externalUrl ?? ''
}

onMounted(load)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>
      <div class="page-header">
        <div>
          <strong>政务栏目配置</strong>
          <span class="count-label">{{ rows.length }} 项</span>
        </div>
        <div class="actions">
          <el-button @click="load">刷新</el-button>
          <el-button
            type="primary"
            :disabled="!canManage"
            @click="openCreate"
          >
            新建栏目
          </el-button>
        </div>
      </div>
    </template>

    <el-alert
      title="平台仅配置政务公开信息或外部入口，不提供平台内在线办理。"
      type="warning"
      :closable="false"
    />
    <el-alert
      v-if="error"
      class="section-gap"
      :title="error"
      type="error"
      :closable="false"
    />

    <div class="table-wrap section-gap">
      <el-table
        :data="rows"
        style="min-width: 1080px"
        empty-text="暂无政务栏目，项目方确认栏目内容后再配置"
      >
        <el-table-column prop="sortOrder" label="排序" width="76" />
        <el-table-column label="栏目" min-width="190">
          <template #default="{ row }">
            <div class="title-cell">
              <strong>{{ row.title }}</strong>
              <span>{{ row.summary || '无摘要' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="类型" width="112">
          <template #default="{ row }">
            <el-tag
              :type="row.accessType === 'INFORMATION' ? 'info' : 'warning'"
              effect="plain"
            >
              {{ accessTypeLabel(row.accessType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="来源与主体" min-width="220">
          <template #default="{ row }">
            <div class="stack-cell">
              <span>{{ row.sourceName }}</span>
              <span>{{ row.responsibleSubject }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="内容/地址" min-width="250">
          <template #default="{ row }">
            <span class="long-value">{{ effectiveContent(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="94">
          <template #default="{ row }">
            <el-tag
              :type="row.status === 'ENABLED' ? 'success' : 'info'"
              effect="plain"
            >
              {{ row.status === 'ENABLED' ? '已启用' : '已停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="178">
          <template #default="{ row }">
            {{ formatUtcDateTime(row.updatedAt) }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              :disabled="!canManage"
              @click="openEdit(row)"
            >
              编辑
            </el-button>
            <el-button
              link
              :type="row.status === 'ENABLED' ? 'warning' : 'success'"
              :disabled="!canManage"
              @click="toggleStatus(row)"
            >
              {{ row.status === 'ENABLED' ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="min(680px, 92vw)"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="栏目标题" required>
          <el-input v-model="form.title" maxlength="200" />
        </el-form-item>
        <el-form-item label="摘要">
          <el-input
            v-model="form.summary"
            type="textarea"
            :rows="2"
            maxlength="1000"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="栏目类型" required>
          <el-radio-group
            v-model="form.accessType"
            @change="onAccessTypeChange"
          >
            <el-radio-button value="INFORMATION">信息展示</el-radio-button>
            <el-radio-button value="EXTERNAL_REDIRECT">
              外部跳转
            </el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="!isExternal" label="政务信息正文" required>
          <el-input
            v-model="form.information"
            type="textarea"
            :rows="7"
            maxlength="100000"
          />
        </el-form-item>
        <template v-else>
          <el-form-item label="外部平台地址" required>
            <el-input
              v-model="form.externalUrl"
              placeholder="https://"
              maxlength="1000"
            />
          </el-form-item>
          <el-form-item label="跳转提示" required>
            <el-input
              v-model="form.jumpNotice"
              type="textarea"
              :rows="3"
              maxlength="1000"
              show-word-limit
            />
          </el-form-item>
        </template>
        <div class="form-grid">
          <el-form-item label="来源名称" required>
            <el-input v-model="form.sourceName" maxlength="200" />
          </el-form-item>
          <el-form-item label="责任主体" required>
            <el-input v-model="form.responsibleSubject" maxlength="200" />
          </el-form-item>
        </div>
        <div class="form-grid">
          <el-form-item label="排序">
            <el-input-number
              v-model="form.sortOrder"
              :min="-10000"
              :max="10000"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="form.status">
              <el-radio-button value="DISABLED">停用</el-radio-button>
              <el-radio-button value="ENABLED">启用</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </div>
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
  </el-card>
</template>

<style scoped>
.page-header,
.actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.count-label {
  margin-left: 10px;
  color: #909399;
  font-size: 13px;
}

.section-gap {
  margin-top: 16px;
}

.table-wrap {
  width: 100%;
  overflow-x: auto;
}

.title-cell,
.stack-cell {
  display: grid;
  gap: 4px;
}

.title-cell span,
.stack-cell span:last-child {
  color: #909399;
  font-size: 12px;
}

.long-value {
  display: -webkit-box;
  overflow: hidden;
  overflow-wrap: anywhere;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

@media (max-width: 640px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .actions {
    width: 100%;
  }

  .actions .el-button {
    flex: 1;
  }

  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
