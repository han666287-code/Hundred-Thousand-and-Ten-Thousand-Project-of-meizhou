<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { onMounted, reactive, ref, watch } from 'vue'
import httpClient from '../services/http-client'
import { useVillageContext } from '../composables/useVillageContext'
import {
  beginIdempotency,
  completeIdempotency,
} from '../services/idempotency-key'

interface Evidence {
  evidenceNo: string
  fileNo: string
  evidenceType: string
  sourceType: string
  duplicateStatus: string
  matchedEvidenceNo: string | null
  note: string | null
  createdAt: string
}

interface Action {
  actionNo: string
  actionType: string
  fromStatus: string | null
  toStatus: string | null
  reason: string | null
  actorUserId: number
  createdAt: string
}

interface Aftersale {
  id: number
  aftersaleNo: string
  orderNo: string
  orderItemId: number
  villageId: number
  userId: number
  aftersaleType: string
  reason: string
  status: string
  userConfirmed: boolean | null
  problemLevel: string | null
  resolutionType: string | null
  resolutionSummary: string | null
  compensationAmount: string | null
  compensationBasis: string | null
  negotiatedResult: string | null
  evidenceExempt: boolean
  evidenceExemptReason: string | null
  duplicateRiskStatus: string
  duplicateRiskReason: string | null
  disputeStatus: string
  disputeReason: string | null
  evidence: Evidence[]
  actions: Action[]
}

const { villageId } = useVillageContext()
const status = ref('')
const records = ref<Aftersale[]>([])
const loading = ref(false)
const processing = ref('')
const detailVisible = ref(false)
const selectedRecord = ref<Aftersale | null>(null)
const refundAmounts = reactive<Record<string, number>>({})
const evidenceUrls = reactive<Record<string, string>>({})
const evidenceErrors = reactive<Record<string, string>>({})

const statusLabels: Record<string, string> = {
  PENDING: '待处理',
  WAITING_SUPPLEMENT: '待补材料',
  COMPLETED: '已完成',
  REVOKED: '已撤销',
  REJECTED: '人工拒绝',
}

const riskLabels: Record<string, string> = {
  NONE: '无风险',
  SUSPECTED: '待人工核查',
  CLEARED: '已排除',
  CONFIRMED: '确认重复',
}

async function load() {
  loading.value = true
  try {
    const response = await httpClient.get<{ data: Aftersale[] }>('/admin/aftersales', {
      params: { villageId: villageId.value, status: status.value || undefined, limit: 100 },
    })
    records.value = response.data.data
    for (const record of records.value) {
      if (refundAmounts[record.aftersaleNo] === undefined) {
        refundAmounts[record.aftersaleNo] = 0
      }
    }
  } catch {
    ElMessage.error('售后列表加载失败')
  } finally {
    loading.value = false
  }
}

function isCancel(error: unknown) {
  return error === 'cancel' || error === 'close'
}

function canProcess(record: Aftersale) {
  return record.status === 'PENDING'
    && !['SUSPECTED', 'CONFIRMED'].includes(record.duplicateRiskStatus)
}

async function refund(record: Aftersale) {
  const amount = refundAmounts[record.aftersaleNo]
  if (!amount || amount <= 0) {
    ElMessage.warning('请输入退款金额')
    return
  }
  processing.value = record.aftersaleNo
  const scope = `admin:aftersale:refund:${record.aftersaleNo}`
  const idempotencyKey = beginIdempotency(scope, { amount })
  try {
    await httpClient.post(`/aftersales/${record.aftersaleNo}/refund`, { amount }, {
      headers: { 'Idempotency-Key': idempotencyKey },
    })
    completeIdempotency(scope, idempotencyKey)
    ElMessage.success('退款已处理')
    await load()
  } catch {
    ElMessage.error('退款失败，请检查权限、售后状态或退款金额')
  } finally {
    processing.value = ''
  }
}

async function processOutbound(record: Aftersale, action: 'reissue' | 'exchange') {
  try {
    const qtyResult = await ElMessageBox.prompt('请输入售后出库数量', action === 'reissue' ? '确认补发' : '确认换货', {
      inputValue: '1',
      inputPattern: /^[1-9]\d*$/,
      inputErrorMessage: '数量必须为正整数',
    })
    const remarkResult = await ElMessageBox.prompt('请输入备注（可留空）', '处理备注', {
      inputValue: '',
    })
    processing.value = record.aftersaleNo
    await httpClient.post(
      `/admin/aftersales/${record.aftersaleNo}/${action}`,
      { quantity: Number(qtyResult.value), remark: remarkResult.value || null },
    )
    ElMessage.success(action === 'reissue' ? '补发出库已记录' : '换货出库已记录')
    await load()
  } catch (error) {
    if (!isCancel(error)) {
      ElMessage.error('售后出库处理失败，请检查凭证、风险、权限、类型或库存')
    }
  } finally {
    processing.value = ''
  }
}

