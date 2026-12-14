<template>
  <div class="filter-bar">
    <slot />
    <el-button type="primary" :icon="Search" @click="$emit('search')">查询</el-button>
    <el-button :icon="Refresh" @click="$emit('reset')">重置</el-button>
    <div class="filter-extra">
      <slot name="extra" />
    </div>
  </div>
</template>

<script setup>
import { Search, Refresh } from '@element-plus/icons-vue'
defineEmits(['search', 'reset'])
</script>

<style scoped>
.filter-extra {
  margin-left: auto;
}
</style>
