import request from '@/utils/request'

export const listBases = () => request.get('/bases')