async function processCompensation(record: Aftersale) {
  try {
    const amountResult = await ElMessageBox.prompt('请输入补偿金额', '商品补偿', {
      inputPattern: /^\d+(\.\d{1,2})?$/,
      inputErrorMessage: '请输入最多两位小数的金额',
    })
    const levelResult = await ElMessageBox.prompt('请输入问题等级（如 MINOR/MAJOR）', '商品补偿', {
      inputValue: 'MINOR',
    })
    const basisResult = await ElMessageBox.prompt('请输入计算依据', '商品补偿', {
      inputPlaceholder: '例如：按受损部分对应金额计算',
    })
    const negotiatedResult = await ElMessageBox.prompt('请输入协商结果', '商品补偿', {
      inputPlaceholder: '例如：双方协商补偿 5 元',
    })
    processing.value = record.aftersaleNo
    const payload = {
      amount: Number(amountResult.value),
      problemLevel: levelResult.value,
      compensationBasis: basisResult.value,
      negotiatedResult: negotiatedResult.value,
      remark: null,
    }
    const scope = `admin:aftersale:compensation:${record.aftersaleNo}`
    const idempotencyKey = beginIdempotency(scope, payload)
    await httpClient.post(
      `/admin/aftersales/${record.aftersaleNo}/compensation`,
      payload,
      { headers: { 'Idempotency-Key': idempotencyKey } },
    )
    completeIdempotency(scope, idempotencyKey)
    ElMessage.success('商品补偿已处理')
    await load()
  } catch (error) {
    if (!isCancel(error)) {
      ElMessage.error('商品补偿失败，请检查凭证、风险、权限、金额或必填说明')
    }
  } finally {
    processing.value = ''
  }
}

async function requestSupplement(record: Aftersale) {
  try {
    const { value } = await ElMessageBox.prompt('请输入需要补充的材料和原因', '要求补充材料', {
      inputValidator: (input) => Boolean(input && input.trim()) || '补充原因不能为空',
    })
    await httpClient.post(`/admin/aftersales/${record.aftersaleNo}/request-supplement`, {
      reason: value,
    })
    ElMessage.success('已要求用户补充材料')
    await load()
  } catch (error) {
    if (!isCancel(error)) ElMessage.error('要求补充材料失败')
  }
}

async function waiveEvidence(record: Aftersale) {
  try {
    const { value } = await ElMessageBox.prompt('请输入缺失凭证仍可处理的原因', '豁免凭证', {
      inputValidator: (input) => Boolean(input && input.trim()) || '豁免原因不能为空',
    })
    await httpClient.post(`/admin/aftersales/${record.aftersaleNo}/waive-evidence`, {
      reason: value,
    })
    ElMessage.success('凭证豁免原因已记录')
    await load()
  } catch (error) {
    if (!isCancel(error)) ElMessage.error('凭证豁免失败')
  }
}

async function reviewRisk(record: Aftersale, decision: 'CLEAR_DUPLICATE' | 'CONFIRM_DUPLICATE') {
  const title = decision === 'CLEAR_DUPLICATE' ? '排除重复风险' : '确认重复凭证'
  try {
    const { value } = await ElMessageBox.prompt('请输入人工核查依据', title, {
      inputValidator: (input) => Boolean(input && input.trim()) || '核查依据不能为空',
    })
    await httpClient.post(`/admin/aftersales/${record.aftersaleNo}/risk-review`, {
      decision,
      reason: value,
    })
    ElMessage.success(decision === 'CLEAR_DUPLICATE' ? '重复风险已排除' : '已确认重复并拒绝')
    await load()
  } catch (error) {
    if (!isCancel(error)) ElMessage.error('重复风险核查失败')
  }
}

function showDetail(record: Aftersale) {
  selectedRecord.value = record
  detailVisible.value = true
  void loadEvidenceUrls(record.evidence ?? [])
}

