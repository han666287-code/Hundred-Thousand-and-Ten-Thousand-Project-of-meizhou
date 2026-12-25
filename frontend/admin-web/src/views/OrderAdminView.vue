<script setup lang="ts">
import { ref } from 'vue'
import httpClient from '../services/http-client'

interface Order {
  orderNo: string
  totalAmount: string
  freightAmount: string
  freightRuleVersion: string | null
  payAmount: string
  orderStatus: string
  paymentStatus: string
  deliveryStatus: string
}

const orderNo = ref('')
const order = ref<Order | null>(null)
const error = ref('')

async function search() {
  error.value = ''
  try {
    const response = await httpClient.get<{ data: Order }>(`/admin/orders/${orderNo.value}`)
    order.value = response.data.data
  } catch {
    order.value = null
    error.value = '未找到订单'
  }
}
</script>

<template>
  <el-card>
    <template #header>订单查询</template>
    <el-form inline @submit.prevent="search">
      <el-form-item label="订单号">
        <el-input v-model="orderNo" />
      </el-form-item>
      <el-button type="primary" @click="search">查询</el-button>
    </el-form>
    <el-alert v-if="error" :title="error" type="warning" :closable="false" />
    <el-descriptions v-if="order" :column="2" border>
      <el-descriptions-item label="订单号">{{ order.orderNo }}</el-descriptions-item>
      <el-descriptions-item label="订单状态">{{ order.orderStatus }}</el-descriptions-item>
      <el-descriptions-item label="商品金额">{{ order.totalAmount }}</el-descriptions-item>
      <el-descriptions-item label="运费">{{ order.freightAmount }}</el-descriptions-item>
      <el-descriptions-item label="运费规则版本">
        {{ order.freightRuleVersion ?? '历史订单未记录' }}
      </el-descriptions-item>
      <el-descriptions-item label="应付金额">{{ order.payAmount }}</el-descriptions-item>
      <el-descriptions-item label="支付状态">{{ order.paymentStatus }}</el-descriptions-item>
      <el-descriptions-item label="履约状态">{{ order.deliveryStatus }}</el-descriptions-item>
    </el-descriptions>
  </el-card>
</template>

