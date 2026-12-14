<template>
  <div class="pagination-wrap">
    <el-pagination
      background
      layout="total, sizes, prev, pager, next, jumper"
      :total="total"
      :current-page="page"
      :page-size="pageSize"
      :page-sizes="[10, 20, 50]"
      @current-change="onPage"
      @size-change="onSize"
    />
  </div>
</template>

<script setup>
const props = defineProps({
  total: { type: Number, default: 0 },
  page: { type: Number, default: 1 },
  pageSize: { type: Number, default: 10 }
})
const emit = defineEmits(['update:page', 'update:pageSize', 'change'])

const onPage = val => {
  emit('update:page', val)
  emit('change')
}

const onSize = val => {
  emit('update:pageSize', val)
  emit('update:page', 1)
  emit('change')
}
</script>
