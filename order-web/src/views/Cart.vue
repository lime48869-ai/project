<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>购物车</h2>
        <div class="subtitle">勾选商品后统一结算，系统按商户自动拆单</div>
      </div>
      <el-button :icon="Delete" :disabled="!list.length" @click="clearSelected">清空已勾选</el-button>
    </div>

    <div class="card" v-loading="loading">
      <el-table :data="list" size="default">
        <el-table-column width="60" align="center">
          <template #header>
            <el-checkbox :model-value="allSelected" :indeterminate="indeterminate" @change="toggleAll" />
          </template>
          <template #default="{ row }">
            <el-checkbox :model-value="row.selected === 1" @change="val => toggleOne(row, val)" />
          </template>
        </el-table-column>
        <el-table-column label="商品" min-width="240">
          <template #default="{ row }">
            <div class="item-cell">
              <img v-if="row.coverUrl" :src="row.coverUrl" :alt="row.productName" class="thumb-img" />
              <div v-else class="thumb"><el-icon><Goods /></el-icon></div>
              <div>
                <div class="name">{{ row.productName }}</div>
                <div class="muted">{{ row.spec || '标准规格' }}</div>
                <div class="muted">{{ row.merchantName }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="单价" width="110">
          <template #default="{ row }">{{ money(row.price) }}</template>
        </el-table-column>
        <el-table-column label="数量" width="160">
          <template #default="{ row }">
            <el-input-number
              :model-value="row.quantity"
              :min="1"
              :max="Math.max(1, row.stock)"
              size="small"
              @change="val => changeQty(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column label="小计" width="120">
          <template #default="{ row }">
            <b class="text-danger">{{ money(row.price * row.quantity) }}</b>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag v-if="!row.available" type="danger" size="small" effect="light">不可售</el-tag>
            <el-tag v-else type="success" size="small" effect="light">可结算</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="90" fixed="right">
          <template #default="{ row }">
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-block">购物车是空的，去「商品选购」看看吧</div></template>
      </el-table>

      <div class="checkout-bar">
        <div class="summary">
          已选 <b>{{ selectedItems.length }}</b> 件，合计
          <span class="total">{{ money(totalAmount) }}</span>
        </div>
        <el-button type="primary" size="large" :disabled="!selectedItems.length" @click="openCheckout">
          去结算
        </el-button>
      </div>
    </div>

    <el-dialog v-model="checkoutVisible" title="确认订单" width="520px">
      <el-form label-width="90px">
        <el-form-item label="收货地址">
          <el-select v-model="addressId" placeholder="请选择收货地址" style="width: 100%">
            <el-option
              v-for="a in addresses"
              :key="a.id"
              :label="`${a.receiverName} ${a.receiverPhone} ${a.address}`"
              :value="a.id"
            />
          </el-select>
          <el-button link type="primary" @click="$router.push('/addresses')">管理地址</el-button>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="remark" type="textarea" :rows="2" maxlength="200" placeholder="如：放宿舍楼下驿站" />
        </el-form-item>
        <el-form-item label="订单金额">
          <span class="total">{{ money(totalAmount) }}</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkoutVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitOrder">提交订单</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Delete, Goods } from '@element-plus/icons-vue'
import { useAppStore } from '@/stores/app'
import { getCart, updateCartQuantity, updateCartSelected, selectAllCart, removeCartItem, clearSelectedCart } from '@/api/cart'
import { listAddresses } from '@/api/address'
import { createOrder } from '@/api/order'
import { money } from '@/utils/format'

const router = useRouter()
const appStore = useAppStore()

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const addresses = ref([])
const addressId = ref(null)
const remark = ref('')
const checkoutVisible = ref(false)

const selectedItems = computed(() => list.value.filter(i => i.selected === 1))
const totalAmount = computed(() => selectedItems.value.reduce((sum, i) => sum + i.price * i.quantity, 0))
const allSelected = computed(() => list.value.length > 0 && list.value.every(i => i.selected === 1))
const indeterminate = computed(() => selectedItems.value.length > 0 && !allSelected.value)

const load = async () => {
  loading.value = true
  try {
    list.value = await getCart()
    appStore.refreshCartCount()
  } finally {
    loading.value = false
  }
}

const toggleAll = async val => {
  await selectAllCart(val ? 1 : 0)
  load()
}

const toggleOne = async (row, val) => {
  await updateCartSelected(row.id, val ? 1 : 0)
  load()
}

const changeQty = async (row, val) => {
  try {
    await updateCartQuantity(row.id, val)
    load()
  } catch (e) {
    load()
  }
}

const remove = async row => {
  await removeCartItem(row.id)
  ElMessage.success('已删除')
  load()
}

const clearSelected = async () => {
  await clearSelectedCart()
  ElMessage.success('已清空勾选商品')
  load()
}

const openCheckout = async () => {
  addresses.value = await listAddresses()
  if (!addresses.value.length) {
    ElMessage.warning('请先添加收货地址')
    return
  }
  const def = addresses.value.find(a => a.isDefault === 1)
  addressId.value = def ? def.id : addresses.value[0].id
  remark.value = ''
  checkoutVisible.value = true
}

const submitOrder = async () => {
  if (!addressId.value) {
    ElMessage.warning('请选择收货地址')
    return
  }
  submitting.value = true
  try {
    const orders = await createOrder({ addressId: addressId.value, remark: remark.value })
    ElMessage.success(orders.length > 1 ? `已按商户拆分为 ${orders.length} 个订单` : '下单成功')
    checkoutVisible.value = false
    appStore.refreshCartCount()
    if (orders.length === 1) {
      router.push(`/orders/${orders[0].id}`)
    } else {
      router.push('/orders')
    }
  } catch (e) {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.item-cell { display: flex; align-items: center; gap: 10px; }
.thumb-img {
  width: 56px;
  height: 44px;
  border-radius: 8px;
  object-fit: cover;
  border: 1px solid var(--or-border);
  flex-shrink: 0;
}
.thumb {
  width: 56px; height: 44px; border-radius: 8px; background: var(--or-emerald-soft); color: var(--or-emerald);
  display: flex; align-items: center; justify-content: center; font-size: 20px; flex-shrink: 0;
}
.name { font-weight: 500; }
.checkout-bar {
  display: flex; align-items: center; justify-content: flex-end; gap: 20px;
  margin-top: 16px; padding-top: 16px; border-top: 1px dashed var(--oc-border);
}
.summary { font-size: 14px; color: var(--oc-text-secondary); }
.total { font-size: 20px; font-weight: 700; color: #dc2626; margin-left: 6px; }
</style>
