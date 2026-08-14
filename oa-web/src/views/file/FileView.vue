<template>
  <div class="file-management">
    <h2 class="page-title">文件管理</h2>

    <el-tabs v-model="activeTab" class="file-tabs" @tab-change="handleTabChange">
      <!-- ===== 发送文件 ===== -->
      <el-tab-pane v-if="canSelf" label="发送文件" name="send">
        <div class="page-container upload-section">
          <div class="upload-grid">
            <!-- 左：目标选择 -->
            <div class="target-panel">
              <h3 class="section-title">发送目标</h3>
              <el-radio-group v-model="targetType" class="target-radio">
                <el-radio value="dept">发送给部门</el-radio>
                <el-radio value="company">发送给全公司</el-radio>
              </el-radio-group>
              <div v-if="targetType === 'dept'" class="target-dept">
                <el-tree-select
                  v-model="targetDeptId"
                  :data="deptTree"
                  :props="{ label: 'name', value: 'id', children: 'children' }"
                  node-key="id"
                  placeholder="请选择部门"
                  clearable
                  check-strictly
                  style="width: 100%"
                />
              </div>
              <div class="upload-actions">
                <el-button type="primary" :loading="uploading" @click="submitUpload">开始上传</el-button>
              </div>
            </div>

            <!-- 右：拖拽上传 -->
            <el-upload
              ref="uploadRef"
              drag
              multiple
              :limit="10"
              :auto-upload="false"
              :on-change="handleFileChange"
              :on-exceed="handleExceed"
              :http-request="customUpload"
              class="upload-area"
            >
              <el-icon class="upload-icon" :size="40"><Upload /></el-icon>
              <div class="upload-text">
                <span>拖拽文件到此处，或</span>
                <em>点击选择</em>
              </div>
              <template #tip>
                <div class="upload-tip">
                  支持上传 .doc, .docx, .pdf, .xls, .xlsx, .ppt, .pptx, .txt, .jpg, .png 等格式文件，单文件不超过 50MB
                </div>
              </template>
            </el-upload>
          </div>
        </div>
      </el-tab-pane>

      <!-- ===== 收到文件 ===== -->
      <el-tab-pane v-if="canSelf" label="收到文件" name="received">
        <div class="page-container">
          <div class="toolbar">
            <h3 class="section-title">收到的文件</h3>
            <el-input
              v-model="receivedSearch"
              placeholder="搜索文件名"
              :prefix-icon="Search"
              clearable
              style="width: 220px"
              @input="handleReceivedSearch"
            />
          </div>

          <el-table :data="receivedList" stripe v-loading="receivedLoading" table-layout="auto">
            <el-table-column label="文件名" min-width="1" show-overflow-tooltip>
              <template #default="{ row }">
                <div class="file-info">
                  <el-icon :size="22" :color="getFileIconColor(row.filename)">
                    <component :is="getFileIcon(row.filename)" />
                  </el-icon>
                  <span class="file-name">{{ row.filename }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="大小" min-width="1">
              <template #default="{ row }">{{ formatFileSize(row.size) }}</template>
            </el-table-column>
            <el-table-column label="类型" min-width="1">
              <template #default="{ row }">{{ row.type || getFileExt(row.filename) }}</template>
            </el-table-column>
            <el-table-column prop="senderName" label="发送人" min-width="1" />
            <el-table-column label="发送时间" min-width="1">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="80" fixed="right" align="center">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="handlePreview(row)">预览</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="receivedPage"
            v-model:page-size="receivedPageSize"
            :total="receivedTotal"
            layout="total, prev, pager, next"
            background
            style="margin-top: 16px; justify-content: flex-end"
            @current-change="fetchReceived"
          />
        </div>
      </el-tab-pane>

      <!-- ===== 文件管理 ===== -->
      <el-tab-pane v-if="canManage" label="文件管理" name="manage">
        <div class="page-container">
          <div class="toolbar">
            <h3 class="section-title">已发送文件</h3>
            <el-input
              v-model="manageSearch"
              placeholder="搜索文件名"
              :prefix-icon="Search"
              clearable
              style="width: 220px"
              @input="handleManageSearch"
            />
          </div>

          <el-table :data="manageList" stripe v-loading="manageLoading" table-layout="auto">
            <el-table-column label="文件名" min-width="1" show-overflow-tooltip>
              <template #default="{ row }">
                <div class="file-info">
                  <el-icon :size="22" :color="getFileIconColor(row.filename)">
                    <component :is="getFileIcon(row.filename)" />
                  </el-icon>
                  <span class="file-name">{{ row.filename }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="大小" min-width="1">
              <template #default="{ row }">{{ formatFileSize(row.size) }}</template>
            </el-table-column>
            <el-table-column prop="senderName" label="发送人" min-width="1" />
            <el-table-column label="目标" min-width="1" show-overflow-tooltip>
              <template #default="{ row }">{{ formatTarget(row) }}</template>
            </el-table-column>
            <el-table-column label="发送时间" min-width="1">
              <template #default="{ row }">{{ formatTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="110" fixed="right" align="center">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="handlePreview(row)">预览</el-button>
                <el-button text type="danger" size="small" @click="handleDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="managePage"
            v-model:page-size="managePageSize"
            :total="manageTotal"
            layout="total, prev, pager, next"
            background
            style="margin-top: 16px; justify-content: flex-end"
            @current-change="fetchManage"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 文件预览弹窗 -->
    <el-dialog v-model="previewVisible" :title="previewFileName" width="80%" top="5vh">
      <iframe v-if="previewType === 'pdf'" :src="previewUrl" style="width: 100%; height: 80vh; border: none" />
      <img v-else-if="previewType === 'image'" :src="previewUrl" style="max-width: 100%; max-height: 80vh; object-fit: contain" />
      <div v-else style="text-align: center; padding: 40px;">
        <el-icon :size="64" color="#909399"><Files /></el-icon>
        <p style="margin-top: 16px; color: #606266;">该文件类型暂不支持在线预览</p>
        <el-button type="primary" style="margin-top: 16px;" @click="handleDownload">下载文件</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Upload, Files, Picture, FolderOpened } from '@element-plus/icons-vue'
import { uploadFile, getReceivedFiles, getManageFiles, previewFile, deleteFile } from '@/api/file'
import { getDeptTree } from '@/api/org'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

// ===== 权限 =====
const canSelf = computed(() => userStore.hasMenu('file_self'))
const canManage = computed(() => userStore.hasMenu('file_manage'))

// ===== Tab =====
const activeTab = ref(canSelf.value ? 'send' : 'manage')

// ===== 发送文件 =====
const uploadRef = ref()
const uploading = ref(false)
const targetType = ref('dept')
const targetDeptId = ref(null)
const deptTree = ref([])
const pendingCount = ref(0)
const successCount = ref(0)
const failCount = ref(0)

// 部门 id -> name 映射，用于管理列表展示目标
const deptMap = computed(() => {
  const map = {}
  const walk = (nodes) => {
    if (!Array.isArray(nodes)) return
    nodes.forEach(n => {
      map[n.id] = n.name
      if (n.children) walk(n.children)
    })
  }
  walk(deptTree.value)
  return map
})

async function loadDeptTree() {
  if (!userStore.companyId) return
  try {
    const res = await getDeptTree(userStore.companyId)
    deptTree.value = res.data || []
  } catch (e) {
    // ignore
  }
}

const MAX_SIZE = 50 * 1024 * 1024

function handleFileChange(file) {
  if (file.size > MAX_SIZE) {
    ElMessage.error(`文件「${file.name}」大小超过 50MB，已移除`)
    const idx = uploadRef.value.uploadFiles.findIndex(f => f.uid === file.uid)
    if (idx > -1) uploadRef.value.uploadFiles.splice(idx, 1)
  }
}

function handleExceed() {
  ElMessage.warning('最多同时上传 10 个文件')
}

function submitUpload() {
  if (!uploadRef.value) return
  if (targetType.value === 'dept' && !targetDeptId.value) {
    ElMessage.warning('请选择目标部门')
    return
  }
  if (targetType.value === 'company' && !userStore.companyId) {
    ElMessage.warning('当前用户无所属公司，无法发送给全公司')
    return
  }
  const readyFiles = uploadRef.value.uploadFiles.filter(f => f.status === 'ready')
  if (!readyFiles.length) {
    ElMessage.warning('请先选择要上传的文件')
    return
  }
  uploading.value = true
  pendingCount.value = readyFiles.length
  successCount.value = 0
  failCount.value = 0
  uploadRef.value.submit()
}

async function customUpload(options) {
  const { file, onSuccess, onError } = options
  const targetId = targetType.value === 'company' ? userStore.companyId : targetDeptId.value
  const formData = new FormData()
  formData.append('file', file)
  formData.append('targetType', targetType.value)
  formData.append('targetId', targetId)
  try {
    await uploadFile(formData)
    successCount.value++
    onSuccess({}, file)
  } catch (e) {
    failCount.value++
    onError(e)
  } finally {
    pendingCount.value--
    if (pendingCount.value <= 0) {
      uploading.value = false
      if (failCount.value === 0) {
        ElMessage.success(`成功上传 ${successCount.value} 个文件`)
        uploadRef.value.clearFiles()
      } else if (successCount.value === 0) {
        ElMessage.error(`上传失败 ${failCount.value} 个文件`)
      } else {
        ElMessage.warning(`上传完成：成功 ${successCount.value} 个，失败 ${failCount.value} 个`)
      }
    }
  }
}

// ===== 收到文件 =====
const receivedLoading = ref(false)
const receivedList = ref([])
const receivedTotal = ref(0)
const receivedPage = ref(1)
const receivedPageSize = ref(10)
const receivedSearch = ref('')

async function fetchReceived() {
  receivedLoading.value = true
  try {
    const params = { page: receivedPage.value, size: receivedPageSize.value }
    if (receivedSearch.value) params.keyword = receivedSearch.value
    const res = await getReceivedFiles(params)
    receivedList.value = res.data?.records || []
    receivedTotal.value = res.data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    receivedLoading.value = false
  }
}

function handleReceivedSearch() {
  receivedPage.value = 1
  fetchReceived()
}

// ===== 文件管理 =====
const manageLoading = ref(false)
const manageList = ref([])
const manageTotal = ref(0)
const managePage = ref(1)
const managePageSize = ref(10)
const manageSearch = ref('')

async function fetchManage() {
  manageLoading.value = true
  try {
    const params = { page: managePage.value, size: managePageSize.value }
    if (manageSearch.value) params.keyword = manageSearch.value
    const res = await getManageFiles(params)
    manageList.value = res.data?.records || []
    manageTotal.value = res.data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    manageLoading.value = false
  }
}

function handleManageSearch() {
  managePage.value = 1
  fetchManage()
}

// ===== 预览 =====
const previewVisible = ref(false)
const previewFileName = ref('')
const previewUrl = ref('')
const previewType = ref('')
const currentPreviewRow = ref(null)

async function handlePreview(row) {
  try {
    currentPreviewRow.value = row
    const ext = row.filename?.split('.').pop()?.toLowerCase() || ''
    if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'svg', 'webp'].includes(ext)) {
      previewType.value = 'image'
    } else if (ext === 'pdf') {
      previewType.value = 'pdf'
    } else {
      previewType.value = 'other'
    }
    const res = await previewFile(row.id)
    previewUrl.value = res.data
    previewFileName.value = row.filename
    previewVisible.value = true
  } catch (e) {
    ElMessage.error('预览失败')
  }
}

