import request from '@/utils/request'

export const createOrder = (itemId) => request.post('/api/orders', { itemId })

export const getBoughtOrders = (params) => request.get('/api/orders/bought', { params })

export const getSoldOrders = (params) => request.get('/api/orders/sold', { params })

export const getOrderDetail = (id) => request.get(`/api/orders/${id}`)

export const payOrder = (id) => request.post(`/api/orders/${id}/pay`)

export const generatePickupCode = (id) => request.post(`/api/orders/${id}/pickup-code`)

export const verifyPickupCode = (id, code) => request.post(`/api/orders/${id}/verify`, { code })

export const confirmOrder = (id) => request.post(`/api/orders/${id}/confirm`)

export const cancelOrder = (id) => request.post(`/api/orders/${id}/cancel`)

export const applyRefund = (id, data) => request.post(`/api/orders/${id}/refund`, data)

export const agreeRefund = (id) => request.post(`/api/orders/${id}/refund/agree`)

export const rejectRefund = (id, data) => request.post(`/api/orders/${id}/refund/reject`, data)

export const getOrderLogs = (id) => request.get(`/api/orders/${id}/logs`)

// ---------- 管理后台 ----------

export const adminGetRefunds = (params) => request.get('/api/admin/refunds', { params })

export const adminArbitrateRefund = (id, data) => request.put(`/api/admin/refunds/${id}/arbitrate`, data)

export const adminRunTask = (name) => request.post(`/api/admin/task/${name}/run`)
