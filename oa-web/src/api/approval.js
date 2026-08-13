import request from '@/utils/request'

// ===== 我的审批(自助) =====
export function createApproval(data) {
  return request.post('/approval/create', data)
}

export function getMyApprovals(params) {
  return request.get('/approval/list/my', { params })
}

export function getPendingApprovals(params) {
  return request.get('/approval/list/pending', { params })
}

export function approveApproval(id, data) {
  return request.post(`/approval/approve/${id}`, data)
}

export function rejectApproval(id, data) {
  return request.post(`/approval/reject/${id}`, data)
}

export function getApprovalDetail(id) {
  return request.get(`/approval/${id}`)
}

// ===== 管理审批(查看/处理下级) =====
export function getManageApprovals(params) {
  return request.get('/approval/list/manage', { params })
}

export function getManageApprovalDetail(id) {
  return request.get(`/approval/manage/${id}`)
}
