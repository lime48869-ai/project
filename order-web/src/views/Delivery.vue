<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>配送任务</h2>
        <div class="subtitle">接单后订单进入「配送中」，送达或拒收后闭环；任务池仅显示脱敏收货信息</div>
      </div>
      <el-button :icon="Refresh" :loading="loading" @click="load">刷新</el-button>
    </div>

    <div class="card">
      <el-tabs v-model="tab" @tab-change="load">
        <el-tab-pane label="任务池（待接单）" name="pool" />
        <el-tab-pane label="我的配送" name="mine" />
        <el-tab-pane v-if="userStore.isAdmin" label="全部任务" name="all" />
      </el-tabs>

      <SearchBar @search="load" @reset="keyword = ''; load()">
        <el-input v-model="keyword" placeholder="订单号 / 收货人" clearable style="width: 240px" />
      </SearchBar>

      <el-table v-loading="loading" :data="list" size="default">
        <el-table-column prop="orderNo" label="订单号" width="195">
          <template #default="{ row }">
            <el-button
              v-if="row.status !== 'PENDING'"
              link type="primary" class="mono"
              @click="$router.push(`/orders/${row.orderId}`)"
            >{{ row.orderNo }}</el-button>
            <span v-else class="mono muted">{{ row.orderNo }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="merchantName" label="取货商户" min-width="150" show-overflow-tooltip />
        <el-table-column label="送达地址" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.receiverName }} · {{ row.receiverAddress }}</span>
            <el-tag v-if="row.status === 'PENDING'" size="small" type="info" class="ml-8">接单后显示完整信息</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="totalAmount" label="金额" width="100">
          <template #default="{ row }">{{ money(row.totalAmount) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }"><StatusTag kind="task" :status="row.status" /></template>
        </el-table-column>
        <el-table-column prop="claimTime" label="接单时间" width="165">
          <template #default="{ row }">{{ row.claimTime || '—' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.status === 'PENDING'"
              link type="primary"
              :disabled="!userStore.isRider"
              @click="claim(row)"
            >接单</el-button>
            <template v-if="row.status === 'CLAIMED' && userStore.isRider">
              <el-button link type="success" @click="complete(row)">确认送达</el-button>
              <el-button link type="danger" @click="reject(row)">登记拒收</el-button>
            </template>
            <span v-if="row.status === 'DELIVERED'" class="muted">已完成</span>
            <span v-if="row.status === 'REJECTED'" class="muted">已拒收</span>
          </template>
        </el-table-column>
        <template #empty><div class="empty-block">暂无配送任务</div></template>
      </el-table>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { listTasks, claimTask, completeTask, rejectTask } from '@/api/delivery'
import { money } from '@/utils/format'
import SearchBar from '@/components/SearchBar.vue'
import StatusTag from '@/components/StatusTag.vue'

const userStore = useUserStore()
const loading = ref(false)
const list = ref([])
const tab = ref('pool')
const keyword = ref('')

const load = async () => {
  loading.value = true
  try {
    if (tab.value === 'pool') {
      list.value = await listTasks({ status: 'PENDING', keyword: keyword.value })
    } else if (tab.value === 'mine') {
      const all = await listTasks({ keyword: keyword.value })
      list.value = all.filter(t => t.riderId && t.riderId === (userStore.user && userStore.user.id))
    } else {
      list.value = await listTasks({ keyword: keyword.value })
    }
  } finally {
    loading.value = false
  }
}

const claim = async row => {
  try {
    await claimTask(row.id)
    ElMessage.success('接单成功，请及时送达')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

const complete = async row => {
  try {
    await ElMessageBox.confirm('确认商品已送达并被签收？', '确认送达', {
      confirmButtonText: '确认送达', cancelButtonText: '取消', type: 'success'
    })
  } catch (e) {
    return
  }
  await completeTask(row.id)
  ElMessage.success('已送达')
  load()
}

const reject = async row => {
  let reason = ''
  try {
    const { value } = await ElMessageBox.prompt('请填写拒收原因（将自动退款并回补库存）', '登记拒收', {
      confirmButtonText: '确认拒收', cancelButtonText: '返回', inputPlaceholder: '如：包装破损'
    })
    reason = value || '商品异常'
  } catch (e) {
    return
  }
  await rejectTask(row.id, reason)
  ElMessage.success('已登记拒收并退款')
  load()
}

onMounted(load)
</script>
