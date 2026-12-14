import request from '@/utils/request'

export const listNotifications = () => request.get('/notifications')
export const unreadCount = () => request.get('/notifications/unread-count')
export const markRead = id => request.put(`/notifications/${id}/read`)
export const markAllRead = () => request.put('/notifications/read-all')
