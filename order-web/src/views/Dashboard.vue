<template>
  <div class="placeholder-page">
    <div class="placeholder-card">
      <div class="tag">工程底座</div>
      <h2>黔鲜校园 · 前端工作台</h2>
      <p>
        当前版本已落地路由与守卫、Axios 拦截器、整体布局与主题。
        业务页面将按单元陆续接入：鲜品市集、购物车与支付、订单与配送、商户后台与数据看板。
      </p>

      <div class="checklist">
        <div class="check-item" v-for="item in items" :key="item.title">
          <span class="dot" />
          <div>
            <strong>{{ item.title }}</strong>
            <span>{{ item.desc }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
const items = [
  { title: '路由骨架', desc: '主布局挂载、登录态守卫与 403 / 404 兜底' },
  { title: '请求层', desc: '统一 baseURL、Token 注入与响应解包、错误提示' },
  { title: '主题与布局', desc: '侧边栏分组导航、顶栏与内容区的响应式外壳' }
]
</script>

<style scoped>
.placeholder-page {
  padding: 8px 4px;
}

.placeholder-card {
  background: var(--or-surface);
  border: 1px solid var(--or-border);
  border-radius: var(--or-radius-lg);
  padding: 32px;
  box-shadow: var(--or-shadow-xs);
}

.tag {
  display: inline-block;
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 600;
  color: var(--or-emerald);
  background: var(--or-emerald-soft);
}

.placeholder-card h2 {
  margin: 14px 0 10px;
  font-size: 22px;
  color: var(--or-text);
}

.placeholder-card p {
  margin: 0;
  max-width: 760px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--or-text-secondary);
}

.checklist {
  margin-top: 26px;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
  gap: 14px;
}

.check-item {
  display: flex;
  gap: 10px;
  padding: 14px 16px;
  border: 1px solid var(--or-border);
  border-radius: var(--or-radius);
  background: var(--or-surface-subtle);
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--or-emerald);
  margin-top: 7px;
  flex: none;
}

.check-item strong {
  display: block;
  font-size: 14px;
  color: var(--or-text);
}

.check-item span {
  display: block;
  margin-top: 4px;
  font-size: 12.5px;
  line-height: 1.7;
  color: var(--or-text-muted);
}
</style>
