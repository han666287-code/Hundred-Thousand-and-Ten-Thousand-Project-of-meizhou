<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { onMounted, reactive, ref, watch } from 'vue'
import httpClient from '../services/http-client'
import { useVillageContext } from '../composables/useVillageContext'

interface TrackingView {
  status: string
  summary: string
  queriedAt: string
}
interface PackageView {
  packageNo: string
  orderNo: string
  carrierCode: string
  trackingNo: string
  status: string
  tracking: TrackingView[]
}
interface LogisticsException {
  exceptionNo: string
  orderNo: string
  packageNo: string | null
  exceptionType: string
  description: string
  status: string
  handlingNote: string | null
  createdAt: string
}
interface LogisticsUrge {
  urgeNo: string
  orderNo: string
  packageNo: string | null
  logisticsStatus: string
  status: string
  handlingNote: string | null
  createdAt: string
}
interface LogisticsConfigStatus {
  provider: string
  adapterConfigured: boolean
  providerEnabled: boolean
  productionActivationBlocked: boolean
  message: string
  gapCode: string
  urgeIntervalConfigured: boolean
  urgeIntervalMinutes: number | null
}

const { villageId } = useVillageContext()
const orderNo = ref('ORD-DEMO-20261224')
const packages = ref<PackageView[]>([])
const exceptions = ref<LogisticsException[]>([])
const urges = ref<LogisticsUrge[]>([])
const configStatus = ref<LogisticsConfigStatus | null>(null)
const exceptionStatus = ref('OPEN')
const urgeStatus = ref('PENDING')
const loading = ref(false)
const refreshing = ref('')
const packageForm = reactive({ carrierCode: 'SF', trackingNo: '' })
const exceptionForm = reactive({
  orderNo: 'ORD-DEMO-20261224',
  packageNo: '',
  exceptionType: 'DAMAGED',
  description: '',
})

async function loadConfigStatus() {
  try {
    const response = await httpClient.get<{ data: LogisticsConfigStatus }>(
      '/admin/logistics/config-status',
      { params: { villageId: villageId.value } },
    )
    configStatus.value = response.data.data
  } catch {
    configStatus.value = null
  }
}

async function loadPackages() {
  if (!orderNo.value.trim()) {
    packages.value = []
    return
  }
  loading.value = true
  try {
    const response = await httpClient.get<{ data: PackageView[] }>(
      `/admin/orders/${orderNo.value.trim()}/packages`,
    )
    packages.value = response.data.data
  } catch {
    packages.value = []
    ElMessage.error('包裹信息加载失败')
  } finally {
    loading.value = false
  }
}

async function createPackage() {
  if (!orderNo.value.trim() || !packageForm.carrierCode.trim() || !packageForm.trackingNo.trim()) {
    ElMessage.warning('请填写订单号、快递公司和快递单号')
    return
  }
  try {
    await httpClient.post('/packages', {
      orderNo: orderNo.value.trim(),
      carrierCode: packageForm.carrierCode.trim(),
      trackingNo: packageForm.trackingNo.trim(),
    })
    packageForm.trackingNo = ''
    ElMessage.success('包裹已创建')
    await loadPackages()
  } catch {
    ElMessage.error('包裹创建失败，请检查订单是否已支付或权限是否足够')
  }
}

async function refreshPackage(pkg: PackageView) {
  refreshing.value = pkg.packageNo
  try {
    await httpClient.post(`/admin/packages/${pkg.packageNo}/refresh`)
    ElMessage.success('物流轨迹已刷新')
    await loadPackages()
  } catch {
    ElMessage.error('物流查询失败，已记录异常，请到物流异常列表人工处理')
    await loadExceptions()
  } finally {
    refreshing.value = ''
  }
}

async function loadExceptions() {
  try {
    const response = await httpClient.get<{ data: LogisticsException[] }>('/admin/logistics/exceptions', {
      params: { villageId: villageId.value, status: exceptionStatus.value || undefined, limit: 100 },
    })
    exceptions.value = response.data.data
  } catch {
    ElMessage.error('物流异常加载失败')
  }
}

