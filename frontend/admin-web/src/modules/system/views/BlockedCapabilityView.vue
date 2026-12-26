<script setup lang="ts">
defineProps<{
  title: string
  gapCode: string
  status: string
  detail: string
}>()
</script>

<template>
  <el-card>
    <el-result
      icon="info"
      :title="`${title}尚未开放`"
      :sub-title="`${gapCode} · ${status}`"
    >
      <template #extra>
        <el-alert
          :title="detail"
          type="warning"
          :closable="false"
          show-icon
        />
      </template>
    </el-result>
  </el-card>
</template>
