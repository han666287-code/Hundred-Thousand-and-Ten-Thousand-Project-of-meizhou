<script setup lang="ts">
import ManagementShell from './ManagementShell.vue'
import { hasPermission } from '../../services/permissions'
import { useSessionStore } from '../../stores/session'

const session = useSessionStore()
</script>

<template>
  <ManagementShell title="广汽管理工作台">
    <el-menu-item index="/gac">工作台</el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'automobile:read')"
      index="/gac/automobile"
    >
      车型与线索
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'analytics:automobile:read')"
      index="/gac/analytics"
    >
      广汽统计
    </el-menu-item>
    <el-menu-item index="/gac/points-boundary">
      积分（未开放）
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'announcement:read')"
      index="/gac/announcements"
    >
      广汽公告
    </el-menu-item>
  </ManagementShell>
</template>
