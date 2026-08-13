import request from '@/utils/request'

// ===== 发送通知(广播) =====
export function sendNotification(data) {
  return request.post('/notification/send', data)
}

// ===== 查看收到的通知 =====
export function getReceivedNotifications(params) {
  return request.get('/notification/received', { params })
}

export function getUnreadCount() {
  return request.get('/notification/unread')
}

export function readNotification(id) {
  return request.put(`/notification/read/${id}`)
}

export function readAllNotifications() {
  return request.put('/notification/read-all')
}

// ===== 管理通知(自己和下级) =====
export function getManageNotifications(params) {
  return request.get('/notification/manage/list', { params })
}

export function deleteNotification(id) {
  return request.delete(`/notification/${id}`)
}
