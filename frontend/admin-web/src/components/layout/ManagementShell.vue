<script setup lang="ts">
import { useRouter } from 'vue-router'
import { useSessionStore } from '../../stores/session'

defineProps<{ title: string }>()
const router = useRouter()
const session = useSessionStore()

async function logout() {
  await session.logout()
  await router.replace('/login')
}
</script>

<template>
  <el-container class="shell">
    <el-aside width="220px">
      <div class="brand">{{ title }}</div>
      <el-menu router>
        <slot />
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <span>云上东石</span>
        <el-button link type="primary" @click="logout">退出登录</el-button>
      </el-header>
      <el-main><RouterView /></el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.shell {
  min-height: 100vh;
}

.brand,
.header {
  display: flex;
  align-items: center;
  padding: 0 20px;
}

.brand {
  height: 60px;
  font-weight: 600;
}

.header {
  justify-content: space-between;
  border-bottom: 1px solid #e4e7ed;
}
</style>
