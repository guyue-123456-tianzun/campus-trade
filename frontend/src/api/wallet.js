import request from '@/utils/request'

export const getWallet = () => request.get('/api/users/me/wallet')

export const getFlows = (page = 1, size = 10) =>
  request.get('/api/users/me/wallet/flows', { params: { page, size } })

export const recharge = (amount) => request.post('/api/users/me/wallet/recharge', { amount })
