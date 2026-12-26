<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  confirmCommissionAdjustment,
  getCommissionAccrual,
  listCommissionAdjustments,
  type CommissionAccrual,
  type CommissionAdjustment,
  type DecimalValue,
} from '../finance-api'

const session = useSessionStore()
const orderNo = ref('')
const accrual = ref<CommissionAccrual | null>(null)
const adjustments = ref<CommissionAdjustment[]>([])
const loading = ref(false)
const searched = ref(false)
const error = ref('')
const confirmVisible = ref(false)
const confirming = ref(false)
const selectedAdjustment = ref<CommissionAdjustment | null>(null)
const confirmForm = ref({
  baseReduction: '',
  adjustmentAmount: '',
  reason: '',
})

const canAdjust = computed(() =>
  hasPermission(session.permissions, 'finance:commission:adjust'),
)

function money(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : Number(value).toLocaleString('zh-CN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 10,
      })
}

function rate(value: DecimalValue | null | undefined) {
  return value === null || value === undefined
    ? '-'
    : `${(Number(value) * 100).toFixed(4)}%`
}

async function search() {
  if (!orderNo.value.trim()) {
    ElMessage.warning('请输入订单号')
    return
  }
  loading.value = true
  error.value = ''
  try {
    const normalized = orderNo.value.trim()
    const [accrualResult, adjustmentResult] = await Promise.all([
      getCommissionAccrual(normalized),
      listCommissionAdjustments(normalized),
    ])
    accrual.value = accrualResult
    adjustments.value = adjustmentResult
    searched.value = true
  } catch (requestError) {
    accrual.value = null
    adjustments.value = []
    searched.value = true
    error.value = apiErrorMessage(
      requestError,
      '佣金计提与调整加载失败，请检查订单号、村庄范围和权限',
    )
  } finally {
    loading.value = false
  }
}

function openConfirm(row: CommissionAdjustment) {
  selectedAdjustment.value = row
  confirmForm.value = {
    baseReduction: '',
    adjustmentAmount: '',
    reason: '',
  }
  confirmVisible.value = true
}

function validBaseReduction(value: string) {
  return /^\d+(\.\d{1,2})?$/.test(value.trim())
}

function validAdjustment(value: string) {
  return /^-?\d+(\.\d{1,10})?$/.test(value.trim())
}

