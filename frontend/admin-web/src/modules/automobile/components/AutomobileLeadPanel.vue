<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  addLeadFollowUp,
  assignLead,
  getLead,
  getReminderConfig,
  listAdminModels,
  listConsultations,
  listLeads,
  listTestDrives,
  updateReminderConfig,
  type ConsultationAdminView,
  type LeadDetailView,
  type LeadSummaryView,
  type ModelSummaryView,
  type ReminderConfigView,
  type TestDriveAdminView,
} from '../automobile-api'
import { assignmentStatusLabel } from '../automobile-model'

const session = useSessionStore()
const canManage = computed(() =>
  hasPermission(session.permissions, 'automobile:manage'),
)
const activeTab = ref('leads')
const error = ref('')
const loading = ref(false)
const models = ref<ModelSummaryView[]>([])

const leadFilters = reactive({
  keyword: '',
  assignmentStatus: '',
  page: 1,
  pageSize: 20,
})
const leads = ref<LeadSummaryView[]>([])
const leadTotal = ref(0)
const detailVisible = ref(false)
const leadDetail = ref<LeadDetailView | null>(null)
const detailLoading = ref(false)

const assignVisible = ref(false)
const assignSaving = ref(false)
const assignForm = reactive({
  leadNo: '',
  assignedUserId: null as number | null,
  reason: '',
})
const followVisible = ref(false)
const followSaving = ref(false)
const followForm = reactive({
  leadNo: '',
  content: '',
  nextFollowUpAt: null as Date | null,
})

const activityFilters = reactive({
  keyword: '',
  modelId: null as number | null,
  page: 1,
  pageSize: 20,
})
const consultations = ref<ConsultationAdminView[]>([])
const consultationTotal = ref(0)
const testDrives = ref<TestDriveAdminView[]>([])
const testDriveTotal = ref(0)
const reminder = ref<ReminderConfigView | null>(null)
const reminderSaving = ref(false)
const reminderForm = reactive({
  enabled: false,
  unfollowedHours: null as number | null,
})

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

async function loadLeads() {
  loading.value = true
  error.value = ''
  try {
    const page = await listLeads({
      keyword: leadFilters.keyword.trim() || undefined,
      assignmentStatus: leadFilters.assignmentStatus || undefined,
      page: leadFilters.page,
      pageSize: leadFilters.pageSize,
    })
    leads.value = page.items
    leadTotal.value = page.total
  } catch (requestError) {
    leads.value = []
    error.value = apiErrorMessage(
      requestError,
      '客户线索加载失败，请检查 automobile:read 权限',
    )
  } finally {
    loading.value = false
  }
}

async function loadConsultations() {
  loading.value = true
  error.value = ''
  try {
    const page = await listConsultations({
      keyword: activityFilters.keyword.trim() || undefined,
      modelId: activityFilters.modelId ?? undefined,
      page: activityFilters.page,
      pageSize: activityFilters.pageSize,
    })
    consultations.value = page.items
    consultationTotal.value = page.total
  } catch (requestError) {
    consultations.value = []
    error.value = apiErrorMessage(requestError, '咨询记录加载失败')
  } finally {
    loading.value = false
  }
}

async function loadTestDrives() {
  loading.value = true
  error.value = ''
  try {
    const page = await listTestDrives({
      keyword: activityFilters.keyword.trim() || undefined,
      modelId: activityFilters.modelId ?? undefined,
      page: activityFilters.page,
      pageSize: activityFilters.pageSize,
    })
    testDrives.value = page.items
    testDriveTotal.value = page.total
  } catch (requestError) {
    testDrives.value = []
    error.value = apiErrorMessage(requestError, '试驾意向加载失败')
  } finally {
    loading.value = false
  }
}

async function loadReminder() {
  loading.value = true
  error.value = ''
  try {
    reminder.value = await getReminderConfig()
    reminderForm.enabled = reminder.value.enabled
    reminderForm.unfollowedHours = reminder.value.unfollowedHours
  } catch (requestError) {
    reminder.value = null
    error.value = apiErrorMessage(requestError, '提醒配置加载失败')
  } finally {
    loading.value = false
  }
}

async function loadCurrentTab() {
  if (activeTab.value === 'leads') await loadLeads()
  else if (activeTab.value === 'consultations') await loadConsultations()
  else if (activeTab.value === 'test-drives') await loadTestDrives()
  else await loadReminder()
}

async function openLead(leadNo: string) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    leadDetail.value = await getLead(leadNo)
  } catch (requestError) {
    leadDetail.value = null
    ElMessage.error(apiErrorMessage(requestError, '线索详情加载失败'))
  } finally {
    detailLoading.value = false
  }
}

