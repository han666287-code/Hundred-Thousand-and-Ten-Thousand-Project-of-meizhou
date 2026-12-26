<script setup lang="ts">
import { computed, ref } from 'vue'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import AutomobileCampaignPanel from '../components/AutomobileCampaignPanel.vue'
import AutomobileCatalogPanel from '../components/AutomobileCatalogPanel.vue'
import AutomobileLeadPanel from '../components/AutomobileLeadPanel.vue'
import AutomobileReportPanel from '../components/AutomobileReportPanel.vue'

const props = defineProps<{
  workspace: 'GAC' | 'PLATFORM'
}>()
const session = useSessionStore()
const activeTab = ref('catalog')
const canRead = computed(() =>
  hasPermission(session.permissions, 'automobile:read'),
)
const canManage = computed(() =>
  hasPermission(session.permissions, 'automobile:manage'),
)
const title = computed(() =>
  props.workspace === 'GAC' ? '广汽业务管理' : '广汽业务监督',
)
</script>

<template>
  <el-card>
    <template #header>
      <div class="page-header">
        <div>
          <strong>{{ title }}</strong>
          <span>目录、线索、活动与事实统计</span>
        </div>
        <el-tag :type="canManage ? 'success' : 'info'" effect="plain">
          {{ canManage ? '可维护' : '只读监督' }}
        </el-tag>
      </div>
    </template>

    <el-result
      v-if="!canRead"
      icon="warning"
      title="无广汽业务访问权限"
      sub-title="当前账号未授予 automobile:read 权限"
    />

    <el-tabs v-else v-model="activeTab">
      <el-tab-pane label="品牌与车型" name="catalog">
        <AutomobileCatalogPanel />
      </el-tab-pane>
      <el-tab-pane label="线索与跟进" name="leads">
        <AutomobileLeadPanel />
      </el-tab-pane>
      <el-tab-pane label="活动与报名" name="campaigns">
        <AutomobileCampaignPanel />
      </el-tab-pane>
      <el-tab-pane label="转化事实与导出" name="reports">
        <AutomobileReportPanel />
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>

<style scoped>
.page-header {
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

@media (max-width: 640px) {
  .page-header {
    align-items: flex-start;
    flex-direction: column;
  }

  .page-header span {
    display: block;
    margin: 4px 0 0;
  }
}
</style>
