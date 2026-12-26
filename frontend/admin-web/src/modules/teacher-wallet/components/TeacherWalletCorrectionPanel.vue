<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, reactive, ref, watch } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  listWalletCorrections,
  requestWalletCorrection,
  reviewWalletCorrection,
  type WalletCorrection,
} from '../teacher-wallet-api'

const props = defineProps<{
  organizations: Array<{ id: number; organizationName: string }>
}>()

const session = useSessionStore()
const filter = reactive({
  organizationId: null as number | null,
  teacherId: null as number | null,
  status: '',
  limit: 100,
})
const rows = ref<WalletCorrection[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)
const error = ref('')
const form = reactive({
  teacherId: null as number | null,
  direction: 'CREDIT' as 'CREDIT' | 'DEBIT',
  amount: '',
  reason: '',
})

const canRequest = computed(() =>
  hasPermission(session.permissions, 'teacher:wallet:correct:request'),
)
const canApprove = computed(() =>
  hasPermission(session.permissions, 'teacher:wallet:correct:approve'),
)

watch(
  () => props.organizations,
  (organizations) => {
    if (!filter.organizationId && organizations.length) {
      filter.organizationId = organizations[0].id
    }
  },
  { immediate: true },
)

function validAmount() {
  return /^\d+(\.\d{1,2})?$/.test(form.amount.trim())
    && Number(form.amount) > 0
}

async function load() {
  if (!filter.organizationId) {
    ElMessage.warning('请选择或填写组织编号')
    return
  }
  loading.value = true
  error.value = ''
  try {
    rows.value = await listWalletCorrections({
      organizationId: filter.organizationId,
      teacherId: filter.teacherId || undefined,
      status: filter.status || undefined,
      limit: filter.limit,
    })
  } catch (requestError) {
    rows.value = []
    error.value = apiErrorMessage(
      requestError,
      '纠正申请加载失败，请检查组织范围与虚拟币读取权限',
    )
  } finally {
    loading.value = false
  }
}

function openDialog() {
  form.teacherId = filter.teacherId
  form.direction = 'CREDIT'
  form.amount = ''
  form.reason = ''
  dialogVisible.value = true
}

async function submitRequest() {
  if (!form.teacherId || !validAmount() || !form.reason.trim()) {
    ElMessage.warning('请填写教师编号、有效金额和纠正原因')
    return
  }
  saving.value = true
  error.value = ''
  try {
    await requestWalletCorrection({
      teacherId: form.teacherId,
      direction: form.direction,
      amount: form.amount.trim(),
      reason: form.reason.trim(),
    })
    ElMessage.success('纠正申请已提交，等待另一名授权人员审批')
    dialogVisible.value = false
    await load()
  } catch (requestError) {
    error.value = apiErrorMessage(
      requestError,
      '虚拟币纠正申请失败，请检查教师归属、权限和幂等状态',
    )
  } finally {
    saving.value = false
  }
}

async function review(row: WalletCorrection, decision: 'APPROVE' | 'REJECT') {
  try {
    const { value } = await ElMessageBox.prompt(
      decision === 'APPROVE' ? '请输入批准依据' : '请输入拒绝原因',
      decision === 'APPROVE' ? '批准虚拟币纠正' : '拒绝虚拟币纠正',
      {
        inputValidator: (input) =>
          Boolean(input && input.trim()) || '审批原因不能为空',
      },
    )
    await reviewWalletCorrection(row.correctionNo, {
      decision,
      reason: value.trim(),
    })
    ElMessage.success(decision === 'APPROVE' ? '纠正申请已批准' : '纠正申请已拒绝')
    await load()
  } catch (actionError) {
    if (actionError !== 'cancel' && actionError !== 'close') {
      error.value = apiErrorMessage(
        actionError,
        '纠正审批失败，申请人与审批人必须不同',
      )
    }
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-form label-position="top" class="filter-grid">
      <el-form-item label="组织" required>
        <el-select
          v-if="organizations.length"
          v-model="filter.organizationId"
          filterable
        >
          <el-option
            v-for="organization in organizations"
            :key="organization.id"
            :label="`${organization.organizationName}（#${organization.id}）`"
            :value="organization.id"
          />
        </el-select>
        <el-input-number
          v-else
          v-model="filter.organizationId"
          :min="1"
          :controls="false"
          placeholder="组织编号"
        />
      </el-form-item>
      <el-form-item label="教师编号">
        <el-input-number
          v-model="filter.teacherId"
          :min="1"
          :controls="false"
          placeholder="全部教师"
        />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="filter.status" clearable placeholder="全部状态">
          <el-option label="待审批" value="PENDING_REVIEW" />
          <el-option label="已批准" value="APPROVED" />
          <el-option label="已拒绝" value="REJECTED" />
        </el-select>
      </el-form-item>
      <el-form-item label="返回上限">
        <el-input-number
          v-model="filter.limit"
          :min="1"
          :max="200"
          :step="20"
        />
      </el-form-item>
    </el-form>

    <div class="actions">
      <el-button type="primary" :loading="loading" @click="load">
        查询纠正申请
      </el-button>
      <el-button :disabled="!canRequest" @click="openDialog">
        发起纠正
      </el-button>
    </div>

    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <el-table :data="rows" empty-text="暂无人工纠正申请">
      <el-table-column prop="correctionNo" label="纠正编号" min-width="220" />
      <el-table-column prop="teacherId" label="教师" width="90" />
      <el-table-column prop="direction" label="方向" width="100" />
      <el-table-column prop="amount" label="金额" width="110" />
      <el-table-column prop="reason" label="申请原因" min-width="180" />
      <el-table-column prop="status" label="状态" width="140" />
      <el-table-column prop="reviewedBy" label="审批人" width="100" />
      <el-table-column prop="reviewReason" label="审批说明" min-width="180" />
      <el-table-column label="申请时间" min-width="180">
        <template #default="{ row }">
          {{ formatUtcDateTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column
        v-if="canApprove"
        label="操作"
        width="150"
        fixed="right"
      >
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING_REVIEW'">
            <el-button link type="success" @click="review(row, 'APPROVE')">
              批准
            </el-button>
            <el-button link type="danger" @click="review(row, 'REJECT')">
              拒绝
            </el-button>
          </template>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="dialogVisible"
      title="发起虚拟币纠正"
      width="min(560px, calc(100vw - 32px))"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="教师编号" required>
          <el-input-number
            v-model="form.teacherId"
            :min="1"
            :controls="false"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="纠正方向" required>
          <el-radio-group v-model="form.direction">
            <el-radio-button value="CREDIT">增加余额</el-radio-button>
            <el-radio-button value="DEBIT">扣减余额</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="纠正金额" required>
          <el-input v-model="form.amount" inputmode="decimal" placeholder="0.00" />
        </el-form-item>
        <el-form-item label="纠正原因" required>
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
        <el-button type="primary" :loading="saving" @click="submitRequest">
          提交申请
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

.filter-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 0 16px;
}

.filter-grid :deep(.el-select),
.filter-grid :deep(.el-input-number) {
  width: 100%;
}

.actions {
  display: flex;
  gap: 12px;
}
</style>
