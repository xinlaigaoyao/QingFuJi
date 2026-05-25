import client from './client'

export function fetchCategories() {
  return client.get('/categories')
}
export function createCategory(data: any) {
  return client.post('/categories', data)
}
export function updateCategory(id: number, data: any) {
  return client.put(`/categories/${id}`, data)
}
export function deleteCategory(id: number) {
  return client.delete(`/categories/${id}`)
}
