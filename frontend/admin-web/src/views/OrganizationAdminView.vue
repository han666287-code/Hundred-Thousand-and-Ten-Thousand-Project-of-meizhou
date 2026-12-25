<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus'
import { computed, onMounted, ref } from 'vue'
import VillageCreateDialog from '../components/organization/VillageCreateDialog.vue'
import VillageManagerPanel from '../components/organization/VillageManagerPanel.vue'
import {
  changeVillageStatus,
  listOrganizations,
  listVillages,
  type OrganizationRecord,
  type VillageRecord,
} from '../services/administration-api'
import { useSessionStore } from '../stores/session'

const session = useSessionStore()
const organizations = ref<OrganizationRecord[]>([])
const accessibleVillages = ref<VillageRecord[]>([])
const selectedOrganizationId = ref<number | null>(null)
const selectedVillageId = ref<number | null>(null)
const loadingOrganizations = ref(false)
const loadingVillages = ref(false)
const createDialogVisible = ref(false)

const canManageVillage = computed(() =>
  session.permissions.includes('village:manage'),
)
const organizationOptions = computed<OrganizationRecord[]>(() => {
  const options = [...organizations.value]
  if (accessibleVillages.value.some((village) => village.organizationId === null)) {
    options.push({
      id: 0,
      organizationCode: 'UNASSIGNED',
      organizationName: '未归属组织',
      organizationType: 'UNASSIGNED',
      parentId: null,
      status: 'ENABLED',
    })
  }
  return options
})
const selectedOrganization = computed(() =>
  organizationOptions.value.find(
    (organization) => organization.id === selectedOrganizationId.value,
  ) ?? null,
)
const villages = computed(() => {
  if (selectedOrganizationId.value === 0) {
    return accessibleVillages.value.filter(
      (village) => village.organizationId === null,
    )
  }
  return accessibleVillages.value.filter(
    (village) => village.organizationId === selectedOrganizationId.value,
  )
})
const selectedVillage = computed(() =>
  villages.value.find((village) => village.id === selectedVillageId.value)
    ?? null,
)
const enabledCount = computed(() =>
  villages.value.filter((village) => village.status === 'ENABLED').length,
)

const statusLabels: Record<string, string> = {
  PENDING_REVIEW: '待审核',
  ENABLED: '已启用',
  DISABLED: '已停用',
}

const organizationTypeLabels: Record<string, string> = {
  PLATFORM: '平台',
  GOVERNMENT: '政府机构',
  SCHOOL: '学校',
}

async function loadOrganizations() {
  loadingOrganizations.value = true
  try {
    organizations.value = await listOrganizations()
    if (
      !organizationOptions.value.some(
        (item) => item.id === selectedOrganizationId.value,
      )
    ) {
      selectedOrganizationId.value = organizations.value[0]?.id ?? null
    }
    await loadVillages()
  } catch {
    organizations.value = []
    accessibleVillages.value = []
    ElMessage.error('组织目录加载失败')
  } finally {
    loadingOrganizations.value = false
  }
}

async function loadVillages() {
  loadingVillages.value = true
  try {
    accessibleVillages.value = await listVillages()
    if (
      !villages.value.length
      && selectedOrganizationId.value !== 0
      && accessibleVillages.value.some(
        (village) => village.organizationId === null,
      )
    ) {
      selectedOrganizationId.value = 0
    }
    if (
      !villages.value.some((village) => village.id === selectedVillageId.value)
    ) {
      selectedVillageId.value = villages.value[0]?.id ?? null
    }
  } catch {
    accessibleVillages.value = []
    selectedVillageId.value = null
    ElMessage.error('村庄列表加载失败')
  } finally {
    loadingVillages.value = false
  }
}

function selectOrganization() {
  selectedVillageId.value = villages.value[0]?.id ?? null
}

async function handleCreated(village: VillageRecord) {
  await loadVillages()
  selectedVillageId.value = village.id
}

