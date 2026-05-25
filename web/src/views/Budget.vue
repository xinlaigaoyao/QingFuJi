<template>
  <div>
    <div class="header">
      <h1>预算管理</h1>
      <button class="btn-add" @click="showForm = true">+ 新增预算</button>
    </div>
    <input type="month" v-model="month" @change="load" style="margin-bottom: 16px; padding: 6px 12px; border: 1px solid #ddd; border-radius: 6px;" />
    <div class="cards">
      <div v-for="b in budgets" :key="b.id" class="budget-card" :class="{ over: b.remaining < 0 }">
        <div class="name">{{ b.category_name }}</div>
        <div class="progress-bar">
          <div class="progress-fill" :style="{ width: Math.min(b.percentage, 100) + '%', background: b.percentage > 100 ? '#d63031' : b.percentage > 80 ? '#fdcb6e' : '#00b894' }"></div>
        </div>
        <div class="nums">
          <span>已花 {{ b.spent.toFixed(2) }}</span>
          <span>预算 {{ b.budget_amount.toFixed(2) }}</span>
        </div>
        <div class="remaining" :class="{ danger: b.remaining < 0 }">
          {{ b.remaining >= 0 ? '剩余 ' + b.remaining.toFixed(2) : '超支 ' + Math.abs(b.remaining).toFixed(2) }}
        </div>
      </div>
    </div>
    <p v-if="!budgets.length" class="empty">暂无预算，点击上方按钮创建</p>
    <BudgetForm v-if="showForm" :categories="categories" @close="showForm = false" @save="doSave" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchBudgets, createBudget } from '@/api/budgets'
import { fetchCategories } from '@/api/categories'
import BudgetForm from '@/components/BudgetForm.vue'

const now = new Date()
const month = ref(`${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`)
const budgets = ref<any[]>([])
const categories = ref<any[]>([])
const showForm = ref(false)

async function load() {
  const [b, c] = await Promise.all([fetchBudgets(month.value), fetchCategories()])
  budgets.value = b.data
  categories.value = c.data
}

async function doSave(data: any) {
  await createBudget(data)
  showForm.value = false
  load()
}

onMounted(load)
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.btn-add { padding: 8px 20px; background: #0984e3; color: #fff; border: none; border-radius: 8px; cursor: pointer; }
.cards { display: grid; gap: 16px; }
.budget-card { background: #fff; border-radius: 12px; padding: 20px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.budget-card.over { border: 2px solid #d63031; }
.name { font-weight: 600; margin-bottom: 12px; }
.progress-bar { height: 10px; background: #f0f0f0; border-radius: 5px; overflow: hidden; margin-bottom: 8px; }
.progress-fill { height: 100%; border-radius: 5px; transition: width 0.3s; }
.nums { display: flex; justify-content: space-between; font-size: 13px; color: #636e72; margin-bottom: 4px; }
.remaining { font-size: 15px; font-weight: 600; color: #00b894; }
.remaining.danger { color: #d63031; }
.empty { color: #b2bec3; text-align: center; padding: 40px 0; }
</style>
