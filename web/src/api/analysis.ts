import client from './client'

export function fetchSummary(month: string) {
  return client.get('/analysis/summary', { params: { month } })
}
export function fetchCategoryBreakdown(month: string) {
  return client.get('/analysis/category', { params: { month } })
}
export function fetchTrend(months: number = 6) {
  return client.get('/analysis/trend', { params: { months } })
}
export function fetchBudgetStatus(month: string) {
  return client.get('/analysis/budget-status', { params: { month } })
}
