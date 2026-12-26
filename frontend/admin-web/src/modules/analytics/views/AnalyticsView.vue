<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { listVillages } from '../../../services/administration-api'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { currentUtcMonthDateRange } from '../../../services/utc-date'
import { useSessionStore } from '../../../stores/session'
import {
  getProjectionRows,
  getProjectionSummary,
  listMetricDefinitions,
  rebuildProjection,
  type AnalyticsMetricDefinition,
  type AnalyticsProjectionRowPage,
  type AnalyticsProjectionSummaryPage,
} from '../analytics-api'
import {
  analyticsDomainLabel,
  analyticsScopeLabel,
  formatAnalyticsValue,
} from '../analytics-model'

const props = defineProps<{
  mode: 'PLATFORM' | 'VILLAGE' | 'GAC'
}>()
const session = useSessionStore()
const canRead = computed(() =>
  props.mode === 'GAC'
    ? hasPermission(session.permissions, 'analytics:automobile:read')
    : hasPermission(session.permissions, 'analytics:read'),
)
const canRebuild = computed(() =>
  props.mode === 'PLATFORM'
  && hasPermission(session.permissions, 'analytics:rebuild'),
)
const initialRange = currentUtcMonthDateRange()
const query = reactive({
  fromDate: initialRange.fromDate,
  toDateExclusive: initialRange.toDateExclusive,
  domain: props.mode === 'GAC' ? 'AUTOMOBILE' : '',
  metricCode: '',
  villageId: props.mode === 'VILLAGE'
    ? session.activeVillageId
    : null as number | null,
  page: 1,
  pageSize: 20,
})
const activeTab = ref('summary')
const definitions = ref<AnalyticsMetricDefinition[]>([])
const summary = ref<AnalyticsProjectionSummaryPage | null>(null)
const rows = ref<AnalyticsProjectionRowPage | null>(null)
const villages = ref<Array<{ id: number; villageName: string }>>([])
const loading = ref(false)
const rebuilding = ref(false)
const error = ref('')

const domains = computed(() => {
  const values = [...new Set(definitions.value.map((item) => item.domainCode))]
  return props.mode === 'GAC' ? values.filter((value) => value === 'AUTOMOBILE') : values
})
const metrics = computed(() => definitions.value.filter((item) =>
  !query.domain || item.domainCode === query.domain,
))

function payload() {
  return {
    fromDate: query.fromDate,
    toDateExclusive: query.toDateExclusive,
    domain: query.domain || undefined,
    metricCode: query.metricCode || undefined,
    villageId: props.mode === 'VILLAGE'
      ? session.activeVillageId
      : props.mode === 'PLATFORM'
        ? query.villageId ?? undefined
        : undefined,
  }
}

async function loadDefinitions() {
  try {
    definitions.value = await listMetricDefinitions(
      props.mode === 'GAC' ? 'AUTOMOBILE' : undefined,
    )
  } catch (requestError) {
    definitions.value = []
    error.value = apiErrorMessage(
      requestError,
      '统计指标口径加载失败，请检查 analytics 权限',
    )
  }
}

async function loadVillages() {
  if (props.mode === 'GAC'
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

async function loadSummary() {
  loading.value = true
  error.value = ''
  try {
    summary.value = await getProjectionSummary({
      ...payload(),
      page: query.page,
      pageSize: query.pageSize,
    })
  } catch (requestError) {
    summary.value = null
    error.value = apiErrorMessage(
      requestError,
      '统计投影汇总加载失败，请检查日期、权限和村庄范围',
    )
  } finally {
    loading.value = false
  }
}

async function loadRows() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await getProjectionRows({
      ...payload(),
      page: query.page,
      pageSize: 50,
    })
  } catch (requestError) {
    rows.value = null
    error.value = apiErrorMessage(
      requestError,
      '统计投影日明细加载失败',
    )
  } finally {
    loading.value = false
  }
}

async function search() {
  query.page = 1
  if (activeTab.value === 'summary') await loadSummary()
  else if (activeTab.value === 'rows') await loadRows()
}

async function rebuild() {
  if (!canRebuild.value) return
  try {
    await ElMessageBox.confirm(
      `从来源事实重建 ${query.fromDate} 至 ${query.toDateExclusive}（不含）的投影？源业务表不会被修改。`,
      '重建统计投影',
      { type: 'warning' },
    )
  } catch {
    return
  }
  rebuilding.value = true
  error.value = ''
  try {
    const result = await rebuildProjection({
      fromDate: query.fromDate,
      toDateExclusive: query.toDateExclusive,
    })
    ElMessage.success(
      `投影已重建：${result.rowsWritten} 条，版本 ${result.metricVersion}`,
    )
    await loadSummary()
  } catch (requestError) {
    error.value = apiErrorMessage(
      requestError,
      '统计投影重建失败，请检查 analytics:rebuild 权限和日期范围',
    )
  } finally {
    rebuilding.value = false
  }
}

