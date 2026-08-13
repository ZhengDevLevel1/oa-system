<template>
  <div class="org-management">
    <h2 class="page-title">组织架构</h2>

    <!-- 顶部公司选择 -->
    <div class="page-container" style="margin-bottom:16px">
      <div class="toolbar">
        <div class="toolbar-left">
          <span class="label">当前公司：</span>
          <el-select
            v-model="currentCompanyId"
            placeholder="请选择公司"
            style="width: 240px"
            :disabled="!userStore.isSuperAdmin"
            @change="onCompanyChange"
          >
            <el-option v-for="c in companyList" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </div>
        <div class="toolbar-right">
          <el-button v-if="userStore.isSuperAdmin" type="primary" @click="showCompanyDialog()">
            <el-icon><Plus /></el-icon>新建公司
          </el-button>
        </div>
      </div>
    </div>

    <el-row :gutter="16">
      <!-- 部门树 -->
      <el-col :span="10">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">部门管理</h3>
            <el-button type="primary" size="small" :disabled="!currentCompanyId" @click="showDeptDialog(null)">
              <el-icon><Plus /></el-icon>新增一级部门
            </el-button>
          </div>
          <el-empty v-if="!deptTree.length" description="暂无部门，请新增一级部门" :image-size="80" />
          <el-tree
            v-else
            :data="deptTree"
            :props="{ label: 'name', children: 'children' }"
            node-key="id"
            default-expand-all
            highlight-current
            @node-click="onDeptClick"
          >
            <template #default="{ data }">
              <span class="dept-node">
                <span>{{ data.name }}
                  <el-tag size="small" :type="isL1(data) ? 'success' : 'info'" class="lvl-tag">
                    {{ isL1(data) ? '一级' : '二级' }}
                  </el-tag>
                </span>
                <span class="dept-actions">
                  <el-button v-if="isL1(data)" link size="small" @click.stop="showDeptDialog(data)">新增子部门</el-button>
                  <el-icon size="14" @click.stop="showDeptEditDialog(data)"><Edit /></el-icon>
                  <el-icon size="14" class="delete-icon" @click.stop="handleDeleteDept(data)"><Delete /></el-icon>
                </span>
              </span>
            </template>
          </el-tree>
        </div>
      </el-col>

      <!-- 菜单权限授权 -->
      <el-col :span="14">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">
              菜单权限授权
              <span v-if="selectedDept" class="dept-hint">— {{ selectedDept.name }}</span>
            </h3>
          </div>
          <el-empty v-if="!selectedDept" description="请选择左侧部门节点进行菜单授权" :image-size="80" />
          <div v-else v-loading="menuLoading">
            <div v-for="cat in menuCategories" :key="cat.category" class="menu-group">
              <div class="menu-group-title">{{ cat.label }}</div>
              <el-checkbox-group v-model="selectedMenuCodes">
                <el-checkbox
                  v-for="m in menusByCategory[cat.category]"
                  :key="m.code"
                  :value="m.code"
                >
                  {{ m.name }}
                </el-checkbox>
              </el-checkbox-group>
            </div>
            <div style="margin-top:16px;text-align:right">
              <el-button type="primary" :loading="assigning" @click="handleSaveMenus">保存授权</el-button>
            </div>
          </div>
        </div>
      </el-col>
    </el-row>

    <!-- 公司弹窗 -->
    <el-dialog v-model="companyDialogVisible" :title="isEditCompany ? '编辑公司' : '新建公司'" width="420px" :close-on-click-modal="false">
      <el-form ref="companyFormRef" :model="companyForm" :rules="companyRules" label-width="80px">
        <el-form-item label="公司名称" prop="name">
          <el-input v-model="companyForm.name" />
        </el-form-item>
        <el-form-item label="公司编码" prop="code">
          <el-input v-model="companyForm.code" placeholder="可选" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="companyForm.sortOrder" :min="0" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="companyDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleCompanySubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 部门弹窗 -->
    <el-dialog v-model="deptDialogVisible" :title="deptDialogTitle" width="420px" :close-on-click-modal="false">
      <el-form ref="deptFormRef" :model="deptForm" :rules="deptRules" label-width="80px">
        <el-form-item label="部门名称" prop="name">
          <el-input v-model="deptForm.name" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="deptForm.sortOrder" :min="0" />
        </el-form-item>
        <el-form-item v-if="deptForm.parentId" label="上级部门">
          <el-input :value="deptForm.parentName" disabled />
        </el-form-item>
        <el-form-item v-else label="上级">
          <el-input value="公司(一级部门)" disabled />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deptDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleDeptSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import {
  getCompanyList, addCompany, updateCompany, deleteCompany,
  getDeptTree, addDept, updateDept, deleteDept,
  getMenuList, getMenusByDept, assignMenus
} from '@/api/org'

const userStore = useUserStore()

// 公司
const companyList = ref([])
const currentCompanyId = ref(null)

// 部门
const deptTree = ref([])
const selectedDept = ref(null)

// 菜单
const allMenus = ref([])
const selectedMenuCodes = ref([])
const menuLoading = ref(false)
const assigning = ref(false)

const menuCategories = [
  { category: 'user', label: '用户' },
  { category: 'attendance', label: '考勤' },
  { category: 'approval', label: '审批' },
  { category: 'file', label: '文件' },
  { category: 'notification', label: '通知' }
]
const menusByCategory = computed(() => {
  const map = {}
  allMenus.value.forEach(m => {
    if (!map[m.category]) map[m.category] = []
    map[m.category].push(m)
  })
  return map
})

// 弹窗通用
const submitting = ref(false)