async function confirm() {
  if (!selectedAdjustment.value) {
    return
  }
  if (
    !validBaseReduction(confirmForm.value.baseReduction)
    || !validAdjustment(confirmForm.value.adjustmentAmount)
    || !confirmForm.value.reason.trim()
  ) {
    ElMessage.warning('请填写合法基数减少额、人工调整金额和确认原因')
    return
  }
  confirming.value = true
  error.value = ''
  try {
    await confirmCommissionAdjustment(selectedAdjustment.value.adjustmentNo, {
      baseReduction: confirmForm.value.baseReduction.trim(),
      adjustmentAmount: confirmForm.value.adjustmentAmount.trim(),
      reason: confirmForm.value.reason.trim(),
    })
    ElMessage.success('退款佣金调整已确认并追加留痕')
    confirmVisible.value = false
    await search()
  } catch (requestError) {
    error.value = apiErrorMessage(
      requestError,
      '佣金调整确认失败，请检查累计基数、状态和调整权限',
    )
  } finally {
    confirming.value = false
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-form inline @submit.prevent="search">
      <el-form-item label="订单号" required>
        <el-input
          v-model="orderNo"
          clearable
          placeholder="请输入完整订单号"
          @keyup.enter="search"
        />
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="search">
        查询计提
      </el-button>
    </el-form>

    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <el-empty
      v-if="!accrual && searched && !error && !loading"
      description="该订单暂无佣金计提记录"
    />

    <template v-if="accrual">
      <el-descriptions :column="3" border title="佣金计提">
        <el-descriptions-item label="计提编号">
          {{ accrual.accrualNo }}
        </el-descriptions-item>
        <el-descriptions-item label="订单号">
          {{ accrual.orderNo }}
        </el-descriptions-item>
        <el-descriptions-item label="村庄编号">
          {{ accrual.villageId }}
        </el-descriptions-item>
        <el-descriptions-item label="商品微信金额">
          {{ money(accrual.productWechatAmount) }}
        </el-descriptions-item>
        <el-descriptions-item label="商品虚拟币金额">
          {{ money(accrual.productVirtualAmount) }}
        </el-descriptions-item>
        <el-descriptions-item label="佣金基数">
          {{ money(accrual.commissionBase) }}
        </el-descriptions-item>
        <el-descriptions-item label="佣金比例">
          {{ rate(accrual.commissionRate) }}
        </el-descriptions-item>
        <el-descriptions-item label="未舍入应计金额">
          {{ money(accrual.accruedAmount) }}
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          {{ accrual.status }}
        </el-descriptions-item>
        <el-descriptions-item label="舍入状态">
          {{ accrual.roundingStatus }}
        </el-descriptions-item>
        <el-descriptions-item label="结算状态">
          {{ accrual.settlementStatus }}
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">
          {{ formatUtcDateTime(accrual.createdAt) }}
        </el-descriptions-item>
      </el-descriptions>

      <h3 class="section-title">退款追加调整</h3>
      <el-table :data="adjustments" empty-text="暂无退款佣金调整">
        <el-table-column prop="adjustmentNo" label="调整编号" min-width="220" />
        <el-table-column prop="refundNo" label="退款单号" min-width="220" />
        <el-table-column prop="adjustmentType" label="类型" min-width="160" />
        <el-table-column label="退款金额" width="120">
          <template #default="{ row }">{{ money(row.refundAmount) }}</template>
        </el-table-column>
        <el-table-column label="基数减少额" width="130">
          <template #default="{ row }">{{ money(row.baseReduction) }}</template>
        </el-table-column>
        <el-table-column label="调整金额" width="130">
          <template #default="{ row }">{{ money(row.adjustmentAmount) }}</template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="170" />
        <el-table-column prop="reason" label="退款原因" min-width="180" />
        <el-table-column prop="confirmReason" label="确认说明" min-width="180" />
        <el-table-column label="创建时间" min-width="180">
          <template #default="{ row }">
            {{ formatUtcDateTime(row.createdAt) }}
          </template>
        </el-table-column>
        <el-table-column
          v-if="canAdjust"
          label="操作"
          width="110"
          fixed="right"
        >
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING_CONFIRMATION'"
              link
              type="primary"
              @click="openConfirm(row)"
            >
              人工确认
            </el-button>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
    </template>

    <el-dialog
      v-model="confirmVisible"
      title="确认退款佣金调整"
      width="min(560px, calc(100vw - 32px))"
      destroy-on-close
    >
      <el-alert
        title="调整金额由授权人员人工填写，系统不自动舍入、冲正或结算。"
        type="warning"
        :closable="false"
      />
      <el-form class="confirm-form" label-position="top">
        <el-form-item label="佣金基数减少额" required>
          <el-input
            v-model="confirmForm.baseReduction"
            inputmode="decimal"
            placeholder="0.00"
          />
        </el-form-item>
        <el-form-item label="人工调整金额" required>
          <el-input
            v-model="confirmForm.adjustmentAmount"
            inputmode="decimal"
            placeholder="例如 -2.50"
          />
        </el-form-item>
        <el-form-item label="确认原因" required class="full-row">
          <el-input
            v-model="confirmForm.reason"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="confirmVisible = false">取消</el-button>
        <el-button type="primary" :loading="confirming" @click="confirm">
          确认调整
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

.section-title {
  margin: 4px 0 0;
  font-size: 16px;
}

.confirm-form {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
  margin-top: 16px;
}

.full-row {
  grid-column: 1 / -1;
}

@media (max-width: 560px) {
  .confirm-form {
    grid-template-columns: 1fr;
  }
}
</style>