function openAssign(row: LeadSummaryView) {
  assignForm.leadNo = row.leadNo
  assignForm.assignedUserId = row.assignedUserId
  assignForm.reason = ''
  assignVisible.value = true
}

async function saveAssign() {
  if (!assignForm.assignedUserId || !assignForm.reason.trim()) {
    ElMessage.warning('请填写被分配用户编号和分配原因')
    return
  }
  assignSaving.value = true
  try {
    await assignLead(assignForm.leadNo, {
      assignedUserId: assignForm.assignedUserId,
      reason: assignForm.reason.trim(),
    })
    ElMessage.success('线索已人工分配')
    assignVisible.value = false
    await loadLeads()
    if (leadDetail.value?.leadNo === assignForm.leadNo) {
      await openLead(assignForm.leadNo)
    }
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(
      requestError,
      '线索分配失败，被分配账号需启用并具备 gac:access',
    ))
  } finally {
    assignSaving.value = false
  }
}

function openFollow(leadNo: string) {
  followForm.leadNo = leadNo
  followForm.content = ''
  followForm.nextFollowUpAt = null
  followVisible.value = true
}

async function saveFollow() {
  if (!followForm.content.trim()) {
    ElMessage.warning('请填写跟进内容')
    return
  }
  followSaving.value = true
  try {
    await addLeadFollowUp(followForm.leadNo, {
      content: followForm.content.trim(),
      nextFollowUpAt: followForm.nextFollowUpAt?.toISOString(),
    })
    ElMessage.success('人工跟进已记录')
    followVisible.value = false
    await loadLeads()
    if (leadDetail.value?.leadNo === followForm.leadNo) {
      await openLead(followForm.leadNo)
    }
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '跟进记录保存失败'))
  } finally {
    followSaving.value = false
  }
}

async function saveReminder() {
  if (reminderForm.enabled && !reminderForm.unfollowedHours) {
    ElMessage.warning('启用提醒前必须填写正整数小时数')
    return
  }
  reminderSaving.value = true
  try {
    reminder.value = await updateReminderConfig({
      enabled: reminderForm.enabled,
      unfollowedHours: reminderForm.enabled
        ? reminderForm.unfollowedHours
        : null,
    })
    ElMessage.success('提醒配置已保存；当前仍不会自动发送提醒')
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '提醒配置保存失败'))
  } finally {
    reminderSaving.value = false
  }
}

watch(activeTab, () => {
  activityFilters.page = 1
  void loadCurrentTab()
})

onMounted(async () => {
  await loadModels()
  await loadLeads()
})
</script>

