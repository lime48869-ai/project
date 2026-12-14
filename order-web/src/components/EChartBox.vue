<template>
  <div ref="chartEl" class="echart-box" :style="{ height }"></div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps({
  option: { type: Object, required: true },
  height: { type: String, default: '270px' }
})

const chartEl = ref(null)
let chart = null
let observer = null

onMounted(() => {
  if (!chartEl.value) return
  chart = echarts.init(chartEl.value)
  if (props.option) chart.setOption(props.option)
  if (typeof ResizeObserver !== 'undefined') {
    observer = new ResizeObserver(() => chart && chart.resize())
    observer.observe(chartEl.value)
  }
})

watch(
  () => props.option,
  val => {
    if (chart && val) chart.setOption(val, true)
  },
  { deep: true }
)

onBeforeUnmount(() => {
  if (observer) observer.disconnect()
  if (chart) chart.dispose()
})
</script>

<style scoped>
.echart-box {
  width: 100%;
  min-height: 200px;
}
</style>
