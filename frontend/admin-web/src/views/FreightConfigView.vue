<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import httpClient from '../services/http-client'

interface ConfigRecord {
  scopeType: string
  scopeId: number | null
  configKey: string
  configType: string
  configValue: string | null
  version: number
}

interface DeliveryRegion {
  province: string
  city: string
  district: string
}

const amount = ref('')
const regions = ref<DeliveryRegion[]>([])
const amountVersion = ref<number | null>(null)
const scopeVersion = ref<number | null>(null)
const loading = ref(false)
const saving = ref(false)
const error = ref('')

const complete = computed(() => {
  return Boolean(amount.value.trim())
    && regions.value.length > 0
    && regions.value.every((region) =>
      Boolean(region.province.trim() && region.city.trim() && region.district.trim()))
})

function isRegion(row: DeliveryRegion) {
  return Boolean(row.province.trim() || row.city.trim() || row.district.trim())
}

function parseRegions(value: string | null): DeliveryRegion[] {
  if (!value) {
    return []
  }
  const parsed: unknown = JSON.parse(value)
  if (!Array.isArray(parsed)) {
    throw new Error('invalid scope')
  }
  return parsed.map((item) => {
    if (
      typeof item !== 'object'
      || item === null
      || typeof (item as DeliveryRegion).province !== 'string'
      || typeof (item as DeliveryRegion).city !== 'string'
      || typeof (item as DeliveryRegion).district !== 'string'
    ) {
      throw new Error('invalid scope item')
    }
    return {
      province: (item as DeliveryRegion).province,
      city: (item as DeliveryRegion).city,
      district: (item as DeliveryRegion).district,
    }
  })
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const response = await httpClient.get<{ data: ConfigRecord[] }>('/configs', {
      params: { scopeType: 'PLATFORM' },
    })
    const configs = response.data.data
    const amountConfig = configs.find((item) => item.configKey === 'freight.flat_amount')
    const scopeConfig = configs.find((item) => item.configKey === 'freight.delivery_scope')
    amount.value = amountConfig?.configValue ?? ''
    amountVersion.value = amountConfig?.version ?? null
    scopeVersion.value = scopeConfig?.version ?? null
    try {
      regions.value = parseRegions(scopeConfig?.configValue ?? null)
    } catch {
      regions.value = []
      error.value = '配送范围配置格式异常，请重新填写后保存'
    }
  } catch {
    error.value = '运费配置加载失败（需要 config:read 权限）'
  } finally {
    loading.value = false
  }
}

function addRegion() {
  regions.value.push({ province: '', city: '', district: '' })
}

function removeRegion(index: number) {
  regions.value.splice(index, 1)
}

function normalizedRegions() {
  const rows = regions.value.filter(isRegion)
  for (const row of rows) {
    if (!row.province.trim() || !row.city.trim() || !row.district.trim()) {
      throw new Error('配送地区必须填写完整的省、市、区县')
    }
  }
  return rows.map((row) => ({
    province: row.province.trim(),
    city: row.city.trim(),
    district: row.district.trim(),
  }))
}

async function save() {
  const amountValue = amount.value.trim()
  if (amountValue && !/^\d+(\.\d{1,2})?$/.test(amountValue)) {
    ElMessage.error('运费金额必须为非负数且最多保留两位小数')
    return
  }
  let scope: DeliveryRegion[]
  try {
    scope = normalizedRegions()
  } catch (validationError) {
    ElMessage.error(validationError instanceof Error ? validationError.message : '配送范围不合法')
    return
  }

  saving.value = true
  try {
    await httpClient.put('/configs', {
      scopeType: 'PLATFORM',
      scopeId: null,
      configKey: 'freight.flat_amount',
      configType: 'NUMBER',
      configValue: amountValue || null,
    })
    await httpClient.put('/configs', {
      scopeType: 'PLATFORM',
      scopeId: null,
      configKey: 'freight.delivery_scope',
      configType: 'JSON',
      configValue: scope.length ? JSON.stringify(scope) : null,
    })
    ElMessage.success('运费配置已保存')
    await load()
  } catch {
    ElMessage.error('运费配置保存失败（需要 config:manage 权限）')
  } finally {
    saving.value = false
  }
}

onMounted(load)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>运费规则</template>
    <el-alert
      v-if="!complete"
      title="运费规则未完整配置：结算报价不会生成收费金额。"
      type="warning"
      :closable="false"
    />
    <el-alert v-else title="运费金额与配送范围已完整配置。" type="success" :closable="false" />
    <el-alert v-if="error" class="section-gap" :title="error" type="error" :closable="false" />

    <el-descriptions class="section-gap" :column="2" border>
      <el-descriptions-item label="固定运费版本">
        {{ amountVersion ?? '未配置' }}
      </el-descriptions-item>
      <el-descriptions-item label="配送范围版本">
        {{ scopeVersion ?? '未配置' }}
      </el-descriptions-item>
    </el-descriptions>

    <el-form class="section-gap" label-position="top">
      <el-form-item label="固定运费金额">
        <el-input
          v-model="amount"
          class="amount-input"
          inputmode="decimal"
          placeholder="未配置"
          clearable
        />
      </el-form-item>
      <el-form-item label="配送范围">
        <div class="region-panel">
          <el-table :data="regions" empty-text="未配置配送地区">
            <el-table-column label="省份" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.province" placeholder="省份" />
              </template>
            </el-table-column>
            <el-table-column label="城市" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.city" placeholder="城市" />
              </template>
            </el-table-column>
            <el-table-column label="区县" min-width="180">
              <template #default="{ row }">
                <el-input v-model="row.district" placeholder="区县" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="96">
              <template #default="{ $index }">
                <el-button type="danger" link @click="removeRegion($index)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-button class="add-region" @click="addRegion">添加配送地区</el-button>
        </div>
      </el-form-item>
    </el-form>

    <div class="actions">
      <el-button type="primary" :loading="saving" @click="save">保存配置</el-button>
      <el-button @click="load">刷新</el-button>
    </div>
  </el-card>
</template>

<style scoped>
.section-gap {
  margin-top: 16px;
}

.amount-input {
  width: 240px;
}

.region-panel {
  width: 100%;
}

.add-region {
  margin-top: 12px;
}

.actions {
  margin-top: 20px;
}
</style>
