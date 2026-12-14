<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>{{ isEdit ? '编辑商品' : '新增商品' }}</h2>
        <div class="subtitle">库存由「批次入库」累加，这里只维护商品基础信息</div>
      </div>
      <el-button :icon="Back" @click="$router.push('/products')">返回</el-button>
    </div>

    <div class="card form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="商品名称" prop="productName">
          <el-input v-model.trim="form.productName" maxlength="100" />
        </el-form-item>
        <el-form-item label="所属品类" prop="categoryId">
          <el-tree-select
            v-model="form.categoryId"
            :data="categoryTree"
            :props="{ label: 'name', value: 'id', children: 'children' }"
            check-strictly
            style="width: 100%"
            placeholder="请选择品类"
          />
        </el-form-item>
        <el-form-item label="规格">
          <el-input v-model="form.spec" placeholder="如：5kg / 箱" maxlength="50" />
        </el-form-item>
        <el-form-item label="单位" prop="unit">
          <el-select v-model="form.unit" style="width: 200px">
            <el-option label="箱" value="箱" />
            <el-option label="袋" value="袋" />
            <el-option label="盒" value="盒" />
            <el-option label="份" value="份" />
            <el-option label="罐" value="罐" />
            <el-option label="桶" value="桶" />
          </el-select>
        </el-form-item>
        <el-form-item label="单价（元）" prop="price">
          <el-input-number v-model="form.price" :min="0.01" :precision="2" :step="1" style="width: 220px" />
        </el-form-item>
        <el-form-item label="产地基地">
          <el-select v-model="form.baseId" placeholder="请选择产地" clearable style="width: 100%">
            <el-option v-for="b in bases" :key="b.id" :label="`${b.baseName}（${b.location}）`" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="商品简介">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="1000" show-word-limit />
        </el-form-item>
        <el-form-item label="封面图">
          <ImageUpload v-model="form.coverUrl" :limit="1" />
        </el-form-item>
        <el-form-item label="上架状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="0">上架</el-radio>
            <el-radio :value="1">下架</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
          <el-button @click="$router.push('/products')">取消</el-button>
        </el-form-item>
      </el-form>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Back } from '@element-plus/icons-vue'
import { getCategoryTree } from '@/api/category'
import { getProduct, createProduct, updateProduct } from '@/api/product'
import { listBases } from '@/api/base'
import ImageUpload from '@/components/ImageUpload.vue'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const submitting = ref(false)
const categoryTree = ref([])
const bases = ref([])

const isEdit = computed(() => !!route.params.id)

const form = reactive({
  id: null,
  productName: '',
  categoryId: null,
  spec: '',
  unit: '箱',
  price: 10,
  baseId: null,
  description: '',
  coverUrl: '',
  status: 0
})

const rules = {
  productName: [{ required: true, message: '请输入商品名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择品类', trigger: 'change' }],
  price: [{ required: true, message: '请输入价格', trigger: 'blur' }]
}

const loadBases = async () => {
  bases.value = await listBases().catch(() => [])
}

onMounted(async () => {
  try {
    categoryTree.value = await getCategoryTree()
    await loadBases()
  } catch (e) {
    categoryTree.value = []
  }
  if (isEdit.value) {
    try {
      const p = await getProduct(route.params.id)
      Object.assign(form, {
        id: p.id,
        productName: p.productName,
        categoryId: p.categoryId,
        spec: p.spec || '',
        unit: p.unit || '箱',
        price: p.price,
        baseId: p.baseId,
        description: p.description || '',
        coverUrl: p.coverUrl || '',
        status: p.status
      })
    } catch (e) {
      router.replace('/products')
    }
  }
})

const submit = () => {
  formRef.value.validate(async valid => {
    if (!valid) return
    submitting.value = true
    try {
      if (isEdit.value) {
        await updateProduct(form.id, form)
        ElMessage.success('商品已更新')
      } else {
        await createProduct(form)
        ElMessage.success('商品创建成功')
      }
      router.push('/products')
    } catch (e) {
      // 拦截器已提示
    } finally {
      submitting.value = false
    }
  })
}
</script>

<style scoped>
.form-card { max-width: 760px; }
</style>
