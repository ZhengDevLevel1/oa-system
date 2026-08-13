# OA System - 企业分布式协同办公系统

<p align="center">
  <strong>Enterprise Distributed Collaborative Office System</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Spring%20Boot-3.2-6DB33F?logo=springboot" />
  <img src="https://img.shields.io/badge/Spring%20Cloud-2023.0-6DB33F?logo=spring" />
  <img src="https://img.shields.io/badge/Java-17-ED8B00?logo=java" />
  <img src="https://img.shields.io/badge/Vue-3.4-4FC0D0?logo=vue.js" />
  <img src="https://img.shields.io/badge/MySQL-8.0-44791A?logo=mysql" />
  <img src="https://img.shields.io/badge/Redis-7.2-DC382D?logo=redis" />
  <img src="https://img.shields.io/badge/Docker-2496ED?logo=docker" />
</p>

---

## 📖 项目介绍

企业内部一站式办公平台，采用**前后端分离 + 微服务架构**，涵盖考勤管理、审批流程、文件管理、消息通知等核心功能，支持多公司多部门协同操作，保障系统高可用与数据安全。

### ✨ 核心亮点

- 🏗️ **微服务架构**：基于 Spring Cloud + Nacos，服务治理与配置统一管理
- 🔐 **多层次权限**：角色(Role) + 职位(Position) + 菜单(Menu) + 数据范围(DataScope) 四维权限模型
- 🏢 **多租户隔离**：支持多公司独立运营，数据按 company_id 隔离
- 📋 **三级组织架构**：公司 → 一级部门 → 二级子部门，权限逐级继承
- 🔄 **数据范围控制**：ALL / COMPANY / DEPT_LIST / SELF 四种可见范围
- 📢 **广播消息模型**：文件与通知按部门/公司广播，送达记录表追踪接收状态
- ⏰ **分布式任务调度**：XXL-JOB 实现考勤统计、审批超时提醒、日志清理
- 📦 **对象存储**：MinIO 支撑企业文档上传、权限管控与在线预览
- 🐳 **容器化部署**：Docker Compose 一键启动全系统

---

## 🏗️ 技术栈

### 后端

| 类别 | 技术 | 版本 |
|------|------|------|
| 语言 | Java | 17 |
| 框架 | Spring Boot | 3.2.0 |
| 微服务 | Spring Cloud | 2023.0.0 |
| 微服务 | Spring Cloud Alibaba | 2022.0.0.0-RC2 |
| 服务注册/配置 | Nacos | 2.2.3 |
| 网关 | Spring Cloud Gateway | - |
| 数据库 | MySQL | 8.0 |
| 缓存 | Redis + Redisson | 7.2 / 3.25.2 |
| ORM | MyBatis-Plus | 3.5.5 |
| 消息队列 | RabbitMQ | 3.12 |
| 对象存储 | MinIO | RELEASE.2024-01-16 |
| 分布式任务 | XXL-JOB | 2.4.0 |
| 鉴权 | Spring Security + JWT | - |
| 工具库 | Hutool | 5.8.25 |
| API文档 | Knife4j | - |

### 前端

| 类别 | 技术 | 版本 |
|------|------|------|
| 框架 | Vue | 3.4 |
| 路由 | Vue Router | 4.3 |
| 状态管理 | Pinia | 2.1 |
| UI组件库 | Element Plus | 2.7 |
| HTTP客户端 | Axios | 1.7 |
| 构建工具 | Vite | 5.4 |

---

## 📦 模块划分

```
oa-system/
├── oa-common          # 公共模块: 工具类、实体、统一响应、异常处理
├── oa-gateway         # API网关: 路由转发、鉴权过滤、CORS
├── oa-auth            # 认证服务: 登录/注册、JWT Token签发
├── oa-user            # 用户中心: 用户管理、部门管理、公司管理、菜单权限
├── oa-attendance      # 考勤服务: 打卡、考勤统计
├── oa-approval        # 审批服务: 审批流程、审批提醒
├── oa-file            # 文件服务: 文件上传、广播、权限管控
├── oa-notification    # 通知服务: 消息通知、WebSocket实时推送
├── sql/               # 数据库初始化脚本
├── Dockerfile         # 通用Docker构建文件
└── docker-compose.yml # 一键部署编排
```

