<template>
  <div class="attendance-management">
    <h2 class="page-title">考勤管理</h2>

    <el-tabs v-model="activeTab" @tab-change="handleTabChange" class="attendance-tabs">
      <!-- 我的考勤 -->
      <el-tab-pane v-if="hasSelf" label="我的考勤" name="self">
        <!-- 今日打卡卡片 -->
        <el-row :gutter="20" class="check-row">
          <el-col :span="8">
            <div class="page-container check-card">
              <div class="check-header">
                <el-icon :size="40" color="var(--brand-primary)"><Clock /></el-icon>
                <h3>今日打卡</h3>
              </div>
              <div class="check-time">
                <div class="time-label">签到时间</div>
                <div class="time-value">{{ todayData.checkInTime || '-- : -- : --' }}</div>
              </div>
              <div class="check-time">
                <div class="time-label">签退时间</div>
                <div class="time-value">{{ todayData.checkOutTime || '-- : -- : --' }}</div>
              </div>
              <div class="check-status">
                <el-tag v-if="todayData.status" :type="todayData.status === 'NORMAL' ? 'success' : 'warning'" size="large">
                  {{ todayData.status === 'NORMAL' ? '正常' : '异常' }}
                </el-tag>
                <el-tag v-else type="info" size="large">未打卡</el-tag>
              </div>
              <div class="check-actions">
                <el-button type="primary" :disabled="!!todayData.checkInTime" @click="handleCheckIn" :loading="checking">
                  签到
                </el-button>
                <el-button type="warning" :disabled="!todayData.checkInTime || !!todayData.checkOutTime" @click="handleCheckOut" :loading="checking">
                  签退
                </el-button>
              </div>
            </div>
          </el-col>

          <el-col :span="16">
            <div class="page-container">
              <h3 class="section-title">本月考勤统计</h3>
              <el-row :gutter="20" class="month-stats">
                <el-col :span="6" v-for="stat in monthStats" :key="stat.label">
                  <div class="stat-item">
                    <div class="stat-num" :style="{ color: stat.color }">{{ stat.value }}</div>
                    <div class="stat-label">{{ stat.label }}</div>
                  </div>
                </el-col>
              </el-row>
            </div>
          </el-col>
        </el-row>

        <!-- 考勤记录 -->
        <div class="page-container" style="margin-top: 20px">
          <div class="toolbar">
            <h3 class="section-title">考勤记录</h3>
            <div class="toolbar-right">
              <el-date-picker
                v-model="dateRange"
                type="monthrange"
                range-separator="至"
                start-placeholder="开始月份"
                end-placeholder="结束月份"
                value-format="YYYY-MM"
                @change="handleDateChange"
              />
            </div>
          </div>

          <el-table :data="recordList" stripe v-loading="loading" table-layout="auto">
            <el-table-column prop="date" label="日期" min-width="1" />
            <el-table-column prop="checkInTime" label="签到时间" min-width="1" />
            <el-table-column prop="checkOutTime" label="签退时间" min-width="1" />
            <el-table-column prop="status" label="状态" min-width="1">
              <template #default="{ row }">
                <el-tag :type="row.status === 'NORMAL' ? 'success' : 'warning'" size="small">
                  {{ row.status === 'NORMAL' ? '正常' : '异常' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="remark" label="备注" min-width="1" show-overflow-tooltip />
          </el-table>

          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="total"
            layout="total, prev, pager, next"
            background
            style="margin-top: 16px; justify-content: flex-end"
            @current-change="handlePageChange"
          />
        </div>
      </el-tab-pane>

      <!-- 考勤管理 -->
      <el-tab-pane v-if="hasManage" label="考勤管理" name="manage">
        <div class="page-container">
          <div class="toolbar">
            <h3 class="section-title">下级考勤记录</h3>
            <div class="toolbar-right manage-toolbar">
              <el-date-picker
                v-model="manageDateRange"
                type="daterange"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                value-format="YYYY-MM-DD"
              />
              <el-input
                v-model="manageKeyword"
                placeholder="搜索姓名"
                clearable
                style="width: 180px"
                @keyup.enter="handleManageSearch"
              />
              <el-button type="primary" @click="handleManageSearch">搜索</el-button>
              <el-button @click="handleManageReset">重置</el-button>
            </div>
          </div>

          <el-table :data="manageList" stripe v-loading="manageLoading" @row-click="openDetail" table-layout="auto">
            <el-table-column prop="userName" label="姓名" min-width="1" />
            <el-table-column prop="checkDate" label="日期" min-width="1" />
            <el-table-column prop="checkInTime" label="签到时间" min-width="1" />
            <el-table-column prop="checkOutTime" label="签退时间" min-width="1" />
            <el-table-column prop="status" label="状态" min-width="1">
              <template #default="{ row }">
                <el-tag :type="getStatusType(row.status)" size="small">
                  {{ getStatusLabel(row.status) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="80" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click.stop="openDetail(row)">详情</el-button>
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
            @current-change="fetchManageList"
          />
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- 用户考勤详情弹窗 -->
    <el-dialog v-model="detailVisible" :title="`${detailUser?.userName || ''} 的考勤记录`" width="720px">
      <div class="detail-toolbar">
        <el-date-picker
          v-model="detailDateRange"
          type="monthrange"
          range-separator="至"
          start-placeholder="开始月份"
          end-placeholder="结束月份"
          value-format="YYYY-MM"
          @change="fetchDetail"
        />
      </div>
      <el-table :data="detailList" stripe v-loading="detailLoading" max-height="420" table-layout="auto">
        <el-table-column prop="checkDate" label="日期" min-width="1" />
        <el-table-column prop="checkInTime" label="签到时间" min-width="1" />
        <el-table-column prop="checkOutTime" label="签退时间" min-width="1" />
        <el-table-column prop="status" label="状态" min-width="1">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusLabel(row.status) }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Clock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import {
  checkIn, checkOut, getTodayAttendance, getMonthAttendance, getAttendanceRecord,
  getManageAttendanceList, getSubordinateAttendance
} from '@/api/attendance'

const userStore = useUserStore()
const hasSelf = userStore.hasMenu('attendance_self')
const hasManage = userStore.hasMenu('attendance_manage')
const activeTab = ref(hasSelf ? 'self' : 'manage')
const manageLoaded = ref(false)

// ===== 状态映射(管理端数值状态: 0=正常/1=迟到/2=早退/3=缺卡) =====
const statusMap = {
  0: { label: '正常', type: 'success' },
  1: { label: '迟到', type: 'warning' },
  2: { label: '早退', type: 'info' },
  3: { label: '缺卡', type: 'danger' }
}
function getStatusType(status) {
  return statusMap[status]?.type || 'info'
}
function getStatusLabel(status) {
  return statusMap[status]?.label || '未知'
}

// ===== 我的考勤 =====
const checking = ref(false)
const loading = ref(false)
const todayData = ref({})
const recordList = ref([])
const allRecords = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const dateRange = ref([])

const monthStats = ref([
  { label: '正常出勤', value: 0, color: '#1a8a5a' },
  { label: '迟到', value: 0, color: '#c8801f' },
  { label: '早退', value: 0, color: '#d4a017' },
  { label: '缺勤', value: 0, color: '#c0392b' }
])

async function handleCheckIn() {
  checking.value = true
  try {
    await checkIn()
    ElMessage.success('签到成功')
    fetchToday()
    fetchMonth()
  } catch (e) {
    // ignore
  } finally {
    checking.value = false
  }
}

async function handleCheckOut() {
  checking.value = true
  try {
    await checkOut()
    ElMessage.success('签退成功')
    fetchToday()
    fetchMonth()
  } catch (e) {
    // ignore
  } finally {
    checking.value = false
  }
}

async function fetchToday() {
  try {
    const res = await getTodayAttendance()
    todayData.value = res.data || {}
  } catch (e) {
    // ignore
  }
}

async function fetchMonth() {
  try {
    const res = await getMonthAttendance()
    if (res.data) {
      monthStats.value[0].value = res.data.normal || 0
      monthStats.value[1].value = res.data.late || 0
      monthStats.value[2].value = res.data.earlyLeave || 0
      monthStats.value[3].value = res.data.absent || 0
    }
  } catch (e) {
    // ignore
  }
}

async function fetchRecords() {
  loading.value = true
  try {
    const params = {}
    if (dateRange.value && dateRange.value.length === 2) {
      params.startMonth = dateRange.value[0]
      params.endMonth = dateRange.value[1]
    }
    const res = await getAttendanceRecord(params)
    let list = []
    if (Array.isArray(res.data)) {
      // 后端返回完整列表
      list = res.data
    } else if (res.data && Array.isArray(res.data.records)) {
      // 后端返回分页结构
      list = res.data.records
    }
    allRecords.value = list
    total.value = list.length
    paginateRecords()
  } catch (e) {
    // ignore
  } finally {
    loading.value = false
  }
}

function paginateRecords() {
  const start = (page.value - 1) * pageSize.value
  recordList.value = allRecords.value.slice(start, start + pageSize.value)
}

function handleDateChange() {
  page.value = 1
  fetchRecords()
}

function handlePageChange() {
  paginateRecords()
}

// ===== 考勤管理 =====
const manageLoading = ref(false)
const manageList = ref([])
const manageTotal = ref(0)
const managePage = ref(1)
const managePageSize = ref(10)
const manageDateRange = ref([])
const manageKeyword = ref('')

async function fetchManageList() {
  manageLoading.value = true
  try {
    const params = { page: managePage.value, size: managePageSize.value }
    if (manageDateRange.value && manageDateRange.value.length === 2) {
      params.startDate = manageDateRange.value[0]
      params.endDate = manageDateRange.value[1]
    }
    if (manageKeyword.value.trim()) {
      params.keyword = manageKeyword.value.trim()
    }
    const res = await getManageAttendanceList(params)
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
  fetchManageList()
}

function handleManageReset() {
  manageDateRange.value = []
  manageKeyword.value = ''
  managePage.value = 1
  fetchManageList()
}

// ===== 用户详情弹窗 =====
const detailVisible = ref(false)
const detailLoading = ref(false)
const detailUser = ref(null)
const detailList = ref([])
const detailDateRange = ref([])

function openDetail(row) {
  detailUser.value = row
  detailDateRange.value = []
  detailList.value = []
  detailVisible.value = true
  fetchDetail()
}

async function fetchDetail() {
  if (!detailUser.value) return
  detailLoading.value = true
  try {
    const params = {}
    if (detailDateRange.value && detailDateRange.value.length === 2) {
      params.startMonth = detailDateRange.value[0]
      params.endMonth = detailDateRange.value[1]
    }
    const res = await getSubordinateAttendance(detailUser.value.userId, params)
    if (Array.isArray(res.data)) {
      detailList.value = res.data
    } else {
      detailList.value = res.data?.records || []
    }
  } catch (e) {
    // ignore
  } finally {
    detailLoading.value = false
  }
}

// ===== Tab 切换 =====
function handleTabChange(name) {
  if (name === 'manage' && !manageLoaded.value) {
    manageLoaded.value = true
    fetchManageList()
  }
}

onMounted(() => {
  if (hasSelf) {
    fetchToday()
    fetchMonth()
    fetchRecords()
  }
  if (hasManage && activeTab.value === 'manage') {
    manageLoaded.value = true
    fetchManageList()
  }
})
</script>

<style scoped>
.check-row {
  margin-bottom: 0;
}

.check-card {
  text-align: center;
  position: relative;
  overflow: hidden;
}

.check-card::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 4px;
  background: linear-gradient(90deg, var(--brand-primary), var(--brand-primary-hover));
}

.check-header {
  margin-bottom: 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.check-header .el-icon {
  width: 56px;
  height: 56px;
  border-radius: var(--radius-lg);
  background: var(--brand-primary-light);
  color: var(--brand-primary);
}

.check-header h3 {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-primary);
  letter-spacing: 0.2px;
}

.check-time {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 4px;
  border-bottom: 1px solid var(--border-light);
}

.time-label {
  font-size: 13px;
  color: var(--text-secondary);
}

.time-value {
  color: var(--text-primary);
  font-weight: 600;
  font-size: 16px;
  letter-spacing: 0.3px;
}

.check-status {
  margin: 20px 0 18px;
}

.check-actions {
  display: flex;
  gap: 12px;
  justify-content: center;
}

.month-stats {
  text-align: center;
}

.stat-item {
  padding: 18px 0;
  border-right: 1px solid var(--border-light);
}

.stat-item:last-child {
  border-right: none;
}

.stat-num {
  font-size: 26px;
  font-weight: 600;
  line-height: 1.2;
  letter-spacing: 0.3px;
  font-variant-numeric: tabular-nums;
}

.stat-label {
  font-size: 13px;
  color: var(--text-secondary);
  margin-top: 6px;
}

.detail-toolbar {
  margin-bottom: 16px;
}
</style>
