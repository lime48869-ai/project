<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>溯源批次入库</h2>
        <div class="subtitle">按「黔源溯」17 位溯源码校验入库，在售批次余量自动汇总为商品可售库存</div>
      </div>
      <div class="flex gap-8">
        <el-button
          v-if="userStore.isAdmin"
          type="warning"
          plain
          :icon="RefreshRight"
          :loading="syncing"
          @click="handleRecallSync"
        >
          同步溯源召回
        </el-button>
        <el-button type="primary" :icon="Plus" @click="openInbound">按溯源码入库</el-button>
      </div>
    </div>

    <div class="card">
      <SearchBar @search="handleSearch" @reset="handleReset">
        <el-input v-model="query.keyword" placeholder="溯源码 / 商品名" clearable style="width: 240px" @keyup.enter="handleSearch" />
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 150px" @change="handleSearch">
          <el-option label="在售" value="NORMAL" />
          <el-option label="待核验" value="PENDING" />
          <el-option label="已售罄" value="SOLD_OUT" />
          <el-option label="已下架" value="OFF" />
        </el-select>
      </SearchBar>

      <el-table v-loading="loading" :data="list" size="default">
        <el-table-column prop="productName" label="商品" min-width="155" show-overflow-tooltip />
        <el-table-column prop="traceCode" label="17 位溯源码" width="200">
          <template #default="{ row }">
            <el-button link type="primary" class="mono" @click="openSource(row.traceCode)">
              {{ row.traceCode }}
            </el-button>
          </template>
        </el-table-column>
        <el-table-column prop="sourceBatchNo" label="生产批次号" width="160">
          <template #default="{ row }"><span class="mono">{{ row.sourceBatchNo || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="入库 / 剩余" width="125" align="center">
          <template #default="{ row }">
            <span class="num">{{ row.inboundQuantity }}</span>
            <span class="muted"> / </span>
            <b class="num" :class="{ 'text-danger': row.remainQuantity === 0 }">{{ row.remainQuantity }}</b>
          </template>
        </el-table-column>
        <el-table-column prop="produceDate" label="生产日期" width="115" />
        <el-table-column prop="expireDate" label="保质期至" width="115" />
        <el-table-column label="状态" width="105">
          <template #default="{ row }"><StatusTag kind="batch" :status="row.status" /></template>
        </el-table-column>
        <el-table-column label="操作" width="185" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openSource(row.traceCode)">溯源档案</el-button>
            <el-button
              v-if="row.status === 'PENDING' && userStore.isAdmin"
              link
              type="success"
              @click="approvePending(row)"
            >
              核验放行
            </el-button>
            <el-button
              v-else-if="row.status === 'NORMAL' || row.status === 'OFF'"
              link
              :type="row.status === 'OFF' ? 'success' : 'warning'"
              @click="toggleOff(row)"
            >
              {{ row.status === 'OFF' ? '恢复上架' : '冻结下架' }}
            </el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-block">暂无入库批次</div></template>
      </el-table>

      <Pagination v-model:page="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="load" />
    </div>

    <el-dialog v-model="inboundVisible" title="按溯源码入库" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="选择商品" prop="productId">
          <el-select v-model="form.productId" placeholder="请选择本商户商品" filterable style="width: 100%">
            <el-option v-for="p in products" :key="p.id" :label="`${p.productName}（${p.spec || '标准规格'}）`" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="17 位溯源码" prop="traceCode">
          <el-input v-model.trim="form.traceCode" placeholder="例如 GZ202609180001231" maxlength="17" />
          <div class="hint">入库时实时调用「黔源溯」核验产品一致性与召回状态；服务不可用时降级为「待核验」。</div>
        </el-form-item>
        <el-form-item label="入库数量" prop="inboundQuantity">
          <el-input-number v-model="form.inboundQuantity" :min="1" :max="99999" style="width: 220px" />
        </el-form-item>
        <el-form-item label="保质期至">
          <el-date-picker v-model="form.expireDate" type="date" value-format="YYYY-MM-DD" placeholder="默认生产日期 + 30 天" style="width: 100%" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="inboundVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitInbound">确认入库</el-button>
      </template>
    </el-dialog>

    <SourceDrawer v-model="sourceVisible" :code="sourceCode" mode="full" />
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, RefreshRight } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { pageBatches, inboundBatch, updateBatchStatus, syncRecalledBatches } from '@/api/batch'
import { pageProducts } from '@/api/product'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'
import StatusTag from '@/components/StatusTag.vue'
import SourceDrawer from '@/components/SourceDrawer.vue'

defineOptions({ name: 'Batches' })

const userStore = useUserStore()
const loading = ref(false)
const submitting = ref(false)
const syncing = ref(false)
const list = ref([])
const total = ref(0)
const products = ref([])
const inboundVisible = ref(false)
const sourceVisible = ref(false)
const sourceCode = ref('')
const formRef = ref()

const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', status: '' })
const form = reactive({ productId: null, traceCode: '', inboundQuantity: 100, expireDate: null })

const rules = {
  productId: [{ required: true, message: '请选择商品', trigger: 'change' }],
  traceCode: [
    { required: true, message: '请输入溯源码', trigger: 'blur' },
    { len: 17, message: '溯源码应为 17 位', trigger: 'blur' }
  ],
  inboundQuantity: [{ required: true, message: '请输入入库数量', trigger: 'blur' }]
}

const load = async () => {
  loading.value = true
  try {
    const data = await pageBatches(query)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { query.pageNum = 1; load() }
const handleReset = () => { query.keyword = ''; query.status = ''; handleSearch() }

const openInbound = async () => {
  form.productId = null
  form.traceCode = ''
  form.inboundQuantity = 100
  form.expireDate = null
  inboundVisible.value = true
  if (!products.value.length) {
    const data = await pageProducts({ pageNum: 1, pageSize: 100, onlyMine: userStore.isMerchant })
    products.value = data.list
  }
}

const submitInbound = () => {
  formRef.value.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      await inboundBatch(form)
      ElMessage.success('入库成功，商品库存已同步')
      inboundVisible.value = false
      load()
    } catch (e) {
      // 拦截器已提示
    } finally {
      submitting.value = false
    }
  })
}

const approvePending = async row => {
  try {
    await ElMessageBox.confirm(`确认已核验溯源码 ${row.traceCode} 并放行上架？`, '管理员核验放行', {
      confirmButtonText: '确认放行', cancelButtonText: '取消', type: 'info'
    })
  } catch (e) {
    return
  }
  await updateBatchStatus(row.id, 'NORMAL')
  ElMessage.success('批次已放行上架，库存已累加')
  load()
}

const toggleOff = async row => {
  const next = row.status === 'OFF' ? 'NORMAL' : 'OFF'
  try {
    await updateBatchStatus(row.id, next)
    ElMessage.success(next === 'OFF' ? '批次已下架并同步扣减库存' : '批次已恢复上架并同步库存')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

const handleRecallSync = async () => {
  syncing.value = true
  try {
    const frozen = await syncRecalledBatches(200)
    ElMessage.success(frozen > 0
      ? `对账完成：已自动冻结 ${frozen} 个召回/过期批次并同步库存`
      : '对账完成：全部在售批次均正常有效')
    load()
  } catch (e) {
    // 拦截器已提示
  } finally {
    syncing.value = false
  }
}

const openSource = code => {
  sourceCode.value = code
  sourceVisible.value = true
}

onMounted(load)
</script>

<style scoped>
.hint { font-size: 12px; color: var(--or-text-muted); margin-top: 4px; line-height: 1.5; }
</style>
