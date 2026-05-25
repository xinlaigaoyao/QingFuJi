<template>
  <div class="card" :style="{ borderTopColor: color }">
    <div class="label">{{ label }}</div>
    <div class="amount"><span class="symbol">¥</span>{{ formatted }}</div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ label: string; amount: number; color: string }>()

const formatted = computed(() => props.amount.toLocaleString('zh-CN', { minimumFractionDigits: 2 }))
</script>

<style scoped>
.card { background: #fff; border-radius: 12px; padding: 20px 24px; border-top: 4px solid; box-shadow: 0 2px 8px rgba(0,0,0,0.06); }
.label { font-size: 14px; color: #636e72; margin-bottom: 8px; }
.amount { font-size: 28px; font-weight: 700; }
.symbol { font-size: 18px; margin-right: 2px; }
</style>
