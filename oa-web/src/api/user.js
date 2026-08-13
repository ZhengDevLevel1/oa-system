import request from '@/utils/request'

export function getUserList(params) {
  return request.get('/user/list', { params })
}

export function getUserById(id) {
  return request.get(`/user/${id}`)
}

export function addUser(data) {
  return request.post('/user/add', data)
}

export function updateUser(data) {
  return request.put('/user/update', data)
}

export function deleteUser(id) {
  return request.delete(`/user/${id}`)
}

export function getDeptList() {
  return request.get('/dept/list')
}

export function addDept(data) {
  return request.post('/dept/add', data)
}

export function updateDept(data) {
  return request.put('/dept/update', data)
}

export function deleteDept(id) {
  return request.delete(`/dept/${id}`)
}