<template>
  <div class="notification-management">
    <h2 class="page-title">通知管理</h2>

    <el-tabs v-model="activeTab" class="notification-tabs">
      <!-- 发送通知 -->
      <el-tab-pane v-if="canSelf" label="发送通知" name="send">
        <div class="page-container">
          <div class="form-center">
          <el-form
            ref="sendFormRef"
            :model="sendForm"
            :rules="sendRules"
            label-width="80px"
          >
            <el-form-item label="目标范围" prop="targetType">
              <el-radio-group v-model="sendForm.targetType" @change="onTargetTypeChange">
                <el-radio label="dept">发送给部门</el-radio>
                <el-radio label="company">发送给全公司</el-radio>
              </el-radio-group>
            </el-form-item>

            <el-form-item
              v-if="sendForm.targetType === 'dept'"
              label="选择部门"
              prop="targetId"
            >
              <el-tree-select
                v-model="sendForm.targetId"
                :data="deptTree"
                :props="{ label: 'name', value: 'id', children: 'children' }"
                placeholder="请选择部门"
                check-strictly
                clearable
                style="width: 100%"
              />
            </el-form-item>

            <el-form-item label="标题" prop="title">
              <el-input
                v-model="sendForm.title"
                placeholder="请输入通知标题"
                maxlength="100"
                show-word-limit
              />
            </el-form-item>

            <el-form-item label="内容" prop="content">
              <el-input
                v-model="sendForm.content"
                type="textarea"
                :rows="5"
                placeholder="请输入通知内容"
                maxlength="500"
                show-word-limit
              />
            </el-form-item>

            <el-form-item label="类型">
              <el-select v-model="sendForm.type" disabled style="width: 100%">
                <el-option label="系统通知" value="system" />
                <el-option label="审批通知" value="approval" />
                <el-option label="考勤通知" value="attendance" />
                <el-option label="用户通知" value="user" />
              </el-select>
            </el-form-item>

            <el-form-item>
              <el-button type="primary" :loading="sending" @click="handleSend">发送</el-button>
              <el-button @click="resetSendForm">重置</el-button>
            </el-form-item>
          </el-form>
          </div>
        </div>
      </el-tab-pane>

      <!-- 收到通知 -->
      <el-tab-pane v-if="canSelf" name="received">
        <template #label>
          <span>收到通知</span>
          <el-badge
            v-if="unreadCount > 0"
            :value="unreadCount"
            :max="99"
            class="tab-badge"
          />
        </template>

        <div class="page-container" v-loading="receivedLoading">
          <div class="toolbar">
            <div class="toolbar-left">
              <el-radio-group v-model="filterType" @change="handleFilter">
                <el-radio-button label="all">全部</el-radio-button>
                <el-radio-button label="unread">未读</el-radio-button>
              </el-radio-group>
            </div>
            <div class="toolbar-right">
              <el-button
                type="primary"
                :disabled="unreadCount === 0"
                @click="handleReadAll"
              >
                <el-icon><Check /></el-icon>全部标为已读
              </el-button>
            </div>
          </div>

          <el-timeline v-if="notifications.length > 0">
            <el-timeline-item
              v-for="item in notifications"
              :key="item.id"
              :timestamp="item.createTime"
              placement="top"
              :type="item.isRead ? 'info' : 'primary'"
              :hollow="!!item.isRead"
            >
              <div
                class="notif-item"
                :class="{ unread: !item.isRead }"
                @click="handleRead(item)"
              >
                <div class="notif-header">
                  <span class="notif-title">{{ item.title }}</span>
                  <el-tag v-if="!item.isRead" size="small" type="danger">未读</el-tag>
                  <el-tag
                    v-if="item.senderName"
                    size="small"
                    type="info"
                    effect="plain"
                  >{{ item.senderName }}</el-tag>
                </div>
                <div class="notif-content">{{ item.content }}</div>
              </div>
            </el-timeline-item>
          </el-timeline>

          <el-empty v-else description="暂无通知" />

          <el-pagination
            v-if="total > 0"
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="total"
            layout="total, prev, pager, next"
            background
            style="margin-top: 20px; justify-content: flex-end"
            @current-change="fetchReceived"
          />
        </div>
      </el-tab-pane>

      <!-- 通知管理 -->
      <el-tab-pane v-if="canManage" label="通知管理" name="manage">
        <div class="page-container">
          <div class="toolbar">
            <div class="toolbar-left">
              <el-input
                v-model="manageKeyword"
                placeholder="按标题搜索"
                clearable
                style="width: 240px"
                @keyup.enter="handleSearch"
                @clear="handleSearch"
              >
                <template #append>
                  <el-button :icon="Search" @click="handleSearch" />
                </template>
              </el-input>
            </div>
          </div>

          <el-table :data="manageList" stripe v-loading="manageLoading" table-layout="auto">
            <el-table-column prop="title" label="标题" min-width="1" show-overflow-tooltip />
            <el-table-column prop="content" label="内容" min-width="1" show-overflow-tooltip />
            <el-table-column prop="senderName" label="发送人" min-width="1" />
            <el-table-column label="目标" min-width="1" show-overflow-tooltip>
              <template #default="{ row }">
                {{ formatTarget(row) }}
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="发送时间" min-width="1" />
            <el-table-column label="操作" width="70" fixed="right" align="center">
              <template #default="{ row }">
                <el-button type="danger" size="small" link @click="handleDelete(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-if="manageTotal > 0"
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
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, Search } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import {
  sendNotification,
  getReceivedNotifications,
  getUnreadCount,
  readNotification,
  readAllNotifications,
  getManageNotifications,
  deleteNotification
} from '@/api/notification'
import { getDeptTree } from '@/api/org'

