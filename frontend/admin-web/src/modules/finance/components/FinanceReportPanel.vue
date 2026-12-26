<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import {
  currentMonthRange,
  formatUtcDateTime,
  toUtcInstant,
} from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  exportFinanceReport,
  getFinanceReport,
  type DecimalValue,
  type FinanceReport,
} from '../finance-api'

const props = defineProps<{
  villages: Array<{ id: number; villageName: string }>
}>()

const session = useSessionStore()
const defaultRange = currentMonthRange()
const query = reactive({
  from: defaultRange.from as Date | null,
  to: defaultRange.to as Date | null,
  villageId: null as number | null,
  page: 1,
  pageSize: 50,
})
const report = ref<FinanceReport | null>(null)
const loading = ref(false)
const exporting = ref(false)
const error = ref('')

const canExport = computed(() =>
  hasPermission(session.permissions, 'finance:report:export'),
)

function money(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : Number(value).toLocaleString('zh-CN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      })
}

function rate(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : `${(Number(value) * 100).toFixed(4)}%`
}

function queryPayload() {
  if (!query.from || !query.to || query.from.getTime() >= query.to.getTime()) {
    throw new Error('查询时间范围不合法')
  }
  return {
    fromInclusive: toUtcInstant(query.from) as string,
    toExclusive: toUtcInstant(query.to) as string,
    villageId: query.villageId || undefined,
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const payload = queryPayload()
    report.value = await getFinanceReport({
      ...payload,
      page: query.page,
      pageSize: query.pageSize,
    })
  } catch (requestError) {
    report.value = null
    error.value = requestError instanceof Error
      && requestError.message === '查询时间范围不合法'
      ? requestError.message
      : apiErrorMessage(
          requestError,
          '财务事实查询失败，请检查时间范围、村庄范围和报表权限',
        )
  } finally {
    loading.value = false
  }
}

async function changePage(page: number) {
  query.page = page
  await load()
}

async function exportFile() {
  if (!canExport.value) {
    return
  }
  exporting.value = true
  error.value = ''
  try {
    const exported = await exportFinanceReport(queryPayload())
    const url = URL.createObjectURL(exported.blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = exported.fileName
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    URL.revokeObjectURL(url)
    ElMessage.success(
      exported.exportNo
        ? `财务事实导出完成：${exported.exportNo}`
        : '财务事实导出完成',
    )
  } catch (requestError) {
    error.value = apiErrorMessage(
      requestError,
      '财务事实导出失败，请检查导出权限和数据范围',
    )
  } finally {
    exporting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="panel-stack">
    <el-alert
      title="报表只呈现订单、支付、退款和佣金业务事实，不代表自动结算或会计凭证结论。"
      type="warning"
      :closable="false"
    />

    <el-form label-position="top" class="filter-grid">
      <el-form-item label="开始时间（含）" required>
        <el-date-picker
          v-model="query.from"
          type="datetime"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="结束时间（不含）" required>
        <el-date-picker
          v-model="query.to"
          type="datetime"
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
      <el-form-item label="每页数量">
        <el-select v-model="query.pageSize" style="width: 100%">
          <el-option :value="20" label="20" />
          <el-option :value="50" label="50" />
          <el-option :value="100" label="100" />
          <el-option :value="200" label="200" />
        </el-select>
      </el-form-item>
    </el-form>

    <div class="actions">
      <el-button
        type="primary"
        :loading="loading"
        @click="query.page = 1; load()"
      >
        查询财务事实
      </el-button>
      <el-button
        :loading="exporting"
        :disabled="!canExport"
        @click="exportFile"
      >
        导出 XLSX
      </el-button>
    </div>

    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <template v-if="report">
      <div class="scope-row">
        <span>有效范围：{{ report.effectiveScope }}</span>
        <span>共 {{ report.totalRows }} 笔订单事实</span>
      </div>
      <div class="metric-grid">
        <el-statistic
          title="订单数 / 已支付"
          :value="report.summary.orderCount"
          :suffix="` / ${report.summary.paidOrderCount}`"
        />
        <el-statistic
          title="实付金额"
          :value="Number(report.summary.paidAmount)"
          :precision="2"
        />
        <el-statistic
          title="微信 / 虚拟币实付"
          :value="Number(report.summary.paidWechatAmount)"
          :precision="2"
        />
        <el-statistic
          title="退款金额"
          :value="Number(report.summary.refundAmount)"
          :precision="2"
        />
        <el-statistic
          title="佣金基数"
          :value="Number(report.summary.commissionBase)"
          :precision="2"
        />
        <el-statistic
          title="未舍入应计佣金"
          :value="Number(report.summary.accruedCommissionAmount)"
          :precision="2"
        />
        <el-statistic
          title="已确认调整"
          :value="Number(report.summary.confirmedCommissionAdjustmentAmount)"
          :precision="2"
        />
        <el-statistic
          title="待确认调整数"
          :value="report.summary.pendingCommissionAdjustmentCount"
        />
      </div>

      <el-table :data="report.rows" empty-text="当前条件没有订单事实">
        <el-table-column prop="orderNo" label="订单号" min-width="220" fixed />
        <el-table-column prop="villageId" label="村庄" width="90" />
        <el-table-column prop="orderStatus" label="订单状态" min-width="130" />
        <el-table-column prop="paymentStatus" label="支付状态" min-width="130" />
        <el-table-column label="下单时间" min-width="180">
          <template #default="{ row }">
            {{ formatUtcDateTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column label="商品金额" width="120">
          <template #default="{ row }">{{ money(row.goodsAmount) }}</template>
        </el-table-column>
        <el-table-column label="运费" width="100">
          <template #default="{ row }">{{ money(row.freightAmount) }}</template>
        </el-table-column>
        <el-table-column label="订单应付" width="120">
          <template #default="{ row }">
            {{ money(row.orderPayableAmount) }}
          </template>
        </el-table-column>
        <el-table-column label="实付" width="110">
          <template #default="{ row }">{{ money(row.paidAmount) }}</template>
        </el-table-column>
        <el-table-column label="微信实付" width="110">
          <template #default="{ row }">{{ money(row.paidWechatAmount) }}</template>
        </el-table-column>
        <el-table-column label="虚拟币实付" width="120">
          <template #default="{ row }">{{ money(row.paidVirtualAmount) }}</template>
        </el-table-column>
        <el-table-column label="成功退款" width="110">
          <template #default="{ row }">{{ money(row.refundAmount) }}</template>
        </el-table-column>
        <el-table-column label="微信退款" width="110">
          <template #default="{ row }">
            {{ money(row.refundWechatAmount) }}
          </template>
        </el-table-column>
        <el-table-column label="虚拟币退款" width="120">
          <template #default="{ row }">
            {{ money(row.refundVirtualAmount) }}
          </template>
        </el-table-column>
        <el-table-column prop="accrualStatus" label="计提状态" min-width="150" />
        <el-table-column label="佣金比例" width="120">
          <template #default="{ row }">{{ rate(row.commissionRate) }}</template>
        </el-table-column>
        <el-table-column label="佣金基数" width="120">
          <template #default="{ row }">
            {{ money(row.commissionBase) }}
          </template>
        </el-table-column>
        <el-table-column label="未舍入应计" width="130">
          <template #default="{ row }">
            {{ money(row.accruedCommissionAmount) }}
          </template>
        </el-table-column>
        <el-table-column label="已确认调整" width="130">
          <template #default="{ row }">
            {{ money(row.confirmedCommissionAdjustmentAmount) }}
          </template>
        </el-table-column>
        <el-table-column
          prop="pendingCommissionAdjustmentCount"
          label="待确认调整"
          width="120"
        />
      </el-table>

      <el-pagination
        v-if="report.totalRows > report.pageSize"
        :current-page="report.page"
        :page-size="report.pageSize"
        :total="report.totalRows"
        layout="prev, pager, next, total"
        @current-change="changePage"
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

.actions,
.scope-row {
  display: flex;
  align-items: center;
  gap: 12px;
}

.scope-row {
  justify-content: space-between;
  color: #606266;
  font-size: 13px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(130px, 1fr));
  gap: 12px;
}

@media (max-width: 900px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(120px, 1fr));
  }
}

@media (max-width: 560px) {
  .actions,
  .scope-row {
    align-items: stretch;
    flex-direction: column;
  }

  .metric-grid {
    grid-template-columns: 1fr;
  }
}
</style>
