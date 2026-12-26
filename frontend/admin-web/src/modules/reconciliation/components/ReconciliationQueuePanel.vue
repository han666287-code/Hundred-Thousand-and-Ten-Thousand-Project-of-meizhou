<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  listReconciliationItems,
  resolveReconciliationItem,
  type DecimalValue,
  type ReconciliationItem,
} from '../reconciliation-api'

const session = useSessionStore()
const filter = reactive({
  status: 'OPEN',
  reconciliationType: '',
  limit: 100,
})
const rows = ref<ReconciliationItem[]>([])
const loading = ref(false)
const error = ref('')

const canResolve = computed(() =>
  hasPermission(session.permissions, 'payment:reconciliation:resolve'),
)

function money(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : Number(value).toFixed(2)
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await listReconciliationItems({
      status: filter.status || undefined,
      reconciliationType: filter.reconciliationType || undefined,
      limit: filter.limit,
    })
  } catch (requestError) {
    rows.value = []
    error.value = apiErrorMessage(
      requestError,
      '对账差异队列加载失败，请检查读取权限',
    )
  } finally {
    loading.value = false
  }
}

async function resolve(row: ReconciliationItem) {
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入人工核对依据和处理说明',
      '处理对账差异',
      {
        inputValidator: (input) =>
          Boolean(input && input.trim()) || '处理说明不能为空',
      },
    )
    await resolveReconciliationItem(row.itemNo, value.trim())
    ElMessage.success('对账差异已标记为已处理，原始交易未被修改')
    await load()
  } catch (actionError) {
    if (actionError !== 'cancel' && actionError !== 'close') {
      error.value = apiErrorMessage(
        actionError,
        '对账差异处理失败，请检查权限、状态和处理说明',
      )
    }
  }
}

onMounted(load)
</script>

<template>
  <div class="panel-stack">
    <el-form label-position="top" class="filter-grid">
      <el-form-item label="状态">
        <el-select v-model="filter.status" clearable style="width: 100%">
          <el-option label="待处理" value="OPEN" />
          <el-option label="已处理" value="RESOLVED" />
          <el-option label="匹配" value="MATCHED" />
        </el-select>
      </el-form-item>
      <el-form-item label="对账类型">
        <el-select
          v-model="filter.reconciliationType"
          clearable
          style="width: 100%"
        >
          <el-option label="支付" value="PAYMENT" />
          <el-option label="退款" value="REFUND" />
        </el-select>
      </el-form-item>
      <el-form-item label="返回上限">
        <el-input-number
          v-model="filter.limit"
          :min="1"
          :max="200"
          :step="20"
          style="width: 100%"
        />
      </el-form-item>
    </el-form>

    <div>
      <el-button type="primary" :loading="loading" @click="load">
        查询差异队列
      </el-button>
    </div>
    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <el-table :data="rows" empty-text="当前条件下暂无对账项">
      <el-table-column prop="itemNo" label="对账项编号" min-width="220" />
      <el-table-column prop="batchNo" label="批次编号" min-width="220" />
      <el-table-column prop="businessDate" label="业务日期" width="120" />
      <el-table-column prop="reconciliationType" label="类型" width="90" />
      <el-table-column prop="businessNo" label="业务编号" min-width="210" />
      <el-table-column label="渠道金额" width="110">
        <template #default="{ row }">{{ money(row.channelAmount) }}</template>
      </el-table-column>
      <el-table-column label="平台金额" width="110">
        <template #default="{ row }">{{ money(row.platformAmount) }}</template>
      </el-table-column>
      <el-table-column prop="differenceType" label="差异类型" min-width="170" />
      <el-table-column prop="differenceSummary" label="说明" min-width="210" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column prop="resolution" label="处理说明" min-width="200" />
      <el-table-column label="创建时间" min-width="180">
        <template #default="{ row }">
          {{ formatUtcDateTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column
        v-if="canResolve"
        label="操作"
        width="110"
        fixed="right"
      >
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'OPEN'"
            link
            type="primary"
            @click="resolve(row)"
          >
            人工处理
          </el-button>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>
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
</style>
