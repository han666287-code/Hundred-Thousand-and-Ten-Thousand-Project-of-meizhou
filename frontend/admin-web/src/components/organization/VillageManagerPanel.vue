<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, reactive, ref, watch } from 'vue'
import {
  assignVillageManager,
  listVillageManagers,
  replaceVillageManager,
  revokeVillageManager,
  searchUsers,
  type ManagerAssignPayload,
  type UserOption,
  type VillageManagerAssignment,
} from '../../services/administration-api'
import { useSessionStore } from '../../stores/session'

const props = defineProps<{
  villageId: number
  villageName: string
}>()

const session = useSessionStore()
const assignments = ref<VillageManagerAssignment[]>([])
const users = ref<UserOption[]>([])
const loading = ref(false)
const saving = ref(false)
const userDirectoryError = ref(false)
const dialogVisible = ref(false)
const dialogMode = ref<'assign' | 'replace'>('assign')
const replacingAssignmentNo = ref('')
const form = reactive({
  userId: null as number | null,
  effectiveFrom: null as string | null,
  effectiveTo: null as string | null,
  reason: '',
})

const canManage = computed(() =>
  session.permissions.includes('village:manager:manage'),
)

const effectiveFromDate = computed<Date | null>({
  get: () => parseUtc(form.effectiveFrom),
  set: (value) => {
    form.effectiveFrom = value ? toUtc(value) : null
  },
})

const effectiveToDate = computed<Date | null>({
  get: () => parseUtc(form.effectiveTo),
  set: (value) => {
    form.effectiveTo = value ? toUtc(value) : null
  },
})

watch(
  () => props.villageId,
  () => {
    void loadAssignments()
    void loadUsers()
  },
  { immediate: true },
)

async function loadAssignments() {
  loading.value = true
  try {
    assignments.value = await listVillageManagers(props.villageId)
  } catch {
    assignments.value = []
    ElMessage.error('负责人授权记录加载失败')
  } finally {
    loading.value = false
  }
}

async function loadUsers(keyword = '') {
  try {
    users.value = await searchUsers(keyword)
    userDirectoryError.value = false
  } catch {
    userDirectoryError.value = true
  }
}

function openAssign() {
  dialogMode.value = 'assign'
  replacingAssignmentNo.value = ''
  resetForm()
  dialogVisible.value = true
  void loadUsers()
}

function openReplace(row: VillageManagerAssignment) {
  dialogMode.value = 'replace'
  replacingAssignmentNo.value = row.assignmentNo
  resetForm()
  dialogVisible.value = true
  void loadUsers()
}

function resetForm() {
  form.userId = null
  form.effectiveFrom = null
  form.effectiveTo = null
  form.reason = ''
}

async function submit() {
  if (!form.userId) {
    ElMessage.warning('请选择负责人用户')
    return
  }
  if (!form.reason.trim()) {
    ElMessage.warning('请填写变更原因')
    return
  }
  const payload: ManagerAssignPayload = {
    userId: form.userId,
    effectiveFrom: form.effectiveFrom,
    effectiveTo: form.effectiveTo,
    reason: form.reason.trim(),
  }
  saving.value = true
  try {
    if (dialogMode.value === 'replace') {
      await replaceVillageManager(replacingAssignmentNo.value, payload)
      ElMessage.success('负责人已替换，原授权已终止')
    } else {
      await assignVillageManager(props.villageId, payload)
      ElMessage.success('负责人已任命')
    }
    dialogVisible.value = false
    await loadAssignments()
  } catch {
    ElMessage.error('负责人授权保存失败，请检查用户状态、授权周期或权限')
  } finally {
    saving.value = false
  }
}

async function revoke(row: VillageManagerAssignment) {
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入撤销原因',
      '撤销负责人授权',
      {
        confirmButtonText: '确认撤销',
        cancelButtonText: '取消',
        inputValidator: (input) =>
          Boolean(input && input.trim()) || '撤销原因不能为空',
      },
    )
    await revokeVillageManager(row.assignmentNo, value.trim())
    ElMessage.success('负责人授权已撤销')
    await loadAssignments()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('负责人授权撤销失败')
    }
  }
}

function statusLabel(status: VillageManagerAssignment['status']) {
  return {
    ACTIVE: '有效',
    REPLACED: '已替换',
    REVOKED: '已撤销',
  }[status]
}

