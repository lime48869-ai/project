<template>
  <div class="page-container" v-loading="loading">
    <div class="page-header">
      <div class="flex gap-12">
        <el-button :icon="Back" circle @click="$router.back()" />
        <div>
          <h2>商品详情</h2>
          <div class="subtitle" v-if="product">
            {{ product.categoryName }} · {{ product.merchantOrg || product.merchantName }}
          </div>
        </div>
      </div>
    </div>

    <template v-if="product">
      <div class="card detail-top">
        <div class="cover-frame">
          <img v-if="product.coverUrl" :src="product.coverUrl" :alt="product.productName" />
          <div v-else class="cover-fallback"><el-icon><Goods /></el-icon></div>
        </div>

        <div class="info">
          <div class="badges">
            <span class="origin-tag">产地：{{ product.baseName || '贵州认证基地' }}</span>
            <span class="guarantee-tag">
              <el-icon><CircleCheck /></el-icon>
              一物一码 · 溯源批次直供
            </span>
          </div>

          <h1 class="title">{{ product.productName }}</h1>
          <div class="spec">{{ formatSpec(product.spec, product.unit) }}</div>

          <div class="price-box">
            <div class="price-line">
              <span class="yen">¥</span>
              <span class="price num">{{ Number(product.price).toFixed(2) }}</span>
              <span class="unit">/{{ product.unit }}</span>
            </div>
            <div class="stock-meta">
              <span>可售库存 <b class="num">{{ product.stock }}</b> {{ product.unit }}</span>
              <span>累计销量 <b class="num">{{ product.salesCount }}</b></span>
            </div>
          </div>

          <p class="desc">{{ product.description || '贵州山地特色直供农产品，当日分选直达校园。' }}</p>

          <div v-if="userStore.isStudent" class="buy-row">
            <el-input-number v-model="qty" :min="1" :max="Math.max(1, product.stock)" />
            <el-button
              type="primary"
              size="large"
              :icon="ShoppingCart"
              :disabled="product.stock === 0 || product.status === 1"
              @click="addCart"
            >
              加入购物车
            </el-button>
            <el-button
              size="large"
              :disabled="product.stock === 0 || product.status === 1"
              @click="buyNowVisible = true"
            >
              立即下单
            </el-button>
            <span v-if="product.stock === 0" class="text-danger">暂时缺货</span>
          </div>
        </div>
      </div>

      <!-- 在售溯源批次（下单前脱敏展示，点「查看产地摘要」调用 /source/preview 零报错） -->
      <div class="card">
        <div class="batch-head">
          <div>
            <div class="card-title" style="margin: 0">当前在售溯源批次</div>
            <div class="muted" style="font-size: 12.5px; margin-top: 2px">
              按先到期先出（FEFO）自动配货；溯源码受包装涂层保护，下单支付后可在订单中解锁完整 17 位溯源码
            </div>
          </div>
          <span class="coating-pill">
            <el-icon><Lock /></el-icon>
            涂层防盗查保护
          </span>
        </div>

        <el-table :data="batches" size="default" class="mt-12">
          <el-table-column label="溯源码（脱敏）" width="210">
            <template #default="{ row }">
              <span class="mono text-primary">{{ canViewFullCode ? row.traceCode : maskTraceCode(row.traceCode) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="sourceBatchNo" label="生产批次号" width="165">
            <template #default="{ row }"><span class="mono">{{ row.sourceBatchNo || '—' }}</span></template>
          </el-table-column>
          <el-table-column prop="remainQuantity" label="余量" width="90" align="center">
            <template #default="{ row }"><span class="num">{{ row.remainQuantity }}</span></template>
          </el-table-column>
          <el-table-column prop="produceDate" label="生产日期" width="120" />
          <el-table-column prop="expireDate" label="保质期至" width="120" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }"><StatusTag kind="batch" :status="row.status" /></template>
          </el-table-column>
          <el-table-column label="溯源核验" width="145" fixed="right">
            <template #default="{ row }">
              <el-button link type="primary" @click="openSource(row.traceCode)">
                {{ canViewFullCode ? '查看完整溯源' : '查看产地摘要' }}
              </el-button>
            </template>
          </el-table-column>
          <template #empty><div class="empty-block">暂无在售溯源批次</div></template>
        </el-table>
      </div>

      <!-- 商品评价 -->
      <div class="card">
        <div class="card-title">同学评价（{{ reviews.length }}）</div>
        <div v-if="reviews.length" class="review-list">
          <div v-for="r in reviews" :key="r.id" class="review-item">
            <div class="review-head">
              <div class="rev-avatar">{{ (r.studentName || '匿').slice(0, 1) }}</div>
              <span class="who">{{ r.studentName }}</span>
              <el-rate :model-value="r.score" disabled size="small" />
              <span class="muted rev-time">{{ r.createdAt }}</span>
            </div>
            <p class="content">{{ r.content || '此用户没有填写评价文字' }}</p>
          </div>
        </div>
        <div v-else class="empty-block">暂无评价，签收后欢迎分享体验</div>
      </div>
    </template>

    <el-dialog v-model="buyNowVisible" title="确认立即下单" width="460px">
      <el-form label-width="82px">
        <el-form-item label="购买数量">
          <el-input-number v-model="qty" :min="1" :max="Math.max(1, product ? product.stock : 1)" />
        </el-form-item>
        <el-form-item label="收货地址">
          <el-select v-model="addressId" placeholder="请选择宿舍收货地址" style="width: 100%">
            <el-option
              v-for="a in addresses"
              :key="a.id"
              :label="`${a.receiverName} ${a.receiverPhone} ${a.address}`"
              :value="a.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="buyNowVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="buyNow">提交订单</el-button>
      </template>
    </el-dialog>

    <SourceDrawer
      v-model="sourceVisible"
      :code="sourceCode"
      :mode="canViewFullCode ? 'full' : 'preview'"
    />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back, Goods, CircleCheck, ShoppingCart, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { getProduct } from '@/api/product'
import { availableBatches } from '@/api/batch'
import { reviewsByProduct } from '@/api/review'
import { addToCart as addCartApi } from '@/api/cart'
import { listAddresses } from '@/api/address'
import { createOrder } from '@/api/order'
import { formatSpec, maskTraceCode } from '@/utils/format'
import StatusTag from '@/components/StatusTag.vue'
import SourceDrawer from '@/components/SourceDrawer.vue'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const appStore = useAppStore()

const loading = ref(false)
const product = ref(null)
const batches = ref([])
const reviews = ref([])
const qty = ref(1)
const addresses = ref([])
const addressId = ref(null)
const buyNowVisible = ref(false)
const submitting = ref(false)
const sourceVisible = ref(false)
const sourceCode = ref('')

/** 管理员或该商品所属商户可直接查看完整批次溯源；其余角色下单前查看脱敏摘要 */
const canViewFullCode = computed(() => {
  if (userStore.isAdmin) return true
  if (userStore.isMerchant && product.value && userStore.user) {
    return product.value.producerId === userStore.user.id
  }
  return false
})

const load = async () => {
  loading.value = true
  try {
    product.value = await getProduct(route.params.id)
    const [b, r] = await Promise.all([
      availableBatches(route.params.id).catch(() => []),
      reviewsByProduct(route.params.id).catch(() => [])
    ])
    batches.value = b
    reviews.value = r
    if (userStore.isStudent) {
      addresses.value = await listAddresses().catch(() => [])
      const def = addresses.value.find(a => a.isDefault === 1)
      addressId.value = def ? def.id : (addresses.value[0] ? addresses.value[0].id : null)
    }
  } catch (e) {
    router.replace('/products')
  } finally {
    loading.value = false
  }
}

const addCart = async () => {
  try {
    await addCartApi({ productId: product.value.id, quantity: qty.value })
    ElMessage.success('已加入购物车')
    appStore.refreshCartCount()
  } catch (e) {
    // 拦截器已提示
  }
}

const buyNow = async () => {
  if (!addressId.value) {
    ElMessage.warning('请先在「收货地址」中添加宿舍地址')
    return
  }
  submitting.value = true
  try {
    const orders = await createOrder({
      addressId: addressId.value,
      items: [{ productId: product.value.id, quantity: qty.value }]
    })
    ElMessage.success('下单成功，完成支付即可查看完整溯源档案')
    buyNowVisible.value = false
    router.push(`/orders/${orders[0].id}`)
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

const openSource = code => {
  sourceCode.value = code
  sourceVisible.value = true
}

onMounted(load)
</script>

<style scoped>
.detail-top {
  display: grid;
  grid-template-columns: 360px 1fr;
  gap: 28px;
  align-items: start;
}

.cover-frame {
  aspect-ratio: 4 / 3;
  border-radius: 14px;
  overflow: hidden;
  background: var(--or-surface-subtle);
  border: 1px solid var(--or-border);
}

.cover-frame img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 48px;
  color: var(--or-text-muted);
}

.badges {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}

.origin-tag {
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--or-surface-subtle);
  border: 1px solid var(--or-border);
  font-size: 12px;
  font-weight: 500;
  color: var(--or-text-secondary);
}

.guarantee-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--or-emerald-soft);
  color: var(--or-emerald);
  font-size: 12px;
  font-weight: 600;
}

