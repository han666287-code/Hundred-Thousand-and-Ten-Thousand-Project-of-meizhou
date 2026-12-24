<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'
import httpClient from '../services/http-client'

interface InventoryStock {
  id: number
  villageId: number
  productId: number
  availableQuantity: number
  reservedQuantity: number
  soldQuantity: number
  warningThreshold: number | null
  version: number
}

const villageId = ref(1)
const stocks = ref<InventoryStock[]>([])
const loading = ref(false)
const adjusting = ref(false)
const adjustment = reactive({
  productId: 1,
  quantity: 0,
  warningThreshold: 10,
  reason: '',
})

async function load() {
  loading.value = true
  try {
    const response = await httpClient.get<{ data: InventoryStock[] }>('/inventory', {
      params: { villageId: villageId.value },
    })
    stocks.value = response.data.data
  } catch {
    ElMessage.error('库存加载失败')
  } finally {
    loading.value = false
  }
}

async function adjust() {
  if (adjustment.quantity === 0) {
    ElMessage.warning('调整数量不能为 0')
    return
  }
  adjusting.value = true
  try {
    await httpClient.post('/inventory/adjust', {
      villageId: villageId.value,
      productId: adjustment.productId,
      quantity: adjustment.quantity,
      warningThreshold: adjustment.warningThreshold,
      reason: adjustment.reason || null,
    })
    ElMessage.success('库存调整成功')
    adjustment.quantity = 0
    adjustment.reason = ''
    await load()
  } catch {
    ElMessage.error('库存调整失败，请检查权限、商品归属或库存是否足够')
  } finally {
    adjusting.value = false
  }
}

onMounted(load)
</script>

<template>
  <el-card>
    <template #header>库存管理</template>
    <el-form inline @submit.prevent="load">
      <el-form-item label="村庄 ID">
        <el-input-number v-model="villageId" :min="1" />
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="load">查询</el-button>
    </el-form>

    <el-table v-loading="loading" :data="stocks" empty-text="当前村暂无库存记录">
      <el-table-column prop="productId" label="商品 ID" width="100" />
      <el-table-column prop="availableQuantity" label="可用库存" />
      <el-table-column prop="reservedQuantity" label="预占库存" />
      <el-table-column prop="soldQuantity" label="已售数量" />
      <el-table-column prop="warningThreshold" label="预警阈值" />
      <el-table-column prop="version" label="版本" width="80" />
    </el-table>

    <el-divider />

    <el-form label-width="110px" class="adjust-form" @submit.prevent="adjust">
      <el-form-item label="商品 ID">
        <el-input-number v-model="adjustment.productId" :min="1" />
      </el-form-item>
      <el-form-item label="调整数量">
        <el-input-number v-model="adjustment.quantity" />
      </el-form-item>
      <el-form-item label="预警阈值">
        <el-input-number v-model="adjustment.warningThreshold" :min="0" />
      </el-form-item>
      <el-form-item label="调整原因">
        <el-input v-model="adjustment.reason" placeholder="库存调整原因" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="adjusting" @click="adjust">调整库存</el-button>
      </el-form-item>
    </el-form>
  </el-card>
</template>

<style scoped>
.adjust-form {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 24px;
}
</style>
