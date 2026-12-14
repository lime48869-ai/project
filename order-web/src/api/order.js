import request from '@/utils/request'

export const createOrder = data => request.post('/orders', data)
export const pageOrders = params => request.get('/orders', { params })
export const getOrder = id => request.get(`/orders/${id}`)
export const payOrder = id => request.post(`/orders/${id}/pay`)
export const cancelOrder = (id, reason) => request.post(`/orders/${id}/cancel`, null, { params: { reason } })
/** deliveryMode: PLATFORM 平台配送（默认）/ MERCHANT 商家自配送 */
export const stockOrder = (id, deliveryMode = 'PLATFORM') =>
  request.post(`/orders/${id}/stock`, null, { params: { deliveryMode } })
export const deliverOrder = id => request.post(`/orders/${id}/deliver`)
export const signOrder = id => request.post(`/orders/${id}/sign`)
export const rejectOrder = (id, reason) => request.post(`/orders/${id}/reject`, { reason })