async function loadEvidenceUrls(evidence: Evidence[]) {
  for (const key of Object.keys(evidenceUrls)) {
    delete evidenceUrls[key]
  }
  for (const key of Object.keys(evidenceErrors)) {
    delete evidenceErrors[key]
  }
  for (const item of evidence) {
    try {
      const response = await httpClient.get<{ data: string }>(
        `/files/${encodeURIComponent(item.fileNo)}/url`,
      )
      evidenceUrls[item.fileNo] = response.data.data
    } catch {
      evidenceErrors[item.fileNo] = '凭证地址加载失败'
    }
  }
}

function markEvidenceError(fileNo: string) {
  evidenceErrors[fileNo] = '凭证文件不可读取'
}

function openEvidence(url: string) {
  window.open(url, '_blank', 'noopener,noreferrer')
}

function formatUtc(value: string | null) {
  if (!value) return '-'
  return new Date(`${value}Z`).toLocaleString('zh-CN', { hour12: false })
}

watch(villageId, load)
onMounted(load)
</script>

<template>
  <el-card>
    <template #header>售后管理</template>
    <el-form inline @submit.prevent="load">
      <el-form-item label="村庄 ID">
        <el-input-number v-model="villageId" :min="1" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="status" clearable placeholder="全部状态" style="width: 170px">
          <el-option label="待处理" value="PENDING" />
          <el-option label="待补材料" value="WAITING_SUPPLEMENT" />
          <el-option label="已完成" value="COMPLETED" />
          <el-option label="已撤销" value="REVOKED" />
          <el-option label="人工拒绝" value="REJECTED" />
        </el-select>
      </el-form-item>
      <el-button type="primary" :loading="loading" @click="load">查询</el-button>
    </el-form>

    <el-table v-loading="loading" :data="records" empty-text="当前村暂无售后单">
      <el-table-column prop="aftersaleNo" label="售后单号" min-width="210" />
      <el-table-column prop="orderNo" label="订单号" min-width="210" />
      <el-table-column prop="aftersaleType" label="类型" width="140" />
      <el-table-column prop="reason" label="原因" min-width="130" />
      <el-table-column label="状态" width="110">
        <template #default="{ row }">{{ statusLabels[row.status] ?? row.status }}</template>
      </el-table-column>
      <el-table-column label="凭证" width="95">
        <template #default="{ row }">
          {{ row.evidence?.length ? `${row.evidence.length} 份` : (row.evidenceExempt ? '已豁免' : '缺失') }}
        </template>
      </el-table-column>
      <el-table-column label="重复风险" width="120">
        <template #default="{ row }">
          {{ riskLabels[row.duplicateRiskStatus] ?? row.duplicateRiskStatus }}
        </template>
      </el-table-column>
      <el-table-column label="异议" width="100">
        <template #default="{ row }">
          {{ row.disputeStatus === 'OPEN' ? '待协调' : '-' }}
        </template>
      </el-table-column>
      <el-table-column prop="resolutionSummary" label="处理结果" min-width="160" />
      <el-table-column label="补偿金额" width="110">
        <template #default="{ row }">{{ row.compensationAmount ?? '-' }}</template>
      </el-table-column>
      <el-table-column label="退款金额" width="160">
        <template #default="{ row }">
          <el-input-number
            v-if="row.aftersaleType === 'RETURN_REFUND' && canProcess(row)"
            v-model="refundAmounts[row.aftersaleNo]"
            :min="0"
            :precision="2"
            size="small"
          />
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="处理操作" width="110" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.aftersaleType === 'RETURN_REFUND'"
            type="primary"
            size="small"
            :loading="processing === row.aftersaleNo"
            :disabled="!canProcess(row)"
            @click="refund(row)"
          >退款</el-button>
          <el-button
            v-else-if="row.aftersaleType === 'REISSUE'"
            type="primary"
            size="small"
            :loading="processing === row.aftersaleNo"
            :disabled="!canProcess(row)"
            @click="processOutbound(row, 'reissue')"
          >补发</el-button>
          <el-button
            v-else-if="row.aftersaleType === 'EXCHANGE'"
            type="primary"
            size="small"
            :loading="processing === row.aftersaleNo"
            :disabled="!canProcess(row)"
            @click="processOutbound(row, 'exchange')"
          >换货</el-button>
          <el-button
            v-else-if="row.aftersaleType === 'COMPENSATION'"
            type="primary"
            size="small"
            :loading="processing === row.aftersaleNo"
            :disabled="!canProcess(row)"
            @click="processCompensation(row)"
          >补偿</el-button>
        </template>
      </el-table-column>
      <el-table-column label="监管操作" width="320" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="showDetail(row)">查看记录</el-button>
          <el-button
            v-if="row.status === 'PENDING'"
            size="small"
            @click="requestSupplement(row)"
          >要求补材</el-button>
          <el-button
            v-if="row.status === 'PENDING' && !row.evidence?.length && !row.evidenceExempt"
            size="small"
            @click="waiveEvidence(row)"
          >豁免凭证</el-button>
          <template v-if="row.duplicateRiskStatus === 'SUSPECTED'">
            <el-button size="small" type="success" @click="reviewRisk(row, 'CLEAR_DUPLICATE')">
              排除重复
            </el-button>
            <el-button size="small" type="danger" @click="reviewRisk(row, 'CONFIRM_DUPLICATE')">
              确认重复
            </el-button>
          </template>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="detailVisible" title="售后凭证与操作记录" width="920px">
      <template v-if="selectedRecord">
        <p class="detail-summary">
          {{ selectedRecord.aftersaleNo }} · {{ statusLabels[selectedRecord.status] ?? selectedRecord.status }}
          · 重复风险：{{ riskLabels[selectedRecord.duplicateRiskStatus] ?? selectedRecord.duplicateRiskStatus }}
        </p>
        <p v-if="selectedRecord.duplicateRiskReason" class="detail-note">
          风险说明：{{ selectedRecord.duplicateRiskReason }}
        </p>
        <p v-if="selectedRecord.evidenceExemptReason" class="detail-note">
          凭证豁免原因：{{ selectedRecord.evidenceExemptReason }}
        </p>
        <p v-if="selectedRecord.disputeReason" class="detail-note">
          用户异议：{{ selectedRecord.disputeReason }}
        </p>

        <h4>凭证</h4>
        <el-table :data="selectedRecord.evidence" empty-text="暂无凭证">
          <el-table-column prop="fileNo" label="文件编号" min-width="210" />
          <el-table-column prop="evidenceType" label="类型" width="80" />
          <el-table-column label="预览" width="110">
            <template #default="{ row }">
              <el-image
                v-if="row.evidenceType === 'IMAGE' && evidenceUrls[row.fileNo] && !evidenceErrors[row.fileNo]"
                :src="evidenceUrls[row.fileNo]"
                :preview-src-list="[evidenceUrls[row.fileNo]]"
                preview-teleported
                fit="cover"
                class="evidence-thumb"
                @error="markEvidenceError(row.fileNo)"
              />
              <el-button
                v-else-if="row.evidenceType === 'VIDEO' && evidenceUrls[row.fileNo] && !evidenceErrors[row.fileNo]"
                link
                type="primary"
                @click="openEvidence(evidenceUrls[row.fileNo])"
              >
                打开视频
              </el-button>
              <span v-else-if="evidenceErrors[row.fileNo]" class="detail-error">
                {{ evidenceErrors[row.fileNo] }}
              </span>
              <span v-else class="detail-muted">加载中</span>
            </template>
          </el-table-column>
          <el-table-column prop="sourceType" label="来源" width="110" />
          <el-table-column prop="duplicateStatus" label="重复判断" width="120" />
          <el-table-column prop="matchedEvidenceNo" label="匹配凭证" min-width="210" />
          <el-table-column prop="note" label="说明" min-width="150" />
        </el-table>

        <h4>操作记录</h4>
        <el-table :data="selectedRecord.actions" empty-text="暂无操作记录">
          <el-table-column prop="actionType" label="动作" width="180" />
          <el-table-column prop="fromStatus" label="处理前" width="120" />
          <el-table-column prop="toStatus" label="处理后" width="120" />
          <el-table-column prop="reason" label="原因" min-width="220" />
          <el-table-column label="时间" width="180">
            <template #default="{ row }">{{ formatUtc(row.createdAt) }}</template>
          </el-table-column>
        </el-table>
      </template>
    </el-dialog>
  </el-card>
</template>

<style scoped>
.detail-summary {
  margin: 0 0 12px;
  font-weight: 600;
}

.detail-note {
  margin: 6px 0;
  color: #606266;
}

h4 {
  margin: 20px 0 10px;
  font-size: 15px;
}

.evidence-thumb {
  width: 64px;
  height: 64px;
  border-radius: 4px;
}

.detail-error {
  color: #f56c6c;
}

.detail-muted {
  color: #909399;
}
</style>
