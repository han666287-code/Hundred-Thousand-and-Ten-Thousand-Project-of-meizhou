<script setup lang="ts">
import ManagementShell from './ManagementShell.vue'
</script>

<template>
  <ManagementShell title="村级管理工作台">
    <el-menu-item index="/village">工作台</el-menu-item>
    <el-menu-item index="/village/products">商品管理</el-menu-item>
    <el-menu-item index="/village/reviews">评价管理</el-menu-item>
    <el-menu-item index="/village/inventory">库存管理</el-menu-item>
    <el-menu-item index="/village/orders">订单管理</el-menu-item>
    <el-menu-item index="/village/logistics">物流管理</el-menu-item>
    <el-menu-item index="/village/aftersales">售后管理</el-menu-item>
  </ManagementShell>
</template>


