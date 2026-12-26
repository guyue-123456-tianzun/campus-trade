import request from '@/utils/request'

export const getCategories = () => request.get('/api/categories/tree')

export const getItems = (params) => request.get('/api/items', { params })

export const getItemDetail = (id) => request.get(`/api/items/${id}`)

export const createItem = (data) => request.post('/api/items', data)

export const updateItem = (id, data) => request.put(`/api/items/${id}`, data)

export const offShelfItem = (id) => request.put(`/api/items/${id}/off-shelf`)

export const relistItem = (id) => request.put(`/api/items/${id}/relist`)

export const deleteItem = (id) => request.delete(`/api/items/${id}`)

export const getMyItems = (params) => request.get('/api/users/me/items', { params })

export const addFavorite = (itemId) => request.post(`/api/favorites/${itemId}`)

export const removeFavorite = (itemId) => request.delete(`/api/favorites/${itemId}`)

export const getFavorites = (params) => request.get('/api/favorites', { params })

// ---------- 管理后台 ----------

export const adminGetItems = (params) => request.get('/api/admin/items', { params })

export const adminAuditItem = (id, data) => request.put(`/api/admin/items/${id}/audit`, data)

export const adminOffShelfItem = (id, data) => request.put(`/api/admin/items/${id}/off-shelf`, data)
