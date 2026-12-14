import request from '@/utils/request'

export const pageProducts = params => request.get('/products', { params })
export const getProduct = id => request.get(`/products/${id}`)
export const createProduct = data => request.post('/products', data)
export const updateProduct = (id, data) => request.put(`/products/${id}`, data)
export const deleteProduct = id => request.delete(`/products/${id}`)
export const updateProductStatus = (id, status) => request.put(`/products/${id}/status`, null, { params: { status } })
