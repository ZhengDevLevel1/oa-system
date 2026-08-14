-- ============================================
-- 企业分布式协同办公系统 - 数据库初始化脚本
-- Database: oa_system
-- 组织模型: 公司 -> 部门(一级) -> 子部门(二级，不可再分)
-- 职位: chairman=董事长(manager of company) manager=经理(L1部门) dept_leader=部门主管(L2子部门,唯一) employee=部门员工(L2子部门)
-- ============================================

CREATE DATABASE IF NOT EXISTS oa_system DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE oa_system;

-- ============================================
-- 公司表
-- ============================================
CREATE TABLE IF NOT EXISTS sys_company (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    name VARCHAR(100) NOT NULL COMMENT '公司名称',
    code VARCHAR(50) COMMENT '公司编码',
    sort_order INT DEFAULT 0 COMMENT '排序',
    status TINYINT DEFAULT 1 COMMENT '状态 0=禁用 1=正常',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公司表';

-- ============================================
-- 部门表 (公司 -> 一级部门 -> 二级子部门，最多两级)
--   parent_id = 0  : 一级部门，上级为 company_id 对应的公司
--   parent_id != 0 : 二级子部门，上级为某个一级部门；二级部门不可再作为上级
-- ============================================
CREATE TABLE IF NOT EXISTS sys_dept (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    company_id BIGINT NOT NULL COMMENT '所属公司ID',
    parent_id BIGINT DEFAULT 0 COMMENT '上级部门ID(0=一级部门,上级为公司)',
    name VARCHAR(100) NOT NULL COMMENT '部门名称',
    sort_order INT DEFAULT 0 COMMENT '排序',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_company (company_id),
    INDEX idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

-- ============================================
-- 系统用户表
--   role: super_admin=全局超级管理员(跨公司); 公司用户 role 为空或 user
--   position: chairman=董事长 manager=经理 dept_leader=部门主管 employee=部门员工
--   职位与组织节点对应: chairman->公司(dept_id空) manager->一级部门 dept_leader/employee->二级子部门
-- ============================================
CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(128) NOT NULL COMMENT '密码(加密)',
    real_name VARCHAR(50) COMMENT '真实姓名',
    email VARCHAR(100) COMMENT '邮箱',
    phone VARCHAR(20) COMMENT '手机号',
    avatar VARCHAR(255) COMMENT '头像URL',
    company_id BIGINT COMMENT '所属公司ID(超管为空)',
    dept_id BIGINT COMMENT '所属部门ID(董事长为空)',
    role VARCHAR(20) DEFAULT 'user' COMMENT '角色: super_admin=全局超管; 公司用户为 user',
    position VARCHAR(20) COMMENT '职位: chairman/manager/dept_leader/employee',
    status TINYINT DEFAULT 1 COMMENT '状态 0=禁用 1=正常',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_company (company_id),
    INDEX idx_dept_id (dept_id),
    INDEX idx_username (username),
    INDEX idx_position (position)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- ============================================
-- 菜单权限定义表
-- ============================================
CREATE TABLE IF NOT EXISTS sys_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    code VARCHAR(50) NOT NULL UNIQUE COMMENT '菜单编码',
    name VARCHAR(50) NOT NULL COMMENT '菜单名称',
    category VARCHAR(50) NOT NULL COMMENT '分类: user/attendance/approval/file/notification',
    sort_order INT DEFAULT 0 COMMENT '排序',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单权限定义表';

-- ============================================
-- 部门菜单授权表 (部门 -> 菜单 多对多)
-- ============================================
CREATE TABLE IF NOT EXISTS sys_dept_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    dept_id BIGINT NOT NULL COMMENT '部门ID',
    menu_code VARCHAR(50) NOT NULL COMMENT '菜单编码',
    scheme_id BIGINT COMMENT '菜单方案ID(NULL=手动选择)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_dept_menu (dept_id, menu_code),
    INDEX idx_dept_id (dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门菜单授权表';

-- ============================================
-- 职位表 (可自定义职位, 关联公司)
-- ============================================
CREATE TABLE IF NOT EXISTS sys_position (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    company_id BIGINT COMMENT '所属公司ID(NULL=全局系统职位)',
    name VARCHAR(50) NOT NULL COMMENT '职位名称',
    code VARCHAR(50) NOT NULL COMMENT '职位编码',
    sort_order INT DEFAULT 0 COMMENT '排序',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_company (company_id),
    INDEX idx_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='职位表';

-- ============================================
-- 部门菜单数据范围表 (每个部门每个菜单可查看/管理的目标部门或公司)
--   target_type: dept=指定部门 company=指定公司
--   target_id:   部门ID 或 公司ID
-- ============================================
CREATE TABLE IF NOT EXISTS sys_dept_menu_scope (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    dept_id BIGINT NOT NULL COMMENT '授权部门ID',
    menu_code VARCHAR(50) NOT NULL COMMENT '菜单编码',
    target_type VARCHAR(20) NOT NULL COMMENT '目标类型: dept=部门 company=公司',
    target_id BIGINT NOT NULL COMMENT '目标ID(部门ID或公司ID)',
    scheme_id BIGINT COMMENT '数据范围方案ID(NULL=手动选择)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_dept_menu (dept_id, menu_code),
    INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门菜单数据范围表';

-- ============================================
-- 菜单方案表 (预设菜单组合, 部门可一键应用)
-- ============================================
CREATE TABLE IF NOT EXISTS sys_menu_scheme (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    name VARCHAR(100) NOT NULL COMMENT '方案名称',
    description VARCHAR(500) COMMENT '方案描述',
    company_id BIGINT COMMENT '所属公司ID(NULL=全局)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_company (company_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单方案表';

-- ============================================
-- 菜单方案明细表 (方案 -> 菜单 多对多, 每个菜单可关联数据范围方案)
-- ============================================
CREATE TABLE IF NOT EXISTS sys_menu_scheme_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    scheme_id BIGINT NOT NULL COMMENT '方案ID',
    menu_code VARCHAR(50) NOT NULL COMMENT '菜单编码',
    scope_scheme_id BIGINT COMMENT '关联的数据范围方案ID(NULL=未用范围方案或使用直接选择)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_scheme_menu (scheme_id, menu_code),
    INDEX idx_scheme_id (scheme_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单方案明细表';

-- ============================================
-- 菜单方案-菜单-数据范围目标表 (菜单方案中每个菜单的直接目标选择,部门/公司)
-- ============================================
CREATE TABLE IF NOT EXISTS sys_menu_scheme_item_scope_target (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    scheme_id BIGINT NOT NULL COMMENT '菜单方案ID',
    menu_code VARCHAR(50) NOT NULL COMMENT '菜单编码',
    target_type VARCHAR(20) NOT NULL COMMENT '目标类型: dept=部门 company=公司',
    target_id BIGINT NOT NULL COMMENT '目标ID(部门ID或公司ID)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_scheme_menu (scheme_id, menu_code),
    INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单方案菜单数据范围目标表';

-- ============================================
-- 数据范围方案表 (预设数据范围目标组合)
-- ============================================
CREATE TABLE IF NOT EXISTS sys_scope_scheme (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    name VARCHAR(100) NOT NULL COMMENT '方案名称',
    description VARCHAR(500) COMMENT '方案描述',
    company_id BIGINT COMMENT '所属公司ID(NULL=全局)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_company (company_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据范围方案表';

-- ============================================
-- 数据范围方案明细表 (方案 -> 目标部门/公司 多对多)
-- ============================================
CREATE TABLE IF NOT EXISTS sys_scope_scheme_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    scheme_id BIGINT NOT NULL COMMENT '方案ID',
    target_type VARCHAR(20) NOT NULL COMMENT '目标类型: dept=部门 company=公司',
    target_id BIGINT NOT NULL COMMENT '目标ID(部门ID或公司ID)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_scheme_id (scheme_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据范围方案明细表';

-- ============================================
-- 考勤记录表 (新增 company_id, dept_id 用于数据范围过滤)
-- ============================================
CREATE TABLE IF NOT EXISTS att_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    user_id BIGINT NOT NULL COMMENT '用户ID',
    company_id BIGINT COMMENT '所属公司ID(冗余,便于范围查询)',
    dept_id BIGINT COMMENT '所属部门ID(冗余,便于范围查询)',
    check_date DATE NOT NULL COMMENT '打卡日期',
    check_in_time DATETIME COMMENT '上班打卡时间',
    check_out_time DATETIME COMMENT '下班打卡时间',
    status TINYINT DEFAULT 0 COMMENT '状态 0=正常 1=迟到 2=早退 3=缺卡',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_user_id (user_id),
    INDEX idx_company_dept (company_id, dept_id),
    INDEX idx_check_date (check_date),
    UNIQUE KEY uk_user_date (user_id, check_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='考勤记录表';

-- ============================================
-- 审批申请表 (新增 company_id, dept_id 用于数据范围过滤)
-- ============================================
CREATE TABLE IF NOT EXISTS app_approval (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    applicant_id BIGINT NOT NULL COMMENT '申请人ID',
    company_id BIGINT COMMENT '申请人所属公司ID(冗余)',
    dept_id BIGINT COMMENT '申请人所属部门ID(冗余)',
    type VARCHAR(50) NOT NULL COMMENT '类型: LEAVE/REIMBURSEMENT/BUSINESS_TRIP/OVERTIME/OTHER',
    title VARCHAR(200) NOT NULL COMMENT '标题',
    content TEXT COMMENT '内容',
    status TINYINT DEFAULT 0 COMMENT '0=待审批 1=通过 2=驳回',
    current_approver_id BIGINT COMMENT '当前审批人ID',
    opinion VARCHAR(500) COMMENT '审批意见',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_applicant (applicant_id),
    INDEX idx_company_dept (company_id, dept_id),
    INDEX idx_approver (current_approver_id),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='审批申请表';

-- ============================================
-- 文件文档表 (广播模型: 选择部门/公司发送给每个人)
--   target_type: dept=指定部门 company=全公司
--   target_id: 部门ID或公司ID
--   is_deleted: 发送者/管理者软删除, 删除后接收者不可查看
-- ============================================
CREATE TABLE IF NOT EXISTS file_document (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    filename VARCHAR(255) NOT NULL COMMENT '文件名',
    storage_path VARCHAR(500) NOT NULL COMMENT '存储路径',
    size BIGINT COMMENT '文件大小(字节)',
    type VARCHAR(50) COMMENT '文件扩展名',
    sender_id BIGINT NOT NULL COMMENT '发送者ID',
    company_id BIGINT NOT NULL COMMENT '所属公司ID',
    target_type VARCHAR(20) NOT NULL DEFAULT 'dept' COMMENT '目标类型: dept=部门 company=全公司',
    target_id BIGINT NOT NULL COMMENT '目标ID(部门ID或公司ID)',
    is_deleted TINYINT DEFAULT 0 COMMENT '0=正常 1=已删除(发送者/管理者删除后接收者不可见)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_sender (sender_id),
    INDEX idx_company (company_id),
    INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件文档表';

-- ============================================
-- 文件送达表 (每个接收者一条记录, 用于"查看发送给自己的文件")
-- ============================================
CREATE TABLE IF NOT EXISTS file_delivery (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    file_id BIGINT NOT NULL COMMENT '文件ID',
    receiver_id BIGINT NOT NULL COMMENT '接收者ID',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_file_receiver (file_id, receiver_id),
    INDEX idx_receiver (receiver_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文件送达表';

-- ============================================
-- 消息通知表 (广播模型: 选择部门/公司发送给每个人)
--   target_type: dept=指定部门 company=全公司
--   target_id: 部门ID或公司ID
--   is_deleted: 发送者/管理者软删除, 删除后接收者不可查看
-- ============================================
CREATE TABLE IF NOT EXISTS msg_notification (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    sender_id BIGINT NOT NULL COMMENT '发送者ID(0=系统)',
    company_id BIGINT NOT NULL COMMENT '所属公司ID',
    target_type VARCHAR(20) NOT NULL DEFAULT 'dept' COMMENT '目标类型: dept=部门 company=全公司',
    target_id BIGINT NOT NULL COMMENT '目标ID(部门ID或公司ID)',
    title VARCHAR(200) NOT NULL COMMENT '标题',
    content TEXT COMMENT '内容',
    type VARCHAR(50) COMMENT '类型: system/approval/attendance/user',
    is_deleted TINYINT DEFAULT 0 COMMENT '0=正常 1=已删除(发送者/管理者删除后接收者不可见)',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_sender (sender_id),
    INDEX idx_company (company_id),
    INDEX idx_target (target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息通知表(广播主表)';

-- ============================================
-- 通知送达表 (每个接收者一条记录, 含已读状态)
-- ============================================
CREATE TABLE IF NOT EXISTS msg_notification_delivery (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '主键',
    notification_id BIGINT NOT NULL COMMENT '通知ID',
    receiver_id BIGINT NOT NULL COMMENT '接收者ID',
    is_read TINYINT DEFAULT 0 COMMENT '0=未读 1=已读',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    UNIQUE KEY uk_notif_receiver (notification_id, receiver_id),
    INDEX idx_receiver (receiver_id),
    INDEX idx_receiver_read (receiver_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='通知送达表';

-- ============================================
-- 初始化数据
-- ============================================

-- 职位 (系统内置)
INSERT INTO sys_position (id, company_id, name, code, sort_order) VALUES
(1, NULL, '董事长',     'chairman',    1),
(2, NULL, '经理',       'manager',     2),
(3, NULL, '部门主管',   'dept_leader', 3),
(4, NULL, '部门员工',   'employee',    4);

-- 公司
INSERT INTO sys_company (id, name, code, sort_order) VALUES
(1, '总公司', 'HQ', 1);

-- 部门: 一级(parent_id=0) + 二级子部门(parent_id=一级部门id)
INSERT INTO sys_dept (id, company_id, parent_id, name, sort_order) VALUES
(1, 1, 0, '技术部', 1),
(2, 1, 0, '人事部', 2),
(3, 1, 0, '财务部', 3),
(4, 1, 0, '市场部', 4),
(5, 1, 1, '研发组', 1),
(6, 1, 1, '测试组', 2);

-- 菜单权限定义 (10个)
INSERT INTO sys_menu (code, name, category, sort_order) VALUES
('user_view',          '查看用户',     'user',          1),
('user_manage',        '管理用户',     'user',          2),
('attendance_self',    '提交和查看考勤', 'attendance',   3),
('attendance_manage',  '管理考勤',     'attendance',    4),
('approval_self',      '提交和查看审批', 'approval',     5),
('approval_manage',    '管理审批',     'approval',      6),
('file_self',          '提交和查看文件', 'file',         7),
('file_manage',        '管理文件',     'file',          8),
('notification_self',  '发送和查看通知', 'notification', 9),
('notification_manage','管理通知',     'notification', 10);

-- 部门菜单授权样例
-- 技术部(一级,经理所在): 管理类菜单(管理下级)
INSERT INTO sys_dept_menu (dept_id, menu_code) VALUES
(1, 'user_view'), (1, 'user_manage'), (1, 'attendance_manage'),
(1, 'approval_manage'), (1, 'file_manage'), (1, 'notification_manage');
-- 研发组(二级,主管+员工所在): 自助类菜单 + 查看用户(主管可查看同级/下级)
INSERT INTO sys_dept_menu (dept_id, menu_code) VALUES
(5, 'user_view'), (5, 'attendance_self'), (5, 'approval_self'),
(5, 'file_self'), (5, 'notification_self');

-- 默认账号 (统一密码: admin123)
-- BCrypt hash 对应明文 admin123
INSERT INTO sys_user (username, password, real_name, company_id, dept_id, role, position, status) VALUES
('admin',        '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '系统管理员', NULL, NULL, 'super_admin', NULL,         1),
('chairman',     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '张董事长',   1,    NULL, 'user',        'chairman',   1),
('manager',      '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '李经理',     1,    1,    'user',        'manager',    1),
('dept_leader',  '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '王主管',     1,    5,    'user',        'dept_leader',1),
('employee',     '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', '赵员工',     1,    5,    'user',        'employee',   1);

-- ============================================
-- 已有库升级备注 (已存在表时手动执行)
-- ============================================
-- ALTER TABLE sys_dept ADD COLUMN company_id BIGINT NOT NULL DEFAULT 0 COMMENT '所属公司ID' AFTER id;
-- ALTER TABLE sys_user ADD COLUMN company_id BIGINT COMMENT '所属公司ID' AFTER avatar;
-- ALTER TABLE sys_user ADD COLUMN position VARCHAR(20) COMMENT '职位' AFTER role;
-- 然后新建 sys_company / sys_menu / sys_dept_menu 表并执行上述 INSERT。
--
-- Phase 2 数据范围升级:
-- ALTER TABLE att_record ADD COLUMN company_id BIGINT COMMENT '所属公司ID' AFTER user_id;
-- ALTER TABLE att_record ADD COLUMN dept_id BIGINT COMMENT '所属部门ID' AFTER company_id;
-- ALTER TABLE att_record ADD INDEX idx_company_dept (company_id, dept_id);
-- ALTER TABLE app_approval ADD COLUMN company_id BIGINT COMMENT '申请人公司ID' AFTER applicant_id;
-- ALTER TABLE app_approval ADD COLUMN dept_id BIGINT COMMENT '申请人部门ID' AFTER company_id;
-- ALTER TABLE app_approval ADD COLUMN opinion VARCHAR(500) COMMENT '审批意见' AFTER current_approver_id;
-- ALTER TABLE app_approval ADD INDEX idx_company_dept (company_id, dept_id);
-- ALTER TABLE file_document ADD COLUMN sender_id BIGINT COMMENT '发送者ID' AFTER uploader_id;
-- ALTER TABLE file_document ADD COLUMN company_id BIGINT COMMENT '所属公司ID' AFTER sender_id;
-- ALTER TABLE file_document ADD COLUMN target_type VARCHAR(20) DEFAULT 'dept' COMMENT '目标类型' AFTER company_id;
-- ALTER TABLE file_document ADD COLUMN target_id BIGINT COMMENT '目标ID' AFTER target_type;
-- ALTER TABLE file_document ADD COLUMN is_deleted TINYINT DEFAULT 0 COMMENT '是否删除' AFTER target_id;
-- (file_delivery / msg_notification_delivery 为新表, 直接执行上面的 CREATE TABLE)
--
-- BaseEntity update_time 字段补全 (实体继承 BaseEntity 但表缺少 update_time):
-- 幂等写法: 列不存在时才添加, 重复执行不会报错
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_dept_menu' AND COLUMN_NAME = 'update_time');
SET @sql := IF(@col = 0, 'ALTER TABLE sys_dept_menu ADD COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间'' AFTER create_time', 'SELECT ''sys_dept_menu.update_time 已存在'' AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'file_delivery' AND COLUMN_NAME = 'update_time');
SET @sql := IF(@col = 0, 'ALTER TABLE file_delivery ADD COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间'' AFTER create_time', 'SELECT ''file_delivery.update_time 已存在'' AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'msg_notification_delivery' AND COLUMN_NAME = 'update_time');
SET @sql := IF(@col = 0, 'ALTER TABLE msg_notification_delivery ADD COLUMN update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT ''更新时间'' AFTER create_time', 'SELECT ''msg_notification_delivery.update_time 已存在'' AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- Phase 3: 职位管理 + 菜单方案 + 数据范围方案
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_dept_menu' AND COLUMN_NAME = 'scheme_id');
SET @sql := IF(@col = 0, 'ALTER TABLE sys_dept_menu ADD COLUMN scheme_id BIGINT COMMENT ''菜单方案ID(NULL=手动选择)'' AFTER menu_code', 'SELECT ''sys_dept_menu.scheme_id 已存在'' AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- sys_position / sys_dept_menu_scope / sys_menu_scheme / sys_menu_scheme_item / sys_scope_scheme / sys_scope_scheme_item 为新表, 直接执行上面的 CREATE TABLE
-- 初始化系统内置职位:
-- INSERT INTO sys_position (id, company_id, name, code, sort_order) VALUES
-- (1, NULL, '董事长', 'chairman', 1), (2, NULL, '经理', 'manager', 2),
-- (3, NULL, '部门主管', 'dept_leader', 3), (4, NULL, '部门员工', 'employee', 4);

-- Phase 4: 菜单方案支持数据范围(方案引用或直接选择)
SET @col := (SELECT COUNT(*) FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_menu_scheme_item' AND COLUMN_NAME = 'scope_scheme_id');
SET @sql := IF(@col = 0, 'ALTER TABLE sys_menu_scheme_item ADD COLUMN scope_scheme_id BIGINT COMMENT ''关联的数据范围方案ID'' AFTER menu_code', 'SELECT ''sys_menu_scheme_item.scope_scheme_id 已存在'' AS msg');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;
-- sys_menu_scheme_item_scope_target 为新表, 直接执行上面的 CREATE TABLE
