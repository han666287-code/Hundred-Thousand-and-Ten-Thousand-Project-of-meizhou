<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, reactive, ref, watch } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  confirmWalletIssueBatch,
  getWalletIssueBatch,
  previewWalletIssueBatch,
  type DecimalValue,
  type WalletIssueBatchView,
} from '../teacher-wallet-api'

const props = defineProps<{
  organizations: Array<{ id: number; organizationName: string }>
}>()

const session = useSessionStore()
const form = reactive({
  organizationId: null as number | null,
  reason: '',
})
const rows = ref([{ teacherId: null as number | null, amount: '' }])
const batchNo = ref('')
const result = ref<WalletIssueBatchView | null>(null)
const loading = ref(false)
const confirming = ref(false)
const error = ref('')

const canRequest = computed(() =>
  hasPermission(session.permissions, 'teacher:wallet:issue:request'),
)
const canConfirm = computed(() =>
  hasPermission(session.permissions, 'teacher:wallet:issue:confirm'),
)
const canQuery = computed(() =>
  hasPermission(session.permissions, 'teacher:wallet:read'),
)
const canConfirmCurrent = computed(() => {
  const status = result.value?.batch.status
  return canConfirm.value
    && status !== 'COMPLETED'
    && status !== 'COMPLETED_WITH_ERRORS'
})

watch(
  () => props.organizations,
  (organizations) => {
    if (!form.organizationId && organizations.length) {
      form.organizationId = organizations[0].id
    }
  },
  { immediate: true },
)

function addRow() {
  rows.value.push({ teacherId: null, amount: '' })
}

function removeRow(index: number) {
  if (rows.value.length > 1) {
    rows.value.splice(index, 1)
  }
}

function validAmount(value: string) {
  return /^\d+(\.\d{1,2})?$/.test(value.trim())
    && Number(value) > 0
    && Number(value) <= 9999999999.99
}

function money(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : Number(value).toFixed(2)
}

async function preview() {
  if (!form.organizationId || form.organizationId <= 0) {
    ElMessage.warning('请选择或填写组织编号')
    return
  }
  if (!form.reason.trim()) {
    ElMessage.warning('请填写发放原因')
    return
  }
  if (!rows.value.length) {
    ElMessage.warning('至少添加一行发放记录')
    return
  }
  if (rows.value.some((row) => !row.teacherId || !validAmount(row.amount))) {
    ElMessage.warning('每行必须填写有效教师编号和大于零且最多两位小数的金额')
    return
  }
  loading.value = true
  error.value = ''
  try {
    result.value = await previewWalletIssueBatch({
      organizationId: form.organizationId,
      reason: form.reason.trim(),
      rows: rows.value.map((row) => ({
        teacherId: row.teacherId as number,
        amount: row.amount.trim(),
      })),
    })
    batchNo.value = result.value.batch.batchNo
    ElMessage.success('发放批次预览完成，尚未写入余额')
  } catch (requestError) {
    error.value = apiErrorMessage(
      requestError,
      '发放批次预览失败，请检查教师归属、权限和幂等状态',
    )
  } finally {
    loading.value = false
  }
}

async function queryBatch() {
  if (!batchNo.value.trim()) {
    ElMessage.warning('请输入批次编号')
    return
  }
  loading.value = true
  error.value = ''
  try {
    result.value = await getWalletIssueBatch(batchNo.value.trim())
  } catch (requestError) {
    result.value = null
    error.value = apiErrorMessage(
      requestError,
      '发放批次查询失败，请检查批次编号和权限',
    )
  } finally {
    loading.value = false
  }
}

