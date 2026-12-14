import request from '@/utils/request'

export const inboundBatch = data => request.post('/product-batches', data)
export const pageBatches = params => request.get('/product-batches', { params })
export const updateBatchStatus = (id, status) => request.put(`/product-batches/${id}/status`, null, { params: { status } })
export const syncRecalledBatches = (limit = 200) => request.post('/product-batches/recall-sync', null, { params: { limit } })
export const availableBatches = productId => request.get(`/product-batches/product/${productId}`)
