<template>
  <div class="dashboard">
    <!-- 欢迎横幅 -->
    <div class="welcome-banner">
      <div class="welcome-content">
        <div class="welcome-text">
          <h2 class="welcome-title">{{ greetingTitle }}，{{ userStore.username || '同事' }}</h2>
          <p class="welcome-sub">{{ todayStr }} · 欢迎使用企业分布式协同办公平台</p>
        </div>
        <div class="welcome-actions">
          <el-button type="primary" plain @click="$router.push('/attendance')">
            <el-icon><Clock /></el-icon>考勤打卡
          </el-button>
          <el-button type="primary" plain @click="$router.push('/approval')">
            <el-icon><DocumentChecked /></el-icon>发起审批
          </el-button>
        </div>
      </div>
      <div class="welcome-deco"></div>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stat-row">
      <el-col :xs="12" :sm="12" :md="6" v-for="card in statCards" :key="card.label">
        <div class="stat-card">
          <div class="stat-icon" :style="{ background: card.bgColor }">
            <el-icon :size="26" :color="card.color">
              <component :is="card.icon" />
            </el-icon>
          </div>
          <div class="stat-info">
            <div class="stat-value">{{ card.value }}</div>
            <div class="stat-label">{{ card.label }}</div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 双栏布局 -->
    <el-row :gutter="20" class="chart-row">
      <!-- 今日考勤 -->
      <el-col :span="14">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">今日考勤状态</h3>
            <el-tag v-if="todayAttendance" size="small"
              :type="todayAttendance.status === 'NORMAL' ? 'success' : 'warning'" effect="light">
              {{ todayAttendance.status === 'NORMAL' ? '正常' : '异常' }}
            </el-tag>
          </div>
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
              <span class="status-label">考勤状态</span>
              <el-tag :type="todayAttendance.status === 'NORMAL' ? 'success' : 'warning'">
                {{ todayAttendance.status === 'NORMAL' ? '正常' : '异常' }}
              </el-tag>
            </div>
          </div>
          <el-empty v-else description="暂无今日考勤数据" :image-size="80" />
        </div>
      </el-col>

      <!-- 快捷入口 -->
      <el-col :span="10">
        <div class="page-container quick-entry">
          <h3 class="section-title">快捷入口</h3>
          <div class="quick-grid">
            <div v-for="entry in quickEntries" :key="entry.path" class="quick-item"
              @click="$router.push(entry.path)">
              <div class="quick-icon" :style="{ background: entry.bg, color: entry.color }">
                <el-icon :size="22"><component :is="entry.icon" /></el-icon>
              </div>
              <span class="quick-label">{{ entry.label }}</span>
            </div>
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
          <el-table :data="pendingApprovals" style="width: 100%" v-loading="approvalLoading">
            <el-table-column prop="title" label="标题" min-width="120" show-overflow-tooltip />
            <el-table-column prop="applicantName" label="申请人" width="100" />
            <el-table-column prop="createTime" label="申请时间" width="110">
              <template #default="{ row }">
                {{ row.createTime?.substring(0, 10) }}
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!approvalLoading && pendingApprovals.length === 0" description="暂无待审批事项" :image-size="80" />
        </div>
      </el-col>

      <el-col :span="12">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">未读通知</h3>
            <el-button text type="primary" @click="$router.push('/notification')">查看全部</el-button>
          </div>
          <el-table :data="unreadNotifications" style="width: 100%" v-loading="notifLoading">
            <el-table-column prop="title" label="标题" min-width="120" show-overflow-tooltip />
            <el-table-column prop="content" label="内容" min-width="160" show-overflow-tooltip />
            <el-table-column prop="createTime" label="时间" width="110">
              <template #default="{ row }">
                {{ row.createTime?.substring(0, 10) }}
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!notifLoading && unreadNotifications.length === 0" description="暂无未读通知" :image-size="80" />
        </div>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { getTodayAttendance } from '@/api/attendance'
import { getPendingApprovals } from '@/api/approval'
import { getReceivedNotifications } from '@/api/notification'
import { useUserStore } from '@/stores/user'
import {
  Clock, DocumentChecked, FolderOpened, User, Calendar, Check, Warning,
  Bell, OfficeBuilding, Files
} from '@element-plus/icons-vue'

