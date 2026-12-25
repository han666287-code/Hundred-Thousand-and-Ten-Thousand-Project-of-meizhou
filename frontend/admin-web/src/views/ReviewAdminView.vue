<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { onMounted, ref, watch } from 'vue'
import httpClient from '../services/http-client'
import { useVillageContext } from '../composables/useVillageContext'

interface ProductReview {
  id: number
  orderItemId: number
  productId: number
  userId: number
  villageId: number
  rating: number
  content: string
  status: string
  imageFileNos: string[]
  publishedAt: string | null
  moderationReason: string | null
  createdAt: string
}

const { villageId } = useVillageContext()
const status = ref('PENDING_REVIEW')
const reviews = ref<ProductReview[]>([])
const loading = ref(false)
const moderating = ref(0)

async function load() {
  loading.value = true
  try {
    const response = await httpClient.get<{ data: ProductReview[] }>('/admin/reviews', {
      params: { villageId: villageId.value, status: status.value || undefined, limit: 100 },
    })
    reviews.value = response.data.data
  } catch {
    ElMessage.error('评价列表加载失败（需要 review:manage 权限）')
  } finally {
    loading.value = false
  }
}

async function moderate(review: ProductReview, decision: 'APPROVE' | 'REJECT') {
  try {
    const { value } = await ElMessageBox.prompt(
      decision === 'APPROVE' ? '审核通过说明（可留空）' : '请填写拒绝原因',
      decision === 'APPROVE' ? '通过评价' : '拒绝评价',
      {
        inputValue: '',
        inputValidator: (value) => decision === 'APPROVE' || Boolean(value && value.trim()) || '拒绝评价必须填写原因',
      },
    )
    moderating.value = review.id
    await httpClient.post(`/admin/reviews/${review.id}/moderate`, {
      decision,
      reason: value || null,
    })
    ElMessage.success(decision === 'APPROVE' ? '评价已通过' : '评价已拒绝')
    await load()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('评价审核失败')
    }
  } finally {
    moderating.value = 0
  }
}

watch(villageId, load)
onMounted(load)
</script>

<template>
  <el-card>
    <template #header>评价管理</template>
    <el-form inline @submit.prevent="load">
      <el-form-item label="村庄 ID">
        <el-input-number v-model="villageId" :min="1" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="status" clearable placeholder="全部状态" style="width: 170px">
          <el-option label="待审核" value="PENDING_REVIEW" />
          <el-option label="已发布" value="PUBLISHED" />
          <el-option label="已拒绝" value="REJECTED" />
          <el-option label="已删除" value="DELETED" />
        </el-select>
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="load">查询</el-button>
    </el-form>

    <el-table v-loading="loading" :data="reviews" empty-text="当前条件下暂无评价">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="productId" label="商品 ID" width="90" />
      <el-table-column prop="orderItemId" label="明细 ID" width="90" />
      <el-table-column prop="userId" label="用户 ID" width="90" />
      <el-table-column prop="rating" label="评分" width="70" />
      <el-table-column prop="content" label="评价内容" min-width="200" />
      <el-table-column label="图片" width="80">
        <template #default="{ row }">{{ row.imageFileNos?.length ?? 0 }} 张</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="140" />
      <el-table-column prop="moderationReason" label="审核说明" min-width="140" />
      <el-table-column label="操作" width="170">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING_REVIEW'">
            <el-button
              type="primary"
              size="small"
              :loading="moderating === row.id"
              @click="moderate(row, 'APPROVE')"
            >通过</el-button>
            <el-button
              type="danger"
              size="small"
              :loading="moderating === row.id"
              @click="moderate(row, 'REJECT')"
            >拒绝</el-button>
          </template>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>
