import request from '@/utils/request'

export const getMe = () => request.get('/api/users/me')

export const updateMe = (data) => request.put('/api/users/me', data)

export const changePassword = (data) => request.put('/api/users/me/password', data)

