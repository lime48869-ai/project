import request from '@/utils/request'

export const listTasks = params => request.get('/delivery/tasks', { params })
export const myTasks = () => request.get('/delivery/my')
export const taskByOrder = orderId => request.get(`/delivery/order/${orderId}`)
export const claimTask = id => request.post(`/delivery/tasks/${id}/claim`)
export const completeTask = id => request.post(`/delivery/tasks/${id}/complete`)
export const rejectTask = (id, reason) => request.post(`/delivery/tasks/${id}/reject`, { reason })
