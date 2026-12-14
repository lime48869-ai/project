<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>支付流水</h2>
        <div class="subtitle">模拟支付与退款流水，按角色数据范围展示</div>
      </div>
    </div>

    <div class="card">
      <SearchBar @search="handleSearch" @reset="handleReset">
        <el-input v-model="query.orderId" placeholder="订单 ID" clearable style="width: 180px" />
        <el-select v-model="query.type" placeholder="全部类型" clearable style="width: 150px">
          <el-option label="支付" value="PAY" />
          <el-option label="退款" value="REFUND" />
        </el-select>
      </SearchBar>

      <el-table v-loading="loading" :data="list" size="default">
        <el-table-column prop="payNo" label="流水号" width="220">
          <template #default="{ row }"><span class="mono">{{ row.payNo }}</span></template>
        </el-table-column>
        <el-table-column prop="orderId" label="订单 ID" width="100" align="center" />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag :type="row.type === 'PAY' ? 'success' : 'danger'" effect="light" size="small">
              {{ row.typeName }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="130">
          <template #default="{ row }">
            <b :class="row.type === 'REFUND' ? 'text-danger' : ''">
              {{ row.type === 'REFUND' ? '-' : '+' }}{{ money(row.amount) }}
            </b>
          </template>
        </el-table-column>
        <el-table-column prop="payMethod" label="方式" width="100" />
        <el-table-column prop="status" label="状态" width="100" />
        <el-table-column prop="paidTime" label="时间" width="170" />
        <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip />
        <template #empty><div class="empty-block">暂无流水</div></template>
      </el-table>

      <Pagination v-model:page="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="load" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { pagePayments } from '@/api/payment'
import { money } from '@/utils/format'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'

defineOptions({ name: 'Payments' })

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, orderId: '', type: '' })

const load = async () => {
  loading.value = true
  try {
    const params = { ...query }
    if (!params.orderId) delete params.orderId
    if (!params.type) delete params.type
    const data = await pagePayments(params)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { query.pageNum = 1; load() }
const handleReset = () => { query.orderId = ''; query.type = ''; handleSearch() }

onMounted(load)
</script>
