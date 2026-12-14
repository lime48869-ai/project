<template>
  <div class="image-upload">
    <el-upload
      v-model:file-list="fileList"
      list-type="picture-card"
      :limit="limit"
      :http-request="handleUpload"
      :on-remove="syncValue"
      :on-preview="handlePreview"
      accept="image/*"
    >
      <el-icon><Plus /></el-icon>
    </el-upload>

    <el-dialog v-model="previewVisible" width="620px" append-to-body>
      <img :src="previewUrl" alt="预览" style="width: 100%" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { uploadFile } from '@/api/file'

const props = defineProps({
  modelValue: { type: String, default: '' },
  limit: { type: Number, default: 4 }
})
const emit = defineEmits(['update:modelValue'])

const fileList = ref([])
const previewVisible = ref(false)
const previewUrl = ref('')

watch(
  () => props.modelValue,
  val => {
    const urls = (val || '').split(',').filter(Boolean)
    if (urls.length === fileList.value.length) return
    fileList.value = urls.map(url => ({ name: url.split('/').pop(), url }))
  },
  { immediate: true }
)

const handleUpload = async options => {
  try {
    const url = await uploadFile(options.file)
    options.onSuccess(url)
    syncValue()
  } catch (e) {
    options.onError(e)
    ElMessage.error('图片上传失败')
  }
}

const syncValue = () => {
  setTimeout(() => {
    const urls = fileList.value.map(f => f.response || f.url).filter(Boolean)
    emit('update:modelValue', urls.join(','))
  }, 0)
}

const handlePreview = file => {
  previewUrl.value = file.url
  previewVisible.value = true
}
</script>
