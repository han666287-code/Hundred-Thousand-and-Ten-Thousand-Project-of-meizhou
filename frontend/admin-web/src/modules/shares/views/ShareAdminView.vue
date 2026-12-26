<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { listVillages } from '../../../services/administration-api'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  getShareDetail,
  listShares,
  type ShareDetail,
  type ShareView,
} from '../shares-api'

const props = defineProps<{
  workspace: 'PLATFORM' | 'VILLAGE'
}>()
const session = useSessionStore()
const canRead = computed(() =>
  hasPermission(session.permissions, 'share:read'),
)
const villages = ref<Array<{ id: number; villageName: string }>>([])
const rows = ref<ShareView[]>([])
const total = ref(0)
const loading = ref(false)
const error = ref('')
const filters = reactive({
  status: '',
  villageId: props.workspace === 'VILLAGE'
    ? session.activeVillageId
    : null as number | null,
  page: 1,
  pageSize: 20,
})
const detailVisible = ref(false)
const detailLoading = ref(false)
const detail = ref<ShareDetail | null>(null)

async function loadVillages() {
  if (props.workspace !== 'PLATFORM'
    || !hasPermission(session.permissions, 'village:read')) {
    return
  }
  try {
    villages.value = (await listVillages()).map((item) => ({
      id: item.id,
      villageName: item.villageName,
    }))
  } catch {
    villages.value = []
  }
}

async function load() {
  if (!canRead.value) {
    return
  }
  loading.value = true
  error.value = ''
  try {
    const page = await listShares({
      targetType: 'PRODUCT',
      status: filters.status || undefined,
      villageId: props.workspace === 'VILLAGE'
        ? session.activeVillageId || undefined
        : filters.villageId ?? undefined,
      page: filters.page,
      pageSize: filters.pageSize,
    })
    rows.value = page.items
    total.value = page.total
  } catch (requestError) {
    rows.value = []
    error.value = apiErrorMessage(
      requestError,
      '分享来源加载失败，请检查 share:read 权限和村庄范围',
    )
  } finally {
    loading.value = false
  }
}

