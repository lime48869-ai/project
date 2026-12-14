<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>消息通知</h2>
        <div class="subtitle">订单、缺货、配送等站内消息</div>
      </div>
      <div class="flex gap-8">
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
        <el-button :disabled="!unread" @click="readAll">全部已读</el-button>
      </div>
    </div>

    <div class="card" v-loading="loading">
      <div v-if="list.length" class="notice-list">
        <div v-for="n in list" :key="n.id" class="notice-item" :class="{ unread: n.isRead === 0 }" @click="read(n)">
          <div class="dot" v-if="n.isRead === 0"></div>
          <div class="body">
            <div class="title-row">
              <span class="title">{{ n.title }}</span>
              <el-tag size="small" effect="plain" type="info">{{ bizLabel(n.bizType) }}</el-tag>
              <span class="muted time">{{ n.createdAt }}</span>
            </div>
            <p class="content">{{ n.content }}</p>
          </div>
          <el-button v-if="n.bizId" link type="primary" @click.stop="$router.push(`/orders/${n.bizId}`)">查看</el-button>
        </div>
      </div>
      <div v-else class="empty-block">暂无通知</div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { listNotifications, markRead, markAllRead } from '@/api/notification'
import { useAppStore } from '@/stores/app'

const appStore = useAppStore()
const loading = ref(false)
const list = ref([])
const unread = ref(0)

const bizLabel = t => ({ ORDER: '订单', STOCK: '库存', DELIVERY: '配送', SYSTEM: '系统' }[t] || '系统')

const load = async () => {
  loading.value = true
  try {
    list.value = await listNotifications()
    unread.value = list.value.filter(n => n.isRead === 0).length
    appStore.refreshUnread()
  } finally {
    loading.value = false
  }
}

const read = async n => {
  if (n.isRead === 0) {
    await markRead(n.id)
    n.isRead = 1
    unread.value = list.value.filter(x => x.isRead === 0).length
    appStore.refreshUnread()
  }
}

const readAll = async () => {
  await markAllRead()
  list.value.forEach(n => (n.isRead = 1))
  unread.value = 0
  appStore.refreshUnread()
}

onMounted(load)
</script>

<style scoped>
.notice-list { display: flex; flex-direction: column; }
.notice-item {
  display: flex; align-items: flex-start; gap: 12px;
  padding: 14px 6px; border-bottom: 1px solid var(--oc-border); cursor: pointer;
}
.notice-item:hover { background: #f8fbfb; }
.notice-item.unread .title { font-weight: 700; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: #ef4444; margin-top: 8px; flex-shrink: 0; }
.body { flex: 1; }
.title-row { display: flex; align-items: center; gap: 10px; }
.title { font-size: 14px; }
.time { margin-left: auto; font-size: 12px; }
.content { margin: 6px 0 0; font-size: 13px; color: var(--oc-text-secondary); line-height: 1.6; }
</style>
