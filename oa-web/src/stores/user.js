import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login, register, getUserInfo } from '@/api/auth'

// 职位标签
export const POSITION_LABELS = {
  chairman: '董事长',
  manager: '经理',
  dept_leader: '部门主管',
  employee: '部门员工'
}

// 模块 -> 可见所需菜单(任一即可); dashboard 总是可见; organization 需超管/董事长
export function moduleVisible(moduleName, { role, position, menus }) {
  if (role === 'super_admin') return true
  const set = new Set(menus || [])
  switch (moduleName) {
    case 'dashboard':
      return true
    case 'organization':
      return position === 'chairman'
    case 'user':
      return set.has('user_view') || set.has('user_manage')
    case 'attendance':
      return set.has('attendance_self') || set.has('attendance_manage')
    case 'approval':
      return set.has('approval_self') || set.has('approval_manage')
    case 'file':
      return set.has('file_self') || set.has('file_manage')
    case 'notification':
      return set.has('notification_self') || set.has('notification_manage')
    default:
      return false
  }
}

// 路由顺序(用于首项可访问路由)
export const ROUTE_ORDER = ['dashboard', 'organization', 'user', 'attendance', 'approval', 'file', 'notification']

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const stored = localStorage.getItem('userInfo')
  const userInfo = ref(stored && stored !== 'undefined' ? JSON.parse(stored) : {})

  const isLoggedIn = computed(() => !!token.value)
  const username = computed(() => userInfo.value.username || '')
  const role = computed(() => userInfo.value.role || '')
  const position = computed(() => userInfo.value.position || '')
  const menus = computed(() => userInfo.value.menus || [])
  const companyId = computed(() => userInfo.value.companyId || null)
  const deptId = computed(() => userInfo.value.deptId || null)

  const positionLabel = computed(() => POSITION_LABELS[position.value] || (role.value === 'super_admin' ? '超级管理员' : ''))
  const roleLabel = computed(() => POSITION_LABELS[position.value] || (role.value === 'super_admin' ? '超级管理员' : ''))
  const isSuperAdmin = computed(() => role.value === 'super_admin')

  // 是否拥有某菜单权限
  function hasMenu(code) {
    if (role.value === 'super_admin') return true
    return menus.value.includes(code)
  }

  // 是否可访问某路由(模块)
  function canAccess(routeName) {
    return moduleVisible(routeName, { role: role.value, position: position.value, menus: menus.value })
  }

  // 首个可访问路由路径
  function firstAllowedRoute() {
    const found = ROUTE_ORDER.find(name => canAccess(name))
    return '/' + (found || 'dashboard')
  }

  async function loginAction(loginData) {
    const res = await login(loginData)
    const tokenStr = res.data
    token.value = tokenStr
    localStorage.setItem('token', tokenStr)
    await fetchUserInfo()
    return res
  }

  async function registerAction(registerData) {
    const res = await register(registerData)
    return res
  }

  function logout() {
    token.value = ''
    userInfo.value = {}
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
  }

  async function fetchUserInfo() {
    try {
      const res = await getUserInfo()
      userInfo.value = res.data
      localStorage.setItem('userInfo', JSON.stringify(res.data))
    } catch (e) {
      console.error('获取用户信息失败', e)
    }
  }

  return {
    token,
    userInfo,
    isLoggedIn,
    username,
    role,
    position,
    menus,
    companyId,
    deptId,
    positionLabel,
    roleLabel,
    isSuperAdmin,
    loginAction,
    registerAction,
    logout,
    fetchUserInfo,
    hasMenu,
    canAccess,
    firstAllowedRoute
  }
})
