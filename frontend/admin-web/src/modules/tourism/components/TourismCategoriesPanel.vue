<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, onMounted, reactive, ref } from 'vue'
import { apiErrorMessage } from '../../../services/api-error'
import { hasPermission } from '../../../services/permissions'
import { useSessionStore } from '../../../stores/session'
import {
  createCategory,
  listAdminCategories,
  updateCategory,
  type TourismCategory,
} from '../tourism-api'

const session = useSessionStore()
const canManage = computed(() =>
  hasPermission(session.permissions, 'tourism:manage'),
)
const rows = ref<TourismCategory[]>([])
const loading = ref(false)
const saving = ref(false)
const error = ref('')
const dialogVisible = ref(false)
const editingCode = ref<string | null>(null)
const form = reactive({
  categoryCode: '',
  categoryName: '',
  sortOrder: 0,
  status: 'ACTIVE' as 'ACTIVE' | 'DISABLED',
})

async function load() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await listAdminCategories()
  } catch (requestError) {
    rows.value = []
    error.value = apiErrorMessage(
      requestError,
      '文旅分类加载失败，请检查 tourism:read 权限',
    )
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingCode.value = null
  form.categoryCode = ''
  form.categoryName = ''
  form.sortOrder = 0
  form.status = 'ACTIVE'
  dialogVisible.value = true
}

function openEdit(row: TourismCategory) {
  editingCode.value = row.categoryCode
  form.categoryCode = row.categoryCode
  form.categoryName = row.categoryName
  form.sortOrder = row.sortOrder
  form.status = row.status
  dialogVisible.value = true
}

async function save() {
  if (!form.categoryName.trim()
    || (!editingCode.value && !form.categoryCode.trim())) {
    ElMessage.warning('请填写分类编码和分类名称')
    return
  }
  saving.value = true
  try {
    if (editingCode.value) {
      await updateCategory(editingCode.value, {
        categoryName: form.categoryName.trim(),
        sortOrder: form.sortOrder,
        status: form.status,
      })
      ElMessage.success('分类已更新')
    } else {
      await createCategory({
        categoryCode: form.categoryCode.trim().toUpperCase(),
        categoryName: form.categoryName.trim(),
        sortOrder: form.sortOrder,
        status: form.status,
      })
      ElMessage.success('分类已创建')
    }
    dialogVisible.value = false
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(
      requestError,
      '分类保存失败，编码不可重复且不可修改',
    ))
  } finally {
    saving.value = false
  }
}

async function toggle(row: TourismCategory) {
  try {
    await updateCategory(row.categoryCode, {
      categoryName: row.categoryName,
      sortOrder: row.sortOrder,
      status: row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE',
    })
    ElMessage.success('分类状态已更新')
    await load()
  } catch (requestError) {
    ElMessage.error(apiErrorMessage(requestError, '分类状态更新失败'))
  }
}

onMounted(load)
</script>

<template>
  <div class="panel-stack">
    <div class="actions">
      <el-button @click="load">刷新</el-button>
      <el-button type="primary" :disabled="!canManage" @click="openCreate">
        新建分类
      </el-button>
    </div>
    <el-alert v-if="error" :title="error" type="error" :closable="false" />
    <div class="table-wrap">
      <el-table
        v-loading="loading"
        :data="rows"
        style="min-width: 720px"
        empty-text="暂无文旅分类"
      >
        <el-table-column prop="categoryCode" label="编码" width="150" />
        <el-table-column prop="categoryName" label="名称" min-width="180" />
        <el-table-column prop="sortOrder" label="排序" width="90" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" effect="plain">
              {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" :disabled="!canManage" @click="openEdit(row)">
              编辑
            </el-button>
            <el-button
              link
              :type="row.status === 'ACTIVE' ? 'warning' : 'success'"
              :disabled="!canManage"
              @click="toggle(row)"
            >
              {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog
      v-model="dialogVisible"
      :title="editingCode ? '编辑文旅分类' : '新建文旅分类'"
      width="min(560px, 92vw)"
    >
      <el-form label-position="top">
        <el-form-item label="分类编码" required>
          <el-input
            v-model="form.categoryCode"
            :disabled="!!editingCode"
            placeholder="大写字母、数字和下划线"
            maxlength="32"
          />
        </el-form-item>
        <el-form-item label="分类名称" required>
          <el-input v-model="form.categoryName" maxlength="100" />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="排序">
            <el-input-number v-model="form.sortOrder" style="width: 100%" />
          </el-form-item>
          <el-form-item label="状态">
            <el-radio-group v-model="form.status">
              <el-radio-button value="ACTIVE">启用</el-radio-button>
              <el-radio-button value="DISABLED">停用</el-radio-button>
            </el-radio-group>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button
          type="primary"
          :loading="saving"
          :disabled="!canManage"
          @click="save"
        >
          保存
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

.actions {
  display: flex;
  gap: 10px;
}

.table-wrap {
  width: 100%;
  overflow-x: auto;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 16px;
}

@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: 1fr;
  }
}
</style>
