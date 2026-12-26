<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { apiErrorMessage } from '../services/api-error'
import { useSessionStore } from '../stores/session'

const router = useRouter()
const session = useSessionStore()
const form = reactive({ username: '', password: '' })
const loading = ref(false)
const errorMessage = ref('')

onMounted(async () => {
  if (!session.authenticated) return
  try {
    if (!session.permissions.length) {
      await session.loadPermissions()
    }
    if (session.defaultWorkspacePath === '/login') {
      session.clear()
      errorMessage.value = '当前账号未配置可访问工作台，请联系平台管理员'
      return
    }
    await router.replace(session.defaultWorkspacePath)
  } catch {
    session.clear()
  }
})

async function submit() {
  loading.value = true
  errorMessage.value = ''
  try {
    await session.login(form.username, form.password)
    if (session.defaultWorkspacePath === '/login') {
      session.clear()
      errorMessage.value = '当前账号未配置可访问工作台，请联系平台管理员'
      return
    }
    await router.replace(session.defaultWorkspacePath)
  } catch (error) {
    session.clear()
    errorMessage.value = apiErrorMessage(
      error,
      '用户名、密码或网络连接存在问题',
    )
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="login-page">
    <el-card class="login-card">
      <template #header>云上东石管理后台</template>
      <el-form label-position="top" @submit.prevent="submit">
        <el-form-item label="用户名">
          <el-input v-model="form.username" autocomplete="username" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="form.password" type="password" show-password autocomplete="current-password" />
        </el-form-item>
        <el-alert v-if="errorMessage" :title="errorMessage" type="error" :closable="false" />
        <el-button class="login-button" type="primary" :loading="loading" native-type="submit">
          登录
        </el-button>
      </el-form>
    </el-card>
  </main>
</template>

<style scoped>
.login-page {
  display: grid;
  min-height: 100vh;
  place-items: center;
}

.login-card {
  width: min(420px, calc(100vw - 32px));
}

.login-button {
  width: 100%;
  margin-top: 16px;
}
</style>
