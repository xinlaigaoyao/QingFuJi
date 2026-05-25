<template>
  <div>
    <div class="header">
      <h1>交易记录</h1>
      <button class="btn-add" @click="openForm()">+ 新增</button>
    </div>
    <div class="filters">
      <input type="month" v-model="month" @change="load" />
      <select v-model="catFilter" @change="load">
        <option value="">全部分类</option>
        <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
      </select>
      <input v-model="searchText" placeholder="搜索商户..." @input="onSearch" />
    </div>
    <table>
      <thead>
        <tr>
          <th>时间</th><th>商户</th><th>金额</th><th>分类</th><th>账户</th><th>备注</th><th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="t in items" :key="t.id">
          <td>{{ fmtDate(t.transaction_time) }}</td>
          <td>{{ t.merchant || '-' }}</td>
          <td :class="{ income: t.type === 'income' }">
            {{ t.type === 'income' ? '+' : '-' }}{{ t.amount.toFixed(2) }}
          </td>
          <td>{{ t.category_name || '未分类' }}</td>
          <td>{{ acctLabel(t.account_type) }}</td>
          <td>{{ t.note }}</td>
          <td class="ops">
            <button @click="openForm(t)">✏️</button>
            <button @click="doDelete(t.id)">🗑️</button>
          </td>
        </tr>
      </tbody>
    </table>
    <div class="pager">
      <button :disabled="page <= 1" @click="page--; load()">上一页</button>
      <span>第 {{ page }} 页 / 共 {{ totalPages }} 页</span>
      <button :disabled="page >= totalPages" @click="page++; load()">下一页</button>
    </div>
    <TransactionForm v-if="showForm" :categories="categories" :initial="editItem" @close="showForm = false" @save="doSave" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchTransactions, createTransaction, updateTransaction, deleteTransaction } from '@/api/transactions'
import { fetchCategories } from '@/api/categories'
import TransactionForm from '@/components/TransactionForm.vue'

const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const catFilter = ref('')
const searchText = ref('')
const items = ref<any[]>([])
const categories = ref<any[]>([])
const page = ref(1)
const total = ref(0)
const totalPages = ref(1)
const showForm = ref(false)
const editItem = ref<any>(null)
let searchTimer: ReturnType<typeof setTimeout> | null = null

const acctLabels: Record<string, string> = { wechat: '微信', alipay: '支付宝', bank_card: '银行卡', cash: '现金' }

function acctLabel(k: string) { return acctLabels[k] || k }
function fmtDate(d: string) { if (!d) return ''; return d.slice(0, 10) }

async function load() {
  const params: any = { page: page.value, size: 20, month: month.value }
  if (catFilter.value) params.category_id = catFilter.value
  const res = await fetchTransactions(params)
  items.value = res.data.items
  total.value = res.data.total
  totalPages.value = Math.ceil(total.value / 20) || 1
}

function onSearch() {
  if (searchTimer) clearTimeout(searchTimer)
  searchTimer = setTimeout(load, 300)
}

function openForm(item?: any) {
  editItem.value = item || null
  showForm.value = true
}

async function doSave(data: any) {
  if (editItem.value) {
    await updateTransaction(editItem.value.id, data)
  } else {
    await createTransaction(data)
  }
  showForm.value = false
  load()
}

async function doDelete(id: number) {
  if (!confirm('确认删除？')) return
  await deleteTransaction(id)
  load()
}

onMounted(async () => {
  const res = await fetchCategories()
  categories.value = res.data
  load()
})
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.btn-add { padding: 8px 20px; background: #0984e3; color: #fff; border: none; border-radius: 8px; cursor: pointer; font-size: 14px; }
.filters { display: flex; gap: 8px; margin-bottom: 16px; }
.filters input, .filters select { padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; }
table { width: 100%; background: #fff; border-radius: 12px; overflow: hidden; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
th, td { padding: 10px 12px; text-align: left; border-bottom: 1px solid #f0f0f0; font-size: 14px; }
th { background: #f8f9fa; font-weight: 600; }
.income { color: #00b894; font-weight: 600; }
.ops button { background: none; border: none; cursor: pointer; }
.pager { display: flex; align-items: center; justify-content: center; gap: 16px; margin-top: 16px; }
.pager button { padding: 6px 16px; border: 1px solid #ddd; border-radius: 6px; background: #fff; cursor: pointer; }
.pager button:disabled { opacity: 0.4; cursor: default; }
@media (max-width: 768px) {
  table { font-size: 12px; }
  th, td { padding: 6px 4px; }
  .filters { flex-direction: column; }
}
</style>
