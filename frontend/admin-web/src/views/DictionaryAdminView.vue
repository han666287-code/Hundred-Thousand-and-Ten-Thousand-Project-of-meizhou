<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'
import httpClient from '../services/http-client'

interface Category {
  id: number
  parentId: number | null
  categoryCode: string
  categoryName: string
  sortOrder: number
  status: string
}

interface Tag {
  id: number
  tagCode: string
  tagName: string
  sortOrder: number
  status: string
}

interface SensitiveWord {
  id: number
  word: string
  severity: string
  status: string
  version: number
}

const activeTab = ref('categories')
const categories = ref<Category[]>([])
const tags = ref<Tag[]>([])
const words = ref<SensitiveWord[]>([])
const loading = ref(false)
const categoryForm = reactive({ categoryCode: '', categoryName: '', sortOrder: 0 })
const tagForm = reactive({ tagCode: '', tagName: '', sortOrder: 0 })
const wordForm = reactive({ word: '', severity: 'SUSPICIOUS' })

async function loadCategories() {
  const response = await httpClient.get<{ data: Category[] }>('/products/dictionaries/categories')
  categories.value = response.data.data
}
async function loadTags() {
  const response = await httpClient.get<{ data: Tag[] }>('/products/dictionaries/tags')
  tags.value = response.data.data
}
async function loadWords() {
  try {
    const response = await httpClient.get<{ data: SensitiveWord[] }>('/products/dictionaries/sensitive-words')
    words.value = response.data.data
  } catch {
    ElMessage.error('敏感词规则加载失败（需要 product:dictionary:manage 权限）')
  }
}
async function loadAll() {
  loading.value = true
  try {
    await Promise.all([loadCategories(), loadTags(), loadWords()])
  } catch {
    ElMessage.error('字典加载失败')
  } finally {
    loading.value = false
  }
}

async function addCategory() {
  if (!categoryForm.categoryCode.trim() || !categoryForm.categoryName.trim()) {
    ElMessage.warning('请填写分类编码和名称')
    return
  }
  try {
    await httpClient.post('/products/dictionaries/categories', {
      categoryCode: categoryForm.categoryCode.trim(),
      categoryName: categoryForm.categoryName.trim(),
      sortOrder: categoryForm.sortOrder,
      parentId: null,
      status: 'ACTIVE',
    })
    categoryForm.categoryCode = ''
    categoryForm.categoryName = ''
    ElMessage.success('分类已创建')
    await loadCategories()
  } catch {
    ElMessage.error('分类创建失败（编码可能重复或权限不足）')
  }
}
async function toggleCategory(row: Category) {
  try {
    await httpClient.put(`/products/dictionaries/categories/${row.id}`, {
      categoryCode: row.categoryCode,
      categoryName: row.categoryName,
      sortOrder: row.sortOrder,
      parentId: row.parentId,
      status: row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE',
    })
    await loadCategories()
  } catch {
    ElMessage.error('分类状态更新失败')
  }
}

async function addTag() {
  if (!tagForm.tagCode.trim() || !tagForm.tagName.trim()) {
    ElMessage.warning('请填写标签编码和名称')
    return
  }
  try {
    await httpClient.post('/products/dictionaries/tags', {
      tagCode: tagForm.tagCode.trim(),
      tagName: tagForm.tagName.trim(),
      sortOrder: tagForm.sortOrder,
    })
    tagForm.tagCode = ''
    tagForm.tagName = ''
    ElMessage.success('标签已创建')
    await loadTags()
  } catch {
    ElMessage.error('标签创建失败（编码可能重复或权限不足）')
  }
}
async function toggleTag(row: Tag) {
  try {
    await httpClient.put(`/products/dictionaries/tags/${row.id}`, {
      tagCode: row.tagCode,
      tagName: row.tagName,
      sortOrder: row.sortOrder,
      status: row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE',
    })
    await loadTags()
  } catch {
    ElMessage.error('标签状态更新失败')
  }
}

