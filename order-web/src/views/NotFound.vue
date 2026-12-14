<template>
  <div class="status-page">
    <div class="code">404</div>
    <h2>页面不存在</h2>
    <p>你访问的页面可能已被移除或地址输入有误。</p>
    <el-button type="primary" @click="$router.replace('/dashboard')">返回首页</el-button>
  </div>
</template>

<script setup>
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
p { color: var(--oc-text-secondary); font-size: 14px; margin-bottom: 10px; }
</style>
