<template>
  <div class="page-container" v-loading="loading">
    <div class="page-header">
      <div class="flex gap-8">
        <el-button :icon="Back" circle @click="$router.push('/orders')" />
        <div>
          <h2>订单详情</h2>
          <div class="subtitle" v-if="order">订单号 {{ order.orderNo }} · {{ order.createdAt }}</div>
        </div>
      </div>
      <div class="flex gap-8" v-if="order">
        <el-button v-for="a in order.actions" :key="a" :type="actionType(a)" :plain="a !== 'pay'"
                   @click="handleAction(a)">
          {{ actionText(a) }}
        </el-button>
      </div>
    </div>

    <template v-if="order">
      <el-alert
        v-if="['CANCELLED', 'REFUNDED', 'REJECTED'].includes(order.status)"
        :type="order.status === 'CANCELLED' ? 'info' : 'error'"
        show-icon
        :closable="false"
        :title="statusAlertTitle"
        :description="statusAlertDesc"
        class="mb-12"
      />

      <div class="card summary">
        <div>
          <div class="amount">{{ money(order.totalAmount) }}</div>
          <div class="muted">共 {{ order.itemCount }} 件商品</div>
        </div>
        <div class="right">
          <div class="flex gap-8" style="justify-content: flex-end">
            <StatusTag :status="order.status" />
            <el-tag v-if="order.deliveryMode" size="small" :type="order.deliveryMode === 'MERCHANT' ? 'warning' : 'info'">
              {{ order.deliveryModeName }}
            </el-tag>
          </div>
          <div class="muted mt-8">商户：{{ order.merchantName }}</div>
          <div class="muted">下单人：{{ order.studentName }}</div>
        </div>
      </div>

      <div class="card">
        <div class="card-title">履约进度</div>
        <el-steps :active="activeStep" align-center :process-status="stepStatus" finish-status="success">
          <el-step title="下单" />
          <el-step title="支付" />
          <el-step title="备货" />
          <el-step title="配送" />
          <el-step title="签收" />
        </el-steps>
      </div>

      <div class="card">
        <div class="card-title">商品明细（点击溯源码查看来源）</div>
        <el-table :data="order.items" size="default">
          <el-table-column prop="productName" label="商品" min-width="220">
            <template #default="{ row }">
              <div class="item-row">
                <img v-if="row.coverUrl" :src="row.coverUrl" :alt="row.productName" class="item-thumb" />
                <span class="item-name">{{ row.productName }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="price" label="单价" width="110">
            <template #default="{ row }">{{ money(row.price) }}</template>
          </el-table-column>
          <el-table-column prop="quantity" label="数量" width="90" align="center" />
          <el-table-column prop="subtotal" label="小计" width="110">
            <template #default="{ row }"><b>{{ money(row.subtotal) }}</b></template>
          </el-table-column>
          <el-table-column label="溯源" width="200">
            <template #default="{ row }">
              <el-button v-if="row.traceCode" link type="primary" class="mono" @click="openSource(row.traceCode)">
                {{ row.traceCode }}
              </el-button>
              <span v-else class="muted">—</span>
            </template>
          </el-table-column>
        </el-table>
      </div>

      <div class="detail-grid">
        <div class="card">
          <div class="card-title">收货信息</div>
          <el-alert
            v-if="order.receiverMasked"
            type="info" :closable="false" show-icon class="mb-12"
            title="收货人信息已隐藏"
            :description="order.deliveryMode === 'MERCHANT'
              ? '订单已结束，收货信息仅管理员可查。'
              : '该订单由平台骑手配送，收货人电话与地址仅对骑手和管理员可见。'"
          />
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="收货人">{{ order.receiverName || '—' }}</el-descriptions-item>
            <el-descriptions-item label="手机号">{{ order.receiverPhone || '—' }}</el-descriptions-item>
            <el-descriptions-item label="地址">
              {{ order.receiverAddress || '由平台骑手获取' }}
            </el-descriptions-item>
            <el-descriptions-item label="备注">{{ order.remark || '—' }}</el-descriptions-item>
          </el-descriptions>

          <div class="card-title mt-16">支付信息</div>
          <el-descriptions v-if="order.payment" :column="1" border size="small">
            <el-descriptions-item label="流水号">{{ order.payment.payNo }}</el-descriptions-item>
            <el-descriptions-item label="金额">{{ money(order.payment.amount) }}</el-descriptions-item>
            <el-descriptions-item label="时间">{{ order.payment.paidTime }}</el-descriptions-item>
          </el-descriptions>
          <div v-else class="empty-block" style="padding: 16px 0">尚未支付</div>

          <template v-if="order.task">
            <div class="card-title mt-16">配送信息</div>
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="配送方式">{{ order.task.deliveryModeName || '平台配送' }}</el-descriptions-item>
              <el-descriptions-item label="状态">
                <StatusTag kind="task" :status="order.task.status" />
              </el-descriptions-item>
              <el-descriptions-item label="骑手">{{ order.task.riderName || '待接单' }}</el-descriptions-item>
              <el-descriptions-item label="接单时间">{{ order.task.claimTime || '—' }}</el-descriptions-item>
              <el-descriptions-item label="送达时间">{{ order.task.deliverTime || '—' }}</el-descriptions-item>
            </el-descriptions>
          </template>
          <template v-else-if="order.deliveryMode === 'MERCHANT'">
            <div class="card-title mt-16">配送信息</div>
            <el-descriptions :column="1" border size="small">
              <el-descriptions-item label="配送方式">商家自配送</el-descriptions-item>
              <el-descriptions-item label="骑手">不经过骑手平台</el-descriptions-item>
            </el-descriptions>
          </template>
        </div>

        <div class="card">
          <div class="card-title">状态流转记录</div>
          <OrderTimeline :logs="order.logs" />
        </div>
      </div>
    </template>

    <el-dialog v-model="reviewVisible" title="评价商品" width="460px">
      <el-form label-width="70px">
        <el-form-item label="商品">
          <el-select v-model="reviewForm.productId" style="width: 100%">
            <el-option v-for="i in (order ? order.items : [])" :key="i.productId"
                       :label="i.productName" :value="i.productId" />
          </el-select>
        </el-form-item>
        <el-form-item label="评分">
          <el-rate v-model="reviewForm.score" />
        </el-form-item>
        <el-form-item label="评价方式">
          <el-radio-group v-model="reviewForm.anonymous">
            <el-radio :value="false">实名</el-radio>
            <el-radio :value="true">匿名</el-radio>
          </el-radio-group>
          <div class="field-tip">
            实名评价显示「{{ myNickname }}」，匿名评价显示「匿名用户」；手机号不会公开。
          </div>
        </el-form-item>
        <el-form-item label="评价">
          <el-input v-model="reviewForm.content" type="textarea" :rows="3" maxlength="200" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="reviewVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitReview">提交评价</el-button>
      </template>
    </el-dialog>

    <SourceDrawer v-model="sourceVisible" :code="sourceCode" mode="full" />

    <el-dialog v-model="stockVisible" title="确认备货" width="480px">
      <div class="stock-tip">
        订单 <span class="mono">{{ order && order.orderNo }}</span>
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
        title="平台配送：订单进入骑手任务池，本店将看不到收货人电话与地址"
      />
      <el-alert
        v-else
        type="warning" :closable="false" show-icon
        title="商家自配送：订单不会出现在骑手端，送达后由本店确认签收"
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
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Back } from '@element-plus/icons-vue'
import { getOrder, payOrder, cancelOrder, stockOrder, deliverOrder, signOrder, rejectOrder } from '@/api/order'
import { createReview } from '@/api/review'
import { useUserStore } from '@/stores/user'
import { money } from '@/utils/format'
import StatusTag from '@/components/StatusTag.vue'
import OrderTimeline from '@/components/OrderTimeline.vue'
import SourceDrawer from '@/components/SourceDrawer.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const submitting = ref(false)
const order = ref(null)
const sourceVisible = ref(false)
const sourceCode = ref('')
const reviewVisible = ref(false)
const reviewForm = reactive({ productId: null, score: 5, content: '', anonymous: false })
const myNickname = computed(() => {
  const u = userStore.user || {}
  return u.nickname || u.realName || u.username || '我'
})
const stockVisible = ref(false)
const deliveryMode = ref('PLATFORM')
const stocking = ref(false)