<template>
  <div class="panel-stack">
    <el-alert
      title="试驾状态固定为 REQUESTED，只表示意向；系统不自动确认预约、不自动分配线索、不自动发送提醒。"
      type="info"
      :closable="false"
    />
    <el-tabs v-model="activeTab">
      <el-tab-pane label="客户线索" name="leads">
        <el-form inline @submit.prevent="leadFilters.page = 1; loadLeads()">
          <el-form-item label="关键词">
            <el-input
              v-model="leadFilters.keyword"
              clearable
              placeholder="姓名、线索号或手机后四位"
              style="width: 230px"
            />
          </el-form-item>
          <el-form-item label="分配状态">
            <el-select
              v-model="leadFilters.assignmentStatus"
              clearable
              placeholder="全部"
              style="width: 140px"
            >
              <el-option label="待分配" value="UNASSIGNED" />
              <el-option label="已分配" value="ASSIGNED" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" @click="loadLeads">
              查询
            </el-button>
          </el-form-item>
        </el-form>
        <el-alert v-if="error" :title="error" type="error" :closable="false" />
        <div class="table-wrap">
          <el-table
            v-loading="loading"
            :data="leads"
            style="min-width: 1080px"
            empty-text="暂无客户线索"
          >
            <el-table-column prop="leadNo" label="线索号" min-width="210" />
            <el-table-column prop="contactName" label="联系人" width="120" />
            <el-table-column label="手机" width="110">
              <template #default="{ row }">****{{ row.mobileLast4 }}</template>
            </el-table-column>
            <el-table-column label="分配" width="130">
              <template #default="{ row }">
                <div class="stack-cell">
                  <el-tag
                    :type="row.assignmentStatus === 'ASSIGNED' ? 'success' : 'warning'"
                    effect="plain"
                  >
                    {{ assignmentStatusLabel(row.assignmentStatus) }}
                  </el-tag>
                  <span v-if="row.assignedUserId">用户 #{{ row.assignedUserId }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="咨询/试驾" width="110">
              <template #default="{ row }">
                {{ row.consultationCount }} / {{ row.testDriveCount }}
              </template>
            </el-table-column>
            <el-table-column label="最近跟进" width="180">
              <template #default="{ row }">
                {{ formatUtcDateTime(row.lastFollowUpAt) }}
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="180">
              <template #default="{ row }">
                {{ formatUtcDateTime(row.createdAt) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="220" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="openLead(row.leadNo)">
                  详情
                </el-button>
                <el-button
                  link
                  type="primary"
                  :disabled="!canManage"
                  @click="openAssign(row)"
                >
                  分配
                </el-button>
                <el-button
                  link
                  type="primary"
                  :disabled="!canManage"
                  @click="openFollow(row.leadNo)"
                >
                  跟进
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
        <el-pagination
          v-if="leadTotal > leadFilters.pageSize"
          v-model:current-page="leadFilters.page"
          class="pagination"
          layout="prev, pager, next, total"
          :page-size="leadFilters.pageSize"
          :total="leadTotal"
          @current-change="loadLeads"
        />
      </el-tab-pane>

      <el-tab-pane label="咨询记录" name="consultations">
        <el-form inline @submit.prevent="activityFilters.page = 1; loadConsultations()">
          <el-form-item label="关键词">
            <el-input
              v-model="activityFilters.keyword"
              clearable
              placeholder="姓名、编号或内容"
              style="width: 210px"
            />
          </el-form-item>
          <el-form-item label="车型">
            <el-select
              v-model="activityFilters.modelId"
              clearable
              filterable
              placeholder="全部车型"
              style="width: 190px"
            >
              <el-option
                v-for="model in models"
                :key="model.modelId"
                :label="`${model.brandName} ${model.modelName}`"
                :value="model.modelId"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" @click="activityFilters.page = 1; loadConsultations()">
              查询
            </el-button>
          </el-form-item>
        </el-form>
        <el-alert v-if="error" :title="error" type="error" :closable="false" />
        <div class="table-wrap">
          <el-table
            v-loading="loading"
            :data="consultations"
            style="min-width: 1050px"
            empty-text="暂无咨询记录"
          >
            <el-table-column prop="consultationNo" label="咨询编号" min-width="210" />
            <el-table-column label="车型" min-width="170">
              <template #default="{ row }">
                {{ row.modelName || '未关联车型' }}
              </template>
            </el-table-column>
            <el-table-column prop="contactName" label="联系人" width="110" />
            <el-table-column prop="contactMobile" label="手机号" width="135" />
            <el-table-column prop="content" label="咨询内容" min-width="240" />
            <el-table-column label="创建时间" width="180">
              <template #default="{ row }">{{ formatUtcDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </div>
        <el-pagination
          v-if="consultationTotal > activityFilters.pageSize"
          v-model:current-page="activityFilters.page"
          class="pagination"
          layout="prev, pager, next, total"
          :page-size="activityFilters.pageSize"
          :total="consultationTotal"
          @current-change="loadConsultations"
        />
      </el-tab-pane>

      <el-tab-pane label="试驾意向" name="test-drives">
        <el-form inline @submit.prevent="activityFilters.page = 1; loadTestDrives()">
          <el-form-item label="关键词">
            <el-input
              v-model="activityFilters.keyword"
              clearable
              placeholder="姓名、编号或时段"
              style="width: 210px"
            />
          </el-form-item>
          <el-form-item label="车型">
            <el-select
              v-model="activityFilters.modelId"
              clearable
              filterable
              placeholder="全部车型"
              style="width: 190px"
            >
              <el-option
                v-for="model in models"
                :key="model.modelId"
                :label="`${model.brandName} ${model.modelName}`"
                :value="model.modelId"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" @click="activityFilters.page = 1; loadTestDrives()">
              查询
            </el-button>
          </el-form-item>
        </el-form>
        <el-alert v-if="error" :title="error" type="error" :closable="false" />
        <div class="table-wrap">
          <el-table
            v-loading="loading"
            :data="testDrives"
            style="min-width: 1120px"
            empty-text="暂无试驾意向"
          >
            <el-table-column prop="testDriveNo" label="意向编号" min-width="210" />
            <el-table-column label="车型" min-width="170">
              <template #default="{ row }">{{ row.brandName }} {{ row.modelName }}</template>
            </el-table-column>
            <el-table-column prop="contactName" label="联系人" width="110" />
            <el-table-column prop="contactMobile" label="手机号" width="135" />
            <el-table-column prop="preferredTimeSlot" label="意向时段" min-width="180" />
            <el-table-column label="状态" width="110">
              <template #default>
                <el-tag type="warning" effect="plain">REQUESTED</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="创建时间" width="180">
              <template #default="{ row }">{{ formatUtcDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </div>
        <el-pagination
          v-if="testDriveTotal > activityFilters.pageSize"
          v-model:current-page="activityFilters.page"
          class="pagination"
          layout="prev, pager, next, total"
          :page-size="activityFilters.pageSize"
          :total="testDriveTotal"
          @current-change="loadTestDrives"
        />
      </el-tab-pane>

      <el-tab-pane label="提醒配置" name="reminder">
        <el-alert
          v-if="reminder"
          :title="`自动派发固定关闭：automaticDispatch=${reminder.automaticDispatch}`"
          type="warning"
          :closable="false"
        />
        <el-form
          v-if="reminder"
          label-position="top"
          class="reminder-form"
          @submit.prevent="saveReminder"
        >
          <el-form-item label="启用未跟进阈值配置">
            <el-switch v-model="reminderForm.enabled" />
          </el-form-item>
          <el-form-item label="未跟进小时数">
            <el-input-number
              v-model="reminderForm.unfollowedHours"
              :min="1"
              :disabled="!reminderForm.enabled"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item>
            <el-button
              type="primary"
              :loading="reminderSaving"
              :disabled="!canManage"
              @click="saveReminder"
            >
              保存配置
            </el-button>
          </el-form-item>
        </el-form>
        <el-empty v-else description="暂无提醒配置" />
      </el-tab-pane>
    </el-tabs>

    <el-dialog v-model="detailVisible" title="客户线索详情" width="min(900px, 94vw)">
      <div v-loading="detailLoading">
        <template v-if="leadDetail">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="线索号">{{ leadDetail.leadNo }}</el-descriptions-item>
            <el-descriptions-item label="联系人">{{ leadDetail.contactName }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ leadDetail.contactMobile }}</el-descriptions-item>
            <el-descriptions-item label="分配用户">
              {{ leadDetail.assignedUserId ? `#${leadDetail.assignedUserId}` : '待分配' }}
            </el-descriptions-item>
            <el-descriptions-item label="分配时间">
              {{ formatUtcDateTime(leadDetail.assignedAt) }}
            </el-descriptions-item>
            <el-descriptions-item label="最近跟进">
              {{ formatUtcDateTime(leadDetail.lastFollowUpAt) }}
            </el-descriptions-item>
          </el-descriptions>
          <h4>咨询记录（{{ leadDetail.consultations.length }}）</h4>
          <el-table :data="leadDetail.consultations" size="small" empty-text="暂无咨询">
            <el-table-column prop="modelName" label="车型" />
            <el-table-column prop="content" label="咨询内容" min-width="220" />
            <el-table-column label="时间" width="180">
              <template #default="{ row }">{{ formatUtcDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
          <h4>试驾意向（{{ leadDetail.testDrives.length }}）</h4>
          <el-table :data="leadDetail.testDrives" size="small" empty-text="暂无试驾意向">
            <el-table-column prop="modelName" label="车型" />
            <el-table-column prop="preferredTimeSlot" label="意向时段" />
            <el-table-column prop="status" label="状态" width="110" />
          </el-table>
          <h4>人工跟进（{{ leadDetail.followUps.length }}）</h4>
          <el-table :data="leadDetail.followUps" size="small" empty-text="暂无跟进">
            <el-table-column prop="content" label="内容" min-width="240" />
            <el-table-column label="下次跟进" width="180">
              <template #default="{ row }">{{ formatUtcDateTime(row.nextFollowUpAt) }}</template>
            </el-table-column>
            <el-table-column label="记录时间" width="180">
              <template #default="{ row }">{{ formatUtcDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </template>
      </div>
      <template #footer>
        <el-button
          v-if="leadDetail"
          :disabled="!canManage"
          @click="openFollow(leadDetail.leadNo)"
        >
          新增人工跟进
        </el-button>
        <el-button @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="assignVisible" title="人工分配线索" width="min(520px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="被分配用户编号" required>
          <el-input-number
            v-model="assignForm.assignedUserId"
            :min="1"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="分配原因" required>
          <el-input
            v-model="assignForm.reason"
            type="textarea"
            :rows="3"
            maxlength="500"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="assignSaving"
          :disabled="!canManage"
          @click="saveAssign"
        >
          确认分配
        </el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="followVisible" title="新增人工跟进" width="min(560px, 92vw)">
      <el-form label-position="top">
        <el-form-item label="跟进内容" required>
          <el-input
            v-model="followForm.content"
            type="textarea"
            :rows="5"
            maxlength="1000"
          />
        </el-form-item>
        <el-form-item label="下次跟进时间">
          <el-date-picker
            v-model="followForm.nextFollowUpAt"
            type="datetime"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="followVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="followSaving"
          :disabled="!canManage"
          @click="saveFollow"
        >
          保存跟进
        </el-button>
      </template>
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
  margin-top: 12px;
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
  margin-top: 14px;
}

.reminder-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 240px));
  gap: 0 16px;
  margin-top: 18px;
}

h4 {
  margin: 20px 0 10px;
}

@media (max-width: 640px) {
  .reminder-form {
    grid-template-columns: 1fr;
  }
}
</style>
