import request from '@/utils/request'

export const getMe = () => request.get('/api/users/me')

export const updateMe = (data) => request.put('/api/users/me', data)

export const changePassword = (data) => request.put('/api/users/me/password', data)

export const sendCertCode = (email) => request.post('/api/users/me/certification/code', { email })

export const certify = (email, code) => request.post('/api/users/me/certification', { email, code })

export const uploadImage = (file) => {
  const form = new FormData()
  form.append('file', file)
  return request.post('/api/files/upload', form)
}
