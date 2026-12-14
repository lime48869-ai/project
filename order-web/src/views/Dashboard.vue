<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>{{ pageTitle }}</h2>
        <div class="subtitle">{{ greeting }}，{{ userStore.displayName }}（{{ userStore.roleName }}）</div>
      </div>
      <div class="flex gap-8">
        <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
        <el-button v-if="userStore.isStudent" type="primary" :icon="Goods" @click="$router.push('/products')">
          逛鲜品市集
        </el-button>
        <el-button v-else-if="userStore.isMerchant" type="primary" :icon="Plus" @click="$router.push('/products/edit')">
          新增商品
        </el-button>
        <el-button v-else-if="userStore.isRider" type="primary" :icon="Van" @click="$router.push('/delivery')">
          进入抢单池
        </el-button>
      </div>
    </div>

    <!-- 学生视图 -->
    <template v-if="userStore.isStudent">
      <div class="stat-grid">
        <StatCard label="累计订单" :value="myStats.total" unit="单" icon="Tickets" accent>
          <span>每单均附带 17 位溯源码快照</span>
        </StatCard>
        <StatCard label="待支付" :value="myStats.created" unit="单" icon="Wallet">
          <span>30 分钟内完成支付锁库存</span>
        </StatCard>
        <StatCard label="校园配送中" :value="myStats.delivering" unit="单" icon="Van">
          <span>骑手正在送往宿舍楼</span>
        </StatCard>
        <StatCard label="已签收" :value="myStats.signed" unit="单" icon="CircleCheck">
          <span>可实名或匿名评价晒单</span>
        </StatCard>
      </div>

      <div class="card mt-16">
        <div class="flex-between mb-12">
          <div class="card-title" style="margin: 0">最近订单</div>
          <el-button text type="primary" @click="$router.push('/orders')">查看全部订单</el-button>
        </div>
        <el-table :data="recentOrders" size="default" @row-click="row => $router.push(`/orders/${row.id}`)">
          <el-table-column prop="orderNo" label="订单号" width="205">
            <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column prop="merchantName" label="直供商户" min-width="160" />
          <el-table-column prop="itemCount" label="件数" width="80" align="center" />
          <el-table-column prop="totalAmount" label="金额" width="110">
            <template #default="{ row }"><b class="num">{{ money(row.totalAmount) }}</b></template>
          </el-table-column>
          <el-table-column label="状态" width="110">
            <template #default="{ row }"><StatusTag :status="row.status" /></template>
          </el-table-column>
          <el-table-column prop="createdAt" label="下单时间" width="170" />
          <template #empty><div class="empty-block">还没有订单，去鲜品市集挑选贵州山货吧</div></template>
        </el-table>
      </div>
    </template>

    <!-- 配送员视图 -->
    <template v-else-if="userStore.isRider">
      <div class="stat-grid">
        <StatCard label="待抢单任务池" :value="pool.length" unit="单" icon="Bell" accent>
          <span>接单前隐私脱敏，先到先得</span>
        </StatCard>
        <StatCard label="我正在配送" :value="mine.filter(t => t.status === 'CLAIMED').length" unit="单" icon="Van">
          <span>送达后可确认签收或登记拒收</span>
        </StatCard>
        <StatCard label="累计已送达" :value="mine.filter(t => t.status === 'DELIVERED').length" unit="单" icon="CircleCheck">
          <span>历史履约完成数</span>
        </StatCard>
      </div>

      <div class="card mt-16">
        <div class="flex-between mb-12">
          <div class="card-title" style="margin: 0">最新待接单任务</div>
          <el-button text type="primary" @click="$router.push('/delivery')">前往配送工作台</el-button>
        </div>
        <el-table :data="pool.slice(0, 6)" size="default">
          <el-table-column prop="orderNo" label="订单号" width="205">
            <template #default="{ row }"><span class="mono">{{ row.orderNo }}</span></template>
          </el-table-column>
          <el-table-column prop="merchantName" label="取货商户" min-width="150" />
          <el-table-column prop="receiverAddress" label="送达校区（接单后看完整地址）" min-width="230" show-overflow-tooltip />
          <el-table-column prop="totalAmount" label="金额" width="100">
            <template #default="{ row }"><span class="num">{{ money(row.totalAmount) }}</span></template>
          </el-table-column>
          <el-table-column label="状态" width="105">
            <template #default="{ row }"><StatusTag kind="task" :status="row.status" /></template>
          </el-table-column>
          <template #empty><div class="empty-block">当前任务池已清空</div></template>
        </el-table>
      </div>
    </template>

    <!-- 管理员 / 商户视图（带 ECharts 交互图表） -->
    <template v-else>
      <div class="stat-grid" v-loading="loading">
        <StatCard :label="userStore.isMerchant ? '本店订单数' : '全平台订单'" :value="stats.totalOrders" unit="单" icon="Tickets" accent>
          <span>今日新增 {{ stats.todayOrders }} 单</span>
        </StatCard>
        <StatCard label="待备货处理" :value="stats.pendingStockOrders" unit="单" icon="Box">
          <span>已支付待选择配送方式</span>
        </StatCard>
        <StatCard label="配送履约中" :value="stats.deliveringOrders" unit="单" icon="Van">
          <span>平台骑手与自配进行中</span>
        </StatCard>
        <StatCard label="履约完成率" :value="stats.completionRate" unit="%" icon="TrendCharts">
          <span>平均履约 {{ stats.avgFulfillMinutes }} 分钟</span>
        </StatCard>
        <StatCard :label="userStore.isMerchant ? '本店销售额' : '平台销售额'" :value="money(stats.totalSales)" icon="Money">
          <span>今日成交 {{ money(stats.todaySales) }}</span>
        </StatCard>
      </div>

      <div class="dash-grid mt-16">
        <div class="card">
          <div class="section-head">
            <div>
              <div class="card-title" style="margin: 0">订单状态分布</div>
              <div class="muted" style="font-size: 12px">8 种状态机节点占比实时汇总</div>
            </div>
            <span class="badge-pill">状态机</span>
          </div>
          <EChartBox :option="statusChartOption" height="270px" />
        </div>

        <div class="card">
          <div class="section-head">
            <div>
              <div class="card-title" style="margin: 0">近 7 日订单与成交额趋势</div>
              <div class="muted" style="font-size: 12px">连续 7 个自然日自动补齐，支持悬停查看明细</div>
            </div>
            <span class="badge-pill orange">实时趋势</span>
          </div>
          <EChartBox :option="trendChartOption" height="270px" />
        </div>
      </div>

      <div class="dash-grid mt-16">
        <div class="card">
          <div class="card-title">热销贵州农产品 Top 5</div>
          <div class="top-list">
            <div v-for="(item, i) in stats.salesTop" :key="item.code" class="top-item">
              <span class="rank" :class="{ first: i === 0, second: i === 1, third: i === 2 }">{{ i + 1 }}</span>
              <div class="top-info">
                <div class="top-name-row">
                  <span class="top-name">{{ item.name }}</span>
                  <span class="top-amount num">{{ money(item.amount) }}</span>
                </div>
                <div class="top-bar-track">
                  <div class="top-bar-fill" :style="{ width: topBarWidth(item.count) }"></div>
                </div>
              </div>
              <span class="top-count num">{{ item.count }} 件</span>
            </div>
            <div v-if="!stats.salesTop.length" class="empty-block">暂无销量数据</div>
          </div>
        </div>

        <div class="card">
          <div class="card-title">高频业务入口</div>
          <div class="quick-grid">
            <button type="button" class="quick-tile" @click="$router.push('/orders')">
              <el-icon><Tickets /></el-icon>
              <span>{{ userStore.isMerchant ? '店铺订单处理' : '全平台订单监管' }}</span>
            </button>
            <button type="button" class="quick-tile" @click="$router.push('/batches')">
              <el-icon><Files /></el-icon>
              <span>溯源批次与召回对账</span>
            </button>
            <button type="button" class="quick-tile" @click="$router.push('/products')">
              <el-icon><Goods /></el-icon>
              <span>{{ userStore.isMerchant ? '维护本店商品' : '商品总览' }}</span>
            </button>
            <button type="button" class="quick-tile" @click="$router.push('/payments')">
              <el-icon><Money /></el-icon>
              <span>支付与退款流水</span>
            </button>
            <button v-if="userStore.isAdmin" type="button" class="quick-tile" @click="$router.push('/users')">
              <el-icon><User /></el-icon>
              <span>用户与角色管理</span>
            </button>
            <button v-if="userStore.isAdmin" type="button" class="quick-tile" @click="$router.push('/categories')">
              <el-icon><Grid /></el-icon>
              <span>农产品品类树</span>
            </button>
          </div>
        </div>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { Refresh, Goods, Plus, Tickets, Files, Money, User, Grid, Van } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { getStats } from '@/api/stats'