const STEP_INDEX = { CREATED: 1, PAID: 2, STOCKED: 3, DELIVERING: 4, SIGNED: 5 }

const activeStep = computed(() => (order.value ? STEP_INDEX[order.value.status] || 1 : 0))
const stepStatus = computed(() => {
  const s = order.value ? order.value.status : ''
  return ['CANCELLED', 'REFUNDED', 'REJECTED'].includes(s) ? 'error' : 'process'
})

const statusAlertTitle = computed(() => {
  if (!order.value) return ''
  return { CANCELLED: '订单已取消', REFUNDED: '订单已退款', REJECTED: '订单已拒收' }[order.value.status]
})

const statusAlertDesc = computed(() => {
  if (!order.value) return ''
  return order.value.status === 'CANCELLED'
    ? '取消后库存已回补；若已支付则款项已原路退回。'
    : '拒收后系统已自动退款并回补库存。'
})

const actionText = a => ({
  pay: '支付', cancel: '取消', stock: '备货', deliver: '发车', sign: '签收', reject: '拒收', review: '评价'
}[a] || a)
const actionType = a => ({
  pay: 'primary', cancel: 'warning', stock: 'primary', deliver: 'primary',
  sign: 'success', reject: 'danger', review: 'primary'
}[a] || 'primary')

