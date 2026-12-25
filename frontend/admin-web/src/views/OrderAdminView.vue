<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import httpClient from '../services/http-client'

interface Order {
  orderNo: string
  totalAmount: string
  freightAmount: string
  freightRuleVersion: string | null
  payAmount: string
  orderStatus: string
  paymentStatus: string
  deliveryStatus: string
}

interface CancellationRequest {
  requestNo: string
  orderNo: string
  reason: string
  status: string
  handledBy: number | null
  handledAt: string | null
  handlingNote: string | null
  createdAt: string
}

interface StatusHistory {
  id: number
  fromStatus: string | null
  toStatus: string
  eventType: string
  businessNo: string | null
  reason: string | null
  createdAt: string
}

interface AddressChange {
  changeNo: string
  previousReceiverName: string
  previousAddress: string
  newReceiverName: string
  newAddress: string
  reason: string
  createdAt: string
}

const activeTab = ref('query')
const orderNo = ref('')
const order = ref<Order | null>(null)
const error = ref('')
const histories = ref<StatusHistory[]>([])
const addressChanges = ref<AddressChange[]>([])
const requests = ref<CancellationRequest[]>([])
const requestStatus = ref('PENDING')
const loadingRequests = ref(false)
const changingAddress = ref(false)
const addressForm = ref({
  receiverName: '',
  receiverMobile: '',
  receiverProvince: '',
  receiverCity: '',
  receiverDistrict: '',
  receiverDetailAddress: '',
  reason: '',
})

const canAssistAddress = computed(() => {
  return order.value?.orderStatus === 'PAID'
    && order.value.paymentStatus === 'PAID'
    && order.value.deliveryStatus === 'NOT_SHIPPED'
})

async function search() {
  error.value = ''
  if (!orderNo.value.trim()) {
    error.value = '请输入订单号'
    return
  }
  try {
    const response = await httpClient.get<{ data: Order }>(
      `/admin/orders/${encodeURIComponent(orderNo.value.trim())}`,
    )
    order.value = response.data.data
    await loadOrderDetails()
  } catch {
    order.value = null
    histories.value = []
    addressChanges.value = []
    error.value = '未找到订单或无权访问'
  }
}

async function loadOrderDetails() {
  if (!order.value) {
    return
  }
  const orderPath = encodeURIComponent(order.value.orderNo)
  const [historyResponse, addressResponse] = await Promise.all([
    httpClient.get<{ data: StatusHistory[] }>(`/admin/orders/${orderPath}/history`),
    httpClient.get<{ data: AddressChange[] }>(`/admin/orders/${orderPath}/address-changes`),
  ])
  histories.value = historyResponse.data.data
  addressChanges.value = addressResponse.data.data
}

async function changeAddress() {
  if (!order.value) {
    return
  }
  const form = addressForm.value
  if (
    !form.receiverName.trim()
    || !form.receiverMobile.trim()
    || !form.receiverProvince.trim()
    || !form.receiverCity.trim()
    || !form.receiverDistrict.trim()
    || !form.receiverDetailAddress.trim()
    || !form.reason.trim()
  ) {
    ElMessage.error('请填写完整的新收货信息与变更原因')
    return
  }
  changingAddress.value = true
  try {
    await httpClient.post(
      `/admin/orders/${encodeURIComponent(order.value.orderNo)}/address-changes`,
      {
        receiverName: form.receiverName,
        receiverMobile: form.receiverMobile,
        receiverProvince: form.receiverProvince,
        receiverCity: form.receiverCity,
        receiverDistrict: form.receiverDistrict,
        receiverDetailAddress: form.receiverDetailAddress,
        reason: form.reason,
      },
    )
    ElMessage.success('订单收货地址已协助修改并留痕')
    addressForm.value = {
      receiverName: '',
      receiverMobile: '',
      receiverProvince: '',
      receiverCity: '',
      receiverDistrict: '',
      receiverDetailAddress: '',
      reason: '',
    }
    await loadOrderDetails()
  } catch {
    ElMessage.error('地址协助修改失败，请检查订单状态、配送范围和运费规则')
  } finally {
    changingAddress.value = false
  }
}

async function loadRequests() {
  loadingRequests.value = true
  try {
    const response = await httpClient.get<{ data: CancellationRequest[] }>(
      '/admin/order-cancellation-requests',
      { params: { status: requestStatus.value, limit: 100 } },
    )
    requests.value = response.data.data
  } catch {
    ElMessage.error('取消申请加载失败')
  } finally {
    loadingRequests.value = false
  }
}

async function inspectRequest(request: CancellationRequest) {
  activeTab.value = 'query'
  orderNo.value = request.orderNo
  await search()
}

async function decide(request: CancellationRequest, decision: 'APPROVE' | 'REJECT') {
  try {
    const { value } = await ElMessageBox.prompt(
      decision === 'APPROVE' ? '填写同意取消和退款说明' : '填写拒绝原因',
      decision === 'APPROVE' ? '同意取消' : '拒绝取消',
      {
        inputPlaceholder: '处理说明不能为空',
        inputValidator: (value) => Boolean(value && value.trim()) || '处理说明不能为空',
      },
    )
    await httpClient.post(
      `/admin/order-cancellation-requests/${encodeURIComponent(request.requestNo)}/decision`,
      { decision, note: value },
    )
    ElMessage.success(decision === 'APPROVE' ? '已同意取消并原路退款' : '已拒绝取消申请')
    await loadRequests()
    if (order.value?.orderNo === request.orderNo) {
      await search()
    }
  } catch (actionError) {
    if (actionError !== 'cancel' && actionError !== 'close') {
      ElMessage.error('取消申请处理失败')
    }
  }
}