async function confirm() {
  if (!result.value || !canConfirmCurrent.value) {
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认执行批次 ${result.value.batch.batchNo}？仅校验通过行会发放虚拟币。`,
      '确认发放',
      { type: 'warning' },
    )
    confirming.value = true
    result.value = await confirmWalletIssueBatch(result.value.batch.batchNo)
    ElMessage.success('发放批次执行完成')
  } catch (actionError) {
    if (actionError !== 'cancel' && actionError !== 'close') {
      error.value = apiErrorMessage(
        actionError,
        '发放确认失败，请刷新批次并检查人工异常队列',
      )
    }
  } finally {
    confirming.value = false
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-alert
      title="批量预览不改变余额；确认后逐行幂等发放，失败行进入人工异常队列。"
      type="info"
      :closable="false"
    />

    <el-form label-position="top" class="issue-form">
      <el-form-item label="组织" required>
        <el-select
          v-if="organizations.length"
          v-model="form.organizationId"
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
          v-model="form.organizationId"
          :min="1"
          :controls="false"
          placeholder="组织编号"
        />
      </el-form-item>
      <el-form-item label="发放原因" required>
        <el-input
          v-model="form.reason"
          maxlength="500"
          show-word-limit
          placeholder="线下核实后的发放依据"
        />
      </el-form-item>
    </el-form>

    <div class="rows-panel">
      <div class="rows-header">
        <strong>发放明细</strong>
        <el-button :disabled="!canRequest" @click="addRow">添加一行</el-button>
      </div>
      <el-table :data="rows" border>
        <el-table-column type="index" label="行号" width="70" />
        <el-table-column label="教师编号" min-width="180">
          <template #default="{ row }">
            <el-input-number
              v-model="row.teacherId"
              :min="1"
              :controls="false"
              placeholder="教师档案编号"
            />
          </template>
        </el-table-column>
        <el-table-column label="发放金额" min-width="180">
          <template #default="{ row }">
            <el-input
              v-model="row.amount"
              inputmode="decimal"
              placeholder="0.00"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90">
          <template #default="{ $index }">
            <el-button
              link
              type="danger"
              :disabled="rows.length === 1"
              @click="removeRow($index)"
            >
              移除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="button-row">
      <el-button
        type="primary"
        :loading="loading"
        :disabled="!canRequest"
        @click="preview"
      >
        预览批次
      </el-button>
      <el-input
        v-model="batchNo"
        class="batch-input"
        placeholder="批次编号"
        clearable
      />
      <el-button
        :loading="loading"
        :disabled="!canQuery"
        @click="queryBatch"
      >
        查询批次
      </el-button>
    </div>

    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <template v-if="result">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="批次编号">
          {{ result.batch.batchNo }}
        </el-descriptions-item>
        <el-descriptions-item label="批次状态">
          <el-tag effect="plain">{{ result.batch.status }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="总行数/有效行">
          {{ result.batch.totalRows }} / {{ result.batch.validRows }}
        </el-descriptions-item>
        <el-descriptions-item label="成功/失败">
          {{ result.batch.successRows }} / {{ result.batch.failedRows }}
        </el-descriptions-item>
        <el-descriptions-item label="原因" :span="2">
          {{ result.batch.reason }}
        </el-descriptions-item>
      </el-descriptions>

      <div class="button-row">
        <el-button
          type="primary"
          :loading="confirming"
          :disabled="!canConfirmCurrent"
          @click="confirm"
        >
          确认发放
        </el-button>
      </div>

      <el-table :data="result.items" empty-text="批次没有明细">
        <el-table-column prop="rowNo" label="行号" width="70" />
        <el-table-column prop="teacherId" label="教师编号" width="110" />
        <el-table-column label="金额" width="110">
          <template #default="{ row }">{{ money(row.amount) }}</template>
        </el-table-column>
        <el-table-column prop="validationStatus" label="校验状态" width="120" />
        <el-table-column prop="validationMessage" label="校验说明" min-width="180" />
        <el-table-column prop="resultStatus" label="执行状态" width="120" />
        <el-table-column prop="ledgerNo" label="账本分录" min-width="220" />
        <el-table-column prop="failureReason" label="失败原因" min-width="200" />
      </el-table>
    </template>
  </div>
</template>

<style scoped>
.panel-stack {
  display: grid;
  gap: 16px;
}

.issue-form {
  display: grid;
  grid-template-columns: minmax(220px, 0.8fr) minmax(280px, 1.6fr);
  gap: 0 16px;
}

.issue-form :deep(.el-select),
.issue-form :deep(.el-input-number) {
  width: 100%;
}

.rows-panel {
  padding: 14px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
}

.rows-header,
.button-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.rows-header {
  justify-content: space-between;
}

.batch-input {
  width: min(360px, 100%);
}

@media (max-width: 720px) {
  .issue-form {
    grid-template-columns: 1fr;
  }

  .button-row {
    align-items: stretch;
    flex-direction: column;
  }

  .batch-input {
    width: 100%;
  }
}
</style>
