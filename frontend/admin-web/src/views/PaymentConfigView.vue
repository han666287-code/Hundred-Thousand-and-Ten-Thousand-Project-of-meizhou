<script setup lang="ts">
import { onMounted, ref } from 'vue'
import httpClient from '../services/http-client'

interface PaymentConfigStatus {
  provider: string
  channelConfigured: boolean
  realPaymentEnabled: boolean
  message: string
  gapCode: string
}

const status = ref<PaymentConfigStatus | null>(null)
const loading = ref(false)
const error = ref('')

async function load() {
  loading.value = true
  error.value = ''
  try {
    const response = await httpClient.get<{ data: PaymentConfigStatus }>('/admin/payments/config-status')
    status.value = response.data.data
  } catch {
    error.value = '支付配置状态加载失败（需要 payment:manage 权限）'
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>支付配置（只读）</template>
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
  </el-card>
</template>

<style scoped>
.error-alert,
.config-detail {
  margin-top: 16px;
}
</style>
