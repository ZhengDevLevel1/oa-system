<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '230px'" class="layout-aside">
      <div class="logo">
        <div class="logo-mark">
          <span class="logo-mark-inner">OA</span>
        </div>
        <transition name="fade">
          <div v-if="!isCollapse" class="logo-text">
            <span class="logo-title">协同办公平台</span>
            <span class="logo-sub">Enterprise Workspace</span>
          </div>
        </transition>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :router="true"
        background-color="transparent"
        text-color="rgba(235,240,248,0.70)"
        active-text-color="#ffffff"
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
      <div v-if="!isCollapse" class="aside-footer">
        <span class="aside-footer-text">© 2026 协同办公平台</span>
      </div>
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
          <el-breadcrumb separator="/" class="header-breadcrumb">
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
            <el-icon size="20" class="header-icon-btn" @click="$router.push('/notification')">
              <Bell />
            </el-icon>
          </el-badge>
          <el-divider direction="vertical" class="header-divider" />
          <el-dropdown trigger="click">
            <span class="user-info">
              <el-avatar :size="34" class="user-avatar">
                {{ (userStore.username || 'U').charAt(0).toUpperCase() }}
              </el-avatar>
              <span class="user-meta">
                <span class="username">{{ userStore.username || '用户' }}</span>
                <el-tag v-if="userStore.roleLabel" size="small" effect="plain" class="role-tag">
                  {{ userStore.roleLabel }}
                </el-tag>
              </span>
              <el-icon class="user-arrow"><ArrowDown /></el-icon>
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
  { index: '/dashboard', name: 'dashboard', icon: 'Odometer', title: '工作台' },
  { index: '/organization', name: 'organization', icon: 'OfficeBuilding', title: '组织架构' },
  { index: '/user', name: 'user', icon: 'User', title: '用户管理' },
  { index: '/attendance', name: 'attendance', icon: 'Clock', title: '考勤管理' },
  { index: '/approval', name: 'approval', icon: 'DocumentChecked', title: '审批中心' },
  { index: '/file', name: 'file', icon: 'FolderOpened', title: '文件中心' },
  { index: '/notification', name: 'notification', icon: 'Bell', title: '消息中心' }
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

/* 侧边栏 */
.layout-aside {
  background: linear-gradient(180deg, #0d2b54 0%, #15457c 100%);
  transition: width 0.3s ease;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  box-shadow: 2px 0 8px rgba(13, 43, 84, 0.12);
}

.logo {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 18px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  overflow: hidden;
  white-space: nowrap;
}

.logo-mark {
  width: 34px;
  height: 34px;
  border-radius: 8px;
  background: linear-gradient(135deg, #c8a45c 0%, #e0c489 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(200, 164, 92, 0.4);
}

.logo-mark-inner {
  color: #0d2b54;
  font-weight: 700;
  font-size: 15px;
  letter-spacing: 1px;
}

.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.logo-title {
  color: #ffffff;
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.logo-sub {
  color: rgba(200, 164, 92, 0.85);
  font-size: 10px;
  letter-spacing: 1px;
  text-transform: uppercase;
}

.sidebar-menu {
  border-right: none;
  flex: 1;
  padding: 12px 10px;
  overflow-y: auto;
  overflow-x: hidden;
}

/* 菜单项精致化 */
.sidebar-menu :deep(.el-menu-item) {
  border-radius: 6px;
  margin: 4px 0;
  height: 44px;
  line-height: 44px;
  transition: all 0.2s ease;
}

.sidebar-menu :deep(.el-menu-item:hover) {
  background-color: rgba(255, 255, 255, 0.08) !important;
}

.sidebar-menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(200, 164, 92, 0.18) 0%, rgba(200, 164, 92, 0.06) 100%) !important;
  box-shadow: inset 3px 0 0 #c8a45c;
  color: #fff !important;
}

.sidebar-menu :deep(.el-menu-item.is-active .el-icon) {
  color: #e0c489;
}

.aside-footer {
  padding: 12px 20px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.aside-footer-text {
  color: rgba(235, 240, 248, 0.35);
  font-size: 11px;
  letter-spacing: 0.3px;
}

/* 顶部栏 */
.layout-header {
  background: #fff;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 24px;
  height: 64px;
  box-shadow: 0 1px 4px rgba(31, 39, 51, 0.06);
  position: relative;
  z-index: 10;
  border-bottom: 1px solid #eef1f5;
}

.header-left {
  display: flex;
  align-items: center;
  gap: 18px;
}

.collapse-btn {
  font-size: 20px;
  cursor: pointer;
  color: #4a5568;
  padding: 6px;
  border-radius: 6px;
  transition: all 0.2s;
}

.collapse-btn:hover {
  color: var(--brand-primary);
  background: var(--brand-primary-light);
}

.header-breadcrumb {
  font-size: 14px;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.notification-badge {
  margin-top: 6px;
}

.header-icon-btn {
  cursor: pointer;
  color: #4a5568;
  padding: 8px;
  border-radius: 8px;
  transition: all 0.2s;
}

.header-icon-btn:hover {
  color: var(--brand-primary);
  background: var(--brand-primary-light);
}

.header-divider {
  height: 22px;
  margin: 0;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: 8px;
  transition: background 0.2s;
}

.user-info:hover {
  background: #f7f9fc;
}

.user-avatar {
  background: linear-gradient(135deg, var(--brand-primary) 0%, var(--brand-primary-hover) 100%);
  color: #fff;
  font-weight: 600;
  font-size: 14px;
  flex-shrink: 0;
}

.user-meta {
  display: flex;
  align-items: center;
  gap: 8px;
}

.username {
  font-size: 14px;
  color: #1f2733;
  font-weight: 500;
}

.role-tag {
  border-color: var(--brand-primary-light);
  color: var(--brand-primary);
  background: var(--brand-primary-light);
}

.user-arrow {
  color: #98a2b3;
  font-size: 12px;
}

/* 主内容 */
.layout-main {
  background-color: var(--bg-page);
  padding: 18px 20px;
  overflow-y: auto;
}

/* 页面根容器铺满主内容区，避免子页面右侧留白 */
.layout-main > * {
  min-width: 0;
}

/* 折叠时 logo 居中 */
.layout-aside:has(.el-menu--collapse) .logo {
  justify-content: center;
  padding: 0;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.2s ease;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