async function reportException() {
  if (!exceptionForm.orderNo.trim() || !exceptionForm.exceptionType.trim() || !exceptionForm.description.trim()) {
    ElMessage.warning('请填写订单号、异常类型和说明')
    return
  }
  try {
    await httpClient.post('/admin/logistics/exceptions', {
      orderNo: exceptionForm.orderNo.trim(),
      packageNo: exceptionForm.packageNo.trim() || null,
      exceptionType: exceptionForm.exceptionType.trim(),
      description: exceptionForm.description.trim(),
    })
    exceptionForm.description = ''
    ElMessage.success('物流异常已登记')
    await loadExceptions()
  } catch {
    ElMessage.error('物流异常登记失败')
  }
}

async function resolveException(row: LogisticsException) {
  try {
    const { value } = await ElMessageBox.prompt('请输入处理说明', '处理物流异常', {
      inputValidator: (value) => Boolean(value && value.trim()) || '处理说明不能为空',
    })
    await httpClient.post(`/admin/logistics/exceptions/${row.exceptionNo}/resolve`, {
      handlingNote: value,
    })
    ElMessage.success('物流异常已处理')
    await loadExceptions()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('处理物流异常失败')
    }
  }
}

async function loadUrges() {
  try {
    const response = await httpClient.get<{ data: LogisticsUrge[] }>('/admin/logistics/urges', {
      params: { villageId: villageId.value, status: urgeStatus.value || undefined, limit: 100 },
    })
    urges.value = response.data.data
  } catch {
    ElMessage.error('催件记录加载失败')
  }
}

async function handleUrge(row: LogisticsUrge) {
  try {
    const { value } = await ElMessageBox.prompt('请输入催件处理情况', '处理催件', {
      inputValidator: (value) => Boolean(value && value.trim()) || '处理情况不能为空',
    })
    await httpClient.post(`/admin/logistics/urges/${row.urgeNo}/handle`, {
      handlingNote: value,
    })
    ElMessage.success('催件已处理')
    await loadUrges()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error('处理催件失败')
    }
  }
}

watch(villageId, () => {
  void Promise.all([loadConfigStatus(), loadExceptions(), loadUrges()])
})

onMounted(async () => {
  await Promise.all([loadConfigStatus(), loadPackages(), loadExceptions(), loadUrges()])
})
</script>