async function changeStatus(
  village: VillageRecord,
  status: 'ENABLED' | 'DISABLED',
) {
  const action = status === 'ENABLED' ? '启用' : '停用'
  try {
    await ElMessageBox.confirm(
      `确认${action}“${village.villageName}”？`,
      `${action}村庄`,
    )
    await changeVillageStatus(village.id, status)
    ElMessage.success(`村庄已${action}`)
    await loadVillages()
  } catch (error) {
    if (error !== 'cancel' && error !== 'close') {
      ElMessage.error(`村庄${action}失败，请检查营业执照审核状态`)
    }
  }
}

function statusType(status: string) {
  if (status === 'ENABLED') return 'success'
  if (status === 'DISABLED') return 'info'
  return 'warning'
}

function addressOf(village: VillageRecord) {
  return [
    village.province,
    village.city,
    village.district,
    village.town,
  ].filter(Boolean).join(' / ') || '-'
}

onMounted(loadOrganizations)
</script>

<template>
  <div class="page-stack">
    <el-card v-loading="loadingOrganizations">
      <template #header>
        <div class="header-row">
          <div>
            <strong>组织与村庄</strong>
            <span v-if="selectedOrganization" class="header-meta">
              {{ selectedOrganization.organizationCode }}
            </span>
          </div>
          <div class="actions">
            <el-button @click="loadOrganizations">刷新</el-button>
            <el-button
              v-if="canManageVillage && selectedOrganizationId"
              type="primary"
              data-testid="create-village-button"
              @click="createDialogVisible = true"
            >
              新建村庄
            </el-button>
          </div>
        </div>
      </template>

      <el-form inline>
        <el-form-item label="组织">
          <el-select
            v-model="selectedOrganizationId"
            class="organization-select"
            placeholder="请选择组织"
            @change="selectOrganization"
          >
            <el-option
              v-for="organization in organizationOptions"
              :key="organization.id"
              :label="`${organization.organizationName}（${organization.organizationCode}）`"
              :value="organization.id"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <el-descriptions
        v-if="selectedOrganization"
        :column="4"
        border
        class="summary"
      >
        <el-descriptions-item label="组织类型">
          {{
            organizationTypeLabels[
              selectedOrganization.organizationType
            ] ?? selectedOrganization.organizationType
          }}
        </el-descriptions-item>
        <el-descriptions-item label="状态">
          {{ selectedOrganization.status }}
        </el-descriptions-item>
        <el-descriptions-item label="村庄数量">
          {{ villages.length }}
        </el-descriptions-item>
        <el-descriptions-item label="已启用">
          {{ enabledCount }}
        </el-descriptions-item>
      </el-descriptions>

      <el-table
        v-loading="loadingVillages"
        :data="villages"
        class="village-table"
        empty-text="当前组织暂无村庄"
        highlight-current-row
        :current-row-key="selectedVillageId"
        row-key="id"
      >
        <el-table-column prop="villageCode" label="村庄编码" min-width="150" />
        <el-table-column prop="villageName" label="村庄名称" min-width="150" />
        <el-table-column label="地区" min-width="240">
          <template #default="{ row }">{{ addressOf(row) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" effect="plain">
              {{ statusLabels[row.status] ?? row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              @click="selectedVillageId = row.id"
            >
              负责人
            </el-button>
            <el-button
              v-if="canManageVillage && row.status === 'ENABLED'"
              link
              type="danger"
              @click="changeStatus(row, 'DISABLED')"
            >
              停用
            </el-button>
            <el-button
              v-else-if="canManageVillage && row.status === 'DISABLED'"
              link
              type="success"
              @click="changeStatus(row, 'ENABLED')"
            >
              启用
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <VillageManagerPanel
      v-if="selectedVillage"
      :village-id="selectedVillage.id"
      :village-name="selectedVillage.villageName"
    />

    <VillageCreateDialog
      v-model="createDialogVisible"
      :organization-id="selectedOrganizationId"
      @created="handleCreated"
    />
  </div>
</template>

<style scoped>
.page-stack {
  display: grid;
  gap: 16px;
}

.header-row,
.actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.header-meta {
  margin-left: 10px;
  color: #909399;
  font-size: 13px;
}

.organization-select {
  width: min(380px, 68vw);
}

.summary,
.village-table {
  margin-top: 16px;
}

@media (max-width: 640px) {
  .organization-select {
    width: calc(100vw - 72px);
  }
}
</style>
