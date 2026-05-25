<template>
  <div ref="chartRef" class="chart"></div>
</template>

<script setup lang="ts">
import { ref, onMounted, watch } from 'vue'
import * as echarts from 'echarts'

const props = defineProps<{
  months: string[]
  expense: number[]
  income: number[]
}>()
const chartRef = ref<HTMLElement | null>(null)

function render() {
  if (!chartRef.value) return
  const chart = echarts.init(chartRef.value)
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['支出', '收入'] },
    xAxis: { type: 'category', data: props.months },
    yAxis: { type: 'value' },
    series: [
      { name: '支出', type: 'line', data: props.expense, smooth: true, lineStyle: { color: '#e17055' }, itemStyle: { color: '#e17055' } },
      { name: '收入', type: 'line', data: props.income, smooth: true, lineStyle: { color: '#00b894' }, itemStyle: { color: '#00b894' } },
    ],
  })
}

onMounted(render)
watch(() => [props.months, props.expense, props.income], render, { deep: true })
</script>

<style scoped>
.chart { width: 100%; height: 350px; }
</style>
