<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '220px'" class="layout-aside">
      <div class="logo">
        <span v-if="!isCollapse" class="logo-text">协同办公系统</span>
        <span v-else class="logo-mini">OA</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :router="true"
        background-color="#001529"
        text-color="rgba(255,255,255,0.65)"
        active-text-color="#fff"
        class="sidebar-menu"
      >
        <el-menu-item
          v-for="item in filteredMenus"
          :key="item.index"
          :index="item.index"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <!-- 右侧内容区 -->
    <el-container>
      <!-- 顶部栏 -->
      <el-header class="layout-header">
        <div class="header-left">
          <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
            <Fold v-if="!isCollapse" />
            <Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="currentTitle">{{ currentTitle }}</el-breadcrumb-item>
          </el-breadcrumb>
        </div>
        <div class="header-right">
          <el-badge
            v-if="userStore.canAccess('notification')"
            :value="unreadCount"
            :hidden="unreadCount === 0"
            class="notification-badge"
          >
            <el-icon size="20" style="cursor:pointer" @click="$router.push('/notification')">
              <Bell />
            </el-icon>
          </el-badge>
          <el-dropdown trigger="click">
            <span class="user-info">
              <el-avatar :size="32" icon="UserFilled" />
              <span class="username">{{ userStore.username || '用户' }}</span>
              <el-tag v-if="userStore.roleLabel" size="small" type="info" effect="plain" class="role-tag">
                {{ userStore.roleLabel }}
              </el-tag>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="handleLogout">
                  <el-icon><SwitchButton /></el-icon>退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容 -->
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getUnreadCount } from '@/api/notification'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isCollapse = ref(false)
const unreadCount = ref(0)

// 全部菜单项(按角色过滤)
const allMenus = [
  { index: '/dashboard', name: 'dashboard', icon: 'Odometer', title: '仪表盘' },
  { index: '/organization', name: 'organization', icon: 'OfficeBuilding', title: '组织架构' },
  { index: '/user', name: 'user', icon: 'User', title: '用户管理' },
  { index: '/attendance', name: 'attendance', icon: 'Clock', title: '考勤管理' },
  { index: '/approval', name: 'approval', icon: 'DocumentChecked', title: '审批管理' },
  { index: '/file', name: 'file', icon: 'FolderOpened', title: '文件管理' },
  { index: '/notification', name: 'notification', icon: 'Bell', title: '通知管理' }
]

const filteredMenus = computed(() => allMenus.filter(m => userStore.canAccess(m.name)))

const activeMenu = computed(() => route.path)
const currentTitle = computed(() => route.meta?.title || '')

async function fetchUnreadCount() {
  if (!userStore.canAccess('notification')) return
  try {
    const res = await getUnreadCount()
    unreadCount.value = typeof res.data === 'number' ? res.data : (res.data?.count || 0)
  } catch (e) {
    // ignore
  }
}

function handleLogout() {
  userStore.logout()
  router.push('/login')
}

onMounted(async () => {
  // 角色未加载时拉取用户信息(刷新页面场景)
  if (!userStore.role) {
    await userStore.fetchUserInfo()
  }
  fetchUnreadCount()
  // 每30秒刷新未读消息数
  setInterval(fetchUnreadCount, 30000)
})
</script>

<style scoped>
.layout-container {
  height: 100vh;
}

.layout-aside {
  background-color: #001529;
  transition: width 0.3s;
  overflow: hidden;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 18px;
  font-weight: bold;
  border-bottom: 1px solid rgba(255,255,255,0.1);
}

.logo-mini {
  font-size: 20px;
}

.sidebar-menu {
  border-right: none;
}

.layout-header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
  box-shadow: 0 1px 4px rgba(0,0,0,0.08);
  position: relative;
  z-index: 10;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 16px;
}

.collapse-btn {
  font-size: 20px;
  cursor: pointer;
  color: #606266;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 20px;
}

.notification-badge {
  margin-top: 8px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #606266;
}

.username {
  font-size: 14px;
}

.role-tag {
  margin-left: 4px;
  transform: translateY(-1px);
}

.layout-main {
  background-color: #f0f2f5;
  padding: 20px;
  overflow-y: auto;
}
</style>