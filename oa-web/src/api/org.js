import request from '@/utils/request'

// ========== 公司 ==========
export function getCompanyList() {
  return request.get('/company/list')
}
export function addCompany(data) {
  return request.post('/company/add', data)
}
export function updateCompany(data) {
  return request.put('/company/update', data)
}
export function deleteCompany(id) {
  return request.delete(`/company/${id}`)
}

// ========== 部门 ==========
export function getDeptTree(companyId) {
  return request.get('/dept/tree', { params: { companyId } })
}
export function getDeptList(companyId) {
  return request.get('/dept/list', { params: { companyId } })
}
export function getDeptById(id) {
  return request.get(`/dept/${id}`)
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

// ========== 菜单权限 ==========
export function getMenuList() {
  return request.get('/menu/list')
}
export function getMenusByDept(deptId) {
  return request.get(`/menu/dept/${deptId}`)
}
export function assignMenus(data) {
  return request.post('/menu/assign', data)
}
