<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, reactive, ref, watch } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { formatUtcDateTime } from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  listWalletExceptions,
  resolveWalletException,
  type WalletException,
} from '../teacher-wallet-api'

const props = defineProps<{
  organizations: Array<{ id: number; organizationName: string }>
}>()

const session = useSessionStore()
const filter = reactive({
  organizationId: null as number | null,
  status: 'OPEN',
  limit: 100,
})
const rows = ref<WalletException[]>([])
const loading = ref(false)
const error = ref('')

const canApprove = computed(() =>
  hasPermission(session.permissions, 'teacher:wallet:correct:approve'),
)

watch(
  () => props.organizations,
  (organizations) => {
    if (!filter.organizationId && organizations.length) {
      filter.organizationId = organizations[0].id
    }
  },
  { immediate: true },
)

async function load() {
  if (!filter.organizationId) {
    ElMessage.warning('请选择或填写组织编号')
    return
  }
  loading.value = true
  error.value = ''
  try {
    rows.value = await listWalletExceptions({
      organizationId: filter.organizationId,
      status: filter.status || undefined,
      limit: filter.limit,
    })
  } catch (requestError) {
    rows.value = []
    error.value = apiErrorMessage(
      requestError,
      '虚拟币异常队列加载失败，请检查组织范围与读取权限',
    )
  } finally {
    loading.value = false
  }
}

async function resolve(row: WalletException) {
  try {
    const { value } = await ElMessageBox.prompt(
      '请输入人工核对与处理说明',
      '处理虚拟币异常',
      {
        inputValidator: (input) =>
          Boolean(input && input.trim()) || '处理说明不能为空',
      },
    )
    await resolveWalletException(row.exceptionNo, value.trim())
    ElMessage.success('虚拟币异常已标记为已处理')
    await load()
  } catch (actionError) {
    if (actionError !== 'cancel' && actionError !== 'close') {
      error.value = apiErrorMessage(
        actionError,
        '虚拟币异常处理失败，请检查审批权限和异常状态',
      )
    }
  }
}
</script>

<template>
  <div class="panel-stack">
    <el-form label-position="top" class="filter-grid">
      <el-form-item label="组织" required>
        <el-select
          v-if="organizations.length"
          v-model="filter.organizationId"
          filterable
        >
          <el-option
            v-for="organization in organizations"
            :key="organization.id"
            :label="`${organization.organizationName}（#${organization.id}）`"
            :value="organization.id"
          />
        </el-select>
        <el-input-number
          v-else
          v-model="filter.organizationId"
          :min="1"
          :controls="false"
          placeholder="组织编号"
        />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="filter.status" clearable placeholder="全部状态">
          <el-option label="待处理" value="OPEN" />
          <el-option label="已处理" value="RESOLVED" />
        </el-select>
      </el-form-item>
      <el-form-item label="返回上限">
        <el-input-number
          v-model="filter.limit"
          :min="1"
          :max="200"
          :step="20"
        />
      </el-form-item>
    </el-form>

    <div>
      <el-button type="primary" :loading="loading" @click="load">
        查询异常队列
      </el-button>
    </div>
    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <el-table :data="rows" empty-text="当前组织暂无虚拟币异常">
      <el-table-column prop="exceptionNo" label="异常编号" min-width="220" />
      <el-table-column prop="businessType" label="业务类型" min-width="130" />
      <el-table-column prop="businessNo" label="业务编号" min-width="220" />
      <el-table-column prop="teacherId" label="教师" width="90" />
      <el-table-column prop="amount" label="金额" width="110" />
      <el-table-column prop="exceptionCode" label="异常码" min-width="190" />
      <el-table-column prop="message" label="异常说明" min-width="220" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column prop="resolution" label="处理结果" min-width="200" />
      <el-table-column label="创建时间" min-width="180">
        <template #default="{ row }">
          {{ formatUtcDateTime(row.createdAt) }}
        </template>
      </el-table-column>
      <el-table-column
        v-if="canApprove"
        label="操作"
        width="120"
        fixed="right"
      >
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'OPEN'"
            link
            type="primary"
            @click="resolve(row)"
          >
            人工处理
          </el-button>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.panel-stack {
  display: grid;
  gap: 16px;
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 0 16px;
}

.filter-grid :deep(.el-select),
.filter-grid :deep(.el-input-number) {
  width: 100%;
}
</style>
