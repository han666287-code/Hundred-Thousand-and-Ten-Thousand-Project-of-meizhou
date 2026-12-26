<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { listVillages } from '../../../services/administration-api'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  createAnnouncement,
  getChannelStatus,
  listAnnouncements,
  listDeliveries,
  offShelfAnnouncement,
  publishAnnouncement,
  retryDelivery,
  updateAnnouncement,
  type AnnouncementInput,
  type AnnouncementPublisher,
  type AnnouncementStatus,
  type AnnouncementTarget,
  type AnnouncementView,
  type ChannelStatus,
  type DeliveryView,
} from '../messages-api'

const session = useSessionStore()
const activeTab = ref('announcements')
const announcements = ref<AnnouncementView[]>([])
const announcementTotal = ref(0)
const announcementPage = ref(1)
const announcementLoading = ref(false)
const announcementError = ref('')
const deliveries = ref<DeliveryView[]>([])
const deliveryTotal = ref(0)
const deliveryPage = ref(1)
const deliveryStatus = ref('')
const deliveryLoading = ref(false)
const deliveryError = ref('')
const channelStatus = ref<ChannelStatus | null>(null)
const villages = ref<Array<{ id: number; villageName: string }>>([])
const dialogVisible = ref(false)
const editingNo = ref<string | null>(null)
const saving = ref(false)
const form = reactive({
  title: '',
  summary: '',
  content: '',
  publisherType: 'PLATFORM' as AnnouncementPublisher,
  targetScope: 'PLATFORM' as AnnouncementTarget,
  targetVillageId: null as number | null,
})

const publisherOptions = computed(() => {
  const options: Array<{ value: AnnouncementPublisher; label: string }> = []
  if (hasPermission(session.permissions, 'announcement:publisher:platform')) {
    options.push({ value: 'PLATFORM', label: '平台' })
  }
  if (hasPermission(session.permissions, 'announcement:publisher:village')) {
    options.push({ value: 'VILLAGE', label: '本村' })
  }
  if (hasPermission(session.permissions, 'announcement:publisher:automobile')) {
    options.push({ value: 'AUTOMOBILE', label: '广汽' })
  }
  return options
})
const canManage = computed(() => publisherOptions.value.length > 0)
const canSupervise = computed(() =>
  hasPermission(session.permissions, 'announcement:supervise'),
)
const canReadDeliveries = computed(() =>
  hasPermission(session.permissions, 'message:admin:read'),
)
const canRetryDelivery = computed(() =>
  hasPermission(session.permissions, 'message:admin:delivery:retry'),
)
const dialogTitle = computed(() =>
  editingNo.value ? '编辑公告草稿' : '新建公告',
)
const selectedPublisher = computed(() =>
  publisherOptions.value.find((item) => item.value === form.publisherType),
)

async function loadAnnouncements() {
  announcementLoading.value = true
  announcementError.value = ''
  try {
    const page = await listAnnouncements({
      page: announcementPage.value,
      pageSize: 20,
    })
    announcements.value = page.items
    announcementTotal.value = page.total
  } catch (requestError) {
    announcements.value = []
    announcementError.value = apiErrorMessage(
      requestError,
      '公告加载失败，请检查 announcement:read 权限',
    )
  } finally {
    announcementLoading.value = false
  }
}

async function loadDeliveries() {
  if (!canReadDeliveries.value) {
    return
  }
  deliveryLoading.value = true
  deliveryError.value = ''
  try {
    const [page, status] = await Promise.all([
      listDeliveries({
        status: deliveryStatus.value || undefined,
        page: deliveryPage.value,
        pageSize: 20,
      }),
      getChannelStatus(),
    ])
    deliveries.value = page.items
    deliveryTotal.value = page.total
    channelStatus.value = status
  } catch (requestError) {
    deliveries.value = []
    channelStatus.value = null
    deliveryError.value = apiErrorMessage(
      requestError,
      '订阅消息投递记录加载失败',
    )
  } finally {
    deliveryLoading.value = false
  }
}

