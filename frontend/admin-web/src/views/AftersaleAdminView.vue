<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'
import httpClient from '../services/http-client'

interface Aftersale {
  id: number
  aftersaleNo: string
  orderNo: string
  orderItemId: number
  villageId: number
  userId: number
  aftersaleType: string
  reason: string
  status: string
  userConfirmed: boolean | null
  problemLevel: string | null
  resolutionType: string | null
  resolutionSummary: string | null
  compensationAmount: string | null
  compensationBasis: string | null
  negotiatedResult: string | null
}

const villageId = ref(1)
const status = ref('')
const records = ref<Aftersale[]>([])
const loading = ref(false)
const processing = ref('')
const refundAmounts = reactive<Record<string, number>>({})

async function load() {
  loading.value = true
  try {
    const response = await httpClient.get<{ data: Aftersale[] }>('/admin/aftersales', {
      params: { villageId: villageId.value, status: status.value || undefined, limit: 100 },
    })
    records.value = response.data.data
    for (const record of records.value) {
      if (refundAmounts[record.aftersaleNo] === undefined) {
        refundAmounts[record.aftersaleNo] = 0
      }
    }
  } catch {
    ElMessage.error('售后列表加载失败')
  } finally {
    loading.value = false
  }
}

function newIdempotencyKey() {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID()
  }
  return `aftersale-${Date.now()}-${Math.random().toString(16).slice(2)}`
}

function isCancel(error: unknown) {
  return error === 'cancel' || error === 'close'
}

async function refund(record: Aftersale) {
  const amount = refundAmounts[record.aftersaleNo]
  if (!amount || amount <= 0) {
    ElMessage.warning('请输入退款金额')
    return
  }
  processing.value = record.aftersaleNo
  try {
    await httpClient.post(`/aftersales/${record.aftersaleNo}/refund`, { amount }, {
      headers: { 'Idempotency-Key': newIdempotencyKey() },
    })
    ElMessage.success('退款已处理')
    await load()
  } catch {
    ElMessage.error('退款失败，请检查权限、售后状态或退款金额')
  } finally {
    processing.value = ''
  }
}

async function processOutbound(record: Aftersale, action: 'reissue' | 'exchange') {
  try {
    const qtyResult = await ElMessageBox.prompt('请输入售后出库数量', action === 'reissue' ? '确认补发' : '确认换货', {
      inputValue: '1',
      inputPattern: /^[1-9]\d*$/,
      inputErrorMessage: '数量必须为正整数',
    })
    const remarkResult = await ElMessageBox.prompt('请输入备注（可留空）', '处理备注', {
      inputValue: '',
    })
    processing.value = record.aftersaleNo
    await httpClient.post(
      `/admin/aftersales/${record.aftersaleNo}/${action}`,
      { quantity: Number(qtyResult.value), remark: remarkResult.value || null },
    )
    ElMessage.success(action === 'reissue' ? '补发出库已记录' : '换货出库已记录')
    await load()
  } catch (error) {
    if (!isCancel(error)) {
      ElMessage.error('售后出库处理失败，请检查权限、类型或库存')
    }
  } finally {
    processing.value = ''
  }
}

async function processCompensation(record: Aftersale) {
  try {
    const amountResult = await ElMessageBox.prompt('请输入补偿金额', '商品补偿', {
      inputPattern: /^\d+(\.\d{1,2})?$/,
      inputErrorMessage: '请输入最多两位小数的金额',
    })
    const levelResult = await ElMessageBox.prompt('请输入问题等级（如 MINOR/MAJOR）', '商品补偿', {
      inputValue: 'MINOR',
    })
    const basisResult = await ElMessageBox.prompt('请输入计算依据', '商品补偿', {
      inputPlaceholder: '例如：按受损部分对应金额计算',
    })
    const negotiatedResult = await ElMessageBox.prompt('请输入协商结果', '商品补偿', {
      inputPlaceholder: '例如：双方协商补偿 5 元',
    })
    processing.value = record.aftersaleNo
    await httpClient.post(
      `/admin/aftersales/${record.aftersaleNo}/compensation`,
      {
        amount: Number(amountResult.value),
        problemLevel: levelResult.value,
        compensationBasis: basisResult.value,
        negotiatedResult: negotiatedResult.value,
        remark: null,
      },
      { headers: { 'Idempotency-Key': newIdempotencyKey() } },
    )
    ElMessage.success('商品补偿已处理')
    await load()
  } catch (error) {
    if (!isCancel(error)) {
      ElMessage.error('商品补偿失败，请检查权限、金额或必填说明')
    }
  } finally {
    processing.value = ''
  }
}

onMounted(load)
</script>

<template>
  <el-card>
    <template #header>售后管理</template>
    <el-form inline @submit.prevent="load">
      <el-form-item label="村庄 ID">
        <el-input-number v-model="villageId" :min="1" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="status" clearable placeholder="全部状态" style="width: 150px">
          <el-option label="待处理" value="PENDING" />
          <el-option label="已完成" value="COMPLETED" />
        </el-select>
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="load">查询</el-button>
    </el-form>

    <el-table v-loading="loading" :data="records" empty-text="当前村暂无售后单">
      <el-table-column prop="aftersaleNo" label="售后单号" min-width="210" />
      <el-table-column prop="orderNo" label="订单号" min-width="210" />
      <el-table-column prop="orderItemId" label="明细 ID" width="90" />
      <el-table-column prop="aftersaleType" label="类型" width="140" />
      <el-table-column prop="reason" label="原因" min-width="130" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column prop="resolutionSummary" label="处理结果" min-width="160" />
      <el-table-column label="补偿金额" width="110">
        <template #default="{ row }">{{ row.compensationAmount ?? '-' }}</template>
      </el-table-column>
      <el-table-column label="用户确认" width="100">
        <template #default="{ row }">
          {{ row.status === 'COMPLETED' ? (row.userConfirmed ? '已确认' : '未确认') : '-' }}
        </template>
      </el-table-column>
      <el-table-column label="退款金额" width="160">
        <template #default="{ row }">
          <el-input-number
            v-if="row.aftersaleType === 'RETURN_REFUND' && row.status === 'PENDING'"
            v-model="refundAmounts[row.aftersaleNo]"
            :min="0"
            :precision="2"
            size="small"
          />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="处理操作" width="120">
        <template #default="{ row }">
          <el-button
            v-if="row.aftersaleType === 'RETURN_REFUND'"
            type="primary"
            size="small"
            :loading="processing === row.aftersaleNo"
            :disabled="row.status !== 'PENDING'"
            @click="refund(row)"
          >退款</el-button>
          <el-button
            v-else-if="row.aftersaleType === 'REISSUE'"
            type="primary"
            size="small"
            :loading="processing === row.aftersaleNo"
            :disabled="row.status !== 'PENDING'"
            @click="processOutbound(row, 'reissue')"
          >补发</el-button>
          <el-button
            v-else-if="row.aftersaleType === 'EXCHANGE'"
            type="primary"
            size="small"
            :loading="processing === row.aftersaleNo"
            :disabled="row.status !== 'PENDING'"
            @click="processOutbound(row, 'exchange')"
          >换货</el-button>
          <el-button
            v-else-if="row.aftersaleType === 'COMPENSATION'"
            type="primary"
            size="small"
            :loading="processing === row.aftersaleNo"
            :disabled="row.status !== 'PENDING'"
            @click="processCompensation(row)"
          >补偿</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
