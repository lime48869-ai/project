<template>
  <div class="order-timeline">
    <el-timeline v-if="logs && logs.length">
      <el-timeline-item
        v-for="(log, index) in logs"
        :key="log.id || index"
        :timestamp="log.createdAt"
        placement="top"
        :type="dotType(log)"
        :hollow="index !== logs.length - 1"
      >
        <div class="log-head">
          <span class="action">{{ log.actionName || actionLabel(log.action) }}</span>
          <span class="transition">
            {{ log.fromStatusName || '—' }} → {{ log.toStatusName }}
          </span>
        </div>
        <div class="log-meta">
          <span v-if="log.operatorName">操作人：{{ log.operatorName }}</span>
          <span v-if="log.remark">{{ log.remark }}</span>
        </div>
      </el-timeline-item>
    </el-timeline>
    <div v-else class="empty-block">暂无状态记录</div>
  </div>
</template>

<script setup>
import { actionLabel } from '@/utils/format'

defineProps({
  logs: { type: Array, default: () => [] }
})

const dotType = log => {
  if (['CANCEL', 'REJECT', 'REFUND'].includes(log.action)) return 'danger'
  if (log.action === 'SIGN') return 'success'
  if (log.action === 'PAY') return 'warning'
  return 'primary'
}
</script>

<style scoped>
.log-head {
  display: flex;
  align-items: center;
  gap: 10px;
  font-weight: 600;
}

.transition {
  font-size: 12px;
  font-weight: 400;
  color: var(--oc-text-secondary);
}

.log-meta {
  margin-top: 4px;
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--oc-text-secondary);
}
</style>