function statusType(status: VillageManagerAssignment['status']) {
  if (status === 'ACTIVE') return 'success'
  if (status === 'REPLACED') return 'warning'
  return 'info'
}

function userLabel(userId: number) {
  const user = users.value.find((item) => item.id === userId)
  return user
    ? `${user.nickname}（${user.userNo}）`
    : `用户 #${userId}`
}

function formatTime(value: string | null) {
  const date = parseUtc(value)
  return date
    ? date.toLocaleString('zh-CN', { hour12: false })
    : '长期有效'
}

function parseUtc(value: string | null) {
  if (!value) return null
  const normalized = value.endsWith('Z') ? value : `${value}Z`
  const date = new Date(normalized)
  return Number.isNaN(date.getTime()) ? null : date
}

function toUtc(value: Date) {
  return value.toISOString().slice(0, 19)
}
</script>

<template>
  <el-card v-loading="loading">
    <template #header>
      <div class="panel-header">
        <div>
          <strong>{{ villageName }}</strong>
          <span class="village-id">村庄编号 {{ villageId }}</span>
        </div>
        <div class="panel-actions">
          <el-button @click="loadAssignments">刷新</el-button>
          <el-button
            v-if="canManage"
            type="primary"
            data-testid="assign-manager-button"
            @click="openAssign"
          >
            任命负责人
          </el-button>
        </div>
      </div>
    </template>

    <el-table
      :data="assignments"
      empty-text="当前村庄暂无负责人授权记录"
    >
      <el-table-column prop="assignmentNo" label="授权编号" min-width="250" />
      <el-table-column label="负责人" min-width="190">
        <template #default="{ row }">{{ userLabel(row.userId) }}</template>
      </el-table-column>
      <el-table-column prop="roleCode" label="角色" width="160" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" effect="plain">
            {{ statusLabel(row.status) }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="生效时间" width="180">
        <template #default="{ row }">{{ formatTime(row.effectiveFrom) }}</template>
      </el-table-column>
      <el-table-column label="失效时间" width="180">
        <template #default="{ row }">{{ formatTime(row.effectiveTo) }}</template>
      </el-table-column>
      <el-table-column prop="changeReason" label="变更原因" min-width="180" />
      <el-table-column
        v-if="canManage"
        label="操作"
        width="150"
        fixed="right"
      >
        <template #default="{ row }">
          <template v-if="row.status === 'ACTIVE'">
            <el-button link type="primary" @click="openReplace(row)">
              替换
            </el-button>
            <el-button link type="danger" @click="revoke(row)">
              撤销
            </el-button>
          </template>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'replace' ? '替换负责人' : '任命负责人'"
      width="min(620px, calc(100vw - 32px))"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="负责人用户" required>
          <el-select
            v-model="form.userId"
            filterable
            remote
            :remote-method="loadUsers"
            :loading="loading"
            placeholder="搜索用户编号或昵称"
            style="width: 100%"
          >
            <el-option
              v-for="user in users"
              :key="user.id"
              :label="`${user.nickname}（${user.userNo}）`"
              :value="user.id"
            />
          </el-select>
          <el-input-number
            v-if="userDirectoryError"
            v-model="form.userId"
            class="manual-user"
            :min="1"
            :controls="false"
            placeholder="请输入用户编号"
          />
        </el-form-item>
        <div class="period-grid">
          <el-form-item label="生效时间">
            <el-date-picker
              v-model="effectiveFromDate"
              type="datetime"
              placeholder="立即生效"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="失效时间">
            <el-date-picker
              v-model="effectiveToDate"
              type="datetime"
              placeholder="长期有效"
              style="width: 100%"
            />
          </el-form-item>
        </div>
        <el-form-item label="变更原因" required>
          <el-input
            v-model="form.reason"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="saving"
          data-testid="save-manager-button"
          @click="submit"
        >
          {{ dialogMode === 'replace' ? '确认替换' : '确认任命' }}
        </el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.panel-header,
.panel-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.village-id {
  margin-left: 12px;
  color: #909399;
  font-size: 13px;
}

.period-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

.manual-user {
  width: 100%;
  margin-top: 8px;
}

@media (max-width: 640px) {
  .panel-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .period-grid {
    grid-template-columns: 1fr;
  }
}
</style>
