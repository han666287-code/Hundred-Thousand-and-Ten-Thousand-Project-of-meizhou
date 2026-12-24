<script setup lang="ts">
defineProps<{ title: string }>()
</script>

<template>
  <el-card>
    <template #header>{{ title }}</template>
    P2 权限与工作台基础已就绪，业务页面将在后续阶段提供。
  </el-card>
</template>