async function openDetail(row: ShareView) {
  detailVisible.value = true
  detailLoading.value = true
  try {
    detail.value = await getShareDetail(row.shareCode)
  } catch (requestError) {
    detail.value = null
    error.value = apiErrorMessage(requestError, '分享记录详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

function statusLabel(status: string) {
  return status === 'ACTIVE' ? '有效' : '已停用'
}

watch(() => session.activeVillageId, async () => {
  if (props.workspace === 'VILLAGE' && canRead.value) {
    filters.page = 1
    await load()
  }
})

onMounted(async () => {
  await loadVillages()
  await load()
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="page-header">
        <div>
          <strong>营销分享与订单归因</strong>
          <span>访问与成交分开统计</span>
        </div>
        <el-button @click="load">刷新</el-button>
      </div>
    </template>

    <el-result
      v-if="!canRead"
      icon="warning"
      title="无分享来源查询权限"
      sub-title="当前账号未授予 share:read 权限"
    />

    <div v-else class="panel-stack">
      <el-alert
        title="访问只表示分享链接被解析，不自动形成成交；订单归因仅由真实订单创建事务写入。"
        type="info"
        :closable="false"
      />
      <el-form inline @submit.prevent="filters.page = 1; load()">
        <el-form-item label="状态">
          <el-select v-model="filters.status" clearable placeholder="全部" style="width: 130px">
            <el-option label="有效" value="ACTIVE" />
            <el-option label="已停用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="workspace === 'PLATFORM'" label="村庄">
          <el-select
            v-model="filters.villageId"
            clearable
            filterable
            placeholder="全部村庄"
            style="width: 180px"
          >
            <el-option
              v-for="village in villages"
              :key="village.id"
              :label="village.villageName"
              :value="village.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="workspace === 'VILLAGE'" label="当前村庄">
          <el-input
            :model-value="session.activeVillageId > 0
              ? `村庄 #${session.activeVillageId}`
              : '请选择村庄'"
            disabled
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="filters.page = 1; load()">
            查询
          </el-button>
        </el-form-item>
      </el-form>
      <el-alert v-if="error" :title="error" type="error" :closable="false" />
      <div class="table-wrap">
        <el-table
          v-loading="loading"
          :data="rows"
          style="min-width: 1080px"
          empty-text="暂无分享来源记录"
        >
          <el-table-column label="分享码" min-width="190">
            <template #default="{ row }">
              <span class="mono">{{ row.shareCode }}</span>
            </template>
          </el-table-column>
          <el-table-column label="目标商品" min-width="200">
            <template #default="{ row }">
              <div class="stack-cell">
                <strong>{{ row.targetName }}</strong>
                <span>{{ row.targetNo }} · #{{ row.targetId }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="source" label="来源" min-width="140" />
          <el-table-column label="范围" width="120">
            <template #default="{ row }">村庄 #{{ row.villageId }}</template>
          </el-table-column>
          <el-table-column label="访问/归因" width="120">
            <template #default="{ row }">
              {{ row.visitCount }} / {{ row.attributionCount }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" effect="plain">
                {{ statusLabel(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="创建时间" width="180">
            <template #default="{ row }">{{ formatUtcDateTime(row.createdAt) }}</template>
          </el-table-column>
          <el-table-column label="操作" width="100" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
      </div>
      <el-pagination
        v-if="total > filters.pageSize"
        v-model:current-page="filters.page"
        class="pagination"
        layout="prev, pager, next, total"
        :page-size="filters.pageSize"
        :total="total"
        @current-change="load"
      />
    </div>

    <el-dialog
      v-model="detailVisible"
      title="分享来源详情"
      width="min(980px, 96vw)"
    >
      <div v-loading="detailLoading">
        <template v-if="detail">
          <el-descriptions :column="2" border>
            <el-descriptions-item label="分享码">{{ detail.share.shareCode }}</el-descriptions-item>
            <el-descriptions-item label="来源">{{ detail.share.source }}</el-descriptions-item>
            <el-descriptions-item label="商品">
              {{ detail.share.targetName }}（{{ detail.share.targetNo }}）
            </el-descriptions-item>
            <el-descriptions-item label="村庄">#{{ detail.share.villageId }}</el-descriptions-item>
            <el-descriptions-item label="访问数">{{ detail.share.visitCount }}</el-descriptions-item>
            <el-descriptions-item label="订单归因数">{{ detail.share.attributionCount }}</el-descriptions-item>
          </el-descriptions>

          <h4>最近访问事实</h4>
          <el-table :data="detail.visits" size="small" empty-text="暂无访问">
            <el-table-column prop="visitNo" label="访问编号" min-width="210" />
            <el-table-column label="访客" width="140">
              <template #default="{ row }">
                {{ row.visitorUserId ? `用户 #${row.visitorUserId}` : '匿名访客' }}
              </template>
            </el-table-column>
            <el-table-column label="访问时间" width="180">
              <template #default="{ row }">{{ formatUtcDateTime(row.visitedAt) }}</template>
            </el-table-column>
          </el-table>

          <h4>真实订单归因</h4>
          <el-table :data="detail.attributions" size="small" empty-text="暂无订单归因">
            <el-table-column prop="attributionNo" label="归因编号" min-width="210" />
            <el-table-column prop="orderNo" label="订单号" min-width="210" />
            <el-table-column label="下单用户" width="110">
              <template #default="{ row }">#{{ row.orderUserId }}</template>
            </el-table-column>
            <el-table-column prop="source" label="来源快照" width="140" />
            <el-table-column label="归因时间" width="180">
              <template #default="{ row }">{{ formatUtcDateTime(row.attributedAt) }}</template>
            </el-table-column>
          </el-table>
        </template>
      </div>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.page-header span {
  margin-left: 12px;
  color: #909399;
  font-size: 13px;
}

.panel-stack {
  display: grid;
  gap: 16px;
}

.table-wrap {
  width: 100%;
  overflow-x: auto;
}

.stack-cell {
  display: grid;
  gap: 4px;
}

.stack-cell span {
  color: #909399;
  font-size: 12px;
}

.mono {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
}

.pagination {
  justify-content: flex-end;
}

h4 {
  margin: 20px 0 10px;
}

@media (max-width: 640px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .page-header span {
    display: block;
    margin: 4px 0 0;
  }
}
</style>
