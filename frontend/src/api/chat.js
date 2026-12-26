import request from '@/utils/request'

export const getSessions = () => request.get('/api/chat/sessions')

export const openChatSession = (data) => request.post('/api/chat/sessions', data)

export const getMessages = (sessionId, params) => request.get(`/api/chat/sessions/${sessionId}/messages`, { params })

export const markReadHttp = (sessionId, lastMsgId) => request.put(`/api/chat/sessions/${sessionId}/read`, { lastMsgId })

export const getUnreadCount = () => request.get('/api/chat/unread-count')

export const sendChatMessageHttp = (data) => request.post('/api/chat/messages', data)
