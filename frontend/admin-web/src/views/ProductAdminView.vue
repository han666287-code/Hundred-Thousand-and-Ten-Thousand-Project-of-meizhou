<script setup lang="ts">
import { onMounted, ref } from 'vue'
import httpClient from '../services/http-client'

interface Product {
  id: number
  name: string
  salePrice: string
  origin: string
  status: string
}

const villageId = ref(1)
const products = ref<Product[]>([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const response = await httpClient.get<{ data: Product[] }>('/products', {
      params: { villageId: villageId.value },
    })
    products.value = response.data.data
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <el-card>
    <template #header>商品监管</template>
    <el-form inline @submit.prevent="load">
      <el-form-item label="村庄 ID">
        <el-input-number v-model="villageId" :min="1" />
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="load">查询</el-button>
    </el-form>
    <el-table :data="products" empty-text="当前村没有在售商品">
      <el-table-column prop="name" label="商品" />
      <el-table-column prop="salePrice" label="销售价" width="120" />
      <el-table-column prop="origin" label="产地" />
      <el-table-column prop="status" label="状态" width="120" />
    </el-table>
  </el-card>
</template>
