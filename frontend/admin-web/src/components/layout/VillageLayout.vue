<script setup lang="ts">
import ManagementShell from './ManagementShell.vue'
import { hasAnyPermission, hasPermission } from '../../services/permissions'
import { useSessionStore } from '../../stores/session'

const session = useSessionStore()
</script>

<template>
  <ManagementShell title="村级管理工作台">
    <template #context>
      <el-select
        v-if="session.accessibleVillages.length"
        :model-value="session.activeVillageId"
        class="village-select"
        aria-label="切换当前村庄"
        @update:model-value="session.setActiveVillageId"
      >
        <el-option
          v-for="village in session.accessibleVillages"
          :key="village.id"
          :label="village.villageName"
          :value="village.id"
        />
      </el-select>
    </template>
    <el-menu-item index="/village">工作台</el-menu-item>
    <el-menu-item index="/village/products">商品管理</el-menu-item>
    <el-menu-item index="/village/reviews">评价管理</el-menu-item>
    <el-menu-item index="/village/inventory">库存管理</el-menu-item>
    <el-menu-item index="/village/orders">订单管理</el-menu-item>
    <el-menu-item index="/village/logistics">物流管理</el-menu-item>
    <el-menu-item index="/village/aftersales">售后管理</el-menu-item>
    <el-menu-item
      v-if="hasAnyPermission(session.permissions, [
        'finance:commission:read',
        'finance:report:read',
      ])"
      index="/village/finance"
    >
      财务与佣金
    </el-menu-item>
    <el-menu-item
      v-if="hasAnyPermission(session.permissions, [
        'village:operations:read',
        'village:supervision:read',
      ])"
      index="/village/operations"
    >
      经营看板
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'tourism:read')"
      index="/village/tourism"
    >
      本村文旅
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'analytics:read')"
      index="/village/analytics"
    >
      本村统计
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'share:read')"
      index="/village/shares"
    >
      分享与归因
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'announcement:read')"
      index="/village/announcements"
    >
      消息与公告
    </el-menu-item>
  </ManagementShell>
</template>

<style scoped>
.village-select {
  width: 100%;
}
</style>


