import request from '@/utils/request'

export const pagePayments = params => request.get('/payments', { params })
export const paymentsByOrder = orderId => request.get(`/payments/order/${orderId}`)
