<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { onMounted, reactive, ref, watch } from 'vue'
import httpClient from '../services/http-client'
import { useVillageContext } from '../composables/useVillageContext'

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

interface InventoryWarning {
  id: number
  villageId: number
  productId: number
  availableQuantity: number
  reservedQuantity: number
  warningThreshold: number | null
  warningType: 'LOW_STOCK' | 'SOLD_OUT'
}

const { villageId } = useVillageContext()
const stocks = ref<InventoryStock[]>([])
const warnings = ref<InventoryWarning[]>([])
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
    const [stockResponse, warningResponse] = await Promise.all([
      httpClient.get<{ data: InventoryStock[] }>('/inventory', {
        params: { villageId: villageId.value },
      }),
      httpClient.get<{ data: InventoryWarning[] }>('/inventory/warnings', {
        params: { villageId: villageId.value },
      }),
    ])
    stocks.value = stockResponse.data.data
    warnings.value = warningResponse.data.data
  } catch {
    ElMessage.error('库存或预警信息加载失败')
  } finally {
    loading.value = false
  }
}

function warningTypeLabel(type: InventoryWarning['warningType']) {
  return type === 'SOLD_OUT' ? '已售罄' : '低库存'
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

watch(villageId, load)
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

    <el-alert
      v-if="warnings.length"
      class="warning-summary"
      type="warning"
      :closable="false"
      :title="`当前村有 ${warnings.length} 项库存预警`"
    />

    <h3 class="section-title">库存预警</h3>
    <el-table :data="warnings" empty-text="当前村暂无库存预警">
      <el-table-column prop="productId" label="商品 ID" width="100" />
      <el-table-column label="预警类型" width="120">
        <template #default="{ row }">{{ warningTypeLabel(row.warningType) }}</template>
      </el-table-column>
      <el-table-column prop="availableQuantity" label="可用库存" width="110" />
      <el-table-column prop="reservedQuantity" label="预占库存" width="110" />
      <el-table-column label="预警阈值" width="120">
        <template #default="{ row }">{{ row.warningThreshold ?? '未配置' }}</template>
      </el-table-column>
    </el-table>

    <h3 class="section-title">库存台账</h3>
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

.warning-summary {
  margin-bottom: 16px;
}

.section-title {
  margin: 20px 0 12px;
  font-size: 16px;
}
</style>
