<script setup lang="ts">
import ManagementShell from './ManagementShell.vue'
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
  </ManagementShell>
</template>