// ===== 公司弹窗 =====
const companyDialogVisible = ref(false)
const isEditCompany = ref(false)
const companyFormRef = ref()
const companyForm = reactive({ id: null, name: '', code: '', sortOrder: 0 })
const companyRules = { name: [{ required: true, message: '请输入公司名称', trigger: 'blur' }] }

// ===== 部门弹窗 =====
const deptDialogVisible = ref(false)
const deptFormRef = ref()
const deptForm = reactive({ id: null, name: '', parentId: null, parentName: '', sortOrder: 0, companyId: null })
const deptRules = { name: [{ required: true, message: '请输入部门名称', trigger: 'blur' }] }
const isEditDept = ref(false)
const deptDialogTitle = computed(() => isEditDept.value ? '编辑部门' : '新增部门')

function isL1(node) {
  return !node.parentId || node.parentId === 0
}

// ===== 加载 =====
async function fetchCompanies() {
  const res = await getCompanyList()
  companyList.value = res.data || []
  // 超管默认选第一个；董事长锁定自己公司
  if (userStore.isSuperAdmin) {
    if (!currentCompanyId.value && companyList.value.length) {
      currentCompanyId.value = companyList.value[0].id
    }
  } else {
    currentCompanyId.value = userStore.companyId
  }
  if (currentCompanyId.value) await fetchDeptTree()
}

async function fetchDeptTree() {
  if (!currentCompanyId.value) return
  const res = await getDeptTree(currentCompanyId.value)
  deptTree.value = res.data || []
  selectedDept.value = null
}

function onCompanyChange() {
  fetchDeptTree()
}

async function fetchAllMenus() {
  const res = await getMenuList()
  allMenus.value = res.data || []
}

async function onDeptClick(data) {
  selectedDept.value = data
  await loadDeptMenus(data.id)
}

async function loadDeptMenus(deptId) {
  menuLoading.value = true
  try {
    const res = await getMenusByDept(deptId)
    selectedMenuCodes.value = res.data || []
  } finally {
    menuLoading.value = false
  }
}

// ===== 公司 CRUD =====
function showCompanyDialog(row) {
  isEditCompany.value = !!row
  Object.assign(companyForm, row || { id: null, name: '', code: '', sortOrder: 0 })
  companyDialogVisible.value = true
}

async function handleCompanySubmit() {
  const valid = await companyFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    if (isEditCompany.value) {
      await updateCompany(companyForm)
    } else {
      await addCompany(companyForm)
    }
    ElMessage.success('保存成功')
    companyDialogVisible.value = false
    await fetchCompanies()
  } finally {
    submitting.value = false
  }
}

// ===== 部门 CRUD =====
// 新增: parent=null 表示一级部门; parent=L1节点 表示其子部门
function showDeptDialog(parentNode) {
  isEditDept.value = false
  deptForm.id = null
  deptForm.name = ''
  deptForm.sortOrder = 0
  deptForm.companyId = currentCompanyId.value
  if (parentNode && isL1(parentNode)) {
    deptForm.parentId = parentNode.id
    deptForm.parentName = parentNode.name
  } else {
    deptForm.parentId = null
    deptForm.parentName = ''
  }
  deptDialogVisible.value = true
}

function showDeptEditDialog(node) {
  isEditDept.value = true
  deptForm.id = node.id
  deptForm.name = node.name
  deptForm.sortOrder = node.sortOrder || 0
  deptForm.companyId = node.companyId
  deptForm.parentId = node.parentId || null
  deptForm.parentName = ''
  deptDialogVisible.value = true
}

async function handleDeptSubmit() {
  const valid = await deptFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      id: deptForm.id,
      name: deptForm.name,
      sortOrder: deptForm.sortOrder,
      companyId: deptForm.companyId,
      parentId: deptForm.parentId || 0
    }
    if (isEditDept.value) {
      await updateDept(payload)
    } else {
      await addDept(payload)
    }
    ElMessage.success('保存成功')
    deptDialogVisible.value = false
    await fetchDeptTree()
  } finally {
    submitting.value = false
  }
}

async function handleDeleteDept(node) {
  await ElMessageBox.confirm(`确定删除部门「${node.name}」吗？`, '提示', { type: 'warning' })
  await deleteDept(node.id)
  ElMessage.success('删除成功')
  if (selectedDept.value && selectedDept.value.id === node.id) selectedDept.value = null
  await fetchDeptTree()
}

// ===== 菜单授权 =====
async function handleSaveMenus() {
  if (!selectedDept.value) return
  assigning.value = true
  try {
    await assignMenus({ deptId: selectedDept.value.id, menuCodes: selectedMenuCodes.value })
    ElMessage.success('授权保存成功')
  } finally {
    assigning.value = false
  }
}

onMounted(() => {
  fetchAllMenus()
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
.dept-hint {
  color: #909399;
  font-weight: normal;
  font-size: 13px;
}
.dept-node {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
  font-size: 13px;
  padding-right: 8px;
}
.lvl-tag {
  margin-left: 6px;
  transform: scale(0.85);
}
.dept-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  opacity: 0;
  transition: opacity 0.2s;
}
.dept-node:hover .dept-actions {
  opacity: 1;
}
.delete-icon {
  color: #f56c6c;
  cursor: pointer;
}
.menu-group {
  padding: 10px 0;
  border-bottom: 1px dashed #ebeef5;
}
.menu-group:last-child {
  border-bottom: none;
}
.menu-group-title {
  font-size: 13px;
  color: #303133;
  font-weight: 600;
  margin-bottom: 8px;
}
</style>
