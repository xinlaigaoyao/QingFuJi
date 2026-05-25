<template>
  <div class="login-page">
    <form class="login-card" @submit.prevent="doLogin">
      <h1>智能记账</h1>
      <p>输入访问 Token 登录</p>
      <input v-model="inputToken" type="password" placeholder="Token" />
      <button type="submit">登录</button>
      <p v-if="error" class="err">{{ error }}</p>
    </form>
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import client from '@/api/client'

const router = useRouter()
const auth = useAuthStore()
const inputToken = ref('')
const error = ref('')

async function doLogin() {
  error.value = ''
  try {
    await client.get('/health', { headers: { Authorization: `Bearer ${inputToken.value}` } })
    auth.login(inputToken.value)
    router.replace('/')
  } catch {
    error.value = 'Token 无效或网络不通'
  }
}
</script>

<style scoped>
.login-page { display: flex; align-items: center; justify-content: center; min-height: 100vh; background: #f5f6fa; }
.login-card { background: #fff; padding: 40px; border-radius: 12px; box-shadow: 0 4px 20px rgba(0,0,0,0.08); width: 360px; text-align: center; }
.login-card h1 { margin-bottom: 8px; }
.login-card p { color: #636e72; font-size: 14px; margin-bottom: 20px; }
input { width: 100%; padding: 12px; border: 1px solid #ddd; border-radius: 8px; font-size: 14px; margin-bottom: 16px; }
button { width: 100%; padding: 12px; background: #0984e3; color: #fff; border: none; border-radius: 8px; font-size: 15px; cursor: pointer; }
button:hover { background: #0770c2; }
.err { color: #d63031; margin-top: 12px; }
</style>
