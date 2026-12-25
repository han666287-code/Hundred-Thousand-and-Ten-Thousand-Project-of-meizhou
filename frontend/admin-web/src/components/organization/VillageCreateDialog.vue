<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { reactive, ref, watch } from 'vue'
import {
  createVillage,
  type VillageRecord,
} from '../../services/administration-api'

const props = defineProps<{
  modelValue: boolean
  organizationId: number | null
}>()

const emit = defineEmits<{
  'update:modelValue': [value: boolean]
  created: [village: VillageRecord]
}>()

const creating = ref(false)
const form = reactive({
  villageCode: '',
  villageName: '',
  province: '',
  city: '',
  district: '',
  town: '',
})

watch(
  () => props.modelValue,
  (visible) => {
    if (visible) {
      form.villageCode = ''
      form.villageName = ''
      form.province = ''
      form.city = ''
      form.district = ''
      form.town = ''
    }
  },
)

async function submit() {
  if (!props.organizationId) {
    ElMessage.error('请先选择所属组织')
    return
  }
  if (!form.villageCode.trim() || !form.villageName.trim()) {
    ElMessage.warning('请填写村庄编码和名称')
    return
  }
  creating.value = true
  try {
    const village = await createVillage({
      villageCode: form.villageCode.trim(),
      villageName: form.villageName.trim(),
      organizationId: props.organizationId,
      province: form.province.trim() || null,
      city: form.city.trim() || null,
      district: form.district.trim() || null,
      town: form.town.trim() || null,
    })
    emit('created', village)
    emit('update:modelValue', false)
    ElMessage.success('村庄已创建')
  } catch {
    ElMessage.error('村庄创建失败，请检查编码是否重复或权限是否有效')
  } finally {
    creating.value = false
  }
}
</script>

<template>
  <el-dialog
    :model-value="modelValue"
    title="新建村庄"
    width="min(680px, calc(100vw - 32px))"
    destroy-on-close
    @update:model-value="emit('update:modelValue', $event)"
  >
    <el-form label-position="top">
      <div class="form-grid">
        <el-form-item label="村庄编码" required>
          <el-input v-model="form.villageCode" maxlength="64" />
        </el-form-item>
        <el-form-item label="村庄名称" required>
          <el-input v-model="form.villageName" maxlength="100" />
        </el-form-item>
        <el-form-item label="省份">
          <el-input v-model="form.province" maxlength="50" />
        </el-form-item>
        <el-form-item label="城市">
          <el-input v-model="form.city" maxlength="50" />
        </el-form-item>
        <el-form-item label="区县">
          <el-input v-model="form.district" maxlength="50" />
        </el-form-item>
        <el-form-item label="乡镇">
          <el-input v-model="form.town" maxlength="100" />
        </el-form-item>
      </div>
    </el-form>
    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="creating" @click="submit">
        创建村庄
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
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
