<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useSessionStore } from '../../stores/session'
import WorkspaceSwitcher from './WorkspaceSwitcher.vue'

defineProps<{ title: string }>()
const router = useRouter()
const session = useSessionStore()
const mobileMenuVisible = ref(false)
const isMobile = ref(
  typeof window !== 'undefined'
  && window.matchMedia('(max-width: 768px)').matches,
)
let mobileQuery: MediaQueryList | null = null

function updateMobileMode(event: MediaQueryListEvent) {
  isMobile.value = event.matches
  if (!event.matches) {
    mobileMenuVisible.value = false
  }
}

onMounted(() => {
  mobileQuery = window.matchMedia('(max-width: 768px)')
  isMobile.value = mobileQuery.matches
  mobileQuery.addEventListener('change', updateMobileMode)
})

onBeforeUnmount(() => {
  mobileQuery?.removeEventListener('change', updateMobileMode)
})

async function logout() {
  await session.logout()
  await router.replace('/login')
}
</script>

<template>
  <el-container class="shell" :class="{ mobile: isMobile }">
    <el-aside v-if="!isMobile" width="220px">
      <div class="brand">{{ title }}</div>
      <div v-if="$slots.context" class="context">
        <slot name="context" />
      </div>
      <el-menu router>
        <slot />
      </el-menu>
    </el-aside>
    <el-drawer
      v-model="mobileMenuVisible"
      direction="ltr"
      size="min(300px, 86vw)"
      :with-header="false"
    >
      <div class="brand">{{ title }}</div>
      <div v-if="$slots.context" class="context">
        <slot name="context" />
      </div>
      <el-menu router @select="mobileMenuVisible = false">
        <slot />
      </el-menu>
    </el-drawer>
    <el-container>
      <el-header class="header">
        <div class="header-leading">
          <el-button v-if="isMobile" @click="mobileMenuVisible = true">
            菜单
          </el-button>
          <span v-if="!isMobile">云上东石</span>
        </div>
        <div class="header-actions">
          <WorkspaceSwitcher />
          <el-button link type="primary" @click="logout">退出登录</el-button>
        </div>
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

.header-leading {
  display: flex;
  align-items: center;
}

.context {
  padding: 0 12px 12px;
}

.header {
  justify-content: space-between;
  border-bottom: 1px solid #e4e7ed;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 16px;
}

@media (max-width: 768px) {
  .shell.mobile {
    display: block;
  }

  .header {
    height: auto;
    min-height: 56px;
    padding: 8px 12px;
  }

  .header-actions {
    gap: 8px;
  }
}
</style>
