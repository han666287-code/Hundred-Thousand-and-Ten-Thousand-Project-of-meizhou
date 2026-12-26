<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { listVillages } from '../../../services/administration-api'
import { apiErrorMessage } from '../../../services/api-error'
import {
  currentMonthRange,
  formatUtcDateTime,
  toUtcInstant,
} from '../../../services/date-time'
import {
  hasAnyPermission,
  hasPermission,
} from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  getVillageOperationsDashboard,
  type VillageOperationsDashboard,
} from '../village-operations-api'

const session = useSessionStore()
const defaultRange = currentMonthRange()
const villages = ref<Array<{ id: number; villageName: string }>>([])
const selectedVillageId = ref<number | null>(null)
const query = reactive({
  from: defaultRange.from as Date | null,
  to: defaultRange.to as Date | null,
})
const dashboard = ref<VillageOperationsDashboard | null>(null)
const loadingVillages = ref(false)
const loading = ref(false)
const error = ref('')

const canReadDashboard = computed(() =>
  hasAnyPermission(session.permissions, [
    'village:operations:read',
    'village:supervision:read',
  ]),
)

const metrics = computed(() => {
  const values = dashboard.value?.metrics
  if (!values) {
    return []
  }
  return [
    { label: '订单总数', value: values.orderCount },
    { label: '已支付订单', value: values.paidOrderCount },
    {
      label: '实付金额',
      value: Number(values.paidAmount).toLocaleString('zh-CN', {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      }),
    },
    { label: '待发货', value: values.pendingShipmentCount },
    { label: '待处理售后', value: values.pendingAftersaleCount },
    { label: '开放物流异常', value: values.openLogisticsExceptionCount },
    { label: '开放催件', value: values.openLogisticsUrgeCount },
    { label: '库存预警', value: values.inventoryWarningCount },
    { label: '待处理取消', value: values.pendingCancellationCount },
    { label: '有效负责人', value: values.activeManagerCount },
  ]
})

async function loadVillages() {
  if (!hasPermission(session.permissions, 'village:read')) {
    return
  }
  loadingVillages.value = true
  try {
    const rows = await listVillages()
    villages.value = rows.map((item) => ({
      id: item.id,
      villageName: item.villageName,
    }))
    if (
      !selectedVillageId.value
      || !villages.value.some((item) => item.id === selectedVillageId.value)
    ) {
      selectedVillageId.value = villages.value.some(
        (item) => item.id === session.activeVillageId,
      )
        ? session.activeVillageId
        : villages.value[0]?.id ?? null
    }
    if (selectedVillageId.value) {
      await load()
    }
  } catch {
    villages.value = []
  } finally {
    loadingVillages.value = false
  }
}

async function load() {
  if (!selectedVillageId.value || selectedVillageId.value <= 0) {
    ElMessage.warning('请选择或填写村庄编号')
    return
  }
  if (!query.from || !query.to || query.from.getTime() >= query.to.getTime()) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  loading.value = true
  error.value = ''
  try {
    dashboard.value = await getVillageOperationsDashboard(
      selectedVillageId.value,
      {
        fromInclusive: toUtcInstant(query.from) as string,
        toExclusive: toUtcInstant(query.to) as string,
      },
    )
    if (
      hasPermission(session.permissions, 'village:operations:read')
      && dashboard.value.accessMode === 'OPERATIONS'
    ) {
      session.setActiveVillageId(selectedVillageId.value)
    }
  } catch (requestError) {
    dashboard.value = null
    error.value = apiErrorMessage(
      requestError,
      '经营看板加载失败，请检查村庄范围、当前负责人授权或监督权限',
    )
  } finally {
    loading.value = false
  }
}

function accessModeLabel(mode: string) {
  return mode === 'OPERATIONS' ? '村级运营只读' : '平台监督只读'
}

onMounted(loadVillages)
</script>

<template>
  <el-card v-loading="loadingVillages">
    <template #header>
      <div class="page-header">
        <strong>村级经营看板</strong>
        <el-tag
          v-if="dashboard"
          :type="dashboard.accessMode === 'OPERATIONS' ? 'success' : 'info'"
          effect="plain"
        >
          {{ accessModeLabel(dashboard.accessMode) }}
        </el-tag>
      </div>
    </template>

    <el-result
      v-if="!canReadDashboard"
      icon="warning"
      title="无经营看板访问权限"
      sub-title="当前账号未授予村级运营读取或平台监督读取权限"
    />

    <div v-else class="panel-stack">
      <el-form label-position="top" class="filter-grid">
        <el-form-item label="村庄" required>
          <el-select
            v-if="villages.length"
            v-model="selectedVillageId"
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="village in villages"
              :key="village.id"
              :label="`${village.villageName}（#${village.id}）`"
              :value="village.id"
            />
          </el-select>
          <el-input-number
            v-else
            v-model="selectedVillageId"
            :min="1"
            :controls="false"
            placeholder="村庄编号"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="开始时间（含）" required>
          <el-date-picker
            v-model="query.from"
            type="datetime"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束时间（不含）" required>
          <el-date-picker
            v-model="query.to"
            type="datetime"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>

      <div>
        <el-button type="primary" :loading="loading" @click="load">
          查询经营事实
        </el-button>
      </div>

      <el-alert
        v-if="error"
        :title="error"
        type="error"
        :closable="false"
      />

      <template v-if="dashboard">
        <el-descriptions :column="3" border>
          <el-descriptions-item label="村庄">
            {{ dashboard.village.villageName }}
            （{{ dashboard.village.villageCode }}）
          </el-descriptions-item>
          <el-descriptions-item label="村庄状态">
            {{ dashboard.village.status }}
          </el-descriptions-item>
          <el-descriptions-item label="组织编号">
            {{ dashboard.village.organizationId ?? '-' }}
          </el-descriptions-item>
          <el-descriptions-item label="查询开始">
            {{ formatUtcDateTime(dashboard.fromInclusive) }}
          </el-descriptions-item>
          <el-descriptions-item label="查询结束">
            {{ formatUtcDateTime(dashboard.toExclusive) }}
          </el-descriptions-item>
          <el-descriptions-item label="生成时间">
            {{ formatUtcDateTime(dashboard.generatedAt) }}
          </el-descriptions-item>
        </el-descriptions>

        <div class="metric-grid">
          <div v-for="metric in metrics" :key="metric.label" class="metric-item">
            <span>{{ metric.label }}</span>
            <strong>{{ metric.value }}</strong>
          </div>
        </div>
      </template>

      <el-empty
        v-else-if="!loading && !error"
        description="选择村庄和时间范围后查询经营事实"
      />
    </div>
  </el-card>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.panel-stack {
  display: grid;
  gap: 16px;
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 0 16px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(120px, 1fr));
  gap: 12px;
}

.metric-item {
  display: grid;
  gap: 8px;
  padding: 14px;
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  background: #fff;
}

.metric-item span {
  color: #909399;
  font-size: 13px;
}

.metric-item strong {
  font-size: 22px;
  font-variant-numeric: tabular-nums;
}

@media (max-width: 1050px) {
  .metric-grid {
    grid-template-columns: repeat(3, minmax(120px, 1fr));
  }
}

@media (max-width: 680px) {
  .metric-grid {
    grid-template-columns: repeat(2, minmax(120px, 1fr));
  }
}

@media (max-width: 460px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .metric-grid {
    grid-template-columns: 1fr;
  }
}
</style>