### 服务端口

| 服务 | 端口 | 说明 |
|------|------|------|
| oa-gateway | 8080 | API网关入口 |
| oa-auth | 8081 | 认证鉴权 |
| oa-user | 8082 | 用户/组织/权限 |
| oa-attendance | 8083 | 考勤管理 |
| oa-approval | 8084 | 审批流程 |
| oa-file | 8085 | 文件管理 |
| oa-notification | 8086 | 消息通知 |
| MySQL | 3306 | 数据库 |
| Redis | 6379 | 缓存 |
| Nacos | 8848 | 注册/配置中心 |
| MinIO | 9000 / 9001 | 对象存储 |
| RabbitMQ | 5672 / 15672 | 消息队列 |
| XXL-JOB Admin | 8088 | 任务调度中心 |

---

## 🏛️ 系统架构

```
                        ┌──────────────┐
                        │   Vue3 前端  │
                        │  (oa-web)    │
                        └──────┬───────┘
                               │ HTTP / WebSocket
                        ┌──────▼───────┐
                        │  API Gateway │
                        │  (8080)      │
                        │  AuthFilter  │
                        └──────┬───────┘
                               │ 路由转发 (lb://)
          ┌────────────┬───────┼────────┬────────────┐
          │            │       │        │            │
    ┌─────▼────┐ ┌─────▼──┐ ┌──▼───┐ ┌──▼────┐ ┌────▼────┐
    │ oa-auth  │ │oa-user │ │oa-   │ │oa-    │ │oa-notify│
    │  (8081)  │ │(8082)  │ │attend│ │approv │ │  (8086) │
    └────┬─────┘ └──┬─────┘ └──┬───┘ └──┬────┘ └────┬────┘
         │          │          │       │           │
         │    ┌─────▼────┐  ┌──▼───┐  │     ┌──────▼──────┐
         │    │  MySQL   │  │Redis │  │     │  RabbitMQ   │
         │    │  (3306)  │  │(6379)│  │     │   (5672)    │
         │    └─────┬────┘  └──┬───┘  │     └─────────────┘
         │          │          │       │
         │    ┌─────▼────┐  ┌──▼───┐  │     ┌──────────────┐
         │    │  MinIO   │  │Nacos │  │     │  XXL-JOB     │
         │    │ (9000)   │  │(8848)│  │     │  (8088)      │
         │    └──────────┘  └──────┘  │     └──────────────┘
         │                               │
    ┌────▼────┐                    ┌─────▼─────┐
    │oa-file  │                    │ oa-approval│
    │ (8085)  │                    │  (8084)    │
    └─────────┘                    └───────────┘
```

### 调用链路

```
前端请求 → Gateway(8080) → AuthGlobalFilter(JWT校验) → 路由转发 → 目标微服务
                                                           │
                                                     OpenFeign → 其他微服务
                                                           │
                                                     MyBatis-Plus → MySQL
                                                           │
                                                     Redis缓存 / RabbitMQ / MinIO
```

---

## 🔐 权限模型

### 组织架构

```
公司 (Company)
├── 一级部门 (Dept L1)
│   ├── 二级子部门 (Dept L2) ← 部门员工 / 部门主管
│   └── 二级子部门 (Dept L2)
└── ...
```

### 角色与权限矩阵

