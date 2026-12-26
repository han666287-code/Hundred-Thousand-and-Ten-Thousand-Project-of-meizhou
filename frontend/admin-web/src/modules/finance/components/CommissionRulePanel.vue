<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import {
  formatUtcDateTime,
  toUtcLocalDateTime,
} from '../../../services/date-time'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  activateCommissionVersion,
  createCommissionRule,
  createCommissionVersion,
  listCommissionRules,
  type CommissionRule,
  type CommissionRuleVersion,
  type CommissionRuleView,
} from '../finance-api'

const props = defineProps<{
  villages: Array<{ id: number; villageName: string }>
}>()

const session = useSessionStore()
const rules = ref<CommissionRuleView[]>([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const ruleDialogVisible = ref(false)
const versionDialogVisible = ref(false)
const selectedRule = ref<CommissionRule | null>(null)
const ruleForm = reactive({
  ruleCode: '',
  ruleName: '',
  scopeType: 'PLATFORM' as 'PLATFORM' | 'VILLAGE',
  scopeId: null as number | null,
})
const versionForm = reactive({
  rate: 0 as number | null,
  effectiveFrom: null as Date | null,
  effectiveTo: null as Date | null,
  reason: '',
})

const canManage = computed(() =>
  hasPermission(session.permissions, 'finance:commission:manage'),
)

function ratePercent(rate: number | string) {
  return `${(Number(rate) * 100).toFixed(4)}%`
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    rules.value = await listCommissionRules()
  } catch (requestError) {
    rules.value = []
    error.value = apiErrorMessage(
      requestError,
      '佣金规则加载失败，请检查 finance:commission:read 权限',
    )
  } finally {
    loading.value = false
  }
}

function openRuleDialog() {
  ruleForm.ruleCode = ''
  ruleForm.ruleName = ''
  ruleForm.scopeType = 'PLATFORM'
  ruleForm.scopeId = props.villages[0]?.id ?? null
  ruleDialogVisible.value = true
}

async function submitRule() {
  if (!ruleForm.ruleCode.trim() || !ruleForm.ruleName.trim()) {
    ElMessage.warning('请填写规则编码和规则名称')
    return
  }
  if (
    ruleForm.scopeType === 'VILLAGE'
    && (!ruleForm.scopeId || ruleForm.scopeId <= 0)
  ) {
    ElMessage.warning('请选择或填写村庄编号')
    return
  }
  saving.value = true
  error.value = ''
  try {
    await createCommissionRule({
      ruleCode: ruleForm.ruleCode.trim(),
      ruleName: ruleForm.ruleName.trim(),
      scopeType: ruleForm.scopeType,
      scopeId: ruleForm.scopeType === 'PLATFORM'
        ? 0
        : ruleForm.scopeId as number,
    })
    ElMessage.success('佣金规则已创建')
    ruleDialogVisible.value = false
    await load()
  } catch (requestError) {
    error.value = apiErrorMessage(
      requestError,
      '佣金规则创建失败，请检查编码格式、范围唯一性和权限',
    )
  } finally {
    saving.value = false
  }
}

function openVersionDialog(rule: CommissionRule) {
  selectedRule.value = rule
  versionForm.rate = 0
  versionForm.effectiveFrom = new Date()
  versionForm.effectiveTo = null
  versionForm.reason = ''
  versionDialogVisible.value = true
}

async function submitVersion() {
  if (!selectedRule.value) {
    return
  }
  if (
    versionForm.rate === null
    || versionForm.rate < 0
    || versionForm.rate > 1
  ) {
    ElMessage.warning('佣金比例必须在 0 到 1 之间')
    return
  }
  if (!versionForm.effectiveFrom || !versionForm.reason.trim()) {
    ElMessage.warning('请填写生效时间和版本原因')
    return
  }
  if (
    versionForm.effectiveTo
    && versionForm.effectiveTo.getTime() <= versionForm.effectiveFrom.getTime()
  ) {
    ElMessage.warning('失效时间必须晚于生效时间')
    return
  }
  saving.value = true
  error.value = ''
  try {
    await createCommissionVersion(selectedRule.value.ruleCode, {
      rate: versionForm.rate,
      effectiveFrom: toUtcLocalDateTime(versionForm.effectiveFrom) as string,
      effectiveTo: toUtcLocalDateTime(versionForm.effectiveTo),
      reason: versionForm.reason.trim(),
    })
    ElMessage.success('佣金规则版本已创建为草稿')
    versionDialogVisible.value = false
    await load()
  } catch (requestError) {
    error.value = apiErrorMessage(
      requestError,
      '佣金规则版本创建失败，请检查比例、有效期和权限',
    )
  } finally {
    saving.value = false
  }
}

async function activate(rule: CommissionRule, version: CommissionRuleVersion) {
  try {
    await ElMessageBox.confirm(
      `确认激活 ${rule.ruleCode} 版本 ${version.versionNo}（${ratePercent(version.rate)}）？`,
      '激活佣金版本',
      { type: 'warning' },
    )
    await activateCommissionVersion(rule.ruleCode, version.versionNo)
    ElMessage.success('佣金规则版本已激活')
    await load()
  } catch (actionError) {
    if (actionError !== 'cancel' && actionError !== 'close') {
      error.value = apiErrorMessage(
        actionError,
        '佣金版本激活失败，请检查生效时间和当前版本状态',
      )
    }
  }
}

onMounted(load)
</script>

<template>
  <div class="panel-stack">
    <div class="toolbar">
      <div>
        <strong>佣金规则与版本</strong>
        <span>最新激活版本只影响后续创建订单</span>
      </div>
      <div class="actions">
        <el-button @click="load">刷新</el-button>
        <el-button
          type="primary"
          :disabled="!canManage"
          @click="openRuleDialog"
        >
          新建规则
        </el-button>
      </div>
    </div>

    <el-alert
      v-if="error"
      :title="error"
      type="error"
      :closable="false"
    />

    <el-table
      v-loading="loading"
      :data="rules"
      :row-key="(row: CommissionRuleView) => row.rule.ruleCode"
      empty-text="暂无佣金规则"
    >
      <el-table-column type="expand">
        <template #default="{ row }">
          <div class="version-panel">
            <div class="version-header">
              <strong>版本记录</strong>
              <el-button
                v-if="canManage"
                size="small"
                type="primary"
                @click="openVersionDialog(row.rule)"
              >
                新建版本
              </el-button>
            </div>
            <el-table :data="row.versions" size="small" empty-text="暂无版本">
              <el-table-column prop="versionNo" label="版本" width="80" />
              <el-table-column label="比例" width="110">
                <template #default="{ row: version }">
                  {{ ratePercent(version.rate) }}
                </template>
              </el-table-column>
              <el-table-column prop="status" label="状态" width="110" />
              <el-table-column label="生效时间" min-width="180">
                <template #default="{ row: version }">
                  {{ formatUtcDateTime(version.effectiveFrom) }}
                </template>
              </el-table-column>
              <el-table-column label="失效时间" min-width="180">
                <template #default="{ row: version }">
                  {{ formatUtcDateTime(version.effectiveTo) }}
                </template>
              </el-table-column>
              <el-table-column prop="reason" label="原因" min-width="180" />
              <el-table-column
                v-if="canManage"
                label="操作"
                width="100"
              >
                <template #default="{ row: version }">
                  <el-button
                    v-if="version.status === 'DRAFT'"
                    link
                    type="primary"
                    @click="activate(row.rule, version)"
                  >
                    激活
                  </el-button>
                  <span v-else>-</span>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="rule.ruleCode" label="规则编码" min-width="180" />
      <el-table-column prop="rule.ruleName" label="规则名称" min-width="190" />
      <el-table-column prop="rule.scopeType" label="范围类型" width="120" />
      <el-table-column prop="rule.scopeId" label="范围编号" width="110" />
      <el-table-column prop="rule.status" label="状态" width="100" />
      <el-table-column label="创建时间" min-width="180">
        <template #default="{ row }">
          {{ formatUtcDateTime(row.rule.createdAt) }}
        </template>
      </el-table-column>
    </el-table>

    <el-dialog
      v-model="ruleDialogVisible"
      title="新建佣金规则"
      width="min(560px, calc(100vw - 32px))"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="规则编码" required>
          <el-input
            v-model="ruleForm.ruleCode"
            maxlength="64"
            placeholder="例如 VILLAGE_COMMISSION"
          />
        </el-form-item>
        <el-form-item label="规则名称" required>
          <el-input v-model="ruleForm.ruleName" maxlength="150" />
        </el-form-item>
        <el-form-item label="适用范围" required>
          <el-radio-group v-model="ruleForm.scopeType">
            <el-radio-button value="PLATFORM">平台</el-radio-button>
            <el-radio-button value="VILLAGE">村庄</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item
          v-if="ruleForm.scopeType === 'VILLAGE'"
          label="村庄"
          required
        >
          <el-select
            v-if="villages.length"
            v-model="ruleForm.scopeId"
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
            v-model="ruleForm.scopeId"
            :min="1"
            :controls="false"
            placeholder="村庄编号"
            style="width: 100%"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRule">
          创建规则
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="versionDialogVisible"
      :title="`新建版本${selectedRule ? ` · ${selectedRule.ruleCode}` : ''}`"
      width="min(560px, calc(100vw - 32px))"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="佣金比例（小数）" required>
          <el-input-number
            v-model="versionForm.rate"
            :min="0"
            :max="1"
            :step="0.01"
            :precision="8"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="生效时间" required>
          <el-date-picker
            v-model="versionForm.effectiveFrom"
            type="datetime"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="失效时间">
          <el-date-picker
            v-model="versionForm.effectiveTo"
            type="datetime"
            placeholder="长期有效"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="版本原因" required>
          <el-input
            v-model="versionForm.reason"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="versionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitVersion">
          保存草稿
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.panel-stack {
  display: grid;
  gap: 16px;
}

.toolbar,
.version-header,
.actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.toolbar span {
  margin-left: 10px;
  color: #909399;
  font-size: 13px;
}

.version-panel {
  padding: 12px 20px 16px;
  background: #fafafa;
}

.version-header {
  margin-bottom: 10px;
}

@media (max-width: 640px) {
  .toolbar {
    align-items: flex-start;
    flex-direction: column;
  }

  .toolbar span {
    display: block;
    margin: 4px 0 0;
  }

  .actions {
    width: 100%;
  }
}
</style>