import { pageOrders } from '@/api/order'
import { listTasks, myTasks } from '@/api/delivery'
import { money } from '@/utils/format'
import StatCard from '@/components/StatCard.vue'
import StatusTag from '@/components/StatusTag.vue'
import EChartBox from '@/components/EChartBox.vue'

const userStore = useUserStore()
const loading = ref(false)

const stats = reactive({
  totalOrders: 0, todayOrders: 0, pendingStockOrders: 0, deliveringOrders: 0,
  completionRate: 0, totalSales: 0, todaySales: 0, avgFulfillMinutes: 0,
  statusStats: [], salesTop: [], trend: []
})

const recentOrders = ref([])
const myStats = reactive({ total: 0, created: 0, delivering: 0, signed: 0 })
const pool = ref([])
const mine = ref([])

const pageTitle = computed(() => {
  if (userStore.isStudent) return '我的校园生鲜'
  if (userStore.isRider) return '骑手配送概览'
  if (userStore.isMerchant) return '店铺经营看板'
  return '平台运营看板'
})

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 11) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const maxTopCount = computed(() => Math.max(1, ...stats.salesTop.map(i => Number(i.count || 0))))
const topBarWidth = c => `${Math.max(10, (Number(c || 0) / maxTopCount.value) * 100)}%`

