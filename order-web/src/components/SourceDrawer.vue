<template>
  <el-drawer
    v-model="visible"
    :title="mode === 'preview' ? '产地与质检摘要（下单前预览）' : '农产品跨系统溯源履历'"
    size="540px"
    destroy-on-close
  >
    <div v-loading="loading" class="source-body">
      <!-- 降级提示 -->
      <div v-if="!loading && source && !source.available" class="degrade-box">
        <div class="degrade-title">
          {{ source.errorType === 'NOT_FOUND' ? '未查询到该溯源码档案' : '溯源平台通道暂不可用（已启用容错降级）' }}
        </div>
        <p class="degrade-msg">{{ source.message || '溯源平台暂时无法连接，不影响校园正常下单与履约。' }}</p>
        <el-button size="small" :icon="Refresh" @click="load">重新获取</el-button>
      </div>

      <template v-if="source && source.available">
        <!-- 下单前脱敏说明条 -->
        <div v-if="source.previewOnly || mode === 'preview'" class="preview-banner">
          <el-icon><Lock /></el-icon>
          <span>当前展示产地与质检摘要；支付下单后可在订单详情解锁完整 17 位溯源码及官方档案直通票据。</span>
        </div>

        <!-- 头部产品档案卡 -->
        <div class="source-hero">
          <img v-if="source.coverUrl" :src="source.coverUrl" :alt="source.productName" class="source-cover" />
          <div class="source-info">
            <div class="source-title-row">
              <span class="pname">{{ source.productName }}</span>
              <el-tag :type="source.status === 'RECALLED' ? 'danger' : 'success'" effect="light" round size="small">
                {{ source.statusName || source.currentStageName }}
              </el-tag>
            </div>
            <div class="meta">
              {{ source.categoryName }} · {{ source.spec || '标准规格' }}
            </div>
            <div class="org">{{ source.producerOrg }}</div>
          </div>
        </div>

        <!-- 溯源码 & 跨系统调用元信息 -->
        <div class="code-row">
          <span class="code-lbl">{{ source.previewOnly ? '脱敏溯源码' : '17 位溯源码' }}</span>
          <span class="mono code">{{ source.traceCode }}</span>
          <span class="pill-meta" v-if="source.cached">本地缓存</span>
          <span class="mono cost">{{ source.costMs }}ms</span>
        </div>

        <!-- 跨系统一键跳「黔源溯」官方档案 -->
        <div v-if="!source.previewOnly && mode === 'full'" class="bridge-bar">
          <div>
            <div class="bridge-title">跨系统官方档案直通</div>
            <div class="bridge-sub">自动签发 5 分钟有效 HMAC 购买凭证，免登查看二维码与全链路存证</div>
          </div>
          <el-button type="primary" size="small" :loading="jumping" :icon="TopRight" @click="openOfficialTrace">
            前往黔源溯
          </el-button>
        </div>

        <el-alert
          v-if="source.status === 'RECALLED'"
          type="error"
          show-icon
          :closable="false"
          title="监管召回警示：该批次已被溯源平台召回，请勿食用"
          class="mt-12"
        />

        <!-- 产地基础信息 -->
        <div class="facts-mini mt-12">
          <div class="fact-cell">
            <span>产地基地</span>
            <strong>{{ source.baseName || '—' }}</strong>
          </div>
          <div class="fact-cell">
            <span>生产日期</span>
            <strong class="mono">{{ source.produceDate || '—' }}</strong>
          </div>
          <div class="fact-cell full">
            <span>基地位置</span>
            <strong>{{ source.baseLocation || '—' }}</strong>
          </div>
        </div>

        <!-- 环节时间线 -->
        <div class="section-title">
          {{ source.previewOnly ? '已存证环节概览' : '全链路生产与流通存证' }}（{{ source.records.length }}）
        </div>
        <div class="rec-list">
          <div
            v-for="(r, i) in source.records"
            :key="i"
            class="rec-item"
            :class="{ danger: r.stageType === 'RECALLED' }"
          >
            <div class="rec-dot"></div>
            <div class="rec-card">
              <div class="rec-head">
                <el-tag size="small" :type="r.stageType === 'RECALLED' ? 'danger' : 'success'" effect="plain">
                  {{ r.stageName || r.stageType }}
                </el-tag>
                <span class="rec-title">{{ r.title }}</span>
              </div>
              <div class="rec-meta">
                <span class="mono">{{ r.recordTime }}</span>
                <span v-if="r.operatorName">操作人：{{ r.operatorName }}</span>
                <span v-if="r.location">{{ r.location }}</span>
              </div>
              <p v-if="r.content" class="rec-content">{{ r.content }}</p>
            </div>
          </div>
        </div>

        <!-- 质检报告 -->
        <template v-if="source.inspections && source.inspections.length">
          <div class="section-title">质检结论</div>
          <el-table :data="source.inspections" size="small">
            <el-table-column prop="inspectDate" label="日期" width="102" />
            <el-table-column prop="inspectItem" label="检测项目" min-width="150" show-overflow-tooltip />
            <el-table-column label="结论" width="76">
              <template #default="{ row }">
                <el-tag :type="row.result === 'PASS' ? 'success' : 'danger'" size="small">
                  {{ row.resultName }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </template>

        <!-- 物流信息（完整模式展示） -->
        <template v-if="source.logistics && source.logistics.length">
          <div class="section-title">产地冷链干线物流</div>
          <el-table :data="source.logistics" size="small">
            <el-table-column prop="carrier" label="承运商" width="100" />
            <el-table-column prop="trackingNo" label="运单号" min-width="145">
              <template #default="{ row }"><span class="mono">{{ row.trackingNo }}</span></template>
            </el-table-column>
            <el-table-column prop="statusName" label="状态" width="84" />
          </el-table>
        </template>
      </template>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Refresh, Lock, TopRight } from '@element-plus/icons-vue'
