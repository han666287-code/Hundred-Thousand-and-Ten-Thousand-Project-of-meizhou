<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import httpClient from '../services/http-client'
import { useSessionStore } from '../stores/session'

interface Product {
  id: number
  productNo: string
  villageId: number
  name: string
  salePrice: string
  status: string
  mediaFileNos: string[]
  scheduledOnAt: string | null
  scheduledOffAt: string | null
  moderationReason: string | null
  moderatedAt: string | null
}

const session = useSessionStore()
const villageId = ref('')
const status = ref('PENDING_REVIEW')
const products = ref<Product[]>([])
const loading = ref(false)
const canModerate = computed(() => session.permissions.includes('product:moderation:review'))

const statusLabels: Record<string, string> = {
  ON_SALE: '在售',
  PENDING_REVIEW: '待人工审核',
  REJECTED: '已拒绝',
  SUSPENDED: '平台已下架',
}

async function load() {
  loading.value = true
  try {
    const response = await httpClient.get<{ data: Product[] }>('/admin/products', {
      params: {
        villageId: villageId.value ? Number(villageId.value) : undefined,
        status: status.value || undefined,
        limit: 200,
      },
    })
    products.value = response.data.data
  } catch {
    ElMessage.error('商品审核列表加载失败')
  } finally {
    loading.value = false
  }
}

async function moderate(row: Product, decision: 'APPROVE' | 'REJECT' | 'SUSPEND') {
  try {
    let reason: string | null = null
    if (decision === 'APPROVE') {
      await ElMessageBox.confirm('确认该商品内容可以公开上架？', '通过商品审核')
    } else {
      const title = decision === 'REJECT' ? '拒绝商品发布' : '平台监督下架'
      const result = await ElMessageBox.prompt('请输入处理原因，操作将写入审计记录', title, {
        inputValidator: (value) => Boolean(value && value.trim()) || '处理原因不能为空',
      })
      reason = result.value
    }
    await httpClient.post(`/admin/products/${row.id}/moderation`, { decision, reason })
    ElMessage.success(
      decision === 'APPROVE' ? '商品审核已通过' : decision === 'REJECT' ? '商品已拒绝' : '商品已下架',
    )
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('商品处理失败')
    }
  }
}

function formatUtc(value: string | null) {
  if (!value) return '-'
  return new Date(`${value}Z`).toLocaleString('zh-CN', { hour12: false })
}

onMounted(load)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>商品内容审核与事后监管</template>
    <el-form inline @submit.prevent="load">
      <el-form-item label="村庄 ID">
        <el-input v-model="villageId" clearable placeholder="全部村庄" style="width: 130px" />
      </el-form-item>
      <el-form-item label="商品状态">
        <el-select v-model="status" clearable placeholder="全部状态" style="width: 180px">
          <el-option label="待人工审核" value="PENDING_REVIEW" />
          <el-option label="在售" value="ON_SALE" />
          <el-option label="已拒绝" value="REJECTED" />
          <el-option label="平台已下架" value="SUSPENDED" />
        </el-select>
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="load">查询</el-button>
    </el-form>

    <el-table :data="products" empty-text="当前条件下没有商品">
      <el-table-column prop="villageId" label="村庄 ID" width="90" />
      <el-table-column prop="productNo" label="商品编号" min-width="210" />
      <el-table-column prop="name" label="商品名称" min-width="180" />
      <el-table-column prop="salePrice" label="销售价" width="100" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">{{ statusLabels[row.status] ?? row.status }}</template>
      </el-table-column>
      <el-table-column label="图片" width="80">
        <template #default="{ row }">{{ row.mediaFileNos?.length ?? 0 }}</template>
      </el-table-column>
      <el-table-column prop="moderationReason" label="处理原因" min-width="220" />
      <el-table-column label="处理时间" width="180">
        <template #default="{ row }">{{ formatUtc(row.moderatedAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <template v-if="canModerate && row.status === 'PENDING_REVIEW'">
            <el-button type="primary" size="small" @click="moderate(row, 'APPROVE')">
              通过
            </el-button>
            <el-button type="danger" size="small" @click="moderate(row, 'REJECT')">
              拒绝
            </el-button>
          </template>
          <el-button
            v-else-if="canModerate && row.status === 'ON_SALE'"
            type="danger"
            size="small"
            @click="moderate(row, 'SUSPEND')"
          >
            监督下架
          </el-button>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