.title {
  margin: 0;
  font-size: 24px;
  font-weight: 800;
  color: var(--or-text);
}

.spec {
  margin-top: 6px;
  font-size: 13.5px;
  color: var(--or-text-secondary);
}

.price-box {
  margin-top: 16px;
  padding: 14px 18px;
  border-radius: 12px;
  background: var(--or-citrus-soft);
  border: 1px solid #fed7aa;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.price-line {
  color: var(--or-citrus);
  display: flex;
  align-items: baseline;
}

.yen { font-size: 16px; font-weight: 700; }
.price { font-size: 30px; font-weight: 800; letter-spacing: -0.02em; }
.unit { font-size: 13px; color: var(--or-text-secondary); margin-left: 3px; }

.stock-meta {
  display: flex;
  gap: 18px;
  font-size: 13px;
  color: var(--or-text-secondary);
}

.stock-meta b { color: var(--or-text); }

.desc {
  margin: 16px 0 0;
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--or-text-secondary);
}

.buy-row {
  margin-top: 20px;
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.batch-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.coating-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 4px 11px;
  border-radius: 999px;
  background: var(--or-surface-subtle);
  border: 1px solid var(--or-border);
  font-size: 12px;
  color: var(--or-text-secondary);
}

.review-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.review-item {
  border-bottom: 1px solid #f1f3f5;
  padding-bottom: 14px;
}

.review-item:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.review-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.rev-avatar {
  width: 26px;
  height: 26px;
  border-radius: 50%;
  background: var(--or-emerald-soft);
  color: var(--or-emerald);
  font-size: 12px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
}

.who { font-weight: 600; font-size: 13.5px; }
.rev-time { margin-left: auto; font-size: 12px; }
.content { margin: 8px 0 0 36px; font-size: 13.5px; line-height: 1.7; color: var(--or-text-secondary); }

@media (max-width: 860px) {
  .detail-top {
    grid-template-columns: 1fr;
  }
}
</style>
