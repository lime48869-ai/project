<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>{{ userStore.isMerchant ? '商品管理' : '贵州鲜品市集' }}</h2>
        <div class="subtitle">
          {{ userStore.isMerchant ? '维护商品信息与上下架（可售库存由溯源入库批次自动累加）' : '精选贵州山地认证基地直供，每批均绑定 17 位溯源码' }}
        </div>
      </div>
      <el-button v-if="canEdit" type="primary" :icon="Plus" @click="$router.push('/products/edit')">
        新增商品
      </el-button>
    </div>

    <!-- 学生端产地直供精选横幅 -->
    <div v-if="userStore.isStudent" class="market-banner mb-16">
      <div class="banner-copy">
        <span class="banner-kicker">当季直采 · 宿舍楼下直达</span>
        <h3>黔山好物晨采直送，一物一码放心吃</h3>
        <p>修文贵长猕猴桃、麻江高山蓝莓、盘州野生刺梨、都匀明前毛尖，下单即固化批次溯源快照。</p>
      </div>
      <div class="banner-photos" aria-hidden="true">
        <img src="/products/kiwi.jpg" alt="" />
        <img src="/products/blueberry.jpg" alt="" />
        <img src="/products/maojian.jpg" alt="" />
      </div>
    </div>

    <!-- 品类快速筛选胶囊 + 搜索栏 -->
    <div class="card">
      <div class="category-pills">
        <button
          type="button"
          class="cat-pill"
          :class="{ active: !query.categoryId }"
          @click="selectCategory(null)"
        >
          全部鲜品
        </button>
        <button
          v-for="cat in rootCategories"
          :key="cat.id"
          type="button"
          class="cat-pill"
          :class="{ active: isCategoryActive(cat) }"
          @click="selectCategory(cat.id)"
        >
          {{ cat.name }}
        </button>
      </div>

      <SearchBar @search="handleSearch" @reset="handleReset">
        <el-input
          v-model="query.keyword"
          placeholder="搜索商品名称 / 规格"
          clearable
          style="width: 240px"
          @keyup.enter="handleSearch"
        />
        <el-tree-select
          v-model="query.categoryId"
          :data="categoryTree"
          :props="{ label: 'name', value: 'id', children: 'children' }"
          placeholder="细分子品类"
          check-strictly
          clearable
          style="width: 185px"
          @change="handleSearch"
        />
        <el-select v-model="query.sortBy" placeholder="综合排序" style="width: 145px" @change="handleSearch">
          <el-option label="综合排序" value="" />
          <el-option label="销量优先" value="sales" />
          <el-option label="价格从低到高" value="priceAsc" />
          <el-option label="价格从高到低" value="priceDesc" />
        </el-select>
        <template #extra>
          <el-checkbox v-if="canEdit" v-model="onlyMine" @change="handleSearch">只看本店商品</el-checkbox>
        </template>
      </SearchBar>

      <!-- 商品网格 -->
      <div v-loading="loading" class="product-grid">
        <article
          v-for="p in list"
          :key="p.id"
          class="product-card"
          :class="{ unavailable: p.stock === 0 || p.status === 1 }"
        >
          <div class="cover" @click="goDetail(p)">
            <img v-if="p.coverUrl" :src="p.coverUrl" :alt="p.productName" loading="lazy" />
            <div v-else class="cover-fallback"><el-icon><Goods /></el-icon></div>

            <span v-if="p.baseName" class="origin-pill">{{ shortOrigin(p.baseName) }}</span>
            <span v-if="p.status === 1" class="status-overlay danger">已下架</span>
            <span v-else-if="p.stock === 0" class="status-overlay">暂时缺货</span>
          </div>

          <div class="body">
            <div class="top-meta">
              <span class="merchant-tag">{{ p.merchantOrg || p.merchantName }}</span>
              <span class="trace-badge" :class="{ muted: !p.batchCount }">
                <el-icon><CircleCheck /></el-icon>
                {{ p.batchCount > 0 ? `${p.batchCount} 批次可溯源` : '待补批次' }}
              </span>
            </div>

            <h4 class="name" @click="goDetail(p)">{{ p.productName }}</h4>
            <div class="spec">{{ formatSpec(p.spec, p.unit) }}</div>

            <div class="price-row">
              <div class="price-group">
                <span class="currency">¥</span>
                <span class="price num">{{ Number(p.price).toFixed(2) }}</span>
                <span class="per">/{{ p.unit }}</span>
              </div>
              <span class="sales num">已售 {{ p.salesCount }}</span>
            </div>

            <div class="actions">
              <template v-if="userStore.isStudent">
                <el-button
                  type="primary"
                  class="cart-btn"
                  :icon="ShoppingCart"
                  :disabled="p.stock === 0 || p.status === 1"
                  @click="addCart(p)"
                >
                  加入购物车
                </el-button>
                <el-button @click="goDetail(p)">详情</el-button>
              </template>
              <template v-else-if="canEdit">
                <el-button size="small" type="primary" plain @click="$router.push(`/products/edit/${p.id}`)">编辑</el-button>
                <el-button size="small" @click="toggleStatus(p)">{{ p.status === 0 ? '下架' : '上架' }}</el-button>
                <el-button size="small" type="danger" plain @click="remove(p)">删除</el-button>
              </template>
              <template v-else>
                <el-button class="cart-btn" @click="goDetail(p)">查看详情</el-button>
              </template>
            </div>
          </div>
        </article>

        <div v-if="!loading && !list.length" class="empty-block" style="grid-column: 1 / -1">
          当前筛选条件下暂无在售商品
        </div>
      </div>

      <Pagination v-model:page="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="load" />
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, ShoppingCart, Goods, CircleCheck } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { useAppStore } from '@/stores/app'
import { pageProducts, deleteProduct, updateProductStatus } from '@/api/product'
import { getCategoryTree } from '@/api/category'
import { addToCart } from '@/api/cart'
import { formatSpec } from '@/utils/format'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'

