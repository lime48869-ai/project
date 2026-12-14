<template>
  <el-dialog v-model="visible" :title="form.id ? '编辑地址' : '新增地址'" width="480px" @closed="onClosed">
    <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
      <el-form-item label="收货人" prop="receiverName">
        <el-input v-model.trim="form.receiverName" maxlength="20" />
      </el-form-item>
      <el-form-item label="手机号" prop="receiverPhone">
        <el-input v-model.trim="form.receiverPhone" maxlength="11" />
      </el-form-item>
      <el-form-item label="地址" prop="address">
        <el-input v-model.trim="form.address" type="textarea" :rows="2" placeholder="校区 / 楼栋 / 门牌" />
      </el-form-item>
      <el-form-item label="默认地址">
        <el-switch v-model="form.isDefault" :active-value="1" :inactive-value="0" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { createAddress, updateAddress } from '@/api/address'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  address: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'saved'])

const visible = computed({
  get: () => props.modelValue,
  set: val => emit('update:modelValue', val)
})

const formRef = ref()
const saving = ref(false)
const form = reactive({
  id: null,
  receiverName: '',
  receiverPhone: '',
  address: '',
  isDefault: 0
})

const rules = {
  receiverName: [{ required: true, message: '请输入收货人', trigger: 'blur' }],
  receiverPhone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  address: [{ required: true, message: '请输入收货地址', trigger: 'blur' }]
}

const fill = () => {
  const a = props.address
  form.id = a ? a.id : null
  form.receiverName = a ? a.receiverName : ''
  form.receiverPhone = a ? a.receiverPhone : ''
  form.address = a ? a.address : ''
  form.isDefault = a ? a.isDefault : 0
}

watch(visible, val => {
  if (val) {
    fill()
    formRef.value && formRef.value.clearValidate()
  }
})

const onClosed = () => formRef.value && formRef.value.clearValidate()

const submit = () => {
  formRef.value.validate(async valid => {
    if (!valid) return
    saving.value = true
    try {
      if (form.id) {
        await updateAddress(form.id, form)
        ElMessage.success('地址已更新')
      } else {
        await createAddress(form)
        ElMessage.success('地址已添加')
      }
      visible.value = false
      emit('saved')
    } catch (e) {
      // 拦截器已提示
    } finally {
      saving.value = false
    }
  })
}
</script>
