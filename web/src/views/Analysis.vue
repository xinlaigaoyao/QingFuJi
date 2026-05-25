<template>
  <div>
    <h1 class="title">趋势分析</h1>
    <div class="panel">
      <h3>近 {{ months }} 个月收支趋势</h3>
      <LineChart v-if="trendData.months.length" :months="trendData.months" :expense="trendData.expense" :income="trendData.income" />
      <p v-else class="empty">暂无数据</p>
    </div>
    <div class="panel" style="margin-top: 24px;">
      <h3>{{ month }} 分类支出对比</h3>
      <input type="month" v-model="month" @change="loadCat" style="margin-bottom: 12px; padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px;" />
      <table v-if="catData.length">
        <thead><tr><th>分类</th><th>金额</th><th>占比</th><th></th></tr></thead>
        <tbody>
          <tr v-for="c in catData" :key="c.category_id">
            <td>{{ c.category_name }}</td>
            <td>{{ c.amount.toFixed(2) }}</td>
            <td>{{ c.percentage }}%</td>
            <td><div class="bar" :style="{ width: c.percentage + '%' }"></div></td>
          </tr>
        </tbody>
      </table>
      <p v-else class="empty">暂无数据</p>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { fetchTrend, fetchCategoryBreakdown } from '@/api/analysis'
import LineChart from '@/components/LineChart.vue'

const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const months = ref(6)
const trendData = reactive({ months: [] as string[], expense: [] as number[], income: [] as number[] })
const catData = ref<any[]>([])

async function loadTrend() {
  const res = await fetchTrend(months.value)
  trendData.months = res.data.map((x: any) => x.month)
  trendData.expense = res.data.map((x: any) => x.expense)
  trendData.income = res.data.map((x: any) => x.income)
}

async function loadCat() {
  const res = await fetchCategoryBreakdown(month.value)
  catData.value = res.data
}

onMounted(() => { loadTrend(); loadCat() })
</script>

<style scoped>
.title { margin-bottom: 24px; }
.panel { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
table { width: 100%; border-collapse: collapse; margin-top: 12px; }
th, td { padding: 8px 12px; text-align: left; border-bottom: 1px solid #f0f0f0; font-size: 14px; }
th { background: #f8f9fa; }
.bar { height: 8px; background: #0984e3; border-radius: 4px; min-width: 2px; }
.empty { color: #b2bec3; text-align: center; padding: 40px 0; }
</style>
