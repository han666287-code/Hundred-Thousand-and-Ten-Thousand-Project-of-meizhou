<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { listVillages } from '../../../services/administration-api'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import CommissionAccrualPanel from '../components/CommissionAccrualPanel.vue'
import CommissionRulePanel from '../components/CommissionRulePanel.vue'
import FinanceReportPanel from '../components/FinanceReportPanel.vue'

const session = useSessionStore()
const villages = ref<Array<{ id: number; villageName: string }>>([])
const activeTab = ref('rules')

const tabs = computed(() => [
  {
    name: 'rules',
    label: '佣金规则',
    visible: hasPermission(session.permissions, 'finance:commission:read'),
  },
  {
    name: 'accrual',
    label: '计提与退款调整',
    visible: hasPermission(session.permissions, 'finance:commission:read'),
  },
  {
    name: 'report',
    label: '财务事实',
    visible: hasPermission(session.permissions, 'finance:report:read'),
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
        <strong>财务与佣金</strong>
        <span>规则版本、成交计提、退款人工调整与受权报表</span>
      </div>
    </template>

    <el-result
      v-if="!hasPageAccess"
      icon="warning"
      title="无财务模块访问权限"
      sub-title="当前账号未授予佣金读取或财务事实读取权限"
    />

    <el-tabs v-else v-model="activeTab">
      <el-tab-pane
        v-for="tab in tabs"
        :key="tab.name"
        :name="tab.name"
        :label="tab.label"
        lazy
      >
        <CommissionRulePanel
          v-if="tab.name === 'rules'"
          :villages="villages"
        />
        <CommissionAccrualPanel v-else-if="tab.name === 'accrual'" />
        <FinanceReportPanel
          v-else-if="tab.name === 'report'"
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
