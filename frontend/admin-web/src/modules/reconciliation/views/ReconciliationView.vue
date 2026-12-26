<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { listVillages } from '../../../services/administration-api'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import DailyReconciliationPanel from '../components/DailyReconciliationPanel.vue'
import MonthlyCommissionPanel from '../components/MonthlyCommissionPanel.vue'
import ReconciliationQueuePanel from '../components/ReconciliationQueuePanel.vue'

const session = useSessionStore()
const villages = ref<Array<{ id: number; villageName: string }>>([])
const activeTab = ref('daily')

const tabs = computed(() => [
  {
    name: 'daily',
    label: '日交易退款对账',
    visible: hasPermission(
      session.permissions,
      'payment:reconciliation:read',
    ),
  },
  {
    name: 'queue',
    label: '差异队列',
    visible: hasPermission(
      session.permissions,
      'payment:reconciliation:read',
    ),
  },
  {
    name: 'monthly',
    label: '月佣金核对',
    visible: hasPermission(session.permissions, 'finance:commission:read'),
  },
].filter((tab) => tab.visible))

const hasPageAccess = computed(() => tabs.value.length > 0)

watch(
  tabs,
  (availableTabs) => {
    if (
      availableTabs.length
      && !availableTabs.some((tab) => tab.name === activeTab.value)
    ) {
      activeTab.value = availableTabs[0].name
    }
  },
  { immediate: true },
)

onMounted(async () => {
  if (!hasPermission(session.permissions, 'village:read')) {
    return
  }
  try {
    const rows = await listVillages()
    villages.value = rows.map((item) => ({
      id: item.id,
      villageName: item.villageName,
    }))
  } catch {
    villages.value = []
  }
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="page-header">
        <strong>支付退款对账</strong>
        <span>日对账、差异人工队列与月佣金事实核对</span>
      </div>
    </template>

    <el-result
      v-if="!hasPageAccess"
      icon="warning"
      title="无对账模块访问权限"
      sub-title="当前账号未授予支付对账读取或佣金读取权限"
    />

    <el-tabs v-else v-model="activeTab">
      <el-tab-pane
        v-for="tab in tabs"
        :key="tab.name"
        :name="tab.name"
        :label="tab.label"
        lazy
      >
        <DailyReconciliationPanel v-if="tab.name === 'daily'" />
        <ReconciliationQueuePanel v-else-if="tab.name === 'queue'" />
        <MonthlyCommissionPanel
          v-else-if="tab.name === 'monthly'"
          :villages="villages"
        />
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<style scoped>
.page-header span {
  margin-left: 12px;
  color: #909399;
  font-size: 13px;
}

@media (max-width: 640px) {
  .page-header span {
    display: block;
    margin: 4px 0 0;
  }
}
</style>
