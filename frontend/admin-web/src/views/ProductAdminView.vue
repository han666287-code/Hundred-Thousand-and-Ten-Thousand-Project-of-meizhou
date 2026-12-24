<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import httpClient from '../services/http-client'
import { useSessionStore } from '../stores/session'

interface Product {
  id: number
  name: string
  salePrice: string
  origin: string
  status: string
  tagIds: number[]
  mediaFileNos: string[]
}

interface Qualification {
  id: number
  productId: number
  qualificationName: string
  fileNo: string
  status: string
  rejectReason: string | null
}

const session = useSessionStore()
const villageId = ref(1)
const products = ref<Product[]>([])
const loading = ref(false)
const selectedProductId = ref<number | null>(null)
const qualifications = ref<Qualification[]>([])
const canReview = computed(() => session.permissions.includes('product:qualification:review'))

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

async function setMedia(row: Product) {
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入商品图片的文件编号，多个用英文逗号分隔',
      '设置商品图片',
      { inputValue: (row.mediaFileNos ?? []).join(',') },
    )
    const fileNos = value.split(',').map((item) => item.trim()).filter(Boolean)
    await httpClient.put(`/products/${row.id}/media`, { fileNos })
    ElMessage.success('商品图片已更新')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('商品图片设置失败，请检查文件归属或图片类型')
    }
  }
}

async function submitQualification(row: Product) {
  try {
    const nameResult = await ElMessageBox.prompt('请输入资质名称', '提交商品资质')
    const fileResult = await ElMessageBox.prompt('请输入资质文件编号', '提交商品资质')
    await httpClient.post(`/products/${row.id}/qualifications`, {
      qualificationName: nameResult.value,
      fileNo: fileResult.value,
    })
    ElMessage.success('资质已提交，等待平台审核')
    await loadQualifications(row)
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('资质提交失败，请检查文件归属或类型')
    }
  }
}

async function loadQualifications(row: Product) {
  try {
    const response = await httpClient.get<{ data: Qualification[] }>(
      `/admin/products/${row.id}/qualifications`,
    )
    selectedProductId.value = row.id
    qualifications.value = response.data.data
  } catch {
    ElMessage.error('资质列表加载失败')
  }
}

async function review(row: Qualification, decision: 'APPROVE' | 'REJECT') {
  try {
    let rejectReason: string | null = null
    if (decision === 'REJECT') {
      const result = await ElMessageBox.prompt('请输入拒绝原因', '拒绝资质', {
        inputValidator: (value) => Boolean(value && value.trim()) || '拒绝原因不能为空',
      })
      rejectReason = result.value
    }
    await httpClient.post(`/admin/products/qualifications/${row.id}/review`, {
      decision,
      rejectReason,
    })
    ElMessage.success(decision === 'APPROVE' ? '资质已通过' : '资质已拒绝')
    const product = products.value.find((item) => item.id === selectedProductId.value)
    if (product) {
      await loadQualifications(product)
    }
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('资质审核失败')
    }
  }
}

onMounted(load)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>商品监管</template>
    <el-form inline @submit.prevent="load">
      <el-form-item label="村庄 ID">
        <el-input-number v-model="villageId" :min="1" />
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="load">查询</el-button>
    </el-form>
    <el-table :data="products" empty-text="当前村没有在售商品">
      <el-table-column prop="name" label="商品" min-width="160" />
      <el-table-column prop="salePrice" label="销售价" width="110" />
      <el-table-column prop="origin" label="产地" min-width="160" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column label="图片" width="80">
        <template #default="{ row }">{{ row.mediaFileNos?.length ?? 0 }}</template>
      </el-table-column>
      <el-table-column label="标签" width="80">
        <template #default="{ row }">{{ row.tagIds?.length ?? 0 }}</template>
      </el-table-column>
      <el-table-column label="操作" width="310">
        <template #default="{ row }">
          <el-button size="small" @click="setMedia(row)">设置图片</el-button>
          <el-button size="small" @click="submitQualification(row)">提交资质</el-button>
          <el-button size="small" type="primary" @click="loadQualifications(row)">查看资质</el-button>
        </template>
      </el-table-column>
    </el-table>

    <template v-if="selectedProductId">
      <h3 class="section-title">商品资质审核（商品 ID {{ selectedProductId }}）</h3>
      <el-table :data="qualifications" empty-text="该商品暂无资质记录">
        <el-table-column prop="qualificationName" label="资质名称" min-width="180" />
        <el-table-column prop="fileNo" label="文件编号" min-width="200" />
        <el-table-column prop="status" label="审核状态" width="130" />
        <el-table-column prop="rejectReason" label="拒绝原因" min-width="180" />
        <el-table-column label="操作" width="170">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING' && canReview">
              <el-button type="primary" size="small" @click="review(row, 'APPROVE')">通过</el-button>
              <el-button type="danger" size="small" @click="review(row, 'REJECT')">拒绝</el-button>
            </template>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
    </template>
  </el-card>
</template>

<style scoped>
.section-title {
  margin: 24px 0 12px;
  font-size: 16px;
}
</style>