| 角色 | 职位 | 数据范围 | 可访问菜单 |
|------|------|----------|-----------|
| super_admin | - | ALL (全部) | 所有模块 |
| chairman (董事长) | 公司级 | COMPANY (本公司全部) | 组织架构、用户管理、考勤、审批、文件、通知 |
| manager (经理) | 一级部门级 | DEPT_LIST (本部门+子部门) | 用户管理(下级)、考勤(下级)、审批(下级) |
| dept_leader (部门主管) | 二级部门级 | DEPT_LIST (本部门) | 考勤(本部门)、审批(本部门)、通知 |
| employee (部门员工) | 普通员工 | SELF (仅自己) | 仪表盘、个人考勤、我的申请、文件管理、通知查看 |

### 数据范围模型

```java
public enum ScopeType {
    ALL,        // 超管: 无过滤
    COMPANY,    // 董事长: 按公司过滤
    DEPT_LIST,  // 经理/主管: 按部门ID列表过滤
    SELF        // 员工: 仅按自身用户ID过滤
}
```

### 菜单权限分配

菜单通过 `sys_dept_menu` 表分配给部门，部门下所有成员自动继承：

| 菜单Key | 说明 | 适用角色 |
|---------|------|---------|
| org_view | 查看组织架构 | chairman, manager |
| user_view | 查看用户 | chairman, manager, dept_leader |
| user_manage | 管理用户 | chairman, manager |
| attendance_self | 提交/查看考勤 | 全部用户 |
| attendance_manage | 管理考勤 | chairman, manager, dept_leader |
| approval_self | 提交/查看审批 | 全部用户 |
| approval_manage | 管理审批 | chairman, manager |
| file_self | 提交/查看文件 | 全部用户 |
| file_manage | 管理文件 | chairman, manager |
| notification_self | 发送/查看通知 | 全部用户 |
| notification_manage | 管理通知 | chairman, manager |

---

## 📊 数据库设计

核心表结构：

| 表名 | 说明 |
|------|------|
| sys_company | 公司表 |
| sys_dept | 部门表 (支持两级层级) |
| sys_user | 用户表 (含 role, position, company_id, dept_id) |
| sys_menu | 菜单权限表 |
| sys_dept_menu | 部门-菜单关联表 |
| att_record | 考勤记录表 |
| app_approval | 审批申请表 |
| file_document | 文件文档表 (广播模型) |
| file_delivery | 文件送达表 |
| msg_notification | 通知消息表 (广播模型) |
| msg_notification_delivery | 通知送达表 |

> 完整DDL请参见 [sql/init.sql](sql/init.sql)

---

## 🚀 快速开始

### 前置依赖

- JDK 17+
- Maven 3.8+
- Node.js 18+
- MySQL 8.0+
- Redis 7.0+
- Docker 24+ (可选)

### 方式一：本地运行

#### 1. 初始化数据库

```bash
mysql -u root -p < sql/init.sql
```

#### 2. 启动基础设施

```bash
# Redis
redis-server --requirepass redis

# Nacos (standalone)
# 下载 nacos-server 并启动
sh startup.sh -m standalone

# RabbitMQ
docker run -d --name oa-rabbitmq \
  -p 5672:5672 -p 15672:15672 \
  -e RABBITMQ_DEFAULT_USER=guest -e RABBITMQ_DEFAULT_PASS=guest \
  rabbitmq:3.12-management

# MinIO
docker run -d --name oa-minio \
  -p 9000:9000 -p 9001:9001 \
  -e MINIO_ROOT_USER=admin -e MINIO_ROOT_PASSWORD=minioAdmin123 \
  minio/minio server /data --console-address ":9001"

# XXL-JOB Admin
# 下载 xxl-job-admin 并启动
```

#### 3. 构建并启动后端服务

```bash
cd oa-system
mvn clean package -DskipTests

# 按顺序启动
java -jar oa-gateway/target/oa-gateway.jar &     # 8080
java -jar oa-auth/target/oa-auth.jar &             # 8081
java -jar oa-user/target/oa-user.jar &             # 8082
java -jar oa-attendance/target/oa-attendance.jar & # 8083
java -jar oa-approval/target/oa-approval.jar &      # 8084
java -jar oa-file/target/oa-file.jar &             # 8085
java -jar oa-notification/target/oa-notification.jar & # 8086
```

