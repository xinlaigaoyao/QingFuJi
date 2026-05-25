<template>
  <div class="overlay" @click.self="$emit('close')">
    <div class="modal">
      <h3>{{ isEdit ? '编辑交易' : '新增交易' }}</h3>
      <form @submit.prevent="submit">
        <div class="row">
          <label>金额</label>
          <input v-model.number="form.amount" type="number" step="0.01" required />
        </div>
        <div class="row">
          <label>商户</label>
          <input v-model="form.merchant" type="text" />
        </div>
        <div class="row">
          <label>类型</label>
          <select v-model="form.type">
            <option value="expense">支出</option>
            <option value="income">收入</option>
          </select>
        </div>
        <div class="row">
          <label>账户</label>
          <select v-model="form.account_type">
            <option value="wechat">微信</option>
            <option value="alipay">支付宝</option>
            <option value="bank_card">银行卡</option>
            <option value="cash">现金</option>
          </select>
        </div>
        <div class="row">
          <label>分类</label>
          <select v-model="form.category_id">
            <option :value="null">自动</option>
            <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.icon }} {{ c.name }}</option>
          </select>
        </div>
        <div class="row">
          <label>时间</label>
          <input v-model="form.transaction_time" type="datetime-local" required />
        </div>
        <div class="row">
          <label>备注</label>
          <input v-model="form.note" type="text" />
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

const props = defineProps<{
  categories: any[]
  initial?: any
}>()

const emit = defineEmits<{ close: []; save: [data: any] }>()

const isEdit = !!props.initial

const form = reactive({
  amount: props.initial?.amount ?? 0,
  merchant: props.initial?.merchant ?? '',
  type: props.initial?.type ?? 'expense',
  account_type: props.initial?.account_type ?? 'wechat',
  category_id: props.initial?.category_id ?? null,
  transaction_time: props.initial?.transaction_time?.slice(0, 16) ?? new Date().toISOString().slice(0, 16),
  note: props.initial?.note ?? '',
})

function submit() {
  emit('save', { ...form })
}
</script>

<style scoped>
.overlay { position: fixed; inset: 0; background: rgba(0,0,0,0.3); display: flex; align-items: center; justify-content: center; z-index: 100; }
.modal { background: #fff; border-radius: 12px; padding: 24px; width: 420px; max-height: 90vh; overflow-y: auto; }
h3 { margin-bottom: 16px; }
.row { margin-bottom: 12px; }
.row label { display: block; font-size: 13px; color: #636e72; margin-bottom: 4px; }
.row input, .row select { width: 100%; padding: 8px 12px; border: 1px solid #ddd; border-radius: 6px; font-size: 14px; }
.actions { display: flex; gap: 8px; justify-content: flex-end; margin-top: 16px; }
.btn-cancel { padding: 8px 16px; background: #dfe6e9; border: none; border-radius: 6px; cursor: pointer; }
.btn-save { padding: 8px 16px; background: #0984e3; color: #fff; border: none; border-radius: 6px; cursor: pointer; }
</style>