defineOptions({ name: 'Products' })

const router = useRouter()
const userStore = useUserStore()
const appStore = useAppStore()

const loading = ref(false)
const list = ref([])
const total = ref(0)
const categoryTree = ref([])
const onlyMine = ref(false)
const query = reactive({ pageNum: 1, pageSize: 12, keyword: '', categoryId: null, sortBy: '', onlyMine: false })

const canEdit = computed(() => userStore.isMerchant || userStore.isAdmin)
const rootCategories = computed(() => categoryTree.value || [])

const isCategoryActive = cat => {
  if (!query.categoryId) return false
  if (query.categoryId === cat.id) return true
  return (cat.children || []).some(c => c.id === query.categoryId)
}

const selectCategory = id => {
  query.categoryId = id
  handleSearch()
}

const shortOrigin = name => {
  if (!name) return ''
  return name.replace(/基地$/, '').slice(0, 8)
}

const load = async () => {
  loading.value = true
  try {
    query.onlyMine = onlyMine.value
    const data = await pageProducts(query)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  query.pageNum = 1
  load()
}

const handleReset = () => {
  query.keyword = ''
  query.categoryId = null
  query.sortBy = ''
  onlyMine.value = false
  handleSearch()
}

const goDetail = p => router.push(`/products/${p.id}`)

const addCart = async p => {
  try {
    await addToCart({ productId: p.id, quantity: 1 })
    ElMessage.success(`已将「${p.productName}」加入购物车`)
    appStore.refreshCartCount()
  } catch (e) {
    // 拦截器已提示
  }
}

const toggleStatus = async p => {
  const next = p.status === 0 ? 1 : 0
  try {
    await updateProductStatus(p.id, next)
    ElMessage.success(next === 0 ? '商品已上架' : '商品已下架')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

const remove = async p => {
  try {
    await ElMessageBox.confirm(`确定删除商品「${p.productName}」吗？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await deleteProduct(p.id)
    ElMessage.success('商品已删除')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(async () => {
  try {
    categoryTree.value = await getCategoryTree()
  } catch (e) {
    categoryTree.value = []
  }
  load()
})
</script>

<style scoped>
.market-banner {
  background: linear-gradient(120deg, #064e3b 0%, #047857 62%, #0f766e 100%);
  border-radius: 16px;
  padding: 22px 26px;
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  margin-bottom: 16px;
}

.banner-kicker {
  display: inline-block;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(254, 243, 199, 0.18);
  color: #fde68a;
  font-size: 11.5px;
  font-weight: 600;
}

.banner-copy h3 {
  margin: 10px 0 6px;
  font-size: 20px;
  font-weight: 700;
}

.banner-copy p {
  margin: 0;
  font-size: 13px;
  color: rgba(236, 253, 245, 0.84);
  max-width: 520px;
}

.banner-photos {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.banner-photos img {
  width: 86px;
  height: 68px;
  border-radius: 10px;
  object-fit: cover;
  border: 2px solid rgba(255, 255, 255, 0.25);
}

.category-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}

.cat-pill {
  padding: 6px 14px;
  border-radius: 999px;
  border: 1px solid var(--or-border);
  background: var(--or-surface-subtle);
  color: var(--or-text-secondary);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.15s ease;
}

.cat-pill:hover {
  border-color: var(--or-emerald);
  color: var(--or-emerald);
}

.cat-pill.active {
  background: var(--or-emerald);
  border-color: var(--or-emerald);
  color: #ffffff;
  font-weight: 600;
}

.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(256px, 1fr));
  gap: 18px;
  min-height: 160px;
}

.product-card {
  border: 1px solid var(--or-border);
  border-radius: 14px;
  overflow: hidden;
  background: var(--or-surface);
  display: flex;
  flex-direction: column;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.product-card:hover {
  transform: translateY(-3px);
  border-color: #a7d5c7;
  box-shadow: var(--or-shadow-md);
}

.product-card.unavailable .cover img {
  filter: grayscale(45%) opacity(0.8);
}

.cover {
  aspect-ratio: 4 / 3;
  background: var(--or-surface-subtle);
  position: relative;
  overflow: hidden;
  cursor: pointer;
}

.cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  transition: transform 0.35s ease;
}

.product-card:hover .cover img {
  transform: scale(1.04);
}

.cover-fallback {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 34px;
  color: var(--or-text-muted);
}

.origin-pill {
  position: absolute;
  left: 10px;
  top: 10px;
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(17, 24, 39, 0.68);
  backdrop-filter: blur(6px);
  color: #ffffff;
  font-size: 11px;
  font-weight: 500;
}

.status-overlay {
  position: absolute;
  right: 10px;
  top: 10px;
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(75, 85, 99, 0.88);
  color: #ffffff;
  font-size: 11px;
  font-weight: 600;
}

.status-overlay.danger {
  background: rgba(220, 38, 38, 0.9);
}

.body {
  padding: 14px 16px 16px;
  display: flex;
  flex-direction: column;
  flex: 1;
}

.top-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 6px;
}

.merchant-tag {
  font-size: 11.5px;
  color: var(--or-text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.trace-badge {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  font-size: 11px;
  font-weight: 600;
  color: var(--or-emerald);
  background: var(--or-emerald-soft);
  padding: 2px 7px;
  border-radius: 999px;
  flex-shrink: 0;
}

.trace-badge.muted {
  color: var(--or-text-muted);
  background: #f3f4f6;
}

.name {
  margin: 0;
  font-size: 15.5px;
  font-weight: 700;
  color: var(--or-text);
  cursor: pointer;
  line-height: 1.35;
}

.name:hover {
  color: var(--or-emerald);
}

.spec {
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--or-text-secondary);
}

.price-row {
  margin-top: 12px;
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}

.price-group {
  color: var(--or-citrus);
  display: flex;
  align-items: baseline;
}

.currency {
  font-size: 13px;
  font-weight: 700;
}

.price {
  font-size: 21px;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.per {
  font-size: 12px;
  color: var(--or-text-muted);
  margin-left: 2px;
}

.sales {
  font-size: 12px;
  color: var(--or-text-muted);
}

.actions {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid #f1f3f5;
  display: flex;
  gap: 8px;
}

.cart-btn {
  flex: 1;
}

.actions .el-button {
  margin-left: 0;
}

@media (max-width: 900px) {
  .banner-photos {
    display: none;
  }
}
</style>
