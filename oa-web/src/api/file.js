import request from '@/utils/request'

// ===== 发送文件(广播) =====
export function uploadFile(formData) {
  return request.post('/file/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

// ===== 查看收到的文件 =====
export function getReceivedFiles(params) {
  return request.get('/file/received', { params })
}

// ===== 管理文件(自己和下级) =====
export function getManageFiles(params) {
  return request.get('/file/manage/list', { params })
}

// ===== 预览文件 =====
export function previewFile(id) {
  return request.get(`/file/preview/${id}`)
}

// ===== 删除文件(软删除) =====
export function deleteFile(id) {
  return request.delete(`/file/${id}`)
}