const userStore = useUserStore()
const todayAttendance = ref(null)
const pendingApprovals = ref([])
const unreadNotifications = ref([])
const approvalLoading = ref(false)
const notifLoading = ref(false)

const statCards = ref([
  { icon: 'User', label: '用户总数', value: '--', bgColor: '#e8f1fb', color: '#15457c' },
  { icon: 'Calendar', label: '今日出勤', value: '--', bgColor: '#e8f7ef', color: '#1a8a5a' },
  { icon: 'Check', label: '待审批', value: '--', bgColor: '#fff5e6', color: '#c8801f' },
  { icon: 'Warning', label: '未读消息', value: '--', bgColor: '#fdeceb', color: '#c0392b' }
])

const quickEntries = [
  { label: '考勤打卡', path: '/attendance', icon: 'Clock', bg: '#e8f1fb', color: '#15457c' },
  { label: '发起审批', path: '/approval', icon: 'DocumentChecked', bg: '#fff5e6', color: '#c8801f' },
  { label: '文件中心', path: '/file', icon: 'FolderOpened', bg: '#e8f7ef', color: '#1a8a5a' },
  { label: '消息中心', path: '/notification', icon: 'Bell', bg: '#fdeceb', color: '#c0392b' },
  { label: '组织架构', path: '/organization', icon: 'OfficeBuilding', bg: '#f0ecf8', color: '#5a4a9c' },
  { label: '用户管理', path: '/user', icon: 'User', bg: '#eaf2f5', color: '#2a6b8a' }
]

const greetingTitle = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '凌晨好'
  if (h < 9) return '早上好'
  if (h < 12) return '上午好'
  if (h < 14) return '中午好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const todayStr = computed(() => {
  const d = new Date()
  const week = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${week[d.getDay()]}`
})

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
  width: 100%;
}

/* 欢迎横幅 */
.welcome-banner {
  background: linear-gradient(135deg, #0d2b54 0%, #15457c 60%, #1a5a9e 100%);
  border-radius: var(--radius-lg);
  padding: 24px 28px;
  margin-bottom: 20px;
  color: #fff;
  position: relative;
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: space-between;
  box-shadow: var(--shadow-md);
}

.welcome-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  position: relative;
  z-index: 2;
  flex-wrap: wrap;
  gap: 16px;
}

.welcome-title {
  font-size: 20px;
  font-weight: 600;
  margin-bottom: 6px;
  letter-spacing: 0.3px;
}

.welcome-sub {
  font-size: 13px;
  color: rgba(235, 240, 248, 0.75);
  letter-spacing: 0.2px;
}

.welcome-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.welcome-actions .el-button {
  background: rgba(255, 255, 255, 0.12);
  border-color: rgba(255, 255, 255, 0.25);
  color: #fff;
  backdrop-filter: blur(4px);
}

.welcome-actions .el-button:hover {
  background: rgba(255, 255, 255, 0.2);
  border-color: rgba(255, 255, 255, 0.4);
}

.welcome-deco {
  position: absolute;
  right: -40px;
  top: -40px;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(200, 164, 92, 0.25) 0%, transparent 70%);
  pointer-events: none;
}

.stat-row {
  margin-bottom: 20px;
}

.stat-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 20px;
}

.stat-card .stat-icon {
  font-size: 40px;
  width: 56px;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: var(--radius-md);
  margin-bottom: 0;
  flex-shrink: 0;
}

.stat-card .stat-info {
  display: flex;
  flex-direction: column;
}

.chart-row {
  margin-bottom: 20px;
}

.list-row {
  margin-bottom: 20px;
}

.attendance-status {
  display: flex;
  flex-direction: column;
}

.status-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 14px 0;
  border-bottom: 1px solid #f0f2f5;
}

.status-item:last-child {
  border-bottom: none;
}

.status-label {
  color: #6b7785;
  font-size: 13px;
}

.status-value {
  color: #1f2733;
  font-weight: 600;
  font-size: 15px;
}

/* 快捷入口 */
.quick-entry {
  height: 100%;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 18px 8px;
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all 0.2s ease;
  border: 1px solid transparent;
}

.quick-item:hover {
  background: var(--bg-hover);
  border-color: var(--border-light);
  transform: translateY(-2px);
}

.quick-icon {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.quick-label {
  font-size: 13px;
  color: var(--text-regular);
  font-weight: 500;
}

@media (max-width: 768px) {
  .quick-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