async function loadVillages() {
  if (!hasPermission(session.permissions, 'village:read')) {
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

function resetForm() {
  form.title = ''
  form.summary = ''
  form.content = ''
  form.publisherType = publisherOptions.value[0]?.value ?? 'PLATFORM'
  applyPublisherDefaults()
}

function applyPublisherDefaults() {
  if (form.publisherType === 'PLATFORM') {
    form.targetScope = 'PLATFORM'
    form.targetVillageId = null
    return
  }
  if (form.publisherType === 'VILLAGE') {
    form.targetScope = 'VILLAGE'
    form.targetVillageId = villages.value.some(
      (village) => village.id === session.activeVillageId,
    )
      ? session.activeVillageId
      : villages.value[0]?.id ?? null
    return
  }
  form.targetScope = 'AUTOMOBILE'
  form.targetVillageId = null
}

function onPublisherChange() {
  applyPublisherDefaults()
}

function openCreate() {
  editingNo.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: AnnouncementView) {
  editingNo.value = row.announcementNo
  form.title = row.title
  form.summary = row.summary ?? ''
  form.content = row.content
  form.publisherType = row.publisherType
  form.targetScope = row.targetScope
  form.targetVillageId = row.targetVillageId
  dialogVisible.value = true
}

function toInput(): AnnouncementInput {
  return {
    title: form.title.trim(),
    summary: form.summary.trim() || undefined,
    content: form.content.trim(),
    publisherType: form.publisherType,
    targetScope: form.targetScope,
    targetVillageId: form.targetScope === 'VILLAGE'
      ? form.targetVillageId ?? undefined
      : undefined,
  }
}

async function save() {
  if (!form.title.trim() || !form.content.trim()) {
    ElMessage.warning('请填写公告标题和正文')
    return
  }
  if (form.targetScope === 'VILLAGE' && !form.targetVillageId) {
    ElMessage.warning('请选择目标村庄')
    return
  }
  saving.value = true
  try {
    if (editingNo.value) {
      await updateAnnouncement(editingNo.value, toInput())
      ElMessage.success('公告草稿已更新')
    } else {
      await createAnnouncement(toInput())
      ElMessage.success('公告草稿已创建')
    }
    dialogVisible.value = false
    await loadAnnouncements()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(
      requestError,
      '公告保存失败，请检查发布主体、目标范围和权限',
    ))
  } finally {
    saving.value = false
  }
}

async function publish(row: AnnouncementView) {
  try {
    await ElMessageBox.confirm(
      `发布“${row.title}”后内容不可修改，确认发布？`,
      '发布公告',
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await publishAnnouncement(row.announcementNo)
    ElMessage.success('公告已发布')
    await loadAnnouncements()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '公告发布失败'))
  }
}

async function offShelf(row: AnnouncementView) {
  let reason = ''
  try {
    const result = await ElMessageBox.prompt(
      `下架“${row.title}”的原因`,
      '下架公告',
      {
        inputPattern: /\S+/,
        inputErrorMessage: '请填写下架原因',
      },
    )
    reason = result.value.trim()
  } catch {
    return
  }
  try {
    await offShelfAnnouncement(row.announcementNo, reason)
    ElMessage.success('公告已下架')
    await loadAnnouncements()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '公告下架失败'))
  }
}

async function retry(row: DeliveryView) {
  try {
    await ElMessageBox.confirm(
      `确认重试投递 ${row.deliveryNo}？`,
      '重试订阅消息',
      { type: 'warning' },
    )
  } catch {
    return
  }
  try {
    await retryDelivery(row.deliveryNo)
    ElMessage.success('已重新进入投递队列')
    await loadDeliveries()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '投递重试失败'))
  }
}

function statusLabel(status: AnnouncementStatus) {
  if (status === 'PUBLISHED') return '已发布'
  if (status === 'OFF_SHELF') return '已下架'
  return '草稿'
}

function statusType(status: AnnouncementStatus) {
  if (status === 'PUBLISHED') return 'success'
  if (status === 'OFF_SHELF') return 'info'
  return 'warning'
}

