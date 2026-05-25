import client from './client'

export function fetchBudgets(month: string) {
  return client.get('/budgets', { params: { month } })
}
export function createBudget(data: any) {
  return client.post('/budgets', data)
}
