<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useSessionStore } from '../../stores/session'

const route = useRoute()
const router = useRouter()
const session = useSessionStore()

const currentPath = computed(() => {
  const matched = session.workspaces.find(
    (workspace) =>
      route.path === workspace.path
      || route.path.startsWith(`${workspace.path}/`),
  )
  return matched?.path ?? session.defaultWorkspacePath
})

async function switchWorkspace(path: string) {
  if (path !== route.path) {
    await router.push(path)
  }
}
</script>

<template>
  <el-select
    v-if="session.workspaces.length > 1"
    :model-value="currentPath"
    class="workspace-select"
    aria-label="切换管理工作台"
    @update:model-value="switchWorkspace"
  >
    <el-option
      v-for="workspace in session.workspaces"
      :key="workspace.path"
      :label="workspace.label"
      :value="workspace.path"
    />
  </el-select>
  <el-tag v-else-if="session.workspaces.length === 1" effect="plain">
    {{ session.workspaces[0].label }}
  </el-tag>
</template>

<style scoped>
.workspace-select {
  width: 180px;
}

@media (max-width: 640px) {
  .workspace-select {
    width: 138px;
  }
}
</style>
