<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>{{ pageTitle }}</h2>
        <div class="subtitle">
          {{ userStore.isStudent ? '未支付可取消；配送中可签收或拒收' : userStore.isMerchant ? '已支付订单请及时备货，缺货可取消并退款' : '全平台订单监管' }}
        </div>
      </div>
    </div>

    <div class="card">
      <el-tabs v-model="activeStatus" @tab-change="handleSearch">
        <el-tab-pane label="全部" name="" />
        <el-tab-pane v-for="s in statusTabs" :key="s.value" :label="s.label" :name="s.value" />
      </el-tabs>

      <SearchBar @search="handleSearch" @reset="handleReset">
        <el-input
          v-model="query.keyword"
          :placeholder="userStore.isMerchant ? '订单号' : '订单号 / 收货人'"
          clearable
          style="width: 240px"
        />
      </SearchBar>

      <el-table v-loading="loading" :data="list" size="default">
        <el-table-column prop="orderNo" label="订单号" width="195">
          <template #default="{ row }">
            <el-button link type="primary" class="mono" @click="goDetail(row)">{{ row.orderNo }}</el-button>
          </template>
        </el-table-column>
        <el-table-column v-if="!userStore.isStudent" prop="studentName" label="下单人" width="90" />
        <el-table-column v-if="!userStore.isMerchant" prop="merchantName" label="商户" min-width="150" show-overflow-tooltip />
        <el-table-column label="配送方式" width="105" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.deliveryMode" size="small" :type="row.deliveryMode === 'MERCHANT' ? 'warning' : 'info'">
              {{ row.deliveryModeName }}
            </el-tag>
            <span v-else class="muted">待选择</span>
          </template>
        </el-table-column>
        <el-table-column prop="itemCount" label="件数" width="70" align="center" />
        <el-table-column prop="totalAmount" label="金额" width="110">
          <template #default="{ row }"><b>{{ money(row.totalAmount) }}</b></template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag :status="row.status" /></template>
        </el-table-column>
        <el-table-column prop="createdAt" label="下单时间" width="170" />
        <el-table-column label="操作" :width="actionWidth" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="goDetail(row)">详情</el-button>
            <el-button v-for="a in row.actions" :key="a" link :type="actionType(a)" @click="handleAction(a, row)">
              {{ actionText(a) }}
            </el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-block">暂无订单</div></template>
      </el-table>

      <Pagination v-model:page="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="load" />
    </div>

    <el-dialog v-model="stockVisible" title="确认备货" width="480px">
      <div class="stock-tip">
        订单 <span class="mono">{{ stockRow && stockRow.orderNo }}</span>
        <span class="muted"> · {{ stockRow && stockRow.itemCount }} 件 · {{ money(stockRow && stockRow.totalAmount) }}</span>
      </div>
      <el-radio-group v-model="deliveryMode" class="stock-modes">
        <el-radio value="PLATFORM" border>
          平台配送
          <span class="mode-desc">推送到骑手接单平台</span>
        </el-radio>
        <el-radio value="MERCHANT" border>
          商家自配送
          <span class="mode-desc">不推送骑手，由本店自行送达</span>
        </el-radio>
      </el-radio-group>
      <el-alert
        v-if="deliveryMode === 'PLATFORM'"
        type="info" :closable="false" show-icon
        title="平台配送：订单将进入骑手任务池，本店不再展示收货人电话与地址"
      />
      <el-alert
        v-else
        type="warning" :closable="false" show-icon
        title="商家自配送：订单不会出现在骑手端，请自行安排配送并在送达后确认"
      />
      <template #footer>
        <el-button @click="stockVisible = false">取消</el-button>
        <el-button type="primary" :loading="stocking" @click="confirmStock">确认备货</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { pageOrders, payOrder, cancelOrder, stockOrder, deliverOrder, signOrder, rejectOrder } from '@/api/order'
import { money, ORDER_STATUS_OPTIONS } from '@/utils/format'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'
import StatusTag from '@/components/StatusTag.vue'

defineOptions({ name: 'Orders' })

const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const list = ref([])
const total = ref(0)
const activeStatus = ref('')
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', status: '' })
const stockVisible = ref(false)
const stockRow = ref(null)
const deliveryMode = ref('PLATFORM')
const stocking = ref(false)

