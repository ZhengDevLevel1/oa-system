<template>
  <div class="user-management">
    <h2 class="page-title">用户管理</h2>

    <!-- 公司选择 -->
    <div class="page-container" style="margin-bottom:16px">
      <div class="toolbar">
        <div class="toolbar-left">
          <span class="label">公司：</span>
          <el-select
            v-model="currentCompanyId"
            placeholder="请选择公司"
            style="width: 220px"
            :disabled="!userStore.isSuperAdmin"
            @change="onCompanyChange"
          >
            <el-option v-for="c in companyList" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </div>
        <div class="toolbar-right">
          <el-button
            v-if="canWrite"
            type="primary"
            :disabled="!currentCompanyId"
            @click="showUserDialog()"
          >
            <el-icon><Plus /></el-icon>新增用户
          </el-button>
        </div>
      </div>
    </div>

    <el-row :gutter="16">
      <!-- 部门树(筛选) -->
      <el-col :span="5">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">部门</h3>
            <el-button link size="small" @click="selectedDeptId = null; fetchUsers()">全部</el-button>
          </div>
          <el-empty v-if="!deptTree.length" description="暂无部门" :image-size="60" />
          <el-tree
            v-else
            :data="deptTree"
            :props="{ label: 'name', children: 'children' }"
            node-key="id"
            default-expand-all
            highlight-current
            @node-click="handleDeptClick"
          />
        </div>
      </el-col>

      <!-- 用户列表 -->
      <el-col :span="19">
        <div class="page-container">
          <div class="toolbar">
            <div class="toolbar-left">
              <el-input
                v-model="searchQuery"
                placeholder="搜索用户名/姓名"
                :prefix-icon="Search"
                clearable
                style="width: 220px"
                @input="handleSearch"
              />
            </div>
          </div>

          <el-table :data="userList" stripe v-loading="loading">
            <el-table-column prop="username" label="用户名" min-width="100" />
            <el-table-column prop="realName" label="姓名" width="100" />
            <el-table-column label="职位" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="positionTagType(row.position)">
                  {{ positionLabel(row.position) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="email" label="邮箱" min-width="160" />
            <el-table-column prop="phone" label="手机号" width="120" />
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                  {{ row.status === 1 ? '启用' : '禁用' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column v-if="canWrite" label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button text type="primary" size="small" @click="showUserDialog(row)">编辑</el-button>
                <el-button text type="danger" size="small" @click="handleDeleteUser(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-pagination
            v-model:current-page="page"
            v-model:page-size="pageSize"
            :total="total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next, jumper"
            background
            style="margin-top: 16px; justify-content: flex-end"
            @size-change="fetchUsers"
            @current-change="fetchUsers"
          />
        </div>
      </el-col>
    </el-row>

    <!-- 用户编辑弹窗 -->
    <el-dialog
      v-model="userDialogVisible"
      :title="isEditUser ? '编辑用户' : '新增用户'"
      width="520px"
      :close-on-click-modal="false"
    >
      <el-form ref="userFormRef" :model="userForm" :rules="userRules" label-width="80px">
        <el-form-item label="用户名" prop="username">
          <el-input v-model="userForm.username" :disabled="isEditUser" />
        </el-form-item>
        <el-form-item label="姓名" prop="realName">
          <el-input v-model="userForm.realName" />
        </el-form-item>
        <el-form-item label="职位" prop="position">
          <el-select v-model="userForm.position" placeholder="请选择职位" style="width:100%" @change="onPositionChange">
            <el-option label="董事长" value="chairman" />
            <el-option label="经理" value="manager" />
            <el-option label="部门主管" value="dept_leader" />
            <el-option label="部门员工" value="employee" />
          </el-select>
        </el-form-item>
        <el-form-item label="所属部门" prop="deptId">
          <el-tree-select
            v-model="userForm.deptId"
            :data="deptTreeForPosition"
            :props="{ label: 'name', value: 'id', children: 'children' }"
            :placeholder="deptPlaceholder"
            :disabled="userForm.position === 'chairman'"
            check-strictly
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="userForm.email" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="userForm.phone" />
        </el-form-item>
        <el-form-item v-if="!isEditUser" label="密码" prop="password">
          <el-input v-model="userForm.password" type="password" show-password />
        </el-form-item>
        <el-form-item label="状态">
          <el-switch v-model="userForm.status" :active-value="1" :inactive-value="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="userDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleUserSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Plus } from '@element-plus/icons-vue'
import { useUserStore, POSITION_LABELS } from '@/stores/user'
import { getUserList, addUser, updateUser, deleteUser } from '@/api/user'
import { getCompanyList, getDeptTree } from '@/api/org'

const userStore = useUserStore()

const loading = ref(false)
const userList = ref([])
const total = ref(0)
const page = ref(1)
const pageSize = ref(10)
const searchQuery = ref('')
const selectedDeptId = ref(null)

const companyList = ref([])
const currentCompanyId = ref(null)
const deptTree = ref([])

// 写权限: 需user_manage菜单权限
const canWrite = computed(() => userStore.hasMenu('user_manage'))

function positionLabel(pos) {
  return POSITION_LABELS[pos] || '-'
}
function positionTagType(pos) {
  return { chairman: 'danger', manager: 'warning', dept_leader: 'success', employee: 'info' }[pos] || ''
}

// 用户弹窗
const userDialogVisible = ref(false)
const isEditUser = ref(false)
const submitting = ref(false)
const userFormRef = ref()
const userForm = reactive({
  id: null, username: '', realName: '', email: '', phone: '',
  companyId: null, deptId: null, position: '', password: '', status: 1
})
const userRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  position: [{ required: true, message: '请选择职位', trigger: 'change' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

// 根据职位过滤可选部门: chairman 无; manager 仅一级; dept_leader/employee 仅二级
const deptTreeForPosition = computed(() => {
  const pos = userForm.position
  if (pos === 'manager') {
    // 仅一级部门
    return deptTree.value.map(d => ({ id: d.id, name: d.name, children: [] }))
  }
  if (pos === 'dept_leader' || pos === 'employee') {
    // 仅二级子部门(展开为平铺供选择)
    const result = []
    deptTree.value.forEach(l1 => {
      if (l1.children && l1.children.length) {
        result.push({ id: l1.id, name: l1.name, children: l1.children.map(c => ({ id: c.id, name: l1.name + ' / ' + c.name })) })
      }
    })
    return result
  }
  return deptTree.value
})

const deptPlaceholder = computed(() => {
  const pos = userForm.position
  if (pos === 'chairman') return '董事长无需选择部门'
  if (pos === 'manager') return '请选择一级部门'
  if (pos === 'dept_leader' || pos === 'employee') return '请选择二级子部门'
  return '请先选择职位'
})

function onPositionChange() {
  if (userForm.position === 'chairman') {
    userForm.deptId = null
  } else {
    userForm.deptId = null
  }
}

async function fetchCompanies() {
  const res = await getCompanyList()
  companyList.value = res.data || []
  if (userStore.isSuperAdmin) {
    if (!currentCompanyId.value && companyList.value.length) {
      currentCompanyId.value = companyList.value[0].id
    }
  } else {
    currentCompanyId.value = userStore.companyId
  }
  if (currentCompanyId.value) {
    await fetchDeptTree()
    await fetchUsers()
  }
}

async function fetchDeptTree() {
  if (!currentCompanyId.value) return
  const res = await getDeptTree(currentCompanyId.value)
  deptTree.value = res.data || []
}

function onCompanyChange() {
  selectedDeptId.value = null
  fetchDeptTree()
  fetchUsers()
}

async function fetchUsers() {
  loading.value = true
  try {
    const params = { page: page.value, size: pageSize.value }
    if (searchQuery.value) params.keyword = searchQuery.value
    if (currentCompanyId.value) params.companyId = currentCompanyId.value
    if (selectedDeptId.value) params.deptId = selectedDeptId.value
    const res = await getUserList(params)
    userList.value = res.data?.records || []
    total.value = res.data?.total || 0
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  fetchUsers()
}

function handleDeptClick(data) {
  selectedDeptId.value = data.id
  page.value = 1
  fetchUsers()
}

function showUserDialog(row) {
  isEditUser.value = !!row
  if (row) {
    Object.assign(userForm, {
      id: row.id, username: row.username, realName: row.realName,
      email: row.email, phone: row.phone,
      companyId: row.companyId, deptId: row.deptId,
      position: row.position, password: '', status: row.status
    })
  } else {
    Object.assign(userForm, {
      id: null, username: '', realName: '', email: '', phone: '',
      companyId: currentCompanyId.value, deptId: null, position: '', password: '', status: 1
    })
  }
  userDialogVisible.value = true
}

async function handleUserSubmit() {
  const valid = await userFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = { ...userForm, companyId: currentCompanyId.value }
    if (isEditUser.value) {
      await updateUser(payload)
      ElMessage.success('更新成功')
    } else {
      await addUser(payload)
      ElMessage.success('新增成功')
    }
    userDialogVisible.value = false
    fetchUsers()
  } finally {
    submitting.value = false
  }
}

async function handleDeleteUser(row) {
  await ElMessageBox.confirm(`确定删除用户「${row.username}」吗？`, '提示', { type: 'warning' })
  await deleteUser(row.id)
  ElMessage.success('删除成功')
  fetchUsers()
}

onMounted(() => {
  fetchCompanies()
})
</script>

<style scoped>
.page-title {
  font-size: 22px;
  color: #303133;
  margin-bottom: 20px;
}
.page-container {
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  box-shadow: 0 1px 2px rgba(0, 0, 0, 0.04);
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.toolbar-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.label {
  color: #606266;
  font-size: 14px;
}
.section-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}
.section-title {
  font-size: 15px;
  color: #303133;
  margin: 0;
}
</style>
