<template>
  <div class="dashboard">
    <h2 class="page-title">仪表盘</h2>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="12" :sm="12" :md="6" v-for="card in statCards" :key="card.label">
        <div class="stat-card">
          <div class="stat-icon" :style="{ background: card.bgColor }">
            <el-icon :size="28" :color="card.color">
              <component :is="card.icon" />
            </el-icon>
          </div>
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 双栏布局 -->
    <el-row :gutter="20" class="chart-row">
      <!-- 今日考勤 -->
      <el-col :span="14">
        <div class="page-container">
          <h3 class="section-title">今日考勤状态</h3>
          <div v-if="todayAttendance" class="attendance-status">
            <div class="status-item">
              <span class="status-label">签到时间</span>
              <span class="status-value">{{ todayAttendance.checkInTime || '未签到' }}</span>
            </div>
            <div class="status-item">
              <span class="status-label">签退时间</span>
              <span class="status-value">{{ todayAttendance.checkOutTime || '未签退' }}</span>
            </div>
            <div class="status-item">
              <span class="status-label">状态</span>
              <el-tag :type="todayAttendance.status === 'NORMAL' ? 'success' : 'warning'">
                {{ todayAttendance.status === 'NORMAL' ? '正常' : '异常' }}
              </el-tag>
            </div>
          </div>
          <el-empty v-else description="暂无今日考勤数据" />
        </div>
      </el-col>

      <!-- 快捷操作 -->
      <el-col :span="10">
        <div class="page-container">
          <h3 class="section-title">快捷操作</h3>
          <div class="quick-actions">
            <el-button type="primary" size="large" @click="$router.push('/attendance')">
              <el-icon><Clock /></el-icon>考勤打卡
            </el-button>
            <el-button type="success" size="large" @click="$router.push('/approval')">
              <el-icon><DocumentChecked /></el-icon>发起审批
            </el-button>
            <el-button type="warning" size="large" @click="$router.push('/file')">
              <el-icon><FolderOpened /></el-icon>上传文件
            </el-button>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 待审批和未读消息 -->
    <el-row :gutter="20" class="list-row">
      <el-col :span="12">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">待审批事项</h3>
            <el-button text type="primary" @click="$router.push('/approval')">查看全部</el-button>
          </div>
          <el-table :data="pendingApprovals" stripe style="width: 100%" v-loading="approvalLoading">
            <el-table-column prop="title" label="标题" min-width="120" show-overflow-tooltip />
            <el-table-column prop="applicantName" label="申请人" width="100" />
            <el-table-column prop="createTime" label="申请时间" width="100">
              <template #default="{ row }">
                {{ row.createTime?.substring(0, 10) }}
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!approvalLoading && pendingApprovals.length === 0" description="暂无待审批事项" />
        </div>
      </el-col>

      <el-col :span="12">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">未读通知</h3>
            <el-button text type="primary" @click="$router.push('/notification')">查看全部</el-button>
          </div>
          <el-table :data="unreadNotifications" stripe style="width: 100%" v-loading="notifLoading">
            <el-table-column prop="title" label="标题" min-width="120" show-overflow-tooltip />
            <el-table-column prop="content" label="内容" min-width="160" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" width="100">
              <template #default="{ row }">
                {{ row.createTime?.substring(0, 10) }}
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!notifLoading && unreadNotifications.length === 0" description="暂无未读通知" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { getTodayAttendance } from '@/api/attendance'
import { getPendingApprovals } from '@/api/approval'
import { getReceivedNotifications } from '@/api/notification'
import { Clock, DocumentChecked, FolderOpened, User, Calendar, Check, Warning } from '@element-plus/icons-vue'

const todayAttendance = ref(null)
const pendingApprovals = ref([])
const unreadNotifications = ref([])
const approvalLoading = ref(false)
const notifLoading = ref(false)

const statCards = ref([
  { icon: 'User', label: '用户总数', value: '--', bgColor: '#e6f7ff', color: '#1890ff' },
  { icon: 'Calendar', label: '今日出勤', value: '--', bgColor: '#f6ffed', color: '#52c41a' },
  { icon: 'Check', label: '待审批', value: '--', bgColor: '#fff7e6', color: '#fa8c16' },
  { icon: 'Warning', label: '未读消息', value: '--', bgColor: '#fff2f0', color: '#ff4d4f' }
])

async function fetchData() {
  try {
    const [todayRes, pendingRes, notifRes] = await Promise.all([
      getTodayAttendance().catch(() => ({ data: null })),
      getPendingApprovals({ page: 1, size: 5 }).catch(() => ({ data: { records: [] } })),
      getReceivedNotifications({ page: 1, size: 5, unread: true }).catch(() => ({ data: { records: [] } }))
    ])

    todayAttendance.value = todayRes.data
    // pending approvals: backend returns array (List), not PageResult
    const pendingData = pendingRes.data
    pendingApprovals.value = Array.isArray(pendingData) ? pendingData : (pendingData?.records || [])
    // notifications: backend returns PageResult with records
    const notifData = notifRes.data
    unreadNotifications.value = Array.isArray(notifData) ? notifData : (notifData?.records || [])
    statCards.value[1].value = todayRes.data?.checkInTime ? '已打卡' : '未打卡'
    statCards.value[2].value = Array.isArray(pendingData) ? pendingData.length : (pendingData?.total || 0)
    statCards.value[3].value = Array.isArray(notifData) ? notifData.length : (notifData?.total || 0)
  } catch (e) {
    // ignore
  }
}

onMounted(fetchData)
</script>

<style scoped>
.dashboard {
  max-width: 1400px;
}

.page-title {
  font-size: 22px;
  color: #303133;
  margin-bottom: 20px;
}

.stat-row {
  margin-bottom: 20px;
}

.chart-row {
  margin-bottom: 20px;
}

.list-row {
  margin-bottom: 20px;
}

.section-title {
  font-size: 16px;
  color: #303133;
  margin-bottom: 16px;
}

.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.section-header .section-title {
  margin-bottom: 0;
}

.attendance-status {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.status-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 8px 0;
  border-bottom: 1px solid #f0f0f0;
}

.status-label {
  color: #909399;
  font-size: 14px;
}

.status-value {
  color: #303133;
  font-weight: 500;
}

.quick-actions {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.quick-actions .el-button {
  width: 100%;
  justify-content: flex-start;
}
</style>