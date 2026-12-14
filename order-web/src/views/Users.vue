<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>用户管理</h2>
        <div class="subtitle">平台共 {{ total }} 个账号，可启停与重置信息</div>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate">新增用户</el-button>
    </div>

    <div class="card">
      <SearchBar @search="handleSearch" @reset="handleReset">
        <el-input v-model="query.keyword" placeholder="用户名 / 姓名 / 机构" clearable style="width: 220px" />
        <el-select v-model="query.role" placeholder="全部角色" clearable style="width: 160px">
          <el-option v-for="(label, value) in ROLE_LABELS" :key="value" :label="label" :value="value" />
        </el-select>
        <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
          <el-option label="正常" :value="0" />
          <el-option label="已禁用" :value="1" />
        </el-select>
      </SearchBar>

      <el-table v-loading="loading" :data="list" size="default">
        <el-table-column label="用户" min-width="200">
          <template #default="{ row }">
            <div class="user-cell">
              <div class="avatar">{{ (row.realName || row.username).slice(0, 1) }}</div>
              <div>
                <div class="name">{{ row.realName }}</div>
                <div class="muted mono">{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="roleName" label="角色" width="130">
          <template #default="{ row }"><el-tag effect="plain" size="small">{{ row.roleName }}</el-tag></template>
        </el-table-column>
        <el-table-column prop="phone" label="手机号" width="140">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column prop="orgName" label="所属机构" min-width="200" show-overflow-tooltip>
          <template #default="{ row }">{{ row.orgName || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'danger'" effect="light" size="small">
              {{ row.status === 0 ? '正常' : '已禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="注册时间" width="170" />
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link :type="row.status === 0 ? 'danger' : 'success'" @click="toggle(row)">
              {{ row.status === 0 ? '禁用' : '启用' }}
            </el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-block">暂无用户</div></template>
      </el-table>

      <Pagination v-model:page="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="load" />
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑用户' : '新增用户'" width="480px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item v-if="!form.id" label="用户名" prop="username">
          <el-input v-model.trim="form.username" placeholder="4-20 位字母数字下划线" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码" prop="password">
          <el-input v-model="form.password" placeholder="默认 123456" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model.trim="form.realName" />
        </el-form-item>
        <el-form-item label="角色" prop="role">
          <el-select v-model="form.role" style="width: 100%">
            <el-option v-for="(label, value) in ROLE_LABELS" :key="value" :label="label" :value="value" />
          </el-select>
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model.trim="form.phone" maxlength="11" />
        </el-form-item>
        <el-form-item label="所属机构">
          <el-input v-model.trim="form.orgName" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageUsers, createUser, updateUser, updateUserStatus } from '@/api/user'
import { ROLE_LABELS } from '@/utils/format'
import SearchBar from '@/components/SearchBar.vue'
import Pagination from '@/components/Pagination.vue'

defineOptions({ name: 'Users' })

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)
const dialogVisible = ref(false)
const formRef = ref()
const query = reactive({ pageNum: 1, pageSize: 10, keyword: '', role: '', status: null })
const form = reactive({ id: null, username: '', password: '123456', realName: '', role: 'STUDENT', phone: '', orgName: '' })

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}

const load = async () => {
  loading.value = true
  try {
    const params = { ...query }
    if (params.status === null) delete params.status
    const data = await pageUsers(params)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => { query.pageNum = 1; load() }
const handleReset = () => { query.keyword = ''; query.role = ''; query.status = null; handleSearch() }

const openCreate = () => {
  Object.assign(form, { id: null, username: '', password: '123456', realName: '', role: 'STUDENT', phone: '', orgName: '' })
  dialogVisible.value = true
}

const openEdit = row => {
  Object.assign(form, { ...row, password: '' })
  dialogVisible.value = true
}

const submit = () => {
  formRef.value.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      if (form.id) {
        await updateUser(form.id, form)
        ElMessage.success('用户已更新')
      } else {
        await createUser({ username: form.username, password: form.password || '123456' }, form)
        ElMessage.success('用户已创建')
      }
      dialogVisible.value = false
      load()
    } catch (e) {
      // 拦截器已提示
    } finally {
      submitting.value = false
    }
  })
}

const toggle = async row => {
  const next = row.status === 0 ? 1 : 0
  await updateUserStatus(row.id, next)
  ElMessage.success(next === 1 ? '账号已禁用' : '账号已启用')
  load()
}

onMounted(load)
</script>

<style scoped>
.user-cell { display: flex; align-items: center; gap: 10px; }
.avatar {
  width: 34px; height: 34px; border-radius: 50%; background: #e6f5f3; color: var(--oc-primary-dark);
  display: flex; align-items: center; justify-content: center; font-weight: 600;
}
.name { font-weight: 500; }
</style>
