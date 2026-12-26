<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { currentUtcMonth } from '../../../services/date-time'
import {
  getMonthlyCommissionReconciliation,
  type DecimalValue,
  type MonthlyCommissionReconciliation,
} from '../../finance/finance-api'

defineProps<{
  villages: Array<{ id: number; villageName: string }>
}>()

const query = reactive({
  month: currentUtcMonth(),
  villageId: null as number | null,
})
const result = ref<MonthlyCommissionReconciliation | null>(null)
const loading = ref(false)
const error = ref('')

function money(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : Number(value).toLocaleString('zh-CN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 10,
      })
}

async function run() {
  if (!query.month) {
    ElMessage.warning('请选择核对月份')
    return
  }
  loading.value = true
  error.value = ''
  try {
    result.value = await getMonthlyCommissionReconciliation({
      month: query.month,
      villageId: query.villageId || undefined,
    })
  } catch (requestError) {
    result.value = null
    error.value = apiErrorMessage(
      requestError,
      '月佣金核对失败，请检查月份、村庄范围和佣金读取权限',
    )
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-form label-position="top" class="filter-grid">
      <el-form-item label="核对月份" required>
        <el-date-picker
          v-model="query.month"
          type="month"
          value-format="YYYY-MM"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="村庄">
        <el-select
          v-if="villages.length"
          v-model="query.villageId"
          clearable
          filterable
          placeholder="全部授权村庄"
          style="width: 100%"
        >
          <el-option
            v-for="village in villages"
            :key="village.id"
            :label="`${village.villageName}（#${village.id}）`"
            :value="village.id"
          />
        </el-select>
        <el-input-number
          v-else
          v-model="query.villageId"
          :min="1"
          :controls="false"
          placeholder="村庄编号"
          style="width: 100%"
        />
      </el-form-item>
    </el-form>

    <div>
      <el-button type="primary" :loading="loading" @click="run">
        执行月佣金核对
      </el-button>
    </div>
    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <template v-if="result">
      <el-alert
        :title="result.message"
        :type="result.balanced ? 'success' : 'warning'"
        :closable="false"
      />
      <div class="scope-row">
        <span>月份：{{ result.month }}</span>
        <span>有效范围：{{ result.effectiveScope }}</span>
      </div>

      <div class="metric-grid">
        <el-statistic title="计提数" :value="result.totals.accrualCount" />
        <el-statistic title="未配置比例" :value="result.totals.rateUnconfiguredCount" />
        <el-statistic title="缺失计提" :value="result.totals.missingAccrualCount" />
        <el-statistic title="问题数量" :value="result.totals.issueCount" />
      </div>

      <el-table :data="result.villages" empty-text="该月没有村庄佣金事实">
        <el-table-column prop="villageId" label="村庄" width="100" />
        <el-table-column prop="accrualCount" label="计提数" width="100" />
        <el-table-column label="佣金基数" min-width="130">
          <template #default="{ row }">{{ money(row.commissionBase) }}</template>
        </el-table-column>
        <el-table-column label="未舍入应计" min-width="130">
          <template #default="{ row }">
            {{ money(row.accruedCommissionAmount) }}
          </template>
        </el-table-column>
        <el-table-column label="已确认调整" min-width="130">
          <template #default="{ row }">
            {{ money(row.confirmedAdjustmentAmount) }}
          </template>
        </el-table-column>
        <el-table-column
          prop="pendingAdjustmentCount"
          label="待确认调整"
          width="120"
        />
        <el-table-column prop="missingAccrualCount" label="缺失计提" width="110" />
        <el-table-column prop="issueCount" label="问题数" width="100" />
      </el-table>

      <h3 class="section-title">核对问题</h3>
      <el-table :data="result.issues" empty-text="未发现问题">
        <el-table-column prop="issueType" label="问题类型" min-width="180" />
        <el-table-column prop="orderNo" label="订单号" min-width="220" />
        <el-table-column prop="villageId" label="村庄" width="100" />
        <el-table-column prop="message" label="说明" min-width="300" />
      </el-table>
      <el-alert
        v-if="result.issuesTruncated"
        title="问题列表超过 200 项，仅展示前 200 项，请缩小村庄范围。"
        type="info"
        :closable="false"
      />
    </template>
  </div>
</template>

<style scoped>
.panel-stack {
  display: grid;
  gap: 16px;
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 0 16px;
}

.scope-row {
  display: flex;
  justify-content: space-between;
  color: #606266;
  font-size: 13px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(130px, 1fr));
  gap: 12px;
}

.section-title {
  margin: 4px 0 0;
  font-size: 16px;
}

@media (max-width: 800px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(120px, 1fr));
  }
}

@media (max-width: 500px) {
  .metric-grid {
    grid-template-columns: 1fr;
  }

  .scope-row {
    align-items: flex-start;
    flex-direction: column;
    gap: 4px;
  }
}
</style>