function publisherLabel(value: AnnouncementPublisher) {
  if (value === 'PLATFORM') return '平台'
  if (value === 'VILLAGE') return '村级'
  return '广汽'
}

function deliveryStatusLabel(status: string) {
  if (status === 'SENT') return '已发送'
  if (status === 'RETRY_WAIT') return '等待重试'
  if (status === 'PENDING') return '待发送'
  return '失败'
}

function deliveryStatusType(status: string) {
  if (status === 'SENT') return 'success'
  if (status === 'FAILED') return 'danger'
  return 'warning'
}

function canOffShelf(row: AnnouncementView) {
  if (row.status !== 'PUBLISHED') {
    return false
  }
  if (canSupervise.value) {
    return true
  }
  const permission = row.publisherType === 'PLATFORM'
    ? 'announcement:publisher:platform'
    : row.publisherType === 'VILLAGE'
      ? 'announcement:publisher:village'
      : 'announcement:publisher:automobile'
  return hasPermission(session.permissions, permission)
}

function canEdit(row: AnnouncementView) {
  return row.status === 'DRAFT'
    && publisherOptions.value.some(
      (option) => option.value === row.publisherType,
    )
}

onMounted(async () => {
  await loadVillages()
  await loadAnnouncements()
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="page-header">
        <strong>消息与公告</strong>
        <el-button @click="activeTab === 'announcements'
          ? loadAnnouncements()
          : loadDeliveries()">
          刷新
        </el-button>
      </div>
    </template>

    <el-tabs v-model="activeTab" @tab-change="loadDeliveries">
      <el-tab-pane label="公告管理" name="announcements">
        <div class="toolbar">
          <div class="toolbar-note">公告发布后不可修改，只能监督下架并保留记录。</div>
          <el-button type="primary" :disabled="!canManage" @click="openCreate">
            新建公告
          </el-button>
        </div>
        <el-alert
          v-if="announcementError"
          :title="announcementError"
          type="error"
          :closable="false"
        />
        <div class="table-wrap">
          <el-table
            v-loading="announcementLoading"
            :data="announcements"
            style="min-width: 960px"
            empty-text="暂无公告"
          >
            <el-table-column label="公告" min-width="230">
              <template #default="{ row }">
                <div class="stack-cell">
                  <strong>{{ row.title }}</strong>
                  <span>{{ row.summary || '无摘要' }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="发布主体" width="150">
              <template #default="{ row }">
                <div class="stack-cell">
                  <span>{{ publisherLabel(row.publisherType) }}</span>
                  <span>{{ row.publisherName }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="范围" width="140">
              <template #default="{ row }">
                {{ row.targetScope === 'PLATFORM'
                  ? '全平台'
                  : row.targetScope === 'VILLAGE'
                    ? `${row.targetVillageName ?? '目标村'}（#${row.targetVillageId}）`
                    : '广汽业务' }}
              </template>
            </el-table-column>
            <el-table-column label="状态" width="96">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)" effect="plain">
                  {{ statusLabel(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="时间" width="176">
              <template #default="{ row }">
                {{
                  formatUtcDateTime(
                    row.status === 'DRAFT' ? row.updatedAt : row.publishedAt,
                  )
                }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="170" fixed="right">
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
                  v-if="row.status === 'DRAFT' && canEdit(row)"
                  link
                  type="success"
                  @click="publish(row)"
                >
                  发布
                </el-button>
                <el-button
                  v-if="canOffShelf(row)"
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
          v-if="announcementTotal > 20"
          v-model:current-page="announcementPage"
          class="pagination"
          layout="prev, pager, next, total"
          :page-size="20"
          :total="announcementTotal"
          @current-change="loadAnnouncements"
        />
      </el-tab-pane>

      <el-tab-pane
        v-if="canReadDeliveries"
        label="订阅投递"
        name="deliveries"
      >
        <el-alert
          v-if="channelStatus"
          :title="`渠道 ${channelStatus.provider} · ${channelStatus.status}`"
          :description="channelStatus.message"
          :type="channelStatus.provider === 'disabled' ? 'info' : 'warning'"
          :closable="false"
        />
        <el-alert
          v-if="deliveryError"
          class="section-gap"
          :title="deliveryError"
          type="error"
          :closable="false"
        />
        <div class="filter-row section-gap">
          <el-select
            v-model="deliveryStatus"
            clearable
            placeholder="全部状态"
            @change="deliveryPage = 1; loadDeliveries()"
          >
            <el-option label="待发送" value="PENDING" />
            <el-option label="等待重试" value="RETRY_WAIT" />
            <el-option label="已发送" value="SENT" />
            <el-option label="失败" value="FAILED" />
          </el-select>
        </div>
        <div class="table-wrap">
          <el-table
            v-loading="deliveryLoading"
            :data="deliveries"
            style="min-width: 1100px"
            empty-text="暂无订阅投递记录"
          >
            <el-table-column prop="messageTitle" label="消息" min-width="180" />
            <el-table-column label="业务事实" min-width="180">
              <template #default="{ row }">
                {{ row.businessType }} / {{ row.businessNo }}
              </template>
            </el-table-column>
            <el-table-column prop="templateCode" label="模板编码" min-width="160" />
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="deliveryStatusType(row.status)" effect="plain">
                  {{ deliveryStatusLabel(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="尝试" width="90">
              <template #default="{ row }">
                {{ row.attemptCount }} / {{ row.maxAttempts }}
              </template>
            </el-table-column>
            <el-table-column label="失败原因" min-width="240">
              <template #default="{ row }">
                <div class="stack-cell">
                  <strong>{{ row.lastErrorCode || '-' }}</strong>
                  <span>{{ row.lastError || '-' }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="更新时间" width="176">
              <template #default="{ row }">
                {{ formatUtcDateTime(row.updatedAt) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 'FAILED' && canRetryDelivery"
                  link
                  type="primary"
                  @click="retry(row)"
                >
                  重试
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-pagination
          v-if="deliveryTotal > 20"
          v-model:current-page="deliveryPage"
          class="pagination"
          layout="prev, pager, next, total"
          :page-size="20"
          :total="deliveryTotal"
          @current-change="loadDeliveries"
        />
      </el-tab-pane>
    </el-tabs>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="min(720px, 92vw)"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="发布主体" required>
          <el-radio-group
            v-model="form.publisherType"
            :disabled="!!editingNo"
            @change="onPublisherChange"
          >
            <el-radio-button
              v-for="option in publisherOptions"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item
          v-if="form.publisherType === 'PLATFORM'"
          label="公告范围"
          required
        >
          <el-radio-group v-model="form.targetScope">
            <el-radio-button value="PLATFORM">全平台</el-radio-button>
            <el-radio-button value="VILLAGE">指定村庄</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item
          v-if="form.targetScope === 'VILLAGE'"
          label="目标村庄"
          required
        >
          <el-select
            v-model="form.targetVillageId"
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="village in villages"
              :key="village.id"
              :label="`${village.villageName}（#${village.id}）`"
              :value="village.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="标题" required>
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
        <el-form-item label="正文" required>
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="8"
            maxlength="100000"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="!selectedPublisher"
          @click="save"
        >
          保存草稿
        </el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.page-header,
.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.toolbar-note {
  color: #909399;
  font-size: 13px;
}

.section-gap {
  margin-top: 16px;
}

.filter-row {
  display: flex;
  justify-content: flex-end;
}

.table-wrap {
  width: 100%;
  margin-top: 16px;
  overflow-x: auto;
}

.stack-cell {
  display: grid;
  gap: 4px;
}

.stack-cell span {
  color: #909399;
  font-size: 12px;
  overflow-wrap: anywhere;
}

.pagination {
  justify-content: flex-end;
  margin-top: 16px;
}

@media (max-width: 640px) {
  .page-header,
  .toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

  .toolbar .el-button {
    width: 100%;
  }
}
</style>
