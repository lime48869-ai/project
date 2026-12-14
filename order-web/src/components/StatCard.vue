<template>
  <div class="stat-card" :class="{ accent }">
    <div class="stat-top">
      <span class="label">{{ label }}</span>
      <span v-if="icon" class="icon-box">
        <el-icon><component :is="icon" /></el-icon>
      </span>
    </div>
    <div class="value num">
      {{ value }}<span v-if="unit" class="unit">{{ unit }}</span>
    </div>
    <div class="extra">
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({
  label: { type: String, default: '' },
  value: { type: [String, Number], default: 0 },
  unit: { type: String, default: '' },
  icon: { type: String, default: '' },
  accent: { type: Boolean, default: false }
})
</script>

<style scoped>
.stat-card {
  background: var(--or-surface);
  border: 1px solid var(--or-border);
  border-radius: var(--or-radius);
  padding: 18px 20px;
  box-shadow: var(--or-shadow-xs);
  transition: border-color 0.16s ease, box-shadow 0.16s ease;
}

.stat-card:hover {
  border-color: var(--or-border-strong);
  box-shadow: var(--or-shadow-sm);
}

.stat-card.accent {
  background: #047857;
  border-color: #047857;
  color: #ffffff;
}

.stat-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.label {
  font-size: 13px;
  font-weight: 500;
  color: var(--or-text-secondary);
}

.accent .label {
  color: rgba(236, 253, 245, 0.85);
}

.icon-box {
  width: 34px;
  height: 34px;
  border-radius: 9px;
  background: var(--or-emerald-soft);
  color: var(--or-emerald);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 17px;
}

.accent .icon-box {
  background: rgba(255, 255, 255, 0.16);
  color: #ffffff;
}

.value {
  margin-top: 12px;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.1;
  letter-spacing: -0.02em;
  color: var(--or-text);
}

.accent .value {
  color: #ffffff;
}

.unit {
  font-size: 13px;
  font-weight: 400;
  margin-left: 4px;
  color: var(--or-text-muted);
}

.accent .unit {
  color: rgba(236, 253, 245, 0.8);
}

.extra {
  margin-top: 8px;
  font-size: 12px;
  color: var(--or-text-muted);
}

.accent .extra {
  color: rgba(236, 253, 245, 0.82);
}
</style>