const statusTabs = computed(() => ORDER_STATUS_OPTIONS.filter(s =>
  userStore.isStudent ? true : ['PAID', 'STOCKED', 'DELIVERING', 'SIGNED', 'CANCELLED', 'REFUNDED'].includes(s.value)
))

const pageTitle = computed(() => {
  if (userStore.isStudent) return '我的订单'
  if (userStore.isMerchant) return '订单管理'
  return '订单监管'
})

const actionWidth = computed(() => (userStore.isStudent ? 200 : 175))

const load = async () => {
  loading.value = true
  try {
    query.status = activeStatus.value
    const data = await pageOrders(query)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { query.pageNum = 1; load() }
const handleReset = () => { query.keyword = ''; handleSearch() }
const goDetail = row => router.push(`/orders/${row.id}`)

const actionText = a => ({
  pay: '支付', cancel: '取消', stock: '备货', deliver: '发车', sign: '签收', reject: '拒收', review: '评价'
}[a] || a)

const actionType = a => ({
  pay: 'primary', cancel: 'warning', stock: 'primary', deliver: 'primary',
  sign: 'success', reject: 'danger', review: 'primary'
}[a] || 'primary')

const handleAction = async (action, row) => {
  try {
    if (action === 'pay') {
      await ElMessageBox.confirm(`确认支付订单 ${row.orderNo}（${money(row.totalAmount)}）吗？`, '模拟支付', {
        confirmButtonText: '确认支付', cancelButtonText: '取消', type: 'info'
      })
      await payOrder(row.id)
      ElMessage.success('支付成功')
    } else if (action === 'cancel') {
      const isMerchant = userStore.isMerchant || userStore.isAdmin
      const { value } = await ElMessageBox.prompt(
        isMerchant ? '请填写缺货原因（将自动退款）' : '请填写取消原因',
        isMerchant ? '缺货取消' : '取消订单',
        { confirmButtonText: '确认取消', cancelButtonText: '返回', inputPlaceholder: '取消原因' }
      )
      await cancelOrder(row.id, value || '')
      ElMessage.success('订单已取消')
    } else if (action === 'stock') {
      stockRow.value = row
      deliveryMode.value = 'PLATFORM'
      stockVisible.value = true
      return
    } else if (action === 'deliver') {
      await ElMessageBox.confirm('确认商品已出库、由本店开始配送？', '商家发车', {
        confirmButtonText: '确认发车', cancelButtonText: '取消', type: 'info'
      })
      await deliverOrder(row.id)
      ElMessage.success('已开始配送')
    } else if (action === 'sign') {
      await ElMessageBox.confirm('确认已收到商品？', '签收确认', {
        confirmButtonText: '确认签收', cancelButtonText: '取消', type: 'success'
      })
      await signOrder(row.id)
      ElMessage.success('已签收')
    } else if (action === 'reject') {
      const { value } = await ElMessageBox.prompt('请填写拒收原因（将自动退款并回补库存）', '拒收登记', {
        confirmButtonText: '确认拒收', cancelButtonText: '返回', inputPlaceholder: '如：包装破损'
      })
      await rejectOrder(row.id, value || '商品异常')
      ElMessage.success('已拒收并退款')
    } else if (action === 'review') {
      goDetail(row)
      return
    }
    load()
  } catch (e) {
    // 取消操作或接口异常
  }
}

const confirmStock = async () => {
  stocking.value = true
  try {
    await stockOrder(stockRow.value.id, deliveryMode.value)
    ElMessage.success(deliveryMode.value === 'MERCHANT'
      ? '备货完成，订单不会推送到骑手端'
      : '备货完成，已推送骑手接单')
    stockVisible.value = false
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    stocking.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.stock-tip { margin-bottom: 16px; font-size: 14px; }
.stock-modes { display: flex; flex-direction: column; gap: 12px; margin-bottom: 16px; }
.stock-modes :deep(.el-radio) { width: 100%; height: auto; padding: 12px 16px; margin-right: 0; }
.mode-desc { display: block; font-size: 12px; color: var(--oc-text-secondary); margin-top: 2px; }
</style>
