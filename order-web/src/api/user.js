import request from '@/utils/request'

export const pageUsers = params => request.get('/users', { params })
export const getUser = id => request.get(`/users/${id}`)
export const createUser = (params, data) => request.post('/users', data, { params })
export const updateUser = (id, data) => request.put(`/users/${id}`, data)
export const updateUserStatus = (id, status) => request.put(`/users/${id}/status`, null, { params: { status } })
export const updateProfile = data => request.put('/users/profile', data)