#### 4. 启动前端

```bash
cd oa-web
npm install
npm run dev
# 访问 http://localhost:5173
```

### 方式二：Docker Compose 一键部署

```bash
# 构建并启动全部服务
docker-compose up -d --build

# 查看服务状态
docker-compose ps

# 查看日志
docker-compose logs -f oa-gateway
```

---

## 🔑 默认账号

| 用户名 | 密码 | 角色 | 职位 | 说明 |
|--------|------|------|------|------|
| admin | 123456 | super_admin | - | 全局超级管理员 |
| chairman | 123456 | user | chairman | 董事长 |
| manager | 123456 | user | manager | 技术部经理 |
| leader | 123456 | user | dept_leader | 研发组主管 |
| employee | 123456 | user | employee | 普通员工 |

---

## 🌐 API路由

所有请求通过 Gateway (8080) 统一入口：

| 路径前缀 | 目标服务 | 说明 |
|----------|---------|------|
| `/auth/**` | oa-auth | 登录/注册/Token |
| `/user/**` | oa-user | 用户CRUD |
| `/dept/**` | oa-user | 部门CRUD |
| `/company/**` | oa-user | 公司CRUD |
| `/menu/**` | oa-user | 菜单权限 |
| `/attendance/**` | oa-attendance | 考勤打卡/统计 |
| `/approval/**` | oa-approval | 审批流程 |
| `/file/**` | oa-file | 文件上传/下载 |
| `/notification/**` | oa-notification | 通知消息 |

### 认证方式

