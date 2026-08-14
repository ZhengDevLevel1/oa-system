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

// ========== 职位 ==========
export function getPositionList(companyId) {
  return request.get('/position/list', { params: { companyId } })
}
export function addPosition(data) {
  return request.post('/position/add', data)
}
export function updatePosition(data) {
  return request.put('/position/update', data)
}
export function deletePosition(id) {
  return request.delete(`/position/${id}`)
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

// ========== 菜单数据范围 ==========
export function getScopeByDeptMenu(deptId, menuCode) {
  return request.get(`/menu/scope/${deptId}/${menuCode}`)
}
export function getAllScopesByDept(deptId) {
  return request.get(`/menu/scope/all/${deptId}`)
}
export function saveScope(data) {
  return request.post('/menu/scope/save', data)
}

// ========== 菜单方案 ==========
export function getMenuSchemeList(companyId) {
  return request.get('/menu-scheme/list', { params: { companyId } })
}
export function getMenuSchemeDetail(id) {
  return request.get(`/menu-scheme/${id}`)
}
export function addMenuScheme(data) {
  return request.post('/menu-scheme/add', data)
}
export function updateMenuScheme(data) {
  return request.put('/menu-scheme/update', data)
}
export function deleteMenuScheme(id) {
  return request.delete(`/menu-scheme/${id}`)
}

// ========== 数据范围方案 ==========
export function getScopeSchemeList(companyId) {
  return request.get('/scope-scheme/list', { params: { companyId } })
}
export function getScopeSchemeDetail(id) {
  return request.get(`/scope-scheme/${id}`)
}
export function addScopeScheme(data) {
  return request.post('/scope-scheme/add', data)
}
export function updateScopeScheme(data) {
  return request.put('/scope-scheme/update', data)
}
export function deleteScopeScheme(id) {
  return request.delete(`/scope-scheme/${id}`)
}