async function addWord() {
  if (!wordForm.word.trim()) {
    ElMessage.warning('请输入敏感词')
    return
  }
  try {
    await httpClient.post('/products/dictionaries/sensitive-words', {
      word: wordForm.word.trim(),
      severity: wordForm.severity,
    })
    wordForm.word = ''
    ElMessage.success('敏感词规则已创建')
    await loadWords()
  } catch {
    ElMessage.error('敏感词创建失败（可能重复或权限不足）')
  }
}
async function updateWord(row: SensitiveWord, status = row.status) {
  try {
    await httpClient.put(`/products/dictionaries/sensitive-words/${row.id}`, {
      word: row.word,
      severity: row.severity,
      status,
    })
    ElMessage.success('敏感词规则已更新')
    await loadWords()
  } catch {
    ElMessage.error('敏感词更新失败')
  }
}

onMounted(loadAll)
</script>

<template>
  <el-card v-loading="loading">
    <template #header>商品字典与敏感词规则</template>
    <el-tabs v-model="activeTab">
      <el-tab-pane label="商品分类" name="categories">
        <el-form inline @submit.prevent="addCategory">
          <el-form-item label="分类编码"><el-input v-model="categoryForm.categoryCode" /></el-form-item>
          <el-form-item label="分类名称"><el-input v-model="categoryForm.categoryName" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="categoryForm.sortOrder" /></el-form-item>
          <el-button type="primary" @click="addCategory">新增分类</el-button>
        </el-form>
        <el-table :data="categories" empty-text="暂无分类">
          <el-table-column prop="categoryCode" label="编码" />
          <el-table-column prop="categoryName" label="名称" />
          <el-table-column prop="sortOrder" label="排序" width="90" />
          <el-table-column prop="status" label="状态" width="110" />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button size="small" :type="row.status === 'ACTIVE' ? 'warning' : 'primary'" @click="toggleCategory(row)">
                {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="商品标签" name="tags">
        <el-form inline @submit.prevent="addTag">
          <el-form-item label="标签编码"><el-input v-model="tagForm.tagCode" /></el-form-item>
          <el-form-item label="标签名称"><el-input v-model="tagForm.tagName" /></el-form-item>
          <el-form-item label="排序"><el-input-number v-model="tagForm.sortOrder" /></el-form-item>
          <el-button type="primary" @click="addTag">新增标签</el-button>
        </el-form>
        <el-table :data="tags" empty-text="暂无标签">
          <el-table-column prop="tagCode" label="编码" />
          <el-table-column prop="tagName" label="名称" />
          <el-table-column prop="sortOrder" label="排序" width="90" />
          <el-table-column prop="status" label="状态" width="110" />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button size="small" :type="row.status === 'ACTIVE' ? 'warning' : 'primary'" @click="toggleTag(row)">
                {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="敏感词规则" name="words">
        <el-form inline @submit.prevent="addWord">
          <el-form-item label="敏感词"><el-input v-model="wordForm.word" /></el-form-item>
          <el-form-item label="级别">
            <el-select v-model="wordForm.severity" style="width: 150px">
              <el-option label="明确违规（阻断）" value="BLOCKED" />
              <el-option label="疑似违规（待审核）" value="SUSPICIOUS" />
            </el-select>
          </el-form-item>
          <el-button type="primary" @click="addWord">新增规则</el-button>
        </el-form>
        <el-table :data="words" empty-text="暂无敏感词规则">
          <el-table-column prop="word" label="敏感词" />
          <el-table-column label="级别" width="220">
            <template #default="{ row }">
              <el-select v-model="row.severity" size="small" @change="updateWord(row)">
                <el-option label="BLOCKED" value="BLOCKED" />
                <el-option label="SUSPICIOUS" value="SUSPICIOUS" />
              </el-select>
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="110" />
          <el-table-column prop="version" label="版本" width="80" />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button
                size="small"
                :type="row.status === 'ACTIVE' ? 'warning' : 'primary'"
                @click="updateWord(row, row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE')"
              >
                {{ row.status === 'ACTIVE' ? '停用' : '启用' }}
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>
  </el-card>
</template>
