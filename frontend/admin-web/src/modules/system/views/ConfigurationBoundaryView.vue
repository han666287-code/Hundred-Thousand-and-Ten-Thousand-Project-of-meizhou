<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import {
  getConfigBoundaries,
  type ConfigBoundaryItem,
  type ConfigBoundaryView,
} from '../config-boundary-api'

const view = ref<ConfigBoundaryView | null>(null)
const activeDomain = ref('FREIGHT')
const loading = ref(false)
const error = ref('')

const domains = [
  { value: 'FREIGHT', label: '运费' },
  { value: 'LOGISTICS', label: '物流' },
  { value: 'POINTS', label: '积分' },
  { value: 'TEACHER_WALLET', label: '教师虚拟币' },
  { value: 'PAYMENT_SETTLEMENT', label: '支付结算' },
]

const filteredItems = computed(() => {
  return view.value?.items.filter(
    (item) => item.domain === activeDomain.value,
  ) ?? []
})

const externalRows = computed(() => view.value?.externalReadiness ?? [])

async function load() {
  loading.value = true
  error.value = ''
  try {
    view.value = await getConfigBoundaries()
  } catch (requestError) {
    view.value = null
    error.value = apiErrorMessage(
      requestError,
      '配置边界加载失败，请检查 config:read 权限',
    )
  } finally {
    loading.value = false
  }
}

function statusLabel(item: ConfigBoundaryItem) {
  if (item.status === 'CONFIGURED') return '已配置'
  if (item.status === 'NOT_CONFIGURED') return '未配置'
  return '未确认，已禁用'
}

function statusType(item: ConfigBoundaryItem) {
  if (item.status === 'CONFIGURED') return 'success'
  if (item.status === 'NOT_CONFIGURED') return 'warning'
  return 'info'
}

function externalStatusType(status: string) {
  return status === 'DISABLED' ? 'info' : 'warning'
}

function externalStatusLabel(status: string) {
  if (status === 'DISABLED') return '已禁用'
  if (status === 'SANDBOX_OR_TEST_ONLY') return '仅测试'
  if (status === 'TEST_SCHEDULE_ONLY') return '仅测试调度'
  if (status === 'CONFIGURED_TEST_ONLY') return '仅测试配置'
  return status
}

onMounted(load)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>
      <div class="page-header">
        <strong>配置边界与外部准备</strong>
        <div class="actions">
          <RouterLink to="/platform/freight">
            <el-button>运费配置</el-button>
          </RouterLink>
          <el-button @click="load">刷新</el-button>
        </div>
      </div>
    </template>

    <el-alert
      title="未确认的业务参数不创建可执行默认值；只有已确认的固定运费和催件间隔允许通过配置接口保存。"
      type="warning"
      :closable="false"
    />
    <el-alert
      v-if="error"
      class="section-gap"
      :title="error"
      type="error"
      :closable="false"
    />

    <template v-if="view">
      <div class="generated-at">
        生成时间：{{ formatUtcDateTime(view.generatedAt) }}
      </div>
      <el-tabs v-model="activeDomain" class="section-gap">
        <el-tab-pane
          v-for="domain in domains"
          :key="domain.value"
          :name="domain.value"
          :label="domain.label"
        />
      </el-tabs>

      <el-table
        :data="filteredItems"
        empty-text="当前领域没有配置边界"
      >
        <el-table-column prop="name" label="边界项" min-width="190" />
        <el-table-column prop="gapCode" label="GAP" width="110" />
        <el-table-column label="配置键" min-width="220">
          <template #default="{ row }">
            {{ row.configKey ?? '未登记（待业务确认）' }}
          </template>
        </el-table-column>
        <el-table-column label="当前值" min-width="180">
          <template #default="{ row }">
            <span class="value-cell">
              {{ row.configValue ?? '空' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="statusType(row)" effect="plain">
              {{ statusLabel(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="执行边界" min-width="240">
          <template #default="{ row }">
            {{ row.executionEnabled ? '允许按已确认规则执行' : '保持禁用或人工处理' }}
          </template>
        </el-table-column>
        <el-table-column prop="message" label="说明" min-width="280" />
      </el-table>

      <h3 class="section-title">外部服务准备状态</h3>
      <el-alert
        title="外部服务状态只反映当前运行配置；任何测试或 Sandbox 状态均不代表生产准入完成。"
        type="info"
        :closable="false"
      />
      <el-table
        :data="externalRows"
        class="section-gap"
        empty-text="暂无外部准备状态"
      >
        <el-table-column prop="domain" label="领域" min-width="210" />
        <el-table-column prop="gapCode" label="GAP" width="110" />
        <el-table-column prop="provider" label="当前提供方/模式" min-width="180" />
        <el-table-column label="已配置" width="100">
          <template #default="{ row }">
            {{ row.configured ? '是' : '否' }}
          </template>
        </el-table-column>
        <el-table-column label="生产启用" width="110">
          <template #default>
            <el-tag type="danger" effect="plain">否</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="140">
          <template #default="{ row }">
            <el-tag :type="externalStatusType(row.status)" effect="plain">
              {{ externalStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="message" label="说明" min-width="300" />
      </el-table>
    </template>
  </el-card>
</template>

<style scoped>
.page-header,
.actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.section-gap {
  margin-top: 16px;
}

.generated-at {
  margin-top: 12px;
  color: #909399;
  font-size: 13px;
}

.section-title {
  margin: 24px 0 12px;
  font-size: 16px;
}

.value-cell {
  display: inline-block;
  max-width: 360px;
  overflow-wrap: anywhere;
}

@media (max-width: 640px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
