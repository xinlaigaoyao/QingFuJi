import client from './client'

export function fetchTransactions(params: Record<string, any>) {
  return client.get('/transactions', { params })
}
export function createTransaction(data: any) {
  return client.post('/transactions', data)
}
export function updateTransaction(id: number, data: any) {
  return client.put(`/transactions/${id}`, data)
}
export function deleteTransaction(id: number) {
  return client.delete(`/transactions/${id}`)
}
