<template>
  <div class="approval-management">
    <h2 class="page-title">审批管理</h2>

    <!-- 标签页：按权限条件渲染 -->
    <el-tabs v-model="activeTab" class="approval-tabs">
      <!-- 发起审批 -->
      <el-tab-pane v-if="hasSelf" label="发起审批" name="create">
        <div class="page-container">
          <div class="form-center">
            <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-width="80px">
              <el-form-item label="审批类型" prop="type">
                <el-select v-model="createForm.type" placeholder="请选择审批类型" style="width: 100%">
                  <el-option label="请假" value="LEAVE" />
                  <el-option label="报销" value="REIMBURSEMENT" />
                  <el-option label="出差" value="BUSINESS_TRIP" />
                  <el-option label="加班" value="OVERTIME" />
                  <el-option label="其他" value="OTHER" />
                </el-select>
              </el-form-item>
              <el-form-item label="标题" prop="title">
                <el-input v-model="createForm.title" placeholder="请输入审批标题" />
              </el-form-item>
              <el-form-item label="内容" prop="content">
                <el-input
                  v-model="createForm.content"
                  type="textarea"
                  :rows="4"
                  placeholder="请输入审批内容"
                />
              </el-form-item>
              <el-form-item>
                <el-button type="primary" @click="handleCreate" :loading="creating">
                  提交审批
                </el-button>
                <el-button @click="resetCreateForm">重置</el-button>
              </el-form-item>
            </el-form>
          </div>
        </div>
      </el-tab-pane>

      <!-- 我的申请 -->
      <el-tab-pane v-if="hasSelf" label="我的申请" name="my">
        <div class="page-container">
          <el-table :data="myApprovals" stripe v-loading="myLoading" table-layout="auto">
            <el-table-column prop="title" label="标题" min-width="1" show-overflow-tooltip />
            <el-table-column prop="type" label="类型" min-width="1">
              <template #default="{ row }">
                <el-tag>{{ typeMap[row.type] || row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="状态" min-width="1">
              <template #default="{ row }">
                <el-tag :type="statusTypeMap[row.status] || 'info'">
                  {{ statusMap[row.status] || row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="申请时间" min-width="1">
              <template #default="{ row }">
                {{ row.createTime?.substring(0, 10) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="70" fixed="right" align="center">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="showDetail(row, 'self')">详情</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination
            v-model:current-page="myPage"
            v-model:page-size="myPageSize"
            :total="myTotal"
            layout="total, prev, pager, next"
            background
            style="margin-top: 16px; justify-content: flex-end"
            @current-change="fetchMyApprovals"
          />
        </div>
      </el-tab-pane>

      <!-- 待审批 -->
      <el-tab-pane v-if="hasSelf" label="待审批" name="pending">
        <div class="page-container">
          <el-table :data="pendingApprovals" stripe v-loading="pendingLoading" table-layout="auto">
            <el-table-column prop="title" label="标题" min-width="1" show-overflow-tooltip />
            <el-table-column prop="type" label="类型" min-width="1">
              <template #default="{ row }">
                <el-tag>{{ typeMap[row.type] || row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="applicantName" label="申请人" min-width="1" />
            <el-table-column prop="createTime" label="申请时间" min-width="1">
              <template #default="{ row }">
                {{ row.createTime?.substring(0, 10) }}
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" fixed="right" align="center">
              <template #default="{ row }">
                <el-button text type="success" size="small" @click="handleApprove(row, 'pending')">通过</el-button>
                <el-button text type="danger" size="small" @click="handleReject(row, 'pending')">驳回</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-pagination
            v-model:current-page="pendingPage"
            v-model:page-size="pendingPageSize"
            :total="pendingTotal"
            layout="total, prev, pager, next"
            background
            style="margin-top: 16px; justify-content: flex-end"
            @current-change="fetchPendingApprovals"
          />
        </div>
      </el-tab-pane>

      <!-- 审批管理 -->
      <el-tab-pane v-if="hasManage" label="审批管理" name="manage">
        <div class="page-container">
          <div class="toolbar">
            <el-select
              v-model="manageStatus"
              placeholder="全部状态"
              clearable
              style="width: 140px"
              @change="handleManageStatusChange"
            >
              <el-option label="全部" :value="null" />
              <el-option label="待审批" :value="0" />
              <el-option label="已通过" :value="1" />
              <el-option label="已驳回" :value="2" />
            </el-select>
            <el-input
              v-model="manageSearch"
              placeholder="按标题搜索"
              clearable
              style="width: 220px"
            />
          </div>
          <el-table :data="filteredManageApprovals" stripe v-loading="manageLoading" table-layout="auto">
            <el-table-column prop="title" label="标题" min-width="1" show-overflow-tooltip />
            <el-table-column prop="type" label="类型" min-width="1">
              <template #default="{ row }">
                <el-tag>{{ typeMap[row.type] || row.type }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="applicantName" label="申请人" min-width="1" />
            <el-table-column prop="status" label="状态" min-width="1">
              <template #default="{ row }">
                <el-tag :type="statusTypeMap[row.status] || 'info'">
                  {{ statusMap[row.status] || row.status }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="申请时间" min-width="1">
              <template #default="{ row }">
                {{ row.createTime?.substring(0, 10) }}
              </template>
            </el-table-column>
            <el-table-column prop="opinion" label="审批意见" min-width="1" show-overflow-tooltip />
            <el-table-column label="操作" width="170" fixed="right" align="center">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="showDetail(row, 'manage')">详情</el-button>
                <template v-if="row.status === 0">
                  <el-button text type="success" size="small" @click="handleApprove(row, 'manage')">通过</el-button>
                  <el-button text type="danger" size="small" @click="handleReject(row, 'manage')">驳回</el-button>
                </template>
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
            @current-change="fetchManageApprovals"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="审批详情" width="500px">
      <div v-if="detailData" class="detail-content">
        <div class="detail-item">
          <span class="detail-label">标题</span>
          <span class="detail-value">{{ detailData.title }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">类型</span>
          <span class="detail-value">{{ typeMap[detailData.type] }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">状态</span>
          <el-tag :type="statusTypeMap[detailData.status] || 'info'">
            {{ statusMap[detailData.status] }}
          </el-tag>
        </div>
        <div class="detail-item">
          <span class="detail-label">申请人</span>
          <span class="detail-value">{{ detailData.applicantName }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">申请时间</span>
          <span class="detail-value">{{ detailData.createTime }}</span>
        </div>
        <div class="detail-item detail-content-item">
          <span class="detail-label">内容</span>
          <div class="detail-value">{{ detailData.content }}</div>
        </div>
        <div v-if="detailData.opinion" class="detail-item">
          <span class="detail-label">审批意见</span>
          <span class="detail-value">{{ detailData.opinion }}</span>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import {
  createApproval,
  getMyApprovals,
  getPendingApprovals,
  approveApproval,
  rejectApproval,
  getApprovalDetail,
  getManageApprovals,
  getManageApprovalDetail
} from '@/api/approval'

const userStore = useUserStore()

// 权限
const hasSelf = computed(() => userStore.hasMenu('approval_self'))
const hasManage = computed(() => userStore.hasMenu('approval_manage'))

// 默认激活页签：优先 self，否则 manage
const activeTab = ref('create')

// 类型 / 状态映射（状态为数值：0=待审批, 1=已通过, 2=已驳回）
const typeMap = { LEAVE: '请假', REIMBURSEMENT: '报销', BUSINESS_TRIP: '出差', OVERTIME: '加班', OTHER: '其他' }
const statusMap = { 0: '待审批', 1: '已通过', 2: '已驳回' }
const statusTypeMap = { 0: 'warning', 1: 'success', 2: 'danger' }

// 创建
const createFormRef = ref()
const createForm = reactive({ type: '', title: '', content: '' })
const creating = ref(false)
const createRules = {
  type: [{ required: true, message: '请选择审批类型', trigger: 'change' }],
  title: [{ required: true, message: '请输入审批标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入审批内容', trigger: 'blur' }]
}

// 我的申请
const myLoading = ref(false)
const myApprovals = ref([])
const myTotal = ref(0)
const myPage = ref(1)
const myPageSize = ref(10)

// 待审批
const pendingLoading = ref(false)
const pendingApprovals = ref([])
const pendingTotal = ref(0)
const pendingPage = ref(1)
const pendingPageSize = ref(10)

// 审批管理
const manageLoading = ref(false)
const manageApprovals = ref([])
const manageTotal = ref(0)
const managePage = ref(1)
const managePageSize = ref(10)
const manageStatus = ref(null)
const manageSearch = ref('')

const filteredManageApprovals = computed(() => {
  if (!manageSearch.value) return manageApprovals.value
  const kw = manageSearch.value.toLowerCase()
  return manageApprovals.value.filter(a => a.title?.toLowerCase().includes(kw))
})

// 详情
const detailVisible = ref(false)
const detailData = ref(null)

async function handleCreate() {
  const valid = await createFormRef.value.validate().catch(() => false)
  if (!valid) return
  creating.value = true
  try {
    await createApproval({ type: createForm.type, title: createForm.title, content: createForm.content })
    ElMessage.success('提交成功')
    resetCreateForm()
    activeTab.value = 'my'
    fetchMyApprovals()
  } catch (e) {
    // ignore
  } finally {
    creating.value = false
  }
}

function resetCreateForm() {
  createForm.type = ''
  createForm.title = ''
  createForm.content = ''
  createFormRef.value?.resetFields()
}

async function fetchMyApprovals() {
  myLoading.value = true
  try {
    const res = await getMyApprovals({ page: myPage.value, size: myPageSize.value })
    const data = res.data
    if (Array.isArray(data)) {
      myApprovals.value = data
      myTotal.value = data.length
    } else {
      myApprovals.value = data?.records || []
      myTotal.value = data?.total || 0
    }
  } catch (e) {
    // ignore
  } finally {
    myLoading.value = false
  }
}

async function fetchPendingApprovals() {
  pendingLoading.value = true
  try {
    const res = await getPendingApprovals({ page: pendingPage.value, size: pendingPageSize.value })
    const data = res.data
    if (Array.isArray(data)) {
      pendingApprovals.value = data
      pendingTotal.value = data.length
    } else {
      pendingApprovals.value = data?.records || []
      pendingTotal.value = data?.total || 0
    }
  } catch (e) {
    // ignore
  } finally {
    pendingLoading.value = false
  }
}

async function fetchManageApprovals() {
  manageLoading.value = true
  try {
    const params = { page: managePage.value, size: managePageSize.value }
    if (manageStatus.value !== null && manageStatus.value !== undefined && manageStatus.value !== '') {
      params.status = manageStatus.value
    }
    const res = await getManageApprovals(params)
    manageApprovals.value = res.data?.records || []
    manageTotal.value = res.data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    manageLoading.value = false
  }
}

function handleManageStatusChange() {
  managePage.value = 1
  fetchManageApprovals()
}

async function showDetail(row, source) {
  try {
    const res = source === 'manage'
      ? await getManageApprovalDetail(row.id)
      : await getApprovalDetail(row.id)
    detailData.value = res.data
    detailVisible.value = true
  } catch (e) {
    // ignore
  }
}

async function handleApprove(row, source) {
  try {
    await ElMessageBox.confirm('确定通过该审批申请吗？', '提示', { type: 'info' })
  } catch (e) {
    return
  }
  try {
    await approveApproval(row.id, { opinion: '' })
    ElMessage.success('已通过')
    if (source === 'manage') fetchManageApprovals()
    else fetchPendingApprovals()
  } catch (e) {
    // ignore
  }
}

async function handleReject(row, source) {
  ElMessageBox.prompt('请输入驳回原因', '驳回审批', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputValidator: (val) => !!val?.trim() || '请输入驳回原因'
  })
    .then(async ({ value }) => {
      try {
        await rejectApproval(row.id, { opinion: value })
        ElMessage.success('已驳回')
        if (source === 'manage') fetchManageApprovals()
        else fetchPendingApprovals()
      } catch (e) {
        // ignore
      }
    })
    .catch(() => {})
}

onMounted(() => {
  if (hasSelf.value) {
    activeTab.value = 'create'
    fetchMyApprovals()
    fetchPendingApprovals()
  } else if (hasManage.value) {
    activeTab.value = 'manage'
  }
  if (hasManage.value) {
    fetchManageApprovals()
  }
})
</script>

<style scoped>
.approval-tabs {
  padding: 0 20px 20px;
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--border-light);
}

/* 发起审批表单居中，避免右侧大片留白 */
.approval-tabs .form-center {
  max-width: 720px;
  margin-left: auto;
  margin-right: auto;
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.detail-item {
  display: flex;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid var(--border-light);
}

.detail-item:last-child {
  border-bottom: none;
}

.detail-label {
  color: var(--text-secondary);
  min-width: 80px;
  font-size: 13px;
  flex-shrink: 0;
}

.detail-value {
  color: var(--text-primary);
  font-weight: 500;
  flex: 1;
}

.detail-content-item .detail-value {
  background: var(--bg-hover);
  border-radius: var(--radius-md);
  padding: 10px 12px;
  line-height: 1.6;
}
</style>
