import request from '@/utils/request'

// ---------- 管理后台通用接口（T5） ----------

export const getDashboard = () => request.get('/api/admin/dashboard')

export const getAdminUsers = (params) => request.get('/api/admin/users', { params })

export const updateUserStatus = (id, data) => request.put(`/api/admin/users/${id}/status`, data)

export const getAdminOrders = (params) => request.get('/api/admin/orders', { params })

export const getAdminOrderMessages = (orderId, params) => request.get(`/api/admin/orders/${orderId}/messages`, { params })

export const getAdminReports = (params) => request.get('/api/admin/reports', { params })

export const handleAdminReport = (id, data) => request.put(`/api/admin/reports/${id}/handle`, data)
