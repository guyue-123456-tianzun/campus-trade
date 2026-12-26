import request from '@/utils/request'

export const createReview = (orderId, data) => request.post(`/api/orders/${orderId}/review`, data)

export const getReviewsByUser = (userId, params) => request.get('/api/reviews', { params: { userId, ...params } })

export const createReport = (data) => request.post('/api/reports', data)