<template>
  <el-card v-loading="loading">
    <template #header>物流与发货管理</template>

    <el-alert
      v-if="configStatus"
      :title="configStatus.message"
      type="warning"
      :closable="false"
    />
    <el-descriptions v-if="configStatus" class="config-detail" :column="2" border>
      <el-descriptions-item label="物流供应商">{{ configStatus.provider }}</el-descriptions-item>
      <el-descriptions-item label="适配器配置">
        {{ configStatus.adapterConfigured ? '已配置' : '未配置' }}
      </el-descriptions-item>
      <el-descriptions-item label="供应商启用">
        {{ configStatus.providerEnabled ? '是' : '否' }}
      </el-descriptions-item>
      <el-descriptions-item label="生产阻断项">
        {{ configStatus.gapCode }}
      </el-descriptions-item>
      <el-descriptions-item label="催件间隔">
        {{
          configStatus.urgeIntervalConfigured
            ? `${configStatus.urgeIntervalMinutes} 分钟`
            : '未配置'
        }}
      </el-descriptions-item>
      <el-descriptions-item label="操作">
        <el-button link type="primary" @click="loadConfigStatus">刷新状态</el-button>
      </el-descriptions-item>
    </el-descriptions>

    <h3 class="section-title">订单包裹</h3>
    <el-form inline @submit.prevent="loadPackages">
      <el-form-item label="村庄 ID">
        <el-input-number v-model="villageId" :min="1" @change="loadConfigStatus" />
      </el-form-item>
      <el-form-item label="订单号"><el-input v-model="orderNo" style="width: 240px" /></el-form-item>
      <el-button type="primary" @click="loadPackages">查询包裹</el-button>
    </el-form>
    <el-form inline @submit.prevent="createPackage">
      <el-form-item label="快递公司"><el-input v-model="packageForm.carrierCode" style="width: 120px" /></el-form-item>
      <el-form-item label="快递单号"><el-input v-model="packageForm.trackingNo" style="width: 200px" /></el-form-item>
      <el-button type="primary" @click="createPackage">新增包裹</el-button>
    </el-form>
    <el-table :data="packages" empty-text="该订单暂无包裹">
      <el-table-column prop="packageNo" label="包裹号" min-width="230" />
      <el-table-column prop="carrierCode" label="快递公司" width="110" />
      <el-table-column prop="trackingNo" label="快递单号" min-width="170" />
      <el-table-column prop="status" label="状态" width="120" />
      <el-table-column label="轨迹条数" width="100">
        <template #default="{ row }">{{ row.tracking?.length ?? 0 }}</template>
      </el-table-column>
      <el-table-column label="操作" width="130">
        <template #default="{ row }">
          <el-button
            type="primary"
            size="small"
            :loading="refreshing === row.packageNo"
            @click="refreshPackage(row)"
          >刷新轨迹</el-button>
        </template>
      </el-table-column>
    </el-table>

    <h3 class="section-title">物流异常</h3>
    <el-form inline @submit.prevent="loadExceptions">
      <el-form-item label="状态">
        <el-select v-model="exceptionStatus" clearable placeholder="全部状态" style="width: 140px">
          <el-option label="待处理" value="OPEN" />
          <el-option label="已处理" value="RESOLVED" />
        </el-select>
      </el-form-item>
      <el-button @click="loadExceptions">查询异常</el-button>
    </el-form>
    <el-form inline @submit.prevent="reportException">
      <el-form-item label="订单号"><el-input v-model="exceptionForm.orderNo" style="width: 220px" /></el-form-item>
      <el-form-item label="包裹号"><el-input v-model="exceptionForm.packageNo" style="width: 200px" /></el-form-item>
      <el-form-item label="类型"><el-input v-model="exceptionForm.exceptionType" style="width: 140px" /></el-form-item>
      <el-form-item label="说明"><el-input v-model="exceptionForm.description" style="width: 220px" /></el-form-item>
      <el-button @click="reportException">登记异常</el-button>
    </el-form>
    <el-table :data="exceptions" empty-text="暂无物流异常">
      <el-table-column prop="exceptionNo" label="异常单号" min-width="220" />
      <el-table-column prop="orderNo" label="订单号" min-width="210" />
      <el-table-column prop="packageNo" label="包裹号" min-width="210" />
      <el-table-column prop="exceptionType" label="类型" width="180" />
      <el-table-column prop="description" label="说明" min-width="180" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column prop="handlingNote" label="处理说明" min-width="160" />
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'OPEN'"
            type="primary"
            size="small"
            @click="resolveException(row)"
          >处理</el-button>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>

    <h3 class="section-title">催件记录</h3>
    <el-form inline @submit.prevent="loadUrges">
      <el-form-item label="状态">
        <el-select v-model="urgeStatus" clearable placeholder="全部状态" style="width: 140px">
          <el-option label="待处理" value="PENDING" />
          <el-option label="已处理" value="HANDLED" />
        </el-select>
      </el-form-item>
      <el-button @click="loadUrges">查询催件</el-button>
    </el-form>
    <el-table :data="urges" empty-text="暂无催件记录">
      <el-table-column prop="urgeNo" label="催件单号" min-width="220" />
      <el-table-column prop="orderNo" label="订单号" min-width="210" />
      <el-table-column prop="packageNo" label="包裹号" min-width="210" />
      <el-table-column prop="logisticsStatus" label="催件时物流状态" width="140" />
      <el-table-column prop="status" label="状态" width="110" />
      <el-table-column prop="handlingNote" label="处理情况" min-width="160" />
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'PENDING'"
            type="primary"
            size="small"
            @click="handleUrge(row)"
          >处理</el-button>
          <span v-else>-</span>
        </template>
      </el-table-column>
    </el-table>
  </el-card>
</template>

<style scoped>
.section-title {
  margin: 24px 0 12px;
  font-size: 16px;
}

.config-detail {
  margin-top: 12px;
}
</style>
