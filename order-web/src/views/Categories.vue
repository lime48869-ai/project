<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>品类管理</h2>
        <div class="subtitle">两级品类树，商品需挂载到二级品类</div>
      </div>
      <el-button type="primary" :icon="Plus" @click="openCreate(null)">新建一级品类</el-button>
    </div>

    <div class="card">
      <el-table
        v-loading="loading"
        :data="tree"
        row-key="id"
        default-expand-all
        :tree-props="{ children: 'children' }"
      >
        <el-table-column prop="name" label="品类名称" min-width="240">
          <template #default="{ row }">
            <span class="cat-name">
              <span class="cat-badge" :class="{ root: !row.parentId }">
                <el-icon><Folder v-if="!row.parentId" /><PriceTag v-else /></el-icon>
              </span>
              {{ row.name }}
            </span>
          </template>
        </el-table-column>
        <el-table-column prop="id" label="ID" width="90" align="center" />
        <el-table-column prop="sort" label="排序" width="90" align="center" />
        <el-table-column label="层级" width="100" align="center">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.parentId ? '二级' : '一级' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button v-if="!row.parentId" link type="primary" @click="openCreate(row)">添加子品类</el-button>
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty><div class="empty-block">暂无品类</div></template>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="460px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="品类名称" prop="name">
          <el-input v-model.trim="form.name" />
        </el-form-item>
        <el-form-item label="上级品类">
          <el-select v-model="form.parentId" style="width: 100%" :disabled="lockParent">
            <el-option label="（无，作为一级品类）" :value="0" />
            <el-option v-for="c in roots" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="可填 emoji，如 🥝" maxlength="8" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="0" :max="999" style="width: 100%" />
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Folder, PriceTag } from '@element-plus/icons-vue'
import { getCategoryTree, createCategory, updateCategory, deleteCategory } from '@/api/category'

const loading = ref(false)
const submitting = ref(false)
const tree = ref([])
const dialogVisible = ref(false)
const lockParent = ref(false)
const formRef = ref()
const form = reactive({ id: null, name: '', parentId: 0, sort: 0, icon: '' })

const rules = { name: [{ required: true, message: '请输入品类名称', trigger: 'blur' }] }

const roots = computed(() => tree.value.filter(t => !t.parentId))
const dialogTitle = computed(() => (form.id ? '编辑品类' : form.parentId ? '新建子品类' : '新建一级品类'))

const load = async () => {
  loading.value = true
  try {
    tree.value = await getCategoryTree()
  } finally {
    loading.value = false
  }
}

const openCreate = parent => {
  Object.assign(form, { id: null, name: '', parentId: parent ? parent.id : 0, sort: 0, icon: '' })
  lockParent.value = !!parent
  dialogVisible.value = true
}

const openEdit = row => {
  Object.assign(form, row)
  lockParent.value = false
  dialogVisible.value = true
}

const submit = () => {
  formRef.value.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      if (form.id) {
        await updateCategory(form.id, form)
        ElMessage.success('品类已更新')
      } else {
        await createCategory(form)
        ElMessage.success('品类已创建')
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

const remove = async row => {
  try {
    await ElMessageBox.confirm(`确定删除品类「${row.name}」吗？`, '删除确认', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await deleteCategory(row.id)
    ElMessage.success('品类已删除')
    load()
  } catch (e) {
    // 存在子品类或商品时后端拒绝
  }
}

onMounted(load)
</script>

<style scoped>
.cat-name { display: inline-flex; align-items: center; gap: 8px; font-weight: 500; }
.cat-badge {
  width: 24px; height: 24px; border-radius: 6px; background: var(--or-surface-subtle);
  color: var(--or-text-secondary); display: inline-flex; align-items: center; justify-content: center; font-size: 13px;
}
.cat-badge.root { background: var(--or-emerald-soft); color: var(--or-emerald); }
</style>
