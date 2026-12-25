<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { onMounted, ref } from 'vue'
import httpClient from '../services/http-client'

interface PaymentConfigStatus {
  provider: string
  channelConfigured: boolean
  realPaymentEnabled: boolean
  message: string
  gapCode: string
}

interface PaymentException {
  id: number
  exceptionNo: string
  orderNo: string
  paymentPlanNo: string | null
  channelTransactionNo: string | null
  exceptionType: string
  payload: string | null
  status: string
  resolution: string | null
  createdAt: string
}

interface RecoverySummary {
  checked: number
  recovered: number
  closed: number
  pending: number
  unknown: number
  skipped: number
}

const status = ref<PaymentConfigStatus | null>(null)
const exceptions = ref<PaymentException[]>([])
const recoverySummary = ref<RecoverySummary | null>(null)
const loading = ref(false)
const recovering = ref(false)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [configResponse, exceptionResponse] = await Promise.all([
      httpClient.get<{ data: PaymentConfigStatus }>('/admin/payments/config-status'),
      httpClient.get<{ data: PaymentException[] }>('/admin/payments/exceptions', {
        params: { status: 'OPEN', limit: 100 },
      }),
    ])
    status.value = configResponse.data.data
    exceptions.value = exceptionResponse.data.data
  } catch {
    error.value = '支付配置状态加载失败（需要 payment:manage 权限）'
  } finally {
    loading.value = false
  }
}

async function recoverExpired() {
  recovering.value = true
  try {
    const response = await httpClient.post<{ data: RecoverySummary }>(
      '/admin/payments/recovery/expired',
      null,
      { params: { limit: 100 } },
    )
    recoverySummary.value = response.data.data
    ElMessage.success('超时支付核实完成')
    await load()
  } catch {
    ElMessage.error('超时支付核实失败')
  } finally {
    recovering.value = false
  }
}

async function resolveException(record: PaymentException) {
  try {
    const { value } = await ElMessageBox.prompt('请输入人工处理说明', '处理支付异常', {
      inputPlaceholder: '例如：已联系支付渠道确认退款',
      inputValidator: (value) => Boolean(value && value.trim()) || '处理说明不能为空',
    })
    await httpClient.post(`/admin/payments/exceptions/${record.exceptionNo}/resolve`, { resolution: value })
    ElMessage.success('异常单已标记为已处理')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('处理支付异常失败')
    }
  }
}

onMounted(load)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>支付配置与异常队列</template>
    <el-alert
      title="真实支付按 GAP-006 保持关闭；页面不展示任何密钥，不提供真实资金操作。"
      type="warning"
      :closable="false"
    />
    <el-alert v-if="error" class="error-alert" :title="error" type="error" :closable="false" />
    <el-descriptions v-if="status" :column="2" border class="config-detail">
      <el-descriptions-item label="当前渠道">{{ status.provider }}</el-descriptions-item>
      <el-descriptions-item label="渠道是否可用">{{ status.channelConfigured ? '是' : '否' }}</el-descriptions-item>
      <el-descriptions-item label="真实支付启用">{{ status.realPaymentEnabled ? '是' : '否' }}</el-descriptions-item>
      <el-descriptions-item label="阻断项">{{ status.gapCode }}</el-descriptions-item>
      <el-descriptions-item label="说明" :span="2">{{ status.message }}</el-descriptions-item>
    </el-descriptions>

    <div class="actions">
      <el-button type="primary" :loading="recovering" @click="recoverExpired">核实超时支付</el-button>
      <el-button @click="load">刷新</el-button>
    </div>
    <el-alert
      v-if="recoverySummary"
      class="error-alert"
      :title="`已检查 ${recoverySummary.checked} 笔：恢复成功 ${recoverySummary.recovered}，关单 ${recoverySummary.closed}，仍待支付 ${recoverySummary.pending}，未知 ${recoverySummary.unknown}，跳过 ${recoverySummary.skipped}`"
      type="info"
      :closable="false"
    />

    <h3 class="section-title">支付异常队列</h3>
    <el-table :data="exceptions" empty-text="暂无待处理支付异常">
      <el-table-column prop="exceptionNo" label="异常单号" min-width="220" />
      <el-table-column prop="orderNo" label="订单号" min-width="220" />
      <el-table-column prop="exceptionType" label="类型" min-width="180" />
      <el-table-column prop="payload" label="说明" min-width="220" />
      <el-table-column prop="createdAt" label="创建时间" min-width="180" />
      <el-table-column label="操作" width="120">
        <template #default="{ row }">
          <el-button type="primary" size="small" @click="resolveException(row)">人工处理</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<style scoped>
.error-alert,
.config-detail {
  margin-top: 16px;
}

.actions {
  margin-top: 16px;
}

.section-title {
  margin: 24px 0 12px;
  font-size: 16px;
}
</style>