const userStore = useUserStore()
const canSelf = computed(() => userStore.hasMenu('notification_self'))
const canManage = computed(() => userStore.hasMenu('notification_manage'))
const activeTab = ref(canSelf.value ? 'send' : 'manage')

// ===== 发送通知 =====
const sendFormRef = ref()
const sending = ref(false)
const deptTree = ref([])
const sendForm = reactive({
  targetType: 'dept',
  targetId: null,
  title: '',
  content: '',
  type: 'user'
})
const sendRules = {
  targetType: [{ required: true, message: '请选择目标范围', trigger: 'change' }],
  targetId: [
    {
      validator: (rule, value, callback) => {
        if (sendForm.targetType === 'dept' && !value) {
          callback(new Error('请选择部门'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  title: [{ required: true, message: '请输入通知标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入通知内容', trigger: 'blur' }]
}

function onTargetTypeChange() {
  sendForm.targetId = null
  sendFormRef.value?.clearValidate('targetId')
}

async function fetchDeptTree() {
  if (!userStore.companyId) return
  try {
    const res = await getDeptTree(userStore.companyId)
    deptTree.value = res.data || []
  } catch (e) {
    // ignore
  }
}

async function handleSend() {
  const valid = await sendFormRef.value.validate().catch(() => false)
  if (!valid) return
  sending.value = true
  try {
    const payload = {
      title: sendForm.title,
      content: sendForm.content,
      type: 'user',
      targetType: sendForm.targetType,
      targetId:
        sendForm.targetType === 'company'
          ? userStore.companyId
          : sendForm.targetId
    }
    await sendNotification(payload)
    ElMessage.success('通知发送成功')
    resetSendForm()
  } catch (e) {
    // ignore
  } finally {
    sending.value = false
  }
}

function resetSendForm() {
  sendForm.targetType = 'dept'
  sendForm.targetId = null
  sendForm.title = ''
  sendForm.content = ''
  sendForm.type = 'user'
  sendFormRef.value?.clearValidate()
}

// ===== 收到通知 =====
const notifications = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const filterType = ref('all')
const unreadCount = ref(0)
const receivedLoading = ref(false)

async function fetchReceived() {
  receivedLoading.value = true
  try {
    const params = { page: page.value, size: pageSize.value }
    if (filterType.value === 'unread') params.unread = true
    const res = await getReceivedNotifications(params)
    notifications.value = res.data?.records || []
    total.value = res.data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    receivedLoading.value = false
  }
}

async function fetchUnreadCount() {
  try {
    const res = await getUnreadCount()
    const d = res.data
    unreadCount.value = typeof d === 'number' ? d : d?.count || 0
  } catch (e) {
    // ignore
  }
}

function handleFilter() {
  page.value = 1
  fetchReceived()
}

async function handleRead(item) {
  if (item.isRead) return
  try {
    await readNotification(item.id)
    item.isRead = 1
    unreadCount.value = Math.max(0, unreadCount.value - 1)
  } catch (e) {
    // ignore
  }
}

async function handleReadAll() {
  try {
    await readAllNotifications()
    ElMessage.success('已全部标为已读')
    unreadCount.value = 0
    notifications.value.forEach(item => { item.isRead = 1 })
    if (filterType.value === 'unread') {
      fetchReceived()
    }
  } catch (e) {
    // ignore
  }
}

// ===== 通知管理 =====
const manageList = ref([])
const manageTotal = ref(0)
const managePage = ref(1)
const managePageSize = ref(10)
const manageKeyword = ref('')
const manageLoading = ref(false)

async function fetchManage() {
  manageLoading.value = true
  try {
    const params = { page: managePage.value, size: managePageSize.value }
    if (manageKeyword.value) params.keyword = manageKeyword.value
    const res = await getManageNotifications(params)
    manageList.value = res.data?.records || []
    manageTotal.value = res.data?.total || 0
  } catch (e) {
    // ignore
  } finally {
    manageLoading.value = false
  }
}

function handleSearch() {
  managePage.value = 1
  fetchManage()
}

function findDeptName(nodes, id) {
  if (!Array.isArray(nodes)) return ''
  for (const n of nodes) {
    if (n.id === id) return n.name
    if (n.children?.length) {
      const found = findDeptName(n.children, id)
      if (found) return found
    }
  }
  return ''
}

function formatTarget(row) {
  if (row.targetType === 'company') return '全公司'
  if (row.targetType === 'dept') {
    const name = findDeptName(deptTree.value, row.targetId)
    return name ? `部门: ${name}` : `部门: ${row.targetId}`
  }
  return row.targetId || '-'
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm('确定删除该通知吗？删除后不可恢复。', '提示', {
      type: 'warning'
    })
    await deleteNotification(row.id)
    ElMessage.success('删除成功')
    if (manageList.value.length === 1 && managePage.value > 1) {
      managePage.value--
    }
    fetchManage()
  } catch (e) {
    // ignore
  }
}

onMounted(() => {
  if (canSelf.value) {
    fetchDeptTree()
    fetchReceived()
    fetchUnreadCount()
  }
  if (canManage.value) {
    fetchManage()
  }
})
</script>

<style scoped>
.notification-tabs {
  padding: 0 20px 20px;
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--border-light);
}

/* 发送通知表单居中，避免右侧大片留白 */
.notification-tabs .form-center {
  max-width: 720px;
  margin-left: auto;
  margin-right: auto;
}

.tab-badge {
  margin-left: 6px;
  margin-top: -2px;
}

.notif-item {
  cursor: pointer;
  padding: 12px 16px;
  border-radius: var(--radius-md);
  transition: all 0.2s;
  border: 1px solid transparent;
}

.notif-item:hover {
  background: var(--bg-hover);
  border-color: var(--border-light);
}

.notif-item.unread {
  background: var(--brand-primary-light);
  border-color: rgba(21, 69, 124, 0.12);
}

.notif-item.unread:hover {
  background: #dce8f7;
  border-color: rgba(21, 69, 124, 0.2);
}

.notif-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.notif-title {
  font-size: 14px;
  color: var(--text-primary);
  font-weight: 600;
}

.notif-content {
  font-size: 13px;
  color: var(--text-regular);
  line-height: 1.6;
}
</style>