const STATUS_COLORS = {
  CREATED: '#f59e0b',
  PAID: '#0ea5e9',
  STOCKED: '#6366f1',
  DELIVERING: '#2563eb',
  SIGNED: '#047857',
  CANCELLED: '#9ca3af',
  REJECTED: '#f97316',
  REFUNDED: '#dc2626'
}

const statusChartOption = computed(() => ({
  tooltip: {
    trigger: 'item',
    backgroundColor: '#111827',
    borderWidth: 0,
    textStyle: { color: '#fff', fontSize: 12 },
    formatter: '{b}：{c} 单 ({d}%)'
  },
  legend: {
    orient: 'vertical',
    right: 10,
    top: 'center',
    itemWidth: 10,
    itemHeight: 10,
    textStyle: { color: '#4b5563', fontSize: 12 }
  },
  series: [
    {
      name: '订单状态',
      type: 'pie',
      radius: ['52%', '76%'],
      center: ['36%', '50%'],
      avoidLabelOverlap: true,
      itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
      label: { show: false },
      data: stats.statusStats.map(s => ({
        name: s.name,
        value: s.count,
        itemStyle: { color: STATUS_COLORS[s.code] || '#047857' }
      }))
    }
  ]
}))

const trendChartOption = computed(() => ({
  tooltip: {
    trigger: 'axis',
    backgroundColor: '#111827',
    borderWidth: 0,
    textStyle: { color: '#fff', fontSize: 12 }
  },
  legend: {
    top: 0,
    right: 8,
    itemWidth: 10,
    itemHeight: 10,
    textStyle: { color: '#4b5563', fontSize: 12 }
  },
  grid: { left: 36, right: 44, top: 36, bottom: 26 },
  xAxis: {
    type: 'category',
    data: stats.trend.map(t => t.name),
    axisLine: { lineStyle: { color: '#e5e7eb' } },
    axisTick: { show: false },
    axisLabel: { color: '#6b7280', fontSize: 12 }
  },
  yAxis: [
    {
      type: 'value',
      name: '单数',
      minInterval: 1,
      splitLine: { lineStyle: { color: '#f3f4f6' } },
      axisLabel: { color: '#6b7280', fontSize: 11 }
    },
    {
      type: 'value',
      name: '金额(元)',
      splitLine: { show: false },
      axisLabel: { color: '#6b7280', fontSize: 11 }
    }
  ],
  series: [
    {
      name: '订单量',
      type: 'bar',
      barMaxWidth: 22,
      data: stats.trend.map(t => Number(t.count || 0)),
      itemStyle: { color: '#047857', borderRadius: [5, 5, 0, 0] }
    },
    {
      name: '成交额',
      type: 'line',
      yAxisIndex: 1,
      smooth: true,
      symbolSize: 7,
      data: stats.trend.map(t => Number(t.amount || 0)),
      itemStyle: { color: '#ea580c' },
      lineStyle: { width: 2.5, color: '#ea580c' },
      areaStyle: {
        color: {
          type: 'linear',
          x: 0, y: 0, x2: 0, y2: 1,
          colorStops: [
            { offset: 0, color: 'rgba(234, 88, 12, 0.18)' },
            { offset: 1, color: 'rgba(234, 88, 12, 0.01)' }
          ]
        }
      }
    }
  ]
}))

