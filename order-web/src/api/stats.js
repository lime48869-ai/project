import request from '@/utils/request'

export const getStats = () => request.get('/stats/overview')
