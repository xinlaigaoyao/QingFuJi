<template>
  <div>
    <div class="header">
      <h1>分类管理</h1>
      <button class="btn-add" @click="openForm()">+ 新增</button>
    </div>
    <div class="grid">
      <div v-for="c in categories" :key="c.id" class="cat-card">
        <span class="icon">{{ c.icon }}</span>
        <div class="info">
          <strong>{{ c.name }}</strong>
          <small v-if="c.is_system" class="sys">系统</small>
          <div class="kw">{{ parsedKeywords(c.keywords).join(', ') || '无关键词' }}</div>
        </div>
        <div class="ops">
          <button @click="openForm(c)">✏️</button>
          <button v-if="!c.is_system" @click="doDelete(c.id)">🗑️</button>
        </div>
      </div>
    </div>
    <CategoryForm v-if="showForm" :initial="editItem" @close="showForm = false" @save="doSave" />
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { fetchCategories, createCategory, updateCategory, deleteCategory } from '@/api/categories'
import CategoryForm from '@/components/CategoryForm.vue'

const categories = ref<any[]>([])
const showForm = ref(false)
const editItem = ref<any>(null)

function parsedKeywords(kw: string) {
  try { return JSON.parse(kw) } catch { return [] }
}

async function load() {
  const res = await fetchCategories()
  categories.value = res.data
}

function openForm(item?: any) {
  editItem.value = item || null
  showForm.value = true
}

async function doSave(data: any) {
  if (editItem.value) {
    await updateCategory(editItem.value.id, data)
  } else {
    await createCategory(data)
  }
  showForm.value = false
  load()
}

async function doDelete(id: number) {
  if (!confirm('确认删除？')) return
  await deleteCategory(id)
  load()
}

onMounted(load)
</script>

<style scoped>
.header { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.btn-add { padding: 8px 20px; background: #0984e3; color: #fff; border: none; border-radius: 8px; cursor: pointer; }
.grid { display: grid; gap: 12px; }
.cat-card { background: #fff; border-radius: 12px; padding: 16px; display: flex; align-items: center; gap: 12px; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.icon { font-size: 28px; }
.info { flex: 1; }
.info strong { font-size: 15px; }
.sys { color: #0984e3; font-size: 11px; margin-left: 6px; }
.kw { font-size: 12px; color: #b2bec3; margin-top: 4px; }
.ops button { background: none; border: none; cursor: pointer; font-size: 16px; }
</style>
