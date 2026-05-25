import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'Login', component: () => import('@/views/Login.vue') },
    {
      path: '/',
      component: () => import('@/components/AppLayout.vue'),
      children: [
        { path: '', name: 'Dashboard', component: () => import('@/views/Dashboard.vue') },
        { path: 'transactions', name: 'Transactions', component: () => import('@/views/Transactions.vue') },
        { path: 'analysis', name: 'Analysis', component: () => import('@/views/Analysis.vue') },
        { path: 'budget', name: 'Budget', component: () => import('@/views/Budget.vue') },
        { path: 'categories', name: 'Categories', component: () => import('@/views/Categories.vue') },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.name !== 'Login' && !auth.isLoggedIn) return { name: 'Login' }
  if (to.name === 'Login' && auth.isLoggedIn) return { name: 'Dashboard' }
})

export default router
