# OA System Web - 企业协同办公系统前端

基于 **Vue 3 + Element Plus + Vite** 的企业级分布式协同办公系统前端工程。

<p align="center">
  <img src="https://img.shields.io/badge/Vue-3.4-4FC0D0?logo=vue.js" />
  <img src="https://img.shields.io/badge/Vite-5.4-646CFF?logo=vite" />
  <img src="https://img.shields.io/badge/Element_Plus-2.7-409EFF?logo=element" />
  <img src="https://img.shields.io/badge/Pinia-2.1-FFC024?logo=pinia" />
</p>

---

## ✨ 特性

- 🎨 **企业级UI设计**：参考招商银行/平安银行企业版风格，专业大气
- 🔐 **四维权限体系**：角色 + 职位 + 菜单 + 数据范围，精细管控
- 🏢 **多组织架构**：支持公司 → 一级部门 → 二级子部门三级层级
- 📊 **数据范围控制**：ALL / COMPANY / DEPT_LIST / SELF 四种可见范围
- 📢 **广播消息模型**：文件/通知按部门或全公司广播发送
- 🔄 **动态路由**：基于菜单权限的路由守卫，无权限自动跳转
- 💾 **状态持久化**：Token + 用户信息 localStorage 持久化
- ⚡ **实时通知**：WebSocket 推送，未读消息实时计数

## 🛠️ 技术栈

| 技术 | 版本 | 说明 |
|------|------|------|
| Vue | 3.4+ | 渐进式前端框架 |
| Vite | 5.4+ | 下一代前端构建工具 |
| Element Plus | 2.7+ | Vue3 组件库 |
| Pinia | 2.1+ | Vue3 官方状态管理 |
| Vue Router | 4.3+ | 路由管理 |
| Axios | 1.7+ | HTTP 请求库 |
| @element-plus/icons-vue | 2.3+ | Element Plus 图标库 |

## 📁 项目结构

```
oa-web/
├── index.html                    # 入口 HTML
├── package.json                  # 依赖和脚本配置
├── vite.config.js                # Vite 构建配置
└── src/
    ├── main.js                   # 应用入口，注册插件
    ├── App.vue                   # 根组件
    ├── api/                      # API 接口模块
    │   ├── auth.js               #   认证（登录/注册/用户信息）
    │   ├── user.js               #   用户管理
    │   ├── org.js                #   组织架构（公司/部门/菜单）
    │   ├── attendance.js         #   考勤管理（打卡/统计/管理）
    │   ├── approval.js           #   审批管理（申请/审批/管理）
    │   ├── file.js               #   文件管理（上传/广播/管理）
    │   └── notification.js       #   通知管理（发送/接收/管理）
    ├── layout/
    │   └── MainLayout.vue        # 主布局（侧边栏 + 顶栏 + 动态菜单）
    ├── router/
    │   └── index.js              # 路由配置 + 权限守卫
    ├── stores/
    │   └── user.js               # Pinia 用户状态管理（权限计算）
    ├── styles/
    │   └── global.css            # 全局样式
    ├── utils/
    │   └── request.js            # Axios 封装（Token + 错误处理）
    └── views/
        ├── login/                # 登录/注册
        │   └── LoginView.vue
        ├── dashboard/            # 仪表盘
        │   └── DashboardView.vue
        ├── organization/         # 组织架构
        │   └── OrganizationView.vue
        ├── user/                 # 用户管理
        │   └── UserView.vue
        ├── attendance/           # 考勤管理
        │   └── AttendanceView.vue
        ├── approval/             # 审批管理
        │   └── ApprovalView.vue
        ├── file/                 # 文件管理
        │   └── FileView.vue
        └── notification/         # 通知管理
            └── NotificationView.vue
```

## 🚀 快速开始

### 环境要求

- Node.js >= 18
- npm >= 8

### 安装与启动

