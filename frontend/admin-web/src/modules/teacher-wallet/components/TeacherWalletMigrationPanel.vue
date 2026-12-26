<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import {
  migrateWallet,
  type WalletMigrationResult,
} from '../teacher-wallet-api'

const form = reactive({
  sourceTeacherId: null as number | null,
  targetTeacherId: null as number | null,
  amount: '',
  migrationNo: createMigrationNo(),
  reason: '',
})
const result = ref<WalletMigrationResult | null>(null)
const loading = ref(false)
const error = ref('')

function createMigrationNo() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) {
    return `TWM-${crypto.randomUUID()}`
  }
  return `TWM-${Date.now()}`
}

function validAmount() {
  return /^\d+(\.\d{1,2})?$/.test(form.amount.trim())
    && Number(form.amount) > 0
}

async function submit() {
  if (
    !form.sourceTeacherId
    || !form.targetTeacherId
    || form.sourceTeacherId === form.targetTeacherId
  ) {
    ElMessage.warning('原教师与目标教师必须填写且不能相同')
    return
  }
  if (!validAmount()) {
    ElMessage.warning('迁移金额必须大于零且最多两位小数')
    return
  }
  if (!form.migrationNo.trim() || !form.reason.trim()) {
    ElMessage.warning('请填写迁移编号和迁移原因')
    return
  }
  try {
    await ElMessageBox.confirm(
      `确认从教师 #${form.sourceTeacherId} 迁移 ${form.amount} 至教师 #${form.targetTeacherId}？`,
      '确认虚拟币迁移',
      { type: 'warning' },
    )
    loading.value = true
    error.value = ''
    result.value = await migrateWallet({
      sourceTeacherId: form.sourceTeacherId,
      targetTeacherId: form.targetTeacherId,
      amount: form.amount.trim(),
      migrationNo: form.migrationNo.trim(),
      reason: form.reason.trim(),
    })
    ElMessage.success(
      result.value.replayed ? '迁移请求已幂等重放' : '虚拟币迁移完成',
    )
  } catch (actionError) {
    if (actionError !== 'cancel' && actionError !== 'close') {
      error.value = apiErrorMessage(
        actionError,
        '虚拟币迁移失败，请检查组织归属、余额、迁移编号和权限',
      )
    }
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-alert
      title="迁移必须由有权限人员确认；系统生成原账号转出与目标账号转入的成对追加分录。"
      type="warning"
      :closable="false"
    />
    <el-form label-position="top" class="migration-form">
      <el-form-item label="原教师编号" required>
        <el-input-number
          v-model="form.sourceTeacherId"
          :min="1"
          :controls="false"
        />
      </el-form-item>
      <el-form-item label="目标教师编号" required>
        <el-input-number
          v-model="form.targetTeacherId"
          :min="1"
          :controls="false"
        />
      </el-form-item>
      <el-form-item label="迁移金额" required>
        <el-input v-model="form.amount" inputmode="decimal" placeholder="0.00" />
      </el-form-item>
      <el-form-item label="迁移编号" required>
        <el-input v-model="form.migrationNo" maxlength="100" />
      </el-form-item>
      <el-form-item label="迁移原因" required class="full-row">
        <el-input
          v-model="form.reason"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
        />
      </el-form-item>
    </el-form>

    <div>
      <el-button type="primary" :loading="loading" @click="submit">
        执行迁移
      </el-button>
    </div>
    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <el-descriptions
      v-if="result"
      :column="2"
      border
      title="迁移结果"
    >
      <el-descriptions-item label="迁移编号">
        {{ result.transfer.migrationNo }}
      </el-descriptions-item>
      <el-descriptions-item label="迁移单号">
        {{ result.transfer.transferNo }}
      </el-descriptions-item>
      <el-descriptions-item label="原教师 / 目标教师">
        {{ result.transfer.sourceTeacherId }} /
        {{ result.transfer.targetTeacherId }}
      </el-descriptions-item>
      <el-descriptions-item label="金额">
        {{ result.transfer.amount }}
      </el-descriptions-item>
      <el-descriptions-item label="转出分录">
        {{ result.transfer.outLedgerNo }}
      </el-descriptions-item>
      <el-descriptions-item label="转入分录">
        {{ result.transfer.inLedgerNo }}
      </el-descriptions-item>
      <el-descriptions-item label="状态">
        {{ result.transfer.status }}
      </el-descriptions-item>
      <el-descriptions-item label="执行时间">
        {{ formatUtcDateTime(result.transfer.createdAt) }}
      </el-descriptions-item>
    </el-descriptions>
  </div>
</template>

<style scoped>
.panel-stack {
  display: grid;
  gap: 16px;
}

.migration-form {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 0 16px;
}

.migration-form :deep(.el-input-number) {
  width: 100%;
}

.full-row {
  grid-column: 1 / -1;
}
</style>
