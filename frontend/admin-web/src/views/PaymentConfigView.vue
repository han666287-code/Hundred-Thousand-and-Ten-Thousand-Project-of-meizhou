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
  merchantConfigCount: number
  realMerchantActivationBlocked: boolean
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

interface MerchantConfig {
  merchantConfigNo: string
  channel: string
  providerMode: string
  serviceProviderId: string
  merchantId: string | null
  subMerchantId: string | null
  appId: string
  legalEntityName: string
  scopeType: string
  scopeId: number
  credentialRef: string
  credentialVersion: string | null
  status: string
  version: number
  createdAt: string
}

interface RefundOrder {
  refundNo: string
  orderNo: string
  paymentPlanNo: string
  aftersaleNo: string | null
  amount: string
  wechatRefundAmount: string
  virtualCurrencyRefundAmount: string
  merchantConfigNo: string | null
  status: string
  channelRefundNo: string | null
  failureReason: string | null
  idempotencyKey: string
  createdAt: string
}

const status = ref<PaymentConfigStatus | null>(null)
const exceptions = ref<PaymentException[]>([])
const recoverySummary = ref<RecoverySummary | null>(null)
const merchants = ref<MerchantConfig[]>([])
const refunds = ref<RefundOrder[]>([])
const loading = ref(false)
const recovering = ref(false)
const registeringMerchant = ref(false)
const error = ref('')
const refundOrderNo = ref('')
const merchantForm = ref({
  channel: 'WECHAT',
  providerMode: 'SERVICE_PROVIDER',
  serviceProviderId: '',
  merchantId: '',
  subMerchantId: '',
  appId: '',
  legalEntityName: '',
  scopeId: '',
  credentialRef: '',
  credentialVersion: 'v1',
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    const [configResponse, exceptionResponse, merchantResponse] = await Promise.all([
      httpClient.get<{ data: PaymentConfigStatus }>('/admin/payments/config-status'),
      httpClient.get<{ data: PaymentException[] }>('/admin/payments/exceptions', {
        params: { status: 'OPEN', limit: 100 },
      }),
      httpClient.get<{ data: MerchantConfig[] }>('/admin/payments/merchants'),
    ])
    status.value = configResponse.data.data
    exceptions.value = exceptionResponse.data.data
    merchants.value = merchantResponse.data.data
  } catch {
    error.value = '支付配置状态加载失败（需要 payment:manage 权限）'
  } finally {
    loading.value = false
  }
}

async function registerMerchant() {
  const form = merchantForm.value
  if (
    !form.serviceProviderId.trim()
    || !form.subMerchantId.trim()
    || !form.appId.trim()
    || !form.legalEntityName.trim()
    || !form.scopeId.trim()
    || !form.credentialRef.trim()
  ) {
    ElMessage.error('请填写完整商户元数据和凭证引用')
    return
  }
  registeringMerchant.value = true
  try {
    await httpClient.post('/admin/payments/merchants', {
      ...form,
      merchantId: form.merchantId.trim() || null,
      scopeType: 'VILLAGE',
      scopeId: Number(form.scopeId),
      credentialVersion: form.credentialVersion.trim() || null,
    })
    ElMessage.success('商户元数据草稿已登记，真实支付仍未激活')
    merchantForm.value = {
      ...merchantForm.value,
      serviceProviderId: '',
      merchantId: '',
      subMerchantId: '',
      appId: '',
      legalEntityName: '',
      scopeId: '',
      credentialRef: '',
    }
    await load()
  } catch {
    ElMessage.error('商户元数据登记失败，请检查权限和商户参数')
  } finally {
    registeringMerchant.value = false
  }
}