```bash
# 安装依赖
npm install

# 开发模式（默认端口 5173，API代理到 Gateway 8080）
npm run dev

# 生产构建
npm run build

# 预览构建结果
npm run preview
```

## 📱 页面功能

### 1. 登录/注册
- 登录与注册双模式切换
- 表单验证（用户名、密码、确认密码、邮箱）
- JWT Token 自动持久化
- 路由守卫自动跳转

### 2. 仪表盘
- 统计卡片：用户总数、今日出勤、待审批、未读消息
- 今日考勤状态
- 快捷操作入口（考勤打卡、发起审批、上传文件）
- 待审批事项列表（最近5条）
- 未读通知列表（最近5条）

### 3. 组织架构
- 公司CRUD管理
- 部门树形管理（一级部门 + 二级子部门）
- 菜单权限分配给部门
- 部门成员继承菜单权限

### 4. 用户管理
- 部门树 + 用户列表双栏布局
- 用户CRUD（含公司/部门/职位选择）
- 职位类型：董事长/经理/部门主管/部门员工
- 数据范围：ALL/COMPANY/DEPT_LIST/SELF

### 5. 考勤管理
- **个人考勤**：签到/签退、月度统计
- **管理考勤**：查看下级考勤记录、异常统计
- 状态：正常/迟到/早退/缺卡

### 6. 审批管理
- **我的审批**：提交和查看自己的审批
- **待审批**：当前审批人为自己的申请
- **管理审批**：查看下级提交的审批
- 审批类型：请假/报销/出差/加班/其他

### 7. 文件管理
- **发送文件**：选择部门或全公司广播发送
- **收到文件**：查看发送给自己的文件
- **文件管理**：管理自己和下级的文件
- 支持拖拽上传、在线预览

### 8. 通知管理
- **发送通知**：选择部门或全公司广播发送
- **收到通知**：时间线风格展示
- **管理通知**：管理自己和下级的通知
- WebSocket 实时推送

## 🔐 权限体系

### 角色与数据范围

| 角色 | 职位 | 数据范围 | 可见模块 |
|------|------|----------|---------|
| super_admin | - | ALL | 全部 |
| user | chairman | COMPANY | 组织架构、用户、考勤、审批、文件、通知 |
| user | manager | DEPT_LIST | 用户(下级)、考勤(下级)、审批(下级) |
| user | dept_leader | DEPT_LIST | 考勤(本部门)、审批(本部门)、通知 |
| user | employee | SELF | 仪表盘、个人考勤、我的申请、文件、通知 |

### 菜单权限码

| 菜单Key | 说明 |
|---------|------|
| org_view | 查看组织架构 |
| user_view | 查看用户 |
| user_manage | 管理用户 |
| attendance_self | 提交/查看考勤 |
| attendance_manage | 管理考勤 |
| approval_self | 提交/查看审批 |
| approval_manage | 管理审批 |
| file_self | 提交/查看文件 |
| file_manage | 管理文件 |
| notification_self | 发送/查看通知 |
| notification_manage | 管理通知 |

### 路由权限守卫

```js
// stores/user.js 中的 moduleVisible() 函数
// 基于角色 + 职位 + 菜单集合动态计算可见模块
export function moduleVisible(moduleName, { role, position, menus }) {
  if (role === 'super_admin') return true
  const set = new Set(menus || [])
  switch (moduleName) {
    case 'dashboard': return true
    case 'organization': return position === 'chairman'
    case 'user': return set.has('user_view') || set.has('user_manage')
    case 'attendance': return set.has('attendance_self') || set.has('attendance_manage')
    case 'approval': return set.has('approval_self') || set.has('approval_manage')
    case 'file': return set.has('file_self') || set.has('file_manage')
    case 'notification': return set.has('notification_self') || set.has('notification_manage')
    default: return false
  }
}
```

## 🌐 API 接口

所有请求通过 Gateway (8080) 统一入口，无需 `/api/v1` 前缀：