function handleDownload() {
  if (currentPreviewRow.value && previewUrl.value) {
    const a = document.createElement('a')
    a.href = previewUrl.value
    a.download = currentPreviewRow.value.filename
    a.click()
  }
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确定删除文件「${row.filename}」吗？`, '提示', { type: 'warning' })
    await deleteFile(row.id)
    ElMessage.success('删除成功')
    fetchManage()
  } catch (e) {
    // 用户取消或删除失败
  }
}

// ===== 工具函数 =====
function formatTarget(row) {
  if (!row) return '--'
  if (row.targetType === 'company') return '全公司'
  if (row.targetType === 'dept') {
    const name = row.targetName || deptMap.value[row.targetId] || row.targetId
    return `部门:${name}`
  }
  return '--'
}

function getFileExt(fileName) {
  const ext = fileName?.split('.').pop()
  return ext ? ext.toUpperCase() : '--'
}

function formatTime(time) {
  return time ? time.substring(0, 10) : '--'
}

function getFileIcon(fileName) {
  const ext = fileName?.split('.').pop()?.toLowerCase()
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'svg'].includes(ext)) return Picture
  if (['doc', 'docx', 'xls', 'xlsx', 'ppt', 'pptx', 'txt', 'pdf'].includes(ext)) return Files
  return FolderOpened
}

function getFileIconColor(fileName) {
  const ext = fileName?.split('.').pop()?.toLowerCase()
  if (['jpg', 'jpeg', 'png', 'gif', 'bmp', 'svg'].includes(ext)) return '#52c41a'
  if (ext === 'pdf') return '#f56c6c'
  if (['doc', 'docx'].includes(ext)) return '#1890ff'
  if (['xls', 'xlsx'].includes(ext)) return '#52c41a'
  if (['ppt', 'pptx'].includes(ext)) return '#fa8c16'
  return '#909399'
}

function formatFileSize(bytes) {
  if (!bytes) return '--'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / (1024 * 1024)).toFixed(1) + ' MB'
}

// ===== Tab 切换 =====
function handleTabChange(name) {
  if (name === 'received') fetchReceived()
  else if (name === 'manage') fetchManage()
}

// ===== 初始化 =====
onMounted(() => {
  if (userStore.companyId) loadDeptTree()
  if (activeTab.value === 'received') fetchReceived()
  else if (activeTab.value === 'manage') fetchManage()
})
</script>

<style scoped>
.upload-section {
  padding: 24px;
}

.upload-grid {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 24px;
  align-items: stretch;
}

@media (max-width: 992px) {
  .upload-grid {
    grid-template-columns: 1fr;
  }
}

.target-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
  padding: 20px;
  background: var(--bg-hover);
  border-radius: var(--radius-lg);
  border: 1px solid var(--border-light);
}

.target-panel .section-title {
  margin-bottom: 0;
}

.target-radio {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.target-dept {
  width: 100%;
}

.upload-actions {
  margin-top: auto;
  text-align: right;
}

.upload-area {
  width: 100%;
  min-height: 100%;
}

.upload-area :deep(.el-upload) {
  width: 100%;
  height: 100%;
}

.upload-area :deep(.el-upload-dragger) {
  border: 2px dashed var(--border-base);
  border-radius: var(--radius-lg);
  padding: 40px 32px;
  transition: border-color 0.2s;
  background: var(--bg-hover);
  width: 100%;
  height: 100%;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
}

.upload-area :deep(.el-upload-dragger:hover) {
  border-color: var(--brand-primary);
  background: var(--brand-primary-light);
}

.upload-icon {
  color: var(--brand-primary);
  margin-bottom: 12px;
}

.upload-text {
  color: var(--text-regular);
  font-size: 14px;
}

.upload-text em {
  color: var(--brand-primary);
  font-style: normal;
  margin-left: 4px;
  font-weight: 500;
}

.upload-tip {
  color: var(--text-secondary);
  font-size: 12px;
  margin-top: 8px;
}

.file-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.file-name {
  color: var(--text-primary);
  font-size: 13px;
  font-weight: 500;
}

:deep(.el-button) {
  white-space: nowrap;
}
</style>
