<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, reactive, ref, watch } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import {
  formatUtcDateTime,
  toUtcLocalDateTime,
} from '../../../services/date-time'
import {
  getWalletLedgerReport,
  type DecimalValue,
  type WalletLedgerEntry,
} from '../teacher-wallet-api'

const props = defineProps<{
  organizations: Array<{ id: number; organizationName: string }>
}>()

const query = reactive({
  organizationId: null as number | null,
  teacherId: null as number | null,
  businessType: '',
  entryType: '',
  fromTime: null as Date | null,
  toTime: null as Date | null,
  limit: 100,
})
const rows = ref<WalletLedgerEntry[]>([])
const loading = ref(false)
const searched = ref(false)
const error = ref('')

const businessTypes = [
  'ISSUE_BATCH',
  'ORDER_PAYMENT',
  'ACCOUNT_MIGRATION',
  'MANUAL_CORRECTION',
]
const entryTypes = [
  'ISSUE',
  'FREEZE',
  'CONFIRM',
  'RELEASE',
  'PAY',
  'REFUND',
  'TRANSFER_OUT',
  'TRANSFER_IN',
  'CORRECTION_CREDIT',
  'CORRECTION_DEBIT',
]

const hasOrganizationOptions = computed(() => props.organizations.length > 0)

watch(
  () => props.organizations,
  (organizations) => {
    if (!query.organizationId && organizations.length) {
      query.organizationId = organizations[0].id
    }
  },
  { immediate: true },
)

function money(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : Number(value).toLocaleString('zh-CN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      })
}

async function search() {
  if (!query.organizationId || query.organizationId <= 0) {
    ElMessage.warning('请选择或填写组织编号')
    return
  }
  if (
    query.fromTime
    && query.toTime
    && query.fromTime.getTime() >= query.toTime.getTime()
  ) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  loading.value = true
  error.value = ''
  try {
    rows.value = await getWalletLedgerReport({
      organizationId: query.organizationId,
      teacherId: query.teacherId || undefined,
      businessType: query.businessType.trim() || undefined,
      entryType: query.entryType || undefined,
      fromTime: toUtcLocalDateTime(query.fromTime) ?? undefined,
      toTime: toUtcLocalDateTime(query.toTime) ?? undefined,
      limit: query.limit,
    })
    searched.value = true
  } catch (requestError) {
    rows.value = []
    searched.value = true
    error.value = apiErrorMessage(
      requestError,
      '虚拟币报表加载失败，请检查报表权限、组织范围和时间条件',
    )
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-form label-position="top" class="filter-grid">
      <el-form-item label="组织" required>
        <el-select
          v-if="hasOrganizationOptions"
          v-model="query.organizationId"
          filterable
          placeholder="请选择组织"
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
          v-model="query.organizationId"
          :min="1"
          :controls="false"
          placeholder="组织编号"
        />
      </el-form-item>
      <el-form-item label="教师编号">
        <el-input-number
          v-model="query.teacherId"
          :min="1"
          :controls="false"
          placeholder="全部教师"
        />
      </el-form-item>
      <el-form-item label="业务类型">
        <el-select
          v-model="query.businessType"
          clearable
          filterable
          allow-create
          placeholder="全部业务"
        >
          <el-option
            v-for="item in businessTypes"
            :key="item"
            :label="item"
            :value="item"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="分录类型">
        <el-select
          v-model="query.entryType"
          clearable
          filterable
          placeholder="全部类型"
        >
          <el-option
            v-for="item in entryTypes"
            :key="item"
            :label="item"
            :value="item"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="开始时间">
        <el-date-picker
          v-model="query.fromTime"
          type="datetime"
          placeholder="不限"
        />
      </el-form-item>
      <el-form-item label="结束时间">
        <el-date-picker
          v-model="query.toTime"
          type="datetime"
          placeholder="不限"
        />
      </el-form-item>
      <el-form-item label="返回上限">
        <el-input-number
          v-model="query.limit"
          :min="1"
          :max="200"
          :step="20"
        />
      </el-form-item>
    </el-form>

    <div>
      <el-button type="primary" :loading="loading" @click="search">
        查询账本报表
      </el-button>
    </div>
    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <el-table
      :data="rows"
      :empty-text="searched ? '没有符合条件的账本分录' : '设置条件后查询报表'"
      max-height="560"
    >
      <el-table-column prop="ledgerNo" label="分录号" min-width="220" />
      <el-table-column prop="teacherId" label="教师" width="90" />
      <el-table-column prop="businessType" label="业务类型" min-width="170" />
      <el-table-column prop="businessNo" label="业务编号" min-width="220" />
      <el-table-column prop="entryType" label="分录类型" min-width="160" />
      <el-table-column label="可用变动" width="120">
        <template #default="{ row }">{{ money(row.deltaAvailable) }}</template>
      </el-table-column>
      <el-table-column label="冻结变动" width="120">
        <template #default="{ row }">{{ money(row.deltaFrozen) }}</template>
      </el-table-column>
      <el-table-column label="变动后余额" min-width="170">
        <template #default="{ row }">
          {{ money(row.availableAfter) }} / {{ money(row.frozenAfter) }}
        </template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" min-width="180" />
      <el-table-column label="发生时间" min-width="180">
        <template #default="{ row }">
          {{ formatUtcDateTime(row.occurredAt) }}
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
  grid-template-columns: repeat(auto-fit, minmax(185px, 1fr));
  gap: 0 16px;
}

.filter-grid :deep(.el-select),
.filter-grid :deep(.el-date-editor),
.filter-grid :deep(.el-input-number) {
  width: 100%;
}
</style>
