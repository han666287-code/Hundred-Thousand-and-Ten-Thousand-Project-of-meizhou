<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import {
  currentUtcDate,
  formatUtcDateTime,
} from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  getReconciliationBatch,
  runDailyReconciliation,
  type DailyReconciliationView,
  type DecimalValue,
} from '../reconciliation-api'

const session = useSessionStore()
const form = reactive({
  businessDate: currentUtcDate(),
  channel: 'WECHAT_SANDBOX',
  merchantConfigNo: '',
})
const batchNo = ref('')
const view = ref<DailyReconciliationView | null>(null)
const loading = ref(false)
const error = ref('')

const canRun = computed(() =>
  hasPermission(session.permissions, 'payment:reconciliation:run'),
)

function money(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : Number(value).toLocaleString('zh-CN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      })
}

async function run() {
  if (!form.businessDate || !form.channel.trim()) {
    ElMessage.warning('请填写业务日期和对账渠道')
    return
  }
  loading.value = true
  error.value = ''
  try {
    view.value = await runDailyReconciliation({
      businessDate: form.businessDate,
      channel: form.channel.trim(),
      merchantConfigNo: form.merchantConfigNo.trim() || undefined,
    })
    batchNo.value = view.value.batch.batchNo
    ElMessage.success(
      view.value.replayed ? '已返回相同事实的原对账批次' : '日对账批次已生成',
    )
  } catch (requestError) {
    view.value = null
    error.value = apiErrorMessage(
      requestError,
      '日对账执行失败，请检查渠道适配器、业务日期、商户配置和运行权限',
    )
  } finally {
    loading.value = false
  }
}

async function query() {
  if (!batchNo.value.trim()) {
    ElMessage.warning('请输入批次编号')
    return
  }
  loading.value = true
  error.value = ''
  try {
    view.value = await getReconciliationBatch(batchNo.value.trim())
  } catch (requestError) {
    view.value = null
    error.value = apiErrorMessage(
      requestError,
      '对账批次查询失败，请检查批次编号和对账读取权限',
    )
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-alert
      title="真实微信渠道对账仍受 GAP-006 阻断；当前可使用 WECHAT_SANDBOX，未接入渠道会明确失败。"
      type="warning"
      :closable="false"
    />

    <el-form label-position="top" class="filter-grid">
      <el-form-item label="业务日期" required>
        <el-date-picker
          v-model="form.businessDate"
          type="date"
          value-format="YYYY-MM-DD"
          style="width: 100%"
        />
      </el-form-item>
      <el-form-item label="对账渠道" required>
        <el-select
          v-model="form.channel"
          allow-create
          filterable
          default-first-option
          style="width: 100%"
        >
          <el-option label="微信 Sandbox" value="WECHAT_SANDBOX" />
        </el-select>
      </el-form-item>
      <el-form-item label="商户配置编号">
        <el-input
          v-model="form.merchantConfigNo"
          clearable
          placeholder="可由渠道范围确定"
        />
      </el-form-item>
      <el-form-item label="查询批次">
        <el-input
          v-model="batchNo"
          clearable
          placeholder="PRB-..."
          @keyup.enter="query"
        />
      </el-form-item>
    </el-form>

    <div class="actions">
      <el-button
        type="primary"
        :loading="loading"
        :disabled="!canRun"
        @click="run"
      >
        执行日对账
      </el-button>
      <el-button :loading="loading" @click="query">查询批次</el-button>
    </div>

    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <template v-if="view">
      <el-descriptions :column="3" border title="批次事实">
        <el-descriptions-item label="批次编号">
          {{ view.batch.batchNo }}
        </el-descriptions-item>
        <el-descriptions-item label="业务日期">
          {{ view.batch.businessDate }}
        </el-descriptions-item>
        <el-descriptions-item label="渠道">
          {{ view.batch.channel }}
        </el-descriptions-item>
        <el-descriptions-item label="渠道来源">
          {{ view.batch.sourceType }}
        </el-descriptions-item>
        <el-descriptions-item label="差异数量">
          {{ view.batch.discrepancyCount }}
        </el-descriptions-item>
        <el-descriptions-item label="当前开放差异">
          {{ view.currentOpenCount }}
        </el-descriptions-item>
        <el-descriptions-item label="支付匹配">
          {{ view.batch.matchedPaymentCount }} /
          {{ view.batch.platformPaymentCount }}
        </el-descriptions-item>
        <el-descriptions-item label="退款匹配">
          {{ view.batch.matchedRefundCount }} /
          {{ view.batch.platformRefundCount }}
        </el-descriptions-item>
        <el-descriptions-item label="幂等重放">
          {{ view.replayed ? '是' : '否' }}
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">
          {{ formatUtcDateTime(view.batch.createdAt) }}
        </el-descriptions-item>
      </el-descriptions>

      <el-table :data="view.items" empty-text="该批次没有对账项">
        <el-table-column prop="itemNo" label="对账项编号" min-width="220" />
        <el-table-column prop="reconciliationType" label="类型" width="100" />
        <el-table-column prop="businessNo" label="业务编号" min-width="210" />
        <el-table-column prop="channelRecordNo" label="渠道记录" min-width="210" />
        <el-table-column prop="platformRecordNo" label="平台记录" min-width="210" />
        <el-table-column label="渠道金额" width="110">
          <template #default="{ row }">{{ money(row.channelAmount) }}</template>
        </el-table-column>
        <el-table-column label="平台金额" width="110">
          <template #default="{ row }">{{ money(row.platformAmount) }}</template>
        </el-table-column>
        <el-table-column prop="differenceType" label="差异类型" min-width="180" />
        <el-table-column prop="differenceSummary" label="差异说明" min-width="220" />
        <el-table-column prop="status" label="状态" width="110" />
        <el-table-column prop="resolution" label="人工处理" min-width="200" />
      </el-table>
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

.actions {
  display: flex;
  gap: 12px;
}

@media (max-width: 560px) {
  .actions {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
