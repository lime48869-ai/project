<template>
  <div class="status-page">
    <div class="code">403</div>
    <h2>无权限访问</h2>
    <p>当前角色（{{ userStore.roleName || '未登录' }}）没有访问该页面的权限。</p>
    <el-button type="primary" @click="$router.replace('/dashboard')">返回首页</el-button>
  </div>
</template>

<script setup>
import { useUserStore } from '@/stores/user'
const userStore = useUserStore()
</script>

<style scoped>
.status-page {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  background: var(--oc-bg);
  text-align: center;
  padding: 24px;
}
.code { font-size: 90px; font-weight: 800; color: var(--oc-primary); opacity: 0.18; line-height: 1; }
h2 { margin: 0; }
p { color: var(--oc-text-secondary); font-size: 14px; }
</style>
