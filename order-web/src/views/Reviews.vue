<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>我的评价</h2>
        <div class="subtitle">签收后可对订单商品评分，评价会展示在商品详情页</div>
      </div>
      <el-button type="primary" plain @click="$router.push('/orders')">去评价订单</el-button>
    </div>

    <div class="card" v-loading="loading">
      <div v-if="list.length" class="review-list">
        <div v-for="r in list" :key="r.id" class="review-item">
          <div class="head">
            <span class="product">{{ r.productName }}</span>
            <el-rate :model-value="r.score" disabled size="small" />
            <el-tag v-if="r.anonymous === 1" size="small" type="info">匿名</el-tag>
            <span class="muted">{{ r.anonymous === 1 ? '匿名用户' : r.studentName }}</span>
            <span class="muted">{{ r.createdAt }}</span>
          </div>
          <p class="content">{{ r.content || '未填写评价内容' }}</p>
          <div class="muted">订单：{{ r.orderNo }}</div>
        </div>
      </div>
      <div v-else class="empty-block">还没有评价，签收订单后可以评价</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { myReviews } from '@/api/review'

const loading = ref(false)
const list = ref([])

onMounted(async () => {
  loading.value = true
  try {
    list.value = await myReviews()
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.review-list { display: flex; flex-direction: column; gap: 16px; }
.review-item { border-bottom: 1px dashed var(--oc-border); padding-bottom: 14px; }
.head { display: flex; align-items: center; gap: 12px; }
.product { font-weight: 600; }
.content { margin: 8px 0; font-size: 13px; line-height: 1.7; color: #3f5257; }
</style>
