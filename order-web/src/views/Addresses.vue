<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>收货地址</h2>
        <div class="subtitle">支持多地址，默认地址用于快速下单</div>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增地址</el-button>
    </div>

    <div class="card" v-loading="loading">
      <div v-if="list.length" class="addr-grid">
        <div v-for="a in list" :key="a.id" class="addr-card" :class="{ default: a.isDefault === 1 }">
          <div class="addr-head">
            <span class="name">{{ a.receiverName }}</span>
            <span class="phone">{{ a.receiverPhone }}</span>
            <el-tag v-if="a.isDefault === 1" size="small" type="success" effect="light">默认</el-tag>
          </div>
          <div class="addr-text">{{ a.address }}</div>
          <div class="addr-actions">
            <el-button link type="primary" @click="openEdit(a)">编辑</el-button>
            <el-button v-if="a.isDefault !== 1" link type="success" @click="setDefault(a)">设为默认</el-button>
            <el-button link type="danger" @click="remove(a)">删除</el-button>
          </div>
        </div>
      </div>
      <div v-else class="empty-block">还没有收货地址，点击右上角新增</div>
    </div>

    <AddressDialog v-model="dialogVisible" :address="editing" @saved="load" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { listAddresses, deleteAddress, setDefaultAddress } from '@/api/address'
import AddressDialog from '@/components/AddressDialog.vue'

const loading = ref(false)
const list = ref([])
const dialogVisible = ref(false)
const editing = ref(null)

const load = async () => {
  loading.value = true
  try {
    list.value = await listAddresses()
  } finally {
    loading.value = false
  }
}

const openCreate = () => {
  editing.value = null
  dialogVisible.value = true
}

const openEdit = a => {
  editing.value = a
  dialogVisible.value = true
}

const setDefault = async a => {
  await setDefaultAddress(a.id)
  ElMessage.success('已设为默认地址')
  load()
}

const remove = async a => {
  try {
    await ElMessageBox.confirm(`确定删除「${a.address}」吗？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  await deleteAddress(a.id)
  ElMessage.success('地址已删除')
  load()
}

onMounted(load)
</script>

<style scoped>
.addr-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(300px, 1fr)); gap: 14px; }

.addr-card {
  border: 1px solid var(--oc-border);
  border-radius: 12px;
  padding: 16px;
  background: #fff;
  transition: box-shadow 0.16s ease;
}
.addr-card:hover { box-shadow: 0 6px 20px rgba(15, 118, 110, 0.1); }
.addr-card.default { border-color: var(--oc-primary); background: #f6fbfa; }

.addr-head { display: flex; align-items: center; gap: 10px; }
.name { font-weight: 600; }
.phone { color: var(--oc-text-secondary); font-size: 13px; }
.addr-text { margin: 10px 0 12px; font-size: 13px; line-height: 1.6; min-height: 40px; }
.addr-actions { display: flex; gap: 4px; }
</style>
