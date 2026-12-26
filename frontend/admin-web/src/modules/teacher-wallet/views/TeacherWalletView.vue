<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { listOrganizations } from '../../../services/administration-api'
import {
  hasAnyPermission,
  hasPermission,
} from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import TeacherWalletAccountPanel from '../components/TeacherWalletAccountPanel.vue'
import TeacherWalletCorrectionPanel from '../components/TeacherWalletCorrectionPanel.vue'
import TeacherWalletExceptionPanel from '../components/TeacherWalletExceptionPanel.vue'
import TeacherWalletIssuePanel from '../components/TeacherWalletIssuePanel.vue'
import TeacherWalletMigrationPanel from '../components/TeacherWalletMigrationPanel.vue'
import TeacherWalletReportPanel from '../components/TeacherWalletReportPanel.vue'

interface OrganizationOption {
  id: number
  organizationName: string
}

const session = useSessionStore()
const organizations = ref<OrganizationOption[]>([])
const activeTab = ref('account')

const tabs = computed(() => [
  {
    name: 'account',
    label: '账户与核对',
    visible: hasPermission(session.permissions, 'teacher:wallet:read'),
  },
  {
    name: 'report',
    label: '账本报表',
    visible: hasPermission(session.permissions, 'teacher:wallet:report:read'),
  },
  {
    name: 'issue',
    label: '批量发放',
    visible: hasAnyPermission(session.permissions, [
      'teacher:wallet:read',
      'teacher:wallet:issue:request',
    ]),
  },
  {
    name: 'migration',
    label: '账号迁移',
    visible: hasPermission(session.permissions, 'teacher:wallet:migrate'),
  },
  {
    name: 'correction',
    label: '人工纠正',
    visible: hasAnyPermission(session.permissions, [
      'teacher:wallet:read',
      'teacher:wallet:correct:request',
    ]),
  },
  {
    name: 'exception',
    label: '异常队列',
    visible: hasPermission(session.permissions, 'teacher:wallet:read'),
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
  if (!hasPermission(session.permissions, 'organization:read')) {
    return
  }
  try {
    const rows = await listOrganizations()
    organizations.value = rows.map((item) => ({
      id: item.id,
      organizationName: item.organizationName,
    }))
  } catch {
    organizations.value = []
  }
})
</script>

<template>
  <el-card>
    <template #header>
      <div class="page-header">
        <div>
          <strong>教师虚拟币</strong>
          <span>账户、追加账本、运营批次与人工处理</span>
        </div>
      </div>
    </template>

    <el-result
      v-if="!hasPageAccess"
      icon="warning"
      title="无教师虚拟币访问权限"
      sub-title="当前账号未授予 teacher:wallet:* 相关权限"
    />

    <el-tabs v-else v-model="activeTab">
      <el-tab-pane
        v-for="tab in tabs"
        :key="tab.name"
        :name="tab.name"
        :label="tab.label"
        lazy
      >
        <TeacherWalletAccountPanel v-if="tab.name === 'account'" />
        <TeacherWalletReportPanel
          v-else-if="tab.name === 'report'"
          :organizations="organizations"
        />
        <TeacherWalletIssuePanel
          v-else-if="tab.name === 'issue'"
          :organizations="organizations"
        />
        <TeacherWalletMigrationPanel v-else-if="tab.name === 'migration'" />
        <TeacherWalletCorrectionPanel
          v-else-if="tab.name === 'correction'"
          :organizations="organizations"
        />
        <TeacherWalletExceptionPanel
          v-else-if="tab.name === 'exception'"
          :organizations="organizations"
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