onMounted(loadRequests)
</script>

<template>
  <el-card>
    <template #header>订单交易处理</template>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="订单查询与协助" name="query">
        <el-form inline @submit.prevent="search">
          <el-form-item label="订单号">
            <el-input v-model="orderNo" clearable />
          </el-form-item>
          <el-button type="primary" @click="search">查询</el-button>
        </el-form>
        <el-alert v-if="error" :title="error" type="warning" :closable="false" />
        <el-descriptions v-if="order" :column="2" border>
          <el-descriptions-item label="订单号">{{ order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="订单状态">{{ order.orderStatus }}</el-descriptions-item>
          <el-descriptions-item label="商品金额">{{ order.totalAmount }}</el-descriptions-item>
          <el-descriptions-item label="运费">{{ order.freightAmount }}</el-descriptions-item>
          <el-descriptions-item label="运费规则版本">
            {{ order.freightRuleVersion ?? '历史订单未记录' }}
          </el-descriptions-item>
          <el-descriptions-item label="应付金额">{{ order.payAmount }}</el-descriptions-item>
          <el-descriptions-item label="支付状态">{{ order.paymentStatus }}</el-descriptions-item>
          <el-descriptions-item label="履约状态">{{ order.deliveryStatus }}</el-descriptions-item>
        </el-descriptions>

        <template v-if="order && canAssistAddress">
          <h3 class="section-title">支付后地址协助</h3>
          <el-form label-position="top" class="address-form">
            <el-form-item label="新收货人">
              <el-input v-model="addressForm.receiverName" />
            </el-form-item>
            <el-form-item label="新手机号">
              <el-input v-model="addressForm.receiverMobile" maxlength="11" />
            </el-form-item>
            <el-form-item label="省份">
              <el-input v-model="addressForm.receiverProvince" />
            </el-form-item>
            <el-form-item label="城市">
              <el-input v-model="addressForm.receiverCity" />
            </el-form-item>
            <el-form-item label="区县">
              <el-input v-model="addressForm.receiverDistrict" />
            </el-form-item>
            <el-form-item label="详细地址">
              <el-input v-model="addressForm.receiverDetailAddress" />
            </el-form-item>
            <el-form-item label="变更原因" class="address-reason">
              <el-input v-model="addressForm.reason" />
            </el-form-item>
          </el-form>
          <el-button type="primary" :loading="changingAddress" @click="changeAddress">
            保存地址协助
          </el-button>
        </template>

        <template v-if="order">
          <h3 class="section-title">地址变更记录</h3>
          <el-table :data="addressChanges" empty-text="暂无地址变更记录">
            <el-table-column prop="changeNo" label="变更编号" min-width="210" />
            <el-table-column prop="previousReceiverName" label="原收货人" min-width="110" />
            <el-table-column prop="previousAddress" label="原地址" min-width="260" />
            <el-table-column prop="newReceiverName" label="新收货人" min-width="110" />
            <el-table-column prop="newAddress" label="新地址" min-width="260" />
            <el-table-column prop="reason" label="原因" min-width="180" />
            <el-table-column prop="createdAt" label="时间" min-width="180" />
          </el-table>

          <h3 class="section-title">状态历史</h3>
          <el-table :data="histories" empty-text="暂无状态历史">
            <el-table-column prop="eventType" label="事件" min-width="180" />
            <el-table-column label="状态变化" min-width="180">
              <template #default="{ row }">
                {{ row.fromStatus ?? '-' }} → {{ row.toStatus }}
              </template>
            </el-table-column>
            <el-table-column prop="businessNo" label="业务编号" min-width="210" />
            <el-table-column prop="reason" label="原因" min-width="200" />
            <el-table-column prop="createdAt" label="时间" min-width="180" />
          </el-table>
        </template>
      </el-tab-pane>

      <el-tab-pane label="取消申请" name="cancellations">
        <el-form inline @submit.prevent="loadRequests">
          <el-form-item label="状态">
            <el-select v-model="requestStatus" class="status-select" @change="loadRequests">
              <el-option label="待处理" value="PENDING" />
              <el-option label="已同意" value="APPROVED" />
              <el-option label="已拒绝" value="REJECTED" />
            </el-select>
          </el-form-item>
          <el-button @click="loadRequests">刷新</el-button>
        </el-form>
        <el-table v-loading="loadingRequests" :data="requests" empty-text="暂无取消申请">
          <el-table-column prop="requestNo" label="申请编号" min-width="210" />
          <el-table-column prop="orderNo" label="订单号" min-width="220" />
          <el-table-column prop="reason" label="申请原因" min-width="220" />
          <el-table-column prop="status" label="状态" width="120" />
          <el-table-column prop="handlingNote" label="处理说明" min-width="200" />
          <el-table-column prop="createdAt" label="申请时间" min-width="180" />
          <el-table-column label="操作" width="240" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="inspectRequest(row)">查看订单</el-button>
              <template v-if="row.status === 'PENDING'">
                <el-button link type="success" @click="decide(row, 'APPROVE')">同意</el-button>
                <el-button link type="danger" @click="decide(row, 'REJECT')">拒绝</el-button>
              </template>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<style scoped>
.section-title {
  margin: 24px 0 12px;
  font-size: 16px;
}

.address-form {
  display: grid;
  grid-template-columns: repeat(3, minmax(180px, 1fr));
  gap: 0 16px;
}

.address-reason {
  grid-column: 1 / -1;
}

.status-select {
  width: 140px;
}
</style>

