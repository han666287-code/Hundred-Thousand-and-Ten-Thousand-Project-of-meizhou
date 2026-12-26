<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import {
  getWallet,
  getWalletLedger,
  getWalletReconciliation,
  type DecimalValue,
  type WalletAccount,
  type WalletLedgerEntry,
  type WalletReconciliation,
} from '../teacher-wallet-api'

const query = reactive({ teacherId: null as number | null, limit: 100 })
const wallet = ref<WalletAccount | null>(null)
const reconciliation = ref<WalletReconciliation | null>(null)
const ledger = ref<WalletLedgerEntry[]>([])
const loading = ref(false)
const error = ref('')

function money(value: DecimalValue | null | undefined) {
  if (value === null || value === undefined) {
    return '-'
  }
  return Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })
}

function statusType(status: string) {
  if (status === 'ACTIVE') return 'success'
  if (status === 'NOT_OPENED') return 'info'
  return 'warning'
}

async function search() {
  if (!query.teacherId || query.teacherId <= 0) {
    ElMessage.warning('请输入教师编号')
    return
  }
  loading.value = true
  error.value = ''
  try {
    const [walletResult, ledgerResult, reconciliationResult] =
      await Promise.all([
        getWallet(query.teacherId),
        getWalletLedger(query.teacherId, query.limit),
        getWalletReconciliation(query.teacherId),
      ])
    wallet.value = walletResult
    ledger.value = ledgerResult
    reconciliation.value = reconciliationResult
  } catch (requestError) {
    wallet.value = null
    reconciliation.value = null
    ledger.value = []
    error.value = apiErrorMessage(
      requestError,
      '教师虚拟币账户加载失败，请检查教师编号、权限和组织范围',
    )
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-form inline @submit.prevent="search">
      <el-form-item label="教师编号" required>
        <el-input-number
          v-model="query.teacherId"
          :min="1"
          :controls="false"
          placeholder="请输入教师档案编号"
        />
      </el-form-item>
      <el-form-item label="最近分录">
        <el-input-number
          v-model="query.limit"
          :min="1"
          :max="200"
          :step="20"
        />
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="search">
        查询账户
      </el-button>
    </el-form>

    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <template v-if="wallet && reconciliation">
      <div class="metric-grid">
        <el-statistic
          title="可用余额"
          :value="Number(wallet.availableBalance)"
          :precision="2"
        />
        <el-statistic
          title="冻结余额"
          :value="Number(wallet.frozenBalance)"
          :precision="2"
        />
        <el-statistic
          title="余额合计"
          :value="Number(wallet.totalBalance)"
          :precision="2"
        />
        <div class="status-box">
          <span>账户状态</span>
          <el-tag :type="statusType(wallet.status)" effect="plain">
            {{ wallet.status }}
          </el-tag>
        </div>
      </div>

      <el-descriptions :column="2" border>
        <el-descriptions-item label="账户编号">
          {{ wallet.accountNo ?? '尚未开户' }}
        </el-descriptions-item>
        <el-descriptions-item label="账户版本">
          {{ wallet.version }}
        </el-descriptions-item>
        <el-descriptions-item label="组织编号">
          {{ wallet.organizationId }}
        </el-descriptions-item>
        <el-descriptions-item label="账本分录数">
          {{ reconciliation.ledgerEntryCount }}
        </el-descriptions-item>
        <el-descriptions-item label="账户可用/账本可用">
          {{ money(reconciliation.accountAvailableBalance) }} /
          {{ money(reconciliation.ledgerAvailableBalance) }}
        </el-descriptions-item>
        <el-descriptions-item label="账户冻结/账本冻结">
          {{ money(reconciliation.accountFrozenBalance) }} /
          {{ money(reconciliation.ledgerFrozenBalance) }}
        </el-descriptions-item>
      </el-descriptions>

      <el-alert
        :title="reconciliation.balanced ? '余额与账本汇总一致' : '余额与账本汇总不一致'"
        :type="reconciliation.balanced ? 'success' : 'error'"
        :closable="false"
      />

      <el-table
        :data="ledger"
        empty-text="暂无账本分录"
        max-height="520"
      >
        <el-table-column prop="ledgerNo" label="分录号" min-width="220" />
        <el-table-column prop="entryType" label="分录类型" min-width="150" />
        <el-table-column prop="businessType" label="业务类型" min-width="170" />
        <el-table-column prop="businessNo" label="业务编号" min-width="210" />
        <el-table-column label="可用变动" width="120">
          <template #default="{ row }">{{ money(row.deltaAvailable) }}</template>
        </el-table-column>
        <el-table-column label="变动后可用" width="130">
          <template #default="{ row }">{{ money(row.availableAfter) }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="180" />
        <el-table-column label="发生时间" min-width="180">
          <template #default="{ row }">
            {{ formatUtcDateTime(row.occurredAt) }}
          </template>
        </el-table-column>
      </el-table>
    </template>

    <el-empty
      v-else-if="!loading"
      description="请输入教师编号查询账户与余额核对"
    />
  </div>
</template>

<style scoped>
.panel-stack {
  display: grid;
  gap: 16px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(140px, 1fr));
  gap: 12px;
}

.status-box {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 8px;
  color: #909399;
  font-size: 13px;
}

@media (max-width: 860px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(120px, 1fr));
  }
}

@media (max-width: 520px) {
  .metric-grid {
    grid-template-columns: 1fr;
  }
}
</style>
