import request from '@/utils/request'

export const ping = () => request.get('/api/ping')
