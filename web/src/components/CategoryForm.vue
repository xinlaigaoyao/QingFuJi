<template>
  <div class="overlay" @click.self="$emit('close')">
    <div class="modal">
      <h3>{{ isEdit ? '编辑分类' : '新增分类' }}</h3>
      <form @submit.prevent="submit">
        <div class="row">
          <label>图标</label>
          <input v-model="form.icon" placeholder="📦" maxlength="4" />
        </div>
        <div class="row">
          <label>名称</label>
          <input v-model="form.name" required />
        </div>
        <div class="row">
          <label>关键词 (JSON数组)</label>
          <input v-model="form.keywords" placeholder='["外卖","餐厅","小吃"]' />
        </div>
        <div class="actions">
          <button type="button" class="btn-cancel" @click="$emit('close')">取消</button>
          <button type="submit" class="btn-save">{{ isEdit ? '保存' : '创建' }}</button>
        </div>
      </form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive } from 'vue'

const props = defineProps<{ initial?: any }>()
const emit = defineEmits<{ close: []; save: [data: any] }>()

const isEdit = !!props.initial

const form = reactive({
  icon: props.initial?.icon ?? '📦',
  name: props.initial?.name ?? '',
  keywords: props.initial?.keywords ?? '[]',
  sort_order: props.initial?.sort_order ?? 0,
})

function submit() {
  emit('save', { ...form })
}
</script>

<style scoped>
.overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.modal { background: #fff; border-radius: 12px; padding: 24px; width: 400px; }
h3 { margin-bottom: 16px; }
.row { margin-bottom: 12px; }
.row label { display: block; font-size: 13px; color: #636e72; margin-bottom: 4px; }
.row input { width: 100%; padding: 8px 12px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; }
.actions { display: flex; gap: 8px; justify-content: flex-end; margin-top: 16px; }
.btn-cancel { padding: 8px 16px; background: #dfe6e9; border: none; border-radius: 6px; cursor: pointer; }
.btn-save { padding: 8px 16px; background: #0984e3; color: #fff; border: none; border-radius: 6px; cursor: pointer; }
</style>
