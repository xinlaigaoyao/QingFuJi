<template>
  <div class="overlay" @click.self="$emit('close')">
    <div class="modal">
      <h3>设置预算</h3>
      <form @submit.prevent="submit">
        <div class="row">
          <label>月份</label>
          <input v-model="form.month" type="month" required />
        </div>
        <div class="row">
          <label>分类</label>
          <select v-model="form.category_id">
            <option :value="null">总预算</option>
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
          </select>
        </div>
        <div class="row">
          <label>预算金额</label>
          <input v-model.number="form.amount" type="number" step="0.01" required />
        </div>
        <div class="actions">
          <button type="button" class="btn-cancel" @click="$emit('close')">取消</button>
          <button type="submit" class="btn-save">保存</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'

const props = defineProps<{ categories: any[] }>()
const emit = defineEmits<{ close: []; save: [data: any] }>()

const now = new Date()
const form = reactive({
  month: `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`,
  category_id: null as number | null,
  amount: 0,
})

function submit() {
  emit('save', { ...form })
}
</script>

<style scoped>
.overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.modal { background: #fff; border-radius: 12px; padding: 24px; width: 380px; }
h3 { margin-bottom: 16px; }
.row { margin-bottom: 12px; }
.row label { display: block; font-size: 13px; color: #636e72; margin-bottom: 4px; }
.row input, .row select { width: 100%; padding: 8px 12px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; }
.actions { display: flex; gap: 8px; justify-content: flex-end; margin-top: 16px; }
.btn-cancel { padding: 8px 16px; background: #dfe6e9; border: none; border-radius: 6px; cursor: pointer; }
.btn-save { padding: 8px 16px; background: #0984e3; color: #fff; border: none; border-radius: 6px; cursor: pointer; }
</style>