const load = async () => {
  loading.value = true
  try {
    if (userStore.isStudent) {
      const data = await pageOrders({ pageNum: 1, pageSize: 100 })
      recentOrders.value = data.list.slice(0, 6)
      myStats.total = data.total
      myStats.created = data.list.filter(o => o.status === 'CREATED').length
      myStats.delivering = data.list.filter(o => o.status === 'DELIVERING').length
      myStats.signed = data.list.filter(o => o.status === 'SIGNED').length
    } else if (userStore.isRider) {
      pool.value = await listTasks({ status: 'PENDING' })
      mine.value = await myTasks()
    } else {
      Object.assign(stats, await getStats())
    }
  } catch (e) {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 14px;
}

.dash-grid {
  display: grid;
  grid-template-columns: 1fr 1.18fr;
  gap: 16px;
}

.section-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 8px;
}

.badge-pill {
  font-size: 11.5px;
  font-weight: 600;
  padding: 3px 9px;
  border-radius: 999px;
  background: var(--or-emerald-soft);
  color: var(--or-emerald);
}

.badge-pill.orange {
  background: var(--or-citrus-soft);
  color: var(--or-citrus);
}

.top-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.top-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.rank {
  width: 24px;
  height: 24px;
  border-radius: 7px;
  background: var(--or-surface-subtle);
  color: var(--or-text-secondary);
  border: 1px solid var(--or-border);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: 700;
  flex-shrink: 0;
}

.rank.first { background: #ea580c; color: #fff; border-color: #ea580c; }
.rank.second { background: #047857; color: #fff; border-color: #047857; }
.rank.third { background: #d97706; color: #fff; border-color: #d97706; }

.top-info {
  flex: 1;
  min-width: 0;
}

.top-name-row {
  display: flex;
  justify-content: space-between;
  font-size: 13.5px;
  margin-bottom: 5px;
}

.top-name { font-weight: 600; color: var(--or-text); }
.top-amount { font-weight: 700; color: var(--or-emerald); }

.top-bar-track {
  height: 7px;
  border-radius: 999px;
  background: #f3f4f6;
  overflow: hidden;
}

.top-bar-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #10b981, #047857);
}

.top-count {
  width: 52px;
  text-align: right;
  font-size: 12.5px;
  color: var(--or-text-muted);
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
}

.quick-tile {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 14px 16px;
  border-radius: 10px;
  border: 1px solid var(--or-border);
  background: var(--or-surface-subtle);
  color: var(--or-text);
  font-size: 13.5px;
  font-weight: 500;
  cursor: pointer;
  font-family: inherit;
  transition: border-color 0.15s ease, background-color 0.15s ease, color 0.15s ease;
}

.quick-tile:hover {
  border-color: var(--or-emerald);
  background: var(--or-emerald-soft);
  color: var(--or-emerald);
}

:deep(.el-table__row) { cursor: pointer; }

@media (max-width: 1080px) {
  .dash-grid { grid-template-columns: 1fr; }
}

@media (max-width: 600px) {
  .quick-grid { grid-template-columns: 1fr; }
}
</style>