async function searchRefunds() {
  if (!refundOrderNo.value.trim()) {
    ElMessage.error('请输入订单号')
    return
  }
  try {
    const response = await httpClient.get<{ data: RefundOrder[] }>(
      `/admin/payments/refunds/${encodeURIComponent(refundOrderNo.value.trim())}`,
    )
    refunds.value = response.data.data
  } catch {
    refunds.value = []
    ElMessage.error('退款记录查询失败')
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
      <el-descriptions-item label="商户配置数量">{{ status.merchantConfigCount }}</el-descriptions-item>
      <el-descriptions-item label="真实商户激活">
        {{ status.realMerchantActivationBlocked ? '受 GAP-006 阻断' : '未确认' }}
      </el-descriptions-item>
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

    <h3 class="section-title">支付商户元数据</h3>
    <el-alert
      title="仅登记商户元数据与凭证引用，不保存或展示密钥；真实商户激活继续受 GAP-006 阻断。"
      type="warning"
      :closable="false"
    />
    <el-form class="merchant-form" label-position="top">
      <el-form-item label="村庄编号">
        <el-input v-model="merchantForm.scopeId" inputmode="numeric" />
      </el-form-item>
      <el-form-item label="平台服务商标识">
        <el-input v-model="merchantForm.serviceProviderId" />
      </el-form-item>
      <el-form-item label="服务商商户号">
        <el-input v-model="merchantForm.merchantId" />
      </el-form-item>
      <el-form-item label="村庄二级商户号">
        <el-input v-model="merchantForm.subMerchantId" />
      </el-form-item>
      <el-form-item label="小程序应用标识">
        <el-input v-model="merchantForm.appId" />
      </el-form-item>
      <el-form-item label="合法经营主体">
        <el-input v-model="merchantForm.legalEntityName" />
      </el-form-item>
      <el-form-item label="凭证引用">
        <el-input v-model="merchantForm.credentialRef" placeholder="vault://payment/..." />
      </el-form-item>
      <el-form-item label="凭证版本">
        <el-input v-model="merchantForm.credentialVersion" />
      </el-form-item>
    </el-form>
    <el-button type="primary" :loading="registeringMerchant" @click="registerMerchant">
      登记商户草稿
    </el-button>
    <el-table :data="merchants" class="merchant-table" empty-text="暂无商户元数据">
      <el-table-column prop="merchantConfigNo" label="配置编号" min-width="210" />
      <el-table-column prop="scopeId" label="村庄" width="100" />
      <el-table-column prop="serviceProviderId" label="服务商" min-width="150" />
      <el-table-column prop="subMerchantId" label="二级商户" min-width="150" />
      <el-table-column prop="appId" label="应用标识" min-width="150" />
      <el-table-column prop="legalEntityName" label="经营主体" min-width="180" />
      <el-table-column prop="credentialRef" label="凭证引用" min-width="230" />
      <el-table-column prop="status" label="状态" width="100" />
      <el-table-column prop="version" label="版本" width="80" />
    </el-table>

    <h3 class="section-title">退款构成查询</h3>
    <el-form inline @submit.prevent="searchRefunds">
      <el-form-item label="订单号">
        <el-input v-model="refundOrderNo" clearable />
      </el-form-item>
      <el-button @click="searchRefunds">查询退款</el-button>
    </el-form>
    <el-table :data="refunds" empty-text="暂无退款记录">
      <el-table-column prop="refundNo" label="退款单号" min-width="210" />
      <el-table-column prop="amount" label="退款总额" width="110" />
      <el-table-column prop="wechatRefundAmount" label="微信退款" width="110" />
      <el-table-column prop="virtualCurrencyRefundAmount" label="虚拟币退款" width="120" />
      <el-table-column prop="merchantConfigNo" label="商户快照" min-width="170" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column prop="channelRefundNo" label="渠道退款号" min-width="210" />
      <el-table-column prop="failureReason" label="失败/未知原因" min-width="200" />
      <el-table-column prop="createdAt" label="创建时间" min-width="180" />
    </el-table>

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

.merchant-form {
  display: grid;
  grid-template-columns: repeat(4, minmax(170px, 1fr));
  gap: 0 16px;
  margin-top: 16px;
}

.merchant-table {
  margin-top: 16px;
}
</style>