function changeDomain() {
  if (!metrics.value.some((item) => item.metricCode === query.metricCode)) {
    query.metricCode = ''
  }
  void search()
}

watch(activeTab, async () => {
  query.page = 1
  if (activeTab.value === 'summary') await loadSummary()
  else if (activeTab.value === 'rows') await loadRows()
})

watch(() => session.activeVillageId, async () => {
  if (props.mode === 'VILLAGE' && session.activeVillageId > 0) {
    query.villageId = session.activeVillageId
    await search()
  }
})

onMounted(async () => {
  if (!canRead.value) {
    return
  }
  await Promise.all([loadDefinitions(), loadVillages()])
  await loadSummary()
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="page-header">
        <div>
          <strong>统计与指标口径</strong>
          <span>MySQL 只读日投影 · CORE_FACT_V1</span>
        </div>
        <el-button
          v-if="canRebuild"
          type="warning"
          plain
          :loading="rebuilding"
          @click="rebuild"
        >
          重建投影
        </el-button>
      </div>
    </template>

    <el-result
      v-if="!canRead"
      icon="warning"
      title="无统计模块访问权限"
      sub-title="当前账号未授予对应 analytics 读取权限"
    />

    <div v-else class="panel-stack">
      <el-alert
        title="投影仅呈现可追溯的来源事实，不是订单、支付、库存、余额或分享归因主事实，也不构成正式经营 KPI、成交转化、结算或会计结论。"
        type="info"
        :closable="false"
      />

      <el-form label-position="top" class="filter-grid">
        <el-form-item label="开始日期（UTC，含）" required>
          <el-date-picker
            v-model="query.fromDate"
            type="date"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束日期（UTC，不含）" required>
          <el-date-picker
            v-model="query.toDateExclusive"
            type="date"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="领域">
          <el-select
            v-model="query.domain"
            clearable
            :disabled="mode === 'GAC'"
            placeholder="全部领域"
            style="width: 100%"
            @change="changeDomain"
          >
            <el-option
              v-for="domain in domains"
              :key="domain"
              :label="analyticsDomainLabel(domain)"
              :value="domain"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="指标">
          <el-select
            v-model="query.metricCode"
            clearable
            filterable
            placeholder="全部指标"
            style="width: 100%"
          >
            <el-option
              v-for="metric in metrics"
              :key="metric.metricCode"
              :label="metric.metricName"
              :value="metric.metricCode"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="mode === 'PLATFORM'" label="村庄">
          <el-select
            v-model="query.villageId"
            clearable
            filterable
            placeholder="全部可访问范围"
            style="width: 100%"
          >
            <el-option
              v-for="village in villages"
              :key="village.id"
              :label="`${village.villageName}（#${village.id}）`"
              :value="village.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="mode === 'VILLAGE'" label="当前村庄">
          <el-input
            :model-value="session.activeVillageId > 0
              ? `村庄 #${session.activeVillageId}`
              : '请选择村级工作台村庄'"
            disabled
          />
        </el-form-item>
      </el-form>

      <div class="actions">
        <el-button type="primary" :loading="loading" @click="search">
          查询投影
        </el-button>
      </div>

      <el-alert v-if="error" :title="error" type="error" :closable="false" />

      <el-tabs v-model="activeTab">
        <el-tab-pane label="汇总" name="summary">
          <template v-if="summary">
            <div class="meta-row">
              <span>口径版本：{{ summary.metricVersion }}</span>
              <span>生成时间：{{ formatUtcDateTime(summary.generatedAt) }}</span>
            </div>
            <div class="table-wrap">
              <el-table
                v-loading="loading"
                :data="summary.items"
                style="min-width: 1080px"
                empty-text="当前条件暂无统计投影，请确认已重建该日期范围"
              >
                <el-table-column label="指标" min-width="220">
                  <template #default="{ row }">
                    <div class="stack-cell">
                      <strong>{{ row.metricName }}</strong>
                      <span>{{ row.metricCode }} · {{ row.metricVersion }}</span>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column label="领域" width="100">
                  <template #default="{ row }">{{ analyticsDomainLabel(row.domainCode) }}</template>
                </el-table-column>
                <el-table-column label="范围" width="130">
                  <template #default="{ row }">
                    {{ analyticsScopeLabel(row.scopeType, row.scopeId) }}
                  </template>
                </el-table-column>
                <el-table-column label="汇总值" width="150">
                  <template #default="{ row }">
                    {{ formatAnalyticsValue(row.metricValue, row.unit) }}
                  </template>
                </el-table-column>
                <el-table-column prop="sampleCount" label="来源样本数" width="110" />
                <el-table-column prop="dayCount" label="有数据天数" width="110" />
                <el-table-column prop="sourceTables" label="来源表" min-width="200" />
              </el-table>
            </div>
            <el-pagination
              v-if="summary.total > summary.pageSize"
              v-model:current-page="query.page"
              class="pagination"
              layout="prev, pager, next, total"
              :page-size="summary.pageSize"
              :total="summary.total"
              @current-change="loadSummary"
            />
          </template>
          <el-empty v-else description="查询日期范围后查看统计投影" />
        </el-tab-pane>

        <el-tab-pane label="日明细" name="rows">
          <template v-if="rows">
            <div class="table-wrap">
              <el-table
                v-loading="loading"
                :data="rows.items"
                style="min-width: 1180px"
                empty-text="当前条件暂无日投影记录"
              >
                <el-table-column prop="businessDate" label="UTC 业务日" width="125" />
                <el-table-column prop="metricName" label="指标" min-width="180" />
                <el-table-column label="范围" width="130">
                  <template #default="{ row }">
                    {{ analyticsScopeLabel(row.scopeType, row.scopeId) }}
                  </template>
                </el-table-column>
                <el-table-column label="投影值" width="150">
                  <template #default="{ row }">
                    {{ formatAnalyticsValue(row.metricValue, row.unit) }}
                  </template>
                </el-table-column>
                <el-table-column prop="sampleCount" label="样本数" width="90" />
                <el-table-column prop="sourceTables" label="来源表" min-width="190" />
                <el-table-column label="来源摘要" min-width="180">
                  <template #default="{ row }">
                    <span class="digest">{{ row.sourceDigest }}</span>
                  </template>
                </el-table-column>
                <el-table-column label="重建时间" width="180">
                  <template #default="{ row }">{{ formatUtcDateTime(row.rebuiltAt) }}</template>
                </el-table-column>
              </el-table>
            </div>
            <el-pagination
              v-if="rows.total > rows.pageSize"
              v-model:current-page="query.page"
              class="pagination"
              layout="prev, pager, next, total"
              :page-size="rows.pageSize"
              :total="rows.total"
              @current-change="loadRows"
            />
          </template>
          <el-empty v-else description="切换到日明细后按当前筛选加载" />
        </el-tab-pane>

        <el-tab-pane label="指标口径" name="definitions">
          <div class="table-wrap">
            <el-table
              :data="definitions"
              style="min-width: 1080px"
              empty-text="当前角色没有可读指标口径"
            >
              <el-table-column label="指标" min-width="220">
                <template #default="{ row }">
                  <div class="stack-cell">
                    <strong>{{ row.metricName }}</strong>
                    <span>{{ row.metricCode }} · {{ row.metricVersion }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="领域/范围" width="150">
                <template #default="{ row }">
                  {{ analyticsDomainLabel(row.domainCode) }} · {{ row.scopeType }}
                </template>
              </el-table-column>
              <el-table-column label="聚合/单位" width="125">
                <template #default="{ row }">
                  {{ row.aggregationType }} / {{ row.unit }}
                </template>
              </el-table-column>
              <el-table-column prop="sourceTables" label="来源表" min-width="180" />
              <el-table-column prop="definitionText" label="口径说明" min-width="330" />
            </el-table>
          </div>
        </el-tab-pane>
      </el-tabs>
    </div>
  </el-card>
</template>

<style scoped>
.page-header,
.actions,
.meta-row {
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

.filter-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 0 16px;
}

.meta-row {
  margin-bottom: 12px;
  color: #606266;
  font-size: 13px;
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

.digest {
  display: block;
  overflow: hidden;
  text-overflow: ellipsis;
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  font-size: 12px;
  white-space: nowrap;
}

.pagination {
  justify-content: flex-end;
  margin-top: 14px;
}

@media (max-width: 640px) {
  .page-header,
  .meta-row {
    align-items: flex-start;
    flex-direction: column;
  }

  .page-header span {
    display: block;
    margin: 4px 0 0;
  }
}
</style>