import { querySource, previewSource, issueSourceTicket } from '@/api/source'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  code: { type: String, default: '' },
  /** full: 订单/批次完整溯源；preview: 下单前产地与质检摘要 */
  mode: { type: String, default: 'full' }
})
const emit = defineEmits(['update:modelValue'])

const loading = ref(false)
const jumping = ref(false)
const source = ref(null)

const visible = computed({
  get: () => props.modelValue,
  set: val => emit('update:modelValue', val)
})

watch(
  () => [props.modelValue, props.code, props.mode],
  ([open, code]) => {
    if (open && code) load()
  }
)

const load = async () => {
  if (!props.code) return
  loading.value = true
  try {
    source.value = props.mode === 'preview'
      ? await previewSource(props.code)
      : await querySource(props.code)
  } catch (e) {
    source.value = { available: false, message: '溯源查询失败，请稍后重试', errorType: 'UNAVAILABLE' }
  } finally {
    loading.value = false
  }
}

const openOfficialTrace = async () => {
  if (!props.code) return
  jumping.value = true
  try {
    const res = await issueSourceTicket(props.code)
    if (res && res.traceUrl) {
      window.open(res.traceUrl, '_blank', 'noopener')
    }
  } catch (e) {
    ElMessage.warning('跨站凭证签发失败，请稍后再试')
  } finally {
    jumping.value = false
  }
}
</script>

<style scoped>
.source-body {
  min-height: 240px;
}

.degrade-box {
  padding: 20px;
  border-radius: 12px;
  background: var(--or-amber-soft);
  border: 1px solid #fde68a;
}

.degrade-title {
  font-weight: 700;
  color: #92400e;
  font-size: 14.5px;
}

.degrade-msg {
  margin: 6px 0 14px;
  font-size: 13px;
  color: #78350f;
  line-height: 1.6;
}

.preview-banner {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--or-emerald-soft);
  border: 1px solid #a7f3d0;
  color: #065f46;
  font-size: 12.5px;
  line-height: 1.55;
  margin-bottom: 14px;
}

.source-hero {
  display: flex;
  align-items: center;
  gap: 14px;
}

.source-cover {
  width: 78px;
  height: 62px;
  border-radius: 10px;
  object-fit: cover;
  border: 1px solid var(--or-border);
  flex-shrink: 0;
}

.source-info {
  flex: 1;
  min-width: 0;
}

.source-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.pname {
  font-size: 17px;
  font-weight: 700;
  color: var(--or-text);
}

.meta {
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--or-text-secondary);
}

.org {
  margin-top: 2px;
  font-size: 12px;
  color: var(--or-text-muted);
}

.code-row {
  margin-top: 14px;
  display: flex;
  align-items: center;
  gap: 8px;
  background: var(--or-surface-subtle);
  border: 1px solid var(--or-border);
  border-radius: 10px;
  padding: 9px 12px;
}

.code-lbl {
  font-size: 12px;
  color: var(--or-text-muted);
}

.code {
  font-weight: 700;
  color: var(--or-emerald);
  font-size: 13.5px;
}

.pill-meta {
  font-size: 11px;
  padding: 2px 7px;
  border-radius: 999px;
  background: #e5e7eb;
  color: #374151;
}

.cost {
  margin-left: auto;
  font-size: 11.5px;
  color: var(--or-text-muted);
}

.bridge-bar {
  margin-top: 12px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f0fdf4;
  border: 1px solid #bbf7d0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.bridge-title {
  font-size: 13px;
  font-weight: 700;
  color: #065f46;
}

.bridge-sub {
  font-size: 11.5px;
  color: #047857;
  margin-top: 2px;
  line-height: 1.45;
}

.facts-mini {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.fact-cell {
  padding: 10px 12px;
  border-radius: 9px;
  background: var(--or-surface-subtle);
  border: 1px solid var(--or-border);
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.fact-cell.full {
  grid-column: 1 / -1;
}

.fact-cell span {
  font-size: 11.5px;
  color: var(--or-text-muted);
}

.fact-cell strong {
  font-size: 13px;
  color: var(--or-text);
}

.section-title {
  margin: 20px 0 12px;
  font-size: 14px;
  font-weight: 700;
  color: var(--or-text);
}

.rec-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.rec-item {
  display: flex;
  gap: 10px;
}

.rec-dot {
  width: 9px;
  height: 9px;
  border-radius: 50%;
  background: var(--or-emerald);
  margin-top: 15px;
  flex-shrink: 0;
}

.rec-item.danger .rec-dot {
  background: var(--or-danger);
}

.rec-card {
  flex: 1;
  padding: 11px 13px;
  border-radius: 10px;
  background: var(--or-surface-subtle);
  border: 1px solid var(--or-border);
}

.rec-item.danger .rec-card {
  background: #fef2f2;
  border-color: #fecaca;
}

.rec-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.rec-title {
  font-weight: 600;
  font-size: 13.5px;
  color: var(--or-text);
}

.rec-meta {
  margin-top: 5px;
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  font-size: 11.5px;
  color: var(--or-text-muted);
}

.rec-content {
  margin: 6px 0 0;
  font-size: 12.5px;
  line-height: 1.65;
  color: var(--or-text-secondary);
}
</style>