```
POST /auth/login
Content-Type: application/json

{
  "username": "admin",
  "password": "123456"
}

# 返回
{
  "code": 200,
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9..."
  }
}

# 后续请求携带
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

---

## 📁 项目结构

```
oa-system/
├── oa-common/                    # 公共模块
│   └── src/main/java/com/oa/common/
│       ├── config/                # Redis等配置
│       ├── entity/                # 基础实体
│       ├── exception/             # 异常处理
│       ├── mapper/                # 数据范围Mapper (ScopeMapper)
│       ├── result/                # 统一响应封装
│       └── utils/                 # 工具类(JWT/数据范围/用户上下文)
│
├── oa-gateway/                    # API网关
│   └── src/main/java/com/oa/gateway/
│       ├── config/                # CORS配置
│       ├── filter/                # 鉴权过滤器
│       └── handler/              # 全局异常处理
│
├── oa-auth/                       # 认证服务
│   └── src/main/java/com/oa/auth/
│       ├── config/                # Security配置
│       ├── controller/            # 登录/注册接口
│       ├── entity/                # 登录DTO/用户实体
│       ├── mapper/                # 用户/菜单Mapper
│       └── service/               # 认证服务
│
├── oa-user/                       # 用户中心
│   └── src/main/java/com/oa/user/
│       ├── controller/            # 用户/部门/公司/菜单CRUD
│       ├── entity/                # User/Dept/Company/Menu
│       ├── mapper/                # 数据访问层
│       └── service/               # 业务逻辑层
│
├── oa-attendance/                 # 考勤服务
│   └── src/main/java/com/oa/attendance/
│       ├── config/                # XXL-JOB配置
│       ├── controller/            # 考勤打卡/管理接口
│       ├── job/                   # 定时任务
│       ├── mapper/                # 数据访问层
│       └── service/               # 业务逻辑层
│
├── oa-approval/                    # 审批服务
│   └── src/main/java/com/oa/approval/
│       ├── controller/            # 审批申请/审批接口
│       ├── entity/                # 审批实体
│       ├── job/                   # 审批超时任务
│       ├── mapper/                # 数据访问层
│       └── service/               # 业务逻辑层
│
├── oa-file/                       # 文件服务
│   └── src/main/java/com/oa/file/
│       ├── config/                # MinIO配置
│       ├── controller/            # 文件上传/下载接口
│       ├── entity/                # 文件/送达实体
│       ├── mapper/                # 数据访问层
│       └── service/               # 业务逻辑层
│
├── oa-notification/               # 通知服务
│   └── src/main/java/com/oa/notification/
│       ├── config/                # RabbitMQ/WebSocket配置
│       ├── controller/            # 通知接口
│       ├── entity/                # 通知/送达实体
│       ├── mapper/                # 数据访问层
│       ├── mq/                    # 消息消费者
│       ├── service/               # 业务逻辑层
│       └── websocket/             # WebSocket推送
│
├── oa-web/                        # 前端(Vue3)
│   └── src/
│       ├── api/                   # API接口封装
│       ├── layout/                # 主布局组件
│       ├── router/                # 路由配置
│       ├── stores/                # Pinia状态管理
│       ├── utils/                 # 工具函数
│       └── views/                 # 页面组件
│           ├── login/             # 登录页
│           ├── dashboard/         # 仪表盘
│           ├── organization/      # 组织架构
│           ├── user/              # 用户管理
│           ├── attendance/        # 考勤管理
│           ├── approval/          # 审批管理
│           ├── file/              # 文件管理
│           └── notification/      # 通知管理
│
├── sql/init.sql                   # 数据库初始化脚本
├── Dockerfile                     # 通用Docker构建文件
└── docker-compose.yml             # 一键部署编排
```

---

## 🔧 核心实现

### JWT 鉴权流程

```
1. 用户登录 → oa-auth 校验 → 签发 JWT (含 userId, role, position, companyId, deptId)
2. 请求到达 Gateway → AuthGlobalFilter 解析 JWT → 校验有效性
3. 转发到微服务 → 微服务通过 X-User-* 请求头获取用户上下文
4. DataScopeHelper 计算数据范围 → 按范围过滤查询结果
```

### 数据范围计算

```java
// oa-common/src/main/java/com/oa/common/utils/DataScopeHelper.java
public DataScope computeScope(Long userId, String role, String position, Long companyId, Long deptId) {
    if ("super_admin".equals(role))        return DataScope.all();
    if ("chairman".equals(position))       return DataScope.company(companyId);
    if ("manager".equals(position))        return DataScope.deptList(companyId, deptIds);
    if ("dept_leader".equals(position))    return DataScope.deptList(companyId, singletonList(deptId));
    return DataScope.self(userId);
}
```

### 文件/通知广播模型

```
发送方 → 选择目标(部门/全公司) → 写入 document/notification 表
       → 批量创建 delivery 记录 (每个接收者一条)
       → 接收者通过 delivery 表查询"发送给我的"消息
       → 发送方/管理者删除 → is_deleted=1 → 接收者不可见
```

### XXL-JOB 定时任务

| 任务 | 服务 | 说明 |
|------|------|------|
| 考勤自动统计 | oa-attendance | 每日凌晨统计前日考勤 |
| 审批超时提醒 | oa-approval | 定时扫描超时审批，推送提醒 |
| 日志定时清理 | oa-common | 清理过期操作日志 |

---

## 🛠️ 开发指南

### 新增微服务

1. 在 `pom.xml` 的 `<modules>` 中添加模块
2. 继承父 POM，引入 `oa-common` 依赖
3. 添加 `@SpringBootApplication` + `@ComponentScan("com.oa")` + `@MapperScan`
4. 在 Gateway 的 `application.yml` 添加路由规则
5. 在 Nacos 配置服务注册信息
6. 在 `docker-compose.yml` 添加服务编排

### 新增菜单权限

1. 在 `sys_menu` 表插入菜单记录
2. 在 `sys_dept_menu` 表为目标部门分配菜单
3. 前端 `stores/user.js` 的 `canAccess()` 方法自动鉴权

### 数据范围扩展

在 `DataScopeHelper.computeScope()` 中添加新的职位类型和范围计算逻辑。

---

## 📄 License

MIT License

## 📞 Contact

如有问题欢迎提交 Issue 或 Pull Request。
