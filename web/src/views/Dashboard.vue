<template>
  <div>
    <div class="header">
      <h1>仪表盘</h1>
      <input type="month" v-model="month" @change="load" />
    </div>
    <div class="cards">
      <AmountCard label="本月支出" :amount="summary.total_expense" color="#e17055" />
      <AmountCard label="本月收入" :amount="summary.total_income" color="#00b894" />
      <AmountCard label="交易笔数" :amount="summary.transaction_count" color="#0984e3" />
    </div>
    <div class="grid">
      <div class="panel">
        <h3>分类占比</h3>
        <PieChart v-if="pieData.length" :data="pieData" />
        <p v-else class="empty">暂无数据</p>
      </div>
      <div class="panel">
        <h3>最近交易</h3>
        <table v-if="recent.length">
          <tr v-for="t in recent" :key="t.id">
            <td>{{ t.merchant || '-' }}</td>
            <td :class="{ income: t.type === 'income' }">
              {{ t.type === 'income' ? '+' : '-' }}{{ t.amount.toFixed(2) }}
            </td>
            <td class="cat">{{ t.category_name || '未分类' }}</td>
            <td class="time">{{ fmtDate(t.transaction_time) }}</td>
          </tr>
        </table>
        <p v-else class="empty">暂无交易</p>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { fetchSummary, fetchCategoryBreakdown } from '@/api/analysis'
import { fetchTransactions } from '@/api/transactions'
import AmountCard from '@/components/AmountCard.vue'
import PieChart from '@/components/PieChart.vue'

const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const summary = reactive({ total_expense: 0, total_income: 0, transaction_count: 0 })
const pieData = ref<{ name: string; value: number }[]>([])
const recent = ref<any[]>([])

function fmtDate(d: string) {
  if (!d) return ''
  return d.slice(0, 10)
}

async function load() {
  const [s, c, t] = await Promise.all([
    fetchSummary(month.value),
    fetchCategoryBreakdown(month.value),
    fetchTransactions({ page: 1, size: 5, month: month.value }),
  ])
  Object.assign(summary, s.data)
  pieData.value = c.data.map((x: any) => ({ name: x.category_name, value: x.amount }))
  recent.value = t.data.items
}

onMounted(load)
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 24px; }
.header h1 { font-size: 24px; }
.header input { padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px; }
.cards { display: grid; grid-template-columns: repeat(3, 1fr); gap: 16px; margin-bottom: 24px; }
.grid { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; }
.panel { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.panel h3 { margin-bottom: 16px; font-size: 16px; }
table { width: 100%; border-collapse: collapse; }
td { padding: 8px 4px; border-bottom: 1px solid #f0f0f0; font-size: 14px; }
.income { color: #00b894; font-weight: 600; }
.cat { color: #636e72; }
.time { color: #b2bec3; font-size: 13px; }
.empty { color: #b2bec3; text-align: center; padding: 40px 0; }
@media (max-width: 768px) {
  .cards { grid-template-columns: 1fr; }
  .grid { grid-template-columns: 1fr; }
}
</style>
