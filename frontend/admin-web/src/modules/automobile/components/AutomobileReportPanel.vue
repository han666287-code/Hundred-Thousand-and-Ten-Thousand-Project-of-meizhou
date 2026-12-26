<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { dateOnlyToUtcInstant, currentUtcMonthDateRange } from '../../../services/utc-date'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  exportAutomobileReport,
  getConversionReport,
  listAdminModels,
  type ConversionReportView,
  type ModelSummaryView,
} from '../automobile-api'

const session = useSessionStore()
const canExport = computed(() =>
  hasPermission(session.permissions, 'automobile:report:export'),
)
const initialRange = currentUtcMonthDateRange()
const query = reactive({
  fromDate: initialRange.fromDate,
  toDateExclusive: initialRange.toDateExclusive,
  modelId: null as number | null,
})
const models = ref<ModelSummaryView[]>([])
const report = ref<ConversionReportView | null>(null)
const loading = ref(false)
const exporting = ref('')
const error = ref('')

const reportTypes = [
  { value: 'LEADS', label: '客户线索' },
  { value: 'CONSULTATIONS', label: '购车咨询' },
  { value: 'TEST_DRIVES', label: '试驾意向' },
  { value: 'CAMPAIGN_REGISTRATIONS', label: '活动报名' },
  { value: 'CONVERSION', label: '转化事实' },
]

function payload() {
  if (!query.fromDate || !query.toDateExclusive) {
    throw new Error('请选择统计日期范围')
  }
  return {
    fromInclusive: dateOnlyToUtcInstant(query.fromDate),
    toExclusive: dateOnlyToUtcInstant(query.toDateExclusive),
    modelId: query.modelId ?? undefined,
  }
}

function rateValue(value: number | string | null) {
  return value === null ? -1 : Number(value) * 100
}

function rateText(value: number) {
  return value < 0 ? '-' : `${value.toFixed(4)}%`
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    report.value = await getConversionReport(payload())
  } catch (requestError) {
    report.value = null
    error.value = requestError instanceof Error
      && requestError.message === '请选择统计日期范围'
      ? requestError.message
      : apiErrorMessage(
          requestError,
          '广汽转化统计加载失败，请检查统计范围和 automobile:read 权限',
        )
  } finally {
    loading.value = false
  }
}

async function exportReport(reportType: string) {
  if (!canExport.value) {
    return
  }
  exporting.value = reportType
  error.value = ''
  try {
    const file = await exportAutomobileReport({
      reportType,
      ...payload(),
    })
    const url = URL.createObjectURL(file.blob)
    const anchor = document.createElement('a')
    anchor.href = url
    anchor.download = file.fileName
    document.body.appendChild(anchor)
    anchor.click()
    anchor.remove()
    URL.revokeObjectURL(url)
    ElMessage.success(
      file.exportNo ? `报表已导出：${file.exportNo}` : '报表已导出',
    )
  } catch (requestError) {
    error.value = apiErrorMessage(
      requestError,
      '广汽报表导出失败，请检查 automobile:report:export 权限',
    )
  } finally {
    exporting.value = ''
  }
}

onMounted(async () => {
  try {
    models.value = (await listAdminModels({
      page: 1,
      pageSize: 100,
    })).items
  } catch {
    models.value = []
  }
  await load()
})
</script>

<template>
  <div class="panel-stack">
    <el-alert
      title="转化统计使用 GAC_CONVERSION_FACTOR_V1，只呈现浏览、咨询和试驾意向事实；不代表成交或预约确认。"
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
      <el-form-item label="车型">
        <el-select
          v-model="query.modelId"
          clearable
          filterable
          placeholder="全部车型"
          style="width: 100%"
        >
          <el-option
            v-for="model in models"
            :key="model.modelId"
            :label="`${model.brandName} ${model.modelName}`"
            :value="model.modelId"
          />
        </el-select>
      </el-form-item>
    </el-form>

    <div class="actions">
      <el-button type="primary" :loading="loading" @click="load">
        查询转化事实
      </el-button>
      <el-button
        v-for="item in reportTypes"
        :key="item.value"
        :loading="exporting === item.value"
        :disabled="!canExport"
        @click="exportReport(item.value)"
      >
        导出{{ item.label }}
      </el-button>
    </div>

    <el-alert v-if="error" :title="error" type="error" :closable="false" />

    <template v-if="report">
      <div class="scope-row">
        <span>口径版本：{{ report.metricVersion }}</span>
        <span>生成时间：{{ new Date(`${report.generatedAt}Z`).toLocaleString('zh-CN', { hour12: false }) }}</span>
      </div>

      <div class="metric-grid">
        <el-statistic title="浏览次数" :value="report.totals.browseCount" />
        <el-statistic title="咨询记录" :value="report.totals.consultationCount" />
        <el-statistic title="试驾意向" :value="report.totals.testDriveRequestCount" />
        <el-statistic
          title="浏览→咨询"
          :value="rateValue(report.totals.browseToConsultationRate)"
          :formatter="rateText"
        />
        <el-statistic
          title="浏览→试驾意向"
          :value="rateValue(report.totals.browseToTestDriveRate)"
          :formatter="rateText"
        />
        <el-statistic
          title="咨询→试驾意向"
          :value="rateValue(report.totals.consultationToTestDriveRate)"
          :formatter="rateText"
        />
      </div>

      <div class="table-wrap">
        <el-table
          :data="report.items"
          style="min-width: 980px"
          empty-text="当前范围没有关联车型的浏览、咨询或试驾意向"
        >
          <el-table-column prop="modelNo" label="车型编号" min-width="210" />
          <el-table-column prop="modelName" label="车型" min-width="150" />
          <el-table-column prop="browseCount" label="浏览" width="90" />
          <el-table-column prop="consultationCount" label="咨询" width="90" />
          <el-table-column prop="testDriveRequestCount" label="试驾意向" width="100" />
          <el-table-column label="浏览→咨询" width="130">
            <template #default="{ row }">
              {{ rateText(rateValue(row.browseToConsultationRate)) }}
            </template>
          </el-table-column>
          <el-table-column label="浏览→试驾" width="130">
            <template #default="{ row }">
              {{ rateText(rateValue(row.browseToTestDriveRate)) }}
            </template>
          </el-table-column>
          <el-table-column label="咨询→试驾" width="130">
            <template #default="{ row }">
              {{ rateText(rateValue(row.consultationToTestDriveRate)) }}
            </template>
          </el-table-column>
        </el-table>
      </div>

      <el-descriptions title="指标口径与来源" :column="1" border>
        <el-descriptions-item
          v-for="definition in report.definitions"
          :key="definition.metricCode"
          :label="definition.metricCode"
        >
          {{ definition.definition }}（来源：{{ definition.sourceTable }}）
        </el-descriptions-item>
      </el-descriptions>
    </template>
  </div>
</template>

<style scoped>
.panel-stack {
  display: grid;
  gap: 16px;
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(190px, 1fr));
  gap: 0 16px;
}

.actions,
.scope-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.scope-row {
  justify-content: space-between;
  color: #606266;
  font-size: 13px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(120px, 1fr));
  gap: 12px;
}

.table-wrap {
  width: 100%;
  overflow-x: auto;
}

@media (max-width: 1100px) {
  .metric-grid {
    grid-template-columns: repeat(3, minmax(120px, 1fr));
  }
}

@media (max-width: 680px) {
  .actions,
  .scope-row {
    align-items: stretch;
    flex-direction: column;
  }

  .metric-grid {
    grid-template-columns: repeat(2, minmax(120px, 1fr));
  }
}
</style>
