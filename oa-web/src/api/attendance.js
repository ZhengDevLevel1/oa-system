import request from '@/utils/request'

// ===== 自助考勤 =====
export function checkIn() {
  return request.post('/attendance/check-in')
}

export function checkOut() {
  return request.post('/attendance/check-out')
}

export function getTodayAttendance() {
  return request.get('/attendance/today')
}

export function getMonthAttendance(params) {
  return request.get('/attendance/month', { params })
}

export function getAttendanceRecord(params) {
  return request.get('/attendance/record', { params })
}

// ===== 管理考勤(查看下级) =====
export function getManageAttendanceList(params) {
  return request.get('/attendance/manage/list', { params })
}

export function getSubordinateAttendance(userId, params) {
  return request.get(`/attendance/manage/user/${userId}`, { params })
}
