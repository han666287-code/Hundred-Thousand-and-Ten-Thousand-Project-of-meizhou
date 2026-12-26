<script setup lang="ts">
import ManagementShell from './ManagementShell.vue'
import { hasAnyPermission, hasPermission } from '../../services/permissions'
import { useSessionStore } from '../../stores/session'

const session = useSessionStore()
</script>

<template>
  <ManagementShell title="平台管理工作台">
    <el-menu-item index="/platform">工作台</el-menu-item>
    <el-menu-item index="/platform/organizations">组织与村庄</el-menu-item>
    <el-menu-item index="/platform/products">商品监管</el-menu-item>
    <el-menu-item index="/platform/product-reviews">商品审核</el-menu-item>
    <el-menu-item index="/platform/dictionaries">商品字典</el-menu-item>
    <el-menu-item index="/platform/reviews">评价管理</el-menu-item>
    <el-menu-item index="/platform/inventory">库存管理</el-menu-item>
    <el-menu-item index="/platform/orders">订单查询</el-menu-item>
    <el-menu-item index="/platform/logistics">物流管理</el-menu-item>
    <el-menu-item index="/platform/aftersales">售后管理</el-menu-item>
    <el-menu-item index="/platform/payments">支付配置</el-menu-item>
    <el-menu-item index="/platform/freight">运费规则</el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'config:read')"
      index="/platform/config-boundaries"
    >
      配置边界
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'government:read')"
      index="/platform/government-columns"
    >
      政务栏目
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'automobile:read')"
      index="/platform/automobile"
    >
      广汽业务监督
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'tourism:read')"
      index="/platform/tourism-content"
    >
      文旅内容监督
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'tourism:read')"
      index="/platform/tourism-collection-boundary"
    >
      文旅采集（未开放）
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'analytics:read')"
      index="/platform/analytics"
    >
      统计与口径
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'share:read')"
      index="/platform/shares"
    >
      分享与归因
    </el-menu-item>
    <el-menu-item
      v-if="hasPermission(session.permissions, 'announcement:read')"
      index="/platform/announcements"
    >
      消息与公告
    </el-menu-item>
    <el-menu-item
      v-if="hasAnyPermission(session.permissions, [
        'teacher:wallet:read',
        'teacher:wallet:report:read',
        'teacher:wallet:issue:request',
        'teacher:wallet:migrate',
        'teacher:wallet:correct:request',
      ])"
      index="/platform/teacher-wallets"
    >
      教师虚拟币
    </el-menu-item>
    <el-menu-item
      v-if="hasAnyPermission(session.permissions, [
        'finance:commission:read',
        'finance:report:read',
      ])"
      index="/platform/finance"
    >
      财务与佣金
    </el-menu-item>
    <el-menu-item
      v-if="hasAnyPermission(session.permissions, [
        'payment:reconciliation:read',
        'finance:commission:read',
      ])"
      index="/platform/reconciliation"
    >
      支付退款对账
    </el-menu-item>
    <el-menu-item
      v-if="hasAnyPermission(session.permissions, [
        'village:operations:read',
        'village:supervision:read',
      ])"
      index="/platform/operations"
    >
      村级经营监督
    </el-menu-item>
  </ManagementShell>
</template>



