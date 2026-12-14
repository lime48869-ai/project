<template>
  <span class="status-pill" :class="`tone-${meta.type || 'info'}`">
    <span class="dot"></span>
    <span>{{ meta.label }}</span>
  </span>
</template>

<script setup>
import { computed } from 'vue'
import { ORDER_STATUS, TASK_STATUS, BATCH_STATUS } from '@/utils/format'

const props = defineProps({
  status: { type: String, default: '' },
  kind: { type: String, default: 'order' }
})

const MAPS = { order: ORDER_STATUS, task: TASK_STATUS, batch: BATCH_STATUS }

const meta = computed(() => {
  const map = MAPS[props.kind] || ORDER_STATUS
  return map[props.status] || { label: props.status || '—', type: 'info' }
})
</script>

<style scoped>
.status-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 500;
  line-height: 1.4;
  white-space: nowrap;
  border: 1px solid transparent;
}

.dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
}

.tone-success { background: #ecfdf5; color: #047857; border-color: #a7f3d0; }
.tone-success .dot { background: #10b981; }

.tone-primary { background: #eff6ff; color: #1d4ed8; border-color: #bfdbfe; }
.tone-primary .dot { background: #3b82f6; }

.tone-warning { background: #fffbeb; color: #b45309; border-color: #fde68a; }
.tone-warning .dot { background: #f59e0b; }

.tone-danger { background: #fef2f2; color: #dc2626; border-color: #fecaca; }
.tone-danger .dot { background: #ef4444; }

.tone-info { background: #f3f4f6; color: #4b5563; border-color: #e5e7eb; }
.tone-info .dot { background: #9ca3af; }
</style>