const load = async () => {
  loading.value = true
  try {
    order.value = await getOrder(route.params.id)
  } catch (e) {
    router.replace('/orders')
  } finally {
    loading.value = false
  }
}

const openSource = code => {
  sourceCode.value = code
  sourceVisible.value = true
}

const handleAction = async action => {
  try {
    if (action === 'pay') {
      await ElMessageBox.confirm(`确认支付 ${money(order.value.totalAmount)} 吗？`, '模拟支付', {
        confirmButtonText: '确认支付', cancelButtonText: '取消', type: 'info'
      })
      await payOrder(order.value.id)
      ElMessage.success('支付成功')
      load()
    } else if (action === 'cancel') {
      const { value } = await ElMessageBox.prompt('请填写取消原因', '取消订单', {
        confirmButtonText: '确认取消', cancelButtonText: '返回'
      })
      await cancelOrder(order.value.id, value || '')
      ElMessage.success('订单已取消')
      load()
    } else if (action === 'stock') {
      deliveryMode.value = 'PLATFORM'
      stockVisible.value = true
    } else if (action === 'deliver') {
      await ElMessageBox.confirm('确认商品已出库、由本店开始配送？', '商家发车', {
        confirmButtonText: '确认发车', cancelButtonText: '取消', type: 'info'
      })
      await deliverOrder(order.value.id)
      ElMessage.success('已开始配送')
      load()
    } else if (action === 'sign') {
      await ElMessageBox.confirm('确认已收到商品？', '签收确认', {
        confirmButtonText: '确认签收', cancelButtonText: '取消', type: 'success'
      })
      await signOrder(order.value.id)
      ElMessage.success('已签收')
      load()
    } else if (action === 'reject') {
      const { value } = await ElMessageBox.prompt('请填写拒收原因（将自动退款）', '拒收登记', {
        confirmButtonText: '确认拒收', cancelButtonText: '返回'
      })
      await rejectOrder(order.value.id, value || '商品异常')
      ElMessage.success('已拒收并退款')
      load()
    } else if (action === 'review') {
      reviewForm.productId = order.value.items[0] ? order.value.items[0].productId : null
      reviewForm.score = 5
      reviewForm.content = ''
      reviewForm.anonymous = false
      reviewVisible.value = true
    }
  } catch (e) {
    // 取消操作或接口异常
  }
}

const submitReview = async () => {
  if (!reviewForm.productId) {
    ElMessage.warning('请选择商品')
    return
  }
  submitting.value = true
  try {
    await createReview({ orderId: order.value.id, ...reviewForm })
    ElMessage.success('评价成功')
    reviewVisible.value = false
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

const confirmStock = async () => {
  stocking.value = true
  try {
    await stockOrder(order.value.id, deliveryMode.value)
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
.summary { display: flex; align-items: center; justify-content: space-between; }
.amount { font-size: 28px; font-weight: 700; color: #dc2626; }
.right { text-align: right; }
.detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; margin-top: 16px; }
@media (max-width: 1000px) { .detail-grid { grid-template-columns: 1fr; } }
.stock-tip { margin-bottom: 16px; font-size: 14px; }
.stock-modes { display: flex; flex-direction: column; gap: 12px; margin-bottom: 16px; }
.stock-modes :deep(.el-radio) { width: 100%; height: auto; padding: 12px 16px; margin-right: 0; }
.mode-desc { display: block; font-size: 12px; color: var(--oc-text-secondary); margin-top: 2px; }
.field-tip { font-size: 12px; color: var(--oc-text-secondary); line-height: 1.5; margin-top: 4px; }
.item-row { display: flex; align-items: center; gap: 10px; }
.item-thumb { width: 44px; height: 34px; border-radius: 6px; object-fit: cover; border: 1px solid var(--or-border); flex-shrink: 0; }
.item-name { font-weight: 500; }
</style>
