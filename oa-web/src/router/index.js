import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '@/stores/user'

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: '/dashboard',
    meta: { requiresAuth: true },
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '仪表盘' }
      },
      {
        path: 'organization',
        name: 'organization',
        component: () => import('@/views/organization/OrganizationView.vue'),
        meta: { title: '组织架构' }
      },
      {
        path: 'user',
        name: 'user',
        component: () => import('@/views/user/UserView.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'attendance',
        name: 'attendance',
        component: () => import('@/views/attendance/AttendanceView.vue'),
        meta: { title: '考勤管理' }
      },
      {
        path: 'approval',
        name: 'approval',
        component: () => import('@/views/approval/ApprovalView.vue'),
        meta: { title: '审批管理' }
      },
      {
        path: 'file',
        name: 'file',
        component: () => import('@/views/file/FileView.vue'),
        meta: { title: '文件管理' }
      },
      {
        path: 'notification',
        name: 'notification',
        component: () => import('@/views/notification/NotificationView.vue'),
        meta: { title: '通知管理' }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

// 路由守卫: 登录校验 + 菜单权限鉴权
router.beforeEach(async (to, from, next) => {
  document.title = to.meta.title ? `${to.meta.title} - 企业协同办公系统` : '企业协同办公系统'

  if (to.meta.requiresAuth) {
    const token = localStorage.getItem('token')
    if (!token) {
      next('/login')
      return
    }
    const userStore = useUserStore()
    // 用户信息未加载(刷新页面)时拉取
    if (!userStore.role && !userStore.position) {
      await userStore.fetchUserInfo()
    }
    // 菜单权限鉴权
    if (to.name && !userStore.canAccess(to.name)) {
      next(userStore.firstAllowedRoute())
      return
    }
    next()
  } else {
    // 已登录用户访问登录页则跳转首页
    if (to.name === 'Login' && localStorage.getItem('token')) {
      const userStore = useUserStore()
      if (!userStore.role && !userStore.position) {
        await userStore.fetchUserInfo()
      }
      next(userStore.firstAllowedRoute())
      return
    }
    next()
  }
})

export default router