### 认证

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/auth/login` | 登录 |
| POST | `/auth/register` | 注册 |
| GET | `/auth/user/info` | 获取用户信息 |

### 组织架构

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/company/list` | 公司列表 |
| POST | `/company/add` | 新增公司 |
| PUT | `/company/update` | 更新公司 |
| DELETE | `/company/{id}` | 删除公司 |
| GET | `/dept/tree` | 部门树 |
| POST | `/dept/add` | 新增部门 |
| PUT | `/dept/update` | 更新部门 |
| DELETE | `/dept/{id}` | 删除部门 |
| GET | `/menu/list` | 菜单列表 |
| POST | `/menu/add` | 新增菜单权限 |
| GET | `/dept-menu/list` | 部门菜单分配 |
| POST | `/dept-menu/assign` | 分配菜单给部门 |

### 用户管理

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/user/list` | 用户列表（支持数据范围过滤） |
| GET | `/user/{id}` | 用户详情 |
| POST | `/user/add` | 新增用户 |
| PUT | `/user/update` | 更新用户 |
| DELETE | `/user/{id}` | 删除用户 |

### 考勤

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/attendance/check-in` | 签到 |
| POST | `/attendance/check-out` | 签退 |
| GET | `/attendance/today` | 今日考勤 |
| GET | `/attendance/list` | 考勤记录（范围过滤） |
| GET | `/attendance/manage/list` | 管理考勤列表 |

### 审批

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/approval/create` | 创建审批 |
| GET | `/approval/list/my` | 我的审批 |
| GET | `/approval/list/pending` | 待审批列表 |
| GET | `/approval/list/manage` | 管理审批列表 |
| POST | `/approval/approve/{id}` | 通过审批 |
| POST | `/approval/reject/{id}` | 驳回审批 |
| GET | `/approval/{id}` | 审批详情 |

### 文件

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/file/upload` | 上传文件（广播到部门/公司） |
| GET | `/file/received/list` | 收到的文件 |
| GET | `/file/manage/list` | 管理的文件 |
| GET | `/file/preview/{id}` | 文件预览 |
| DELETE | `/file/{id}` | 删除文件 |

### 通知

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/notification/send` | 发送通知（广播） |
| GET | `/notification/received/list` | 收到的通知 |
| GET | `/notification/manage/list` | 管理的通知 |
| GET | `/notification/unread/count` | 未读消息数 |
| PUT | `/notification/read/{id}` | 标记已读 |

## ⚙️ 配置说明

### Vite 配置 (`vite.config.js`)

```js
// 路径别名：@ 指向 src/ 目录
// 开发服务器端口：5173
// API 代理：/auth, /user, /dept, /company, /menu, /attendance, /approval, /file, /notification
//           全部转发到 http://localhost:8080
```

### 请求封装 (`src/utils/request.js`)

- 自动携带 `Authorization: Bearer <token>` 请求头
- 401 响应自动跳转登录页
- 统一错误提示（Element Plus Message）
- 请求超时：30 秒

### 路由守卫 (`src/router/index.js`)

- 未登录 → 跳转 `/login`
- 已登录访问 `/login` → 跳转首个有权限的页面
- 基于菜单权限的模块访问控制
- 页面标题随路由自动更新

## 🔗 后端服务

后端为 Spring Cloud 微服务架构，通过 Gateway (8080) 统一对外：

| 服务 | 端口 | 说明 |
|------|------|------|
| oa-gateway | 8080 | API 网关 |
| oa-auth | 8081 | 认证鉴权 |
| oa-user | 8082 | 用户/组织/权限 |
| oa-attendance | 8083 | 考勤管理 |
| oa-approval | 8084 | 审批流程 |
| oa-file | 8085 | 文件管理 |
| oa-notification | 8086 | 消息通知 |

详见 [oa-system README](../oa-system/README.md)
