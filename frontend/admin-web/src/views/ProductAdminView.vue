<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import httpClient from '../services/http-client'
import { useVillageContext } from '../composables/useVillageContext'

interface Product {
  id: number
  productNo: string
  villageId: number
  name: string
  salePrice: string
  origin: string
  status: string
  tagIds: number[]
  mediaFileNos: string[]
  scheduledOnAt: string | null
  scheduledOffAt: string | null
  moderationReason: string | null
}

interface Qualification {
  id: number
  productId: number
  qualificationName: string
  fileNo: string
  status: string
  rejectReason: string | null
}

const route = useRoute()
const { session, villageId } = useVillageContext()
const statusFilter = ref('')
const products = ref<Product[]>([])
const loading = ref(false)
const selectedProductId = ref<number | null>(null)
const qualifications = ref<Qualification[]>([])
const scheduleVisible = ref(false)
const scheduleProduct = ref<Product | null>(null)
const scheduledOn = ref<Date | null>(null)
const scheduledOff = ref<Date | null>(null)

const pageTitle = computed(() => route.path.startsWith('/platform') ? '商品监管' : '商品管理')
const canManage = computed(() => session.permissions.includes('product:manage'))
const canReviewQualification = computed(
  () => session.permissions.includes('product:qualification:review'),
)

const statusLabels: Record<string, string> = {
  DRAFT: '草稿',
  SCHEDULED: '待定时上架',
  ON_SALE: '在售',
  PENDING_REVIEW: '待人工审核',
  REJECTED: '已拒绝',
  SUSPENDED: '已下架',
}

async function load() {
  loading.value = true
  try {
    const response = await httpClient.get<{ data: Product[] }>('/admin/products', {
      params: {
        villageId: villageId.value,
        status: statusFilter.value || undefined,
      },
    })
    products.value = response.data.data
  } catch {
    ElMessage.error('商品列表加载失败')
  } finally {
    loading.value = false
  }
}

async function publish(row: Product) {
  try {
    await ElMessageBox.confirm('发布时会重新检查必填信息、图片和违规内容。确认上架？', '商品上架')
    await httpClient.post(`/products/${row.id}/publish`)
    ElMessage.success('商品发布检查已完成')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('商品发布失败，请检查商品信息或违规内容')
    }
  }
}

function openSchedule(row: Product) {
  scheduleProduct.value = row
  scheduledOn.value = parseUtc(row.scheduledOnAt)
  scheduledOff.value = parseUtc(row.scheduledOffAt)
  scheduleVisible.value = true
}

async function saveSchedule() {
  if (!scheduleProduct.value) return
  try {
    await httpClient.put(`/products/${scheduleProduct.value.id}/schedule`, {
      scheduledOnAt: scheduledOn.value?.toISOString() ?? null,
      scheduledOffAt: scheduledOff.value?.toISOString() ?? null,
    })
    ElMessage.success('商品定时计划已更新')
    scheduleVisible.value = false
    await load()
  } catch {
    ElMessage.error('定时计划设置失败，请检查时间先后和商品状态')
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

async function reviewQualification(row: Qualification, decision: 'APPROVE' | 'REJECT') {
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

function parseUtc(value: string | null) {
  return value ? new Date(`${value}Z`) : null
}

function formatUtc(value: string | null) {
  const date = parseUtc(value)
  return date ? date.toLocaleString('zh-CN', { hour12: false }) : '-'
}

watch(villageId, load)
onMounted(load)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>{{ pageTitle }}</template>
    <el-form inline @submit.prevent="load">
      <el-form-item label="村庄 ID">
        <el-input-number v-model="villageId" :min="1" />
      </el-form-item>
      <el-form-item label="商品状态">
        <el-select v-model="statusFilter" clearable placeholder="全部状态" style="width: 160px">
          <el-option label="草稿" value="DRAFT" />
          <el-option label="待定时上架" value="SCHEDULED" />
          <el-option label="在售" value="ON_SALE" />
          <el-option label="待人工审核" value="PENDING_REVIEW" />
          <el-option label="已拒绝" value="REJECTED" />
          <el-option label="已下架" value="SUSPENDED" />
        </el-select>
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="load">查询</el-button>
    </el-form>

    <el-table :data="products" empty-text="当前条件下暂无商品">
      <el-table-column prop="productNo" label="商品编号" min-width="210" />
      <el-table-column prop="name" label="商品" min-width="160" />
      <el-table-column prop="salePrice" label="销售价" width="100" />
      <el-table-column prop="origin" label="产地" min-width="150" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">{{ statusLabels[row.status] ?? row.status }}</template>
      </el-table-column>
      <el-table-column label="图片/标签" width="100">
        <template #default="{ row }">
          {{ row.mediaFileNos?.length ?? 0 }} / {{ row.tagIds?.length ?? 0 }}
        </template>
      </el-table-column>
      <el-table-column label="定时上架" width="170">
        <template #default="{ row }">{{ formatUtc(row.scheduledOnAt) }}</template>
      </el-table-column>
      <el-table-column label="定时下架" width="170">
        <template #default="{ row }">{{ formatUtc(row.scheduledOffAt) }}</template>
      </el-table-column>
      <el-table-column label="操作" width="430" fixed="right">
        <template #default="{ row }">
          <template v-if="canManage">
            <el-button
              v-if="!['ON_SALE', 'PENDING_REVIEW'].includes(row.status)"
              size="small"
              type="success"
              @click="publish(row)"
            >
              上架
            </el-button>
            <el-button size="small" @click="openSchedule(row)">定时计划</el-button>
            <el-button size="small" @click="setMedia(row)">设置图片</el-button>
            <el-button size="small" @click="submitQualification(row)">提交资质</el-button>
          </template>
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
            <template v-if="row.status === 'PENDING' && canReviewQualification">
              <el-button
                type="primary"
                size="small"
                @click="reviewQualification(row, 'APPROVE')"
              >
                通过
              </el-button>
              <el-button
                type="danger"
                size="small"
                @click="reviewQualification(row, 'REJECT')"
              >
                拒绝
              </el-button>
            </template>
            <span v-else>-</span>
          </template>
        </el-table-column>
      </el-table>
    </template>

    <el-dialog v-model="scheduleVisible" title="设置商品定时计划" width="520px">
      <el-form label-width="100px">
        <el-form-item label="定时上架">
          <el-date-picker
            v-model="scheduledOn"
            type="datetime"
            clearable
            placeholder="选择上架时间"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="定时下架">
          <el-date-picker
            v-model="scheduledOff"
            type="datetime"
            clearable
            placeholder="选择下架时间"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scheduleVisible = false">取消</el-button>
        <el-button type="primary" @click="saveSchedule">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.section-title {
  margin: 24px 0 12px;
  font-size: 16px;
}
</style>
