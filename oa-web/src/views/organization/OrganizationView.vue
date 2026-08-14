<template>
  <div class="org-management">
    <h2 class="page-title">组织架构</h2>

    <!-- 顶部公司选择 + Tab切换 -->
    <div class="page-container" style="margin-bottom:16px">
      <div class="toolbar">
        <div class="toolbar-left">
          <span class="label">当前公司：</span>
          <el-select v-model="currentCompanyId" placeholder="请选择公司" style="width: 240px"
            :disabled="!userStore.isSuperAdmin" @change="onCompanyChange">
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

    <!-- Tab: 部门管理 / 职位管理 / 菜单方案 / 数据范围方案 -->
    <el-tabs v-model="activeTab" class="org-tabs">
      <!-- ==================== 部门管理 + 菜单授权 + 数据范围 ==================== -->
      <el-tab-pane label="部门与菜单" name="dept">
        <el-row :gutter="16">
          <!-- 部门树 -->
          <el-col :span="8">
            <div class="page-container">
              <div class="section-header">
                <h3 class="section-title">部门管理</h3>
                <el-button type="primary" size="small" :disabled="!currentCompanyId" @click="showDeptDialog(null)">
                  <el-icon><Plus /></el-icon>新增一级部门
                </el-button>
              </div>
              <el-empty v-if="!deptTree.length" description="暂无部门" :image-size="80" />
              <el-tree v-else :data="deptTree" :props="{ label: 'name', children: 'children' }"
                node-key="id" default-expand-all highlight-current @node-click="onDeptClick">
                <template #default="{ data }">
                  <span class="dept-node">
                    <span>{{ data.name }}</span>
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

          <!-- 菜单授权 + 数据范围配置 -->
          <el-col :span="16">
            <div class="page-container">
              <div class="section-header">
                <h3 class="section-title">
                  菜单权限与数据范围
                  <span v-if="selectedDept" class="dept-hint">— {{ selectedDept.name }}</span>
                </h3>
                <div v-if="selectedDept" style="display:flex;align-items:center;gap:8px">
                  <el-select v-model="selectedMenuSchemeId" placeholder="选择菜单方案" clearable
                    size="small" style="width:180px" @change="onMenuSchemeChange">
                    <el-option v-for="s in menuSchemeList" :key="s.id" :label="s.name" :value="s.id" />
                  </el-select>
                  <el-button size="small" @click="showMenuSchemeDialog()">管理方案</el-button>
                </div>
              </div>
              <el-empty v-if="!selectedDept" description="请选择左侧部门节点" :image-size="80" />
              <div v-else v-loading="menuLoading">
                <!-- 菜单勾选 + 每个菜单下的数据范围配置 -->
                <div v-for="cat in menuCategories" :key="cat.category" class="menu-group">
                  <div class="menu-group-title">{{ cat.label }}</div>
                  <div v-for="m in menusByCategory[cat.category]" :key="m.code" class="menu-item-row">
                    <el-checkbox :model-value="selectedMenuCodes.includes(m.code)" @change="(val) => toggleMenu(m.code, val)">
                      {{ m.name }}
                    </el-checkbox>
                    <!-- 紧凑数据范围配置 -->
                    <div v-if="selectedMenuCodes.includes(m.code)" class="scope-config-compact">
                      <div class="scope-row">
                        <span class="scope-label">范围方案</span>
                        <el-select v-model="scopeSchemeMap[m.code]" placeholder="选方案" clearable
                          size="small" style="width:140px" @change="(val) => onScopeSchemeChange(m.code, val)">
                          <el-option v-for="s in scopeSchemeList" :key="s.id" :label="s.name" :value="s.id" />
                        </el-select>
                        <el-button size="small" link @click="showScopeSchemeDialog()">管理</el-button>
                      </div>
                      <div class="scope-row">
                        <span class="scope-label">指定部门</span>
                        <el-select v-model="scopeDeptMap[m.code]" multiple filterable collapse-tags
                          collapse-tags-tooltip placeholder="选部门" size="small" style="flex:1">
                          <el-option v-for="d in allDeptList" :key="d.id" :label="d.name" :value="d.id" />
                        </el-select>
                      </div>
                      <div class="scope-row">
                        <span class="scope-label">指定公司</span>
                        <el-select v-model="scopeCompanyMap[m.code]" multiple filterable collapse-tags
                          collapse-tags-tooltip placeholder="选公司" size="small" style="flex:1">
                          <el-option v-for="c in companyList" :key="c.id" :label="c.name" :value="c.id" />
                        </el-select>
                      </div>
                    </div>
                  </div>
                </div>
                <div style="margin-top:16px;text-align:right">
                  <el-button type="primary" :loading="assigning" @click="handleSaveAll">保存全部配置</el-button>
                </div>
              </div>
            </div>
          </el-col>
        </el-row>
      </el-tab-pane>

      <!-- ==================== 职位管理 ==================== -->
      <el-tab-pane label="职位管理" name="position">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">职位列表</h3>
            <el-button type="primary" size="small" @click="showPositionDialog(null)">
              <el-icon><Plus /></el-icon>新增职位
            </el-button>
          </div>
          <el-table :data="positionList" border stripe size="small" table-layout="auto">
            <el-table-column prop="code" label="编码" min-width="1" show-overflow-tooltip />
            <el-table-column prop="name" label="名称" min-width="1" />
            <el-table-column label="适用范围" min-width="1">
              <template #default="{ row }">
                <el-tag size="small" :type="row.companyId ? 'warning' : 'success'">
                  {{ row.companyId ? '公司级' : '全局' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="sortOrder" label="排序" min-width="1" />
            <el-table-column label="操作" width="120" fixed="right" align="center">
              <template #default="{ row }">
                <el-button link size="small" @click="showPositionDialog(row)">编辑</el-button>
                <el-button link size="small" type="danger" @click="handleDeletePosition(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <!-- ==================== 菜单方案管理 ==================== -->
      <el-tab-pane label="菜单方案" name="menuScheme">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">菜单方案管理</h3>
            <el-button type="primary" size="small" @click="showMenuSchemeDialog(null)">
              <el-icon><Plus /></el-icon>新增方案
            </el-button>
          </div>
          <el-table :data="menuSchemeList" border stripe size="small" table-layout="auto">
            <el-table-column prop="name" label="方案名称" min-width="1" show-overflow-tooltip />
            <el-table-column prop="description" label="描述" min-width="1" show-overflow-tooltip />
            <el-table-column label="包含菜单" min-width="1" show-overflow-tooltip>
              <template #default="{ row }">
                <el-tag v-for="code in row.menuCodes" :key="code" size="small" style="margin:2px">
                  {{ getMenuName(code) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right" align="center">
              <template #default="{ row }">
                <el-button link size="small" @click="showMenuSchemeDialog(row)">编辑</el-button>
                <el-button link size="small" type="danger" @click="handleDeleteMenuScheme(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>

      <!-- ==================== 数据范围方案管理 ==================== -->
      <el-tab-pane label="数据范围方案" name="scopeScheme">
        <div class="page-container">
          <div class="section-header">
            <h3 class="section-title">数据范围方案管理</h3>
            <el-button type="primary" size="small" @click="showScopeSchemeDialog(null)">
              <el-icon><Plus /></el-icon>新增方案
            </el-button>
          </div>
          <el-table :data="scopeSchemeList" border stripe size="small" table-layout="auto">
            <el-table-column prop="name" label="方案名称" min-width="1" show-overflow-tooltip />
            <el-table-column prop="description" label="描述" min-width="1" show-overflow-tooltip />
            <el-table-column label="包含目标" min-width="1" show-overflow-tooltip>
              <template #default="{ row }">
                <el-tag v-for="(item, idx) in row.items" :key="idx" size="small" :type="item.targetType === 'company' ? 'warning' : 'info'" style="margin:2px">
                  {{ item.targetType === 'company' ? getCompanyName(item.targetId) : getDeptName(item.targetId) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right" align="center">
              <template #default="{ row }">
                <el-button link size="small" @click="showScopeSchemeDialog(row)">编辑</el-button>
                <el-button link size="small" type="danger" @click="handleDeleteScopeScheme(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </div>
      </el-tab-pane>
    </el-tabs>

    <!-- ==================== 弹窗: 公司 ==================== -->
    <el-dialog v-model="companyDialogVisible" :title="isEditCompany ? '编辑公司' : '新建公司'" width="420px" :close-on-click-modal="false">
      <el-form ref="companyFormRef" :model="companyForm" :rules="companyRules" label-width="80px">
        <el-form-item label="公司名称" prop="name"><el-input v-model="companyForm.name" /></el-form-item>
        <el-form-item label="公司编码"><el-input v-model="companyForm.code" placeholder="可选" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="companyForm.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="companyDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleCompanySubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 弹窗: 部门 ==================== -->
    <el-dialog v-model="deptDialogVisible" :title="deptDialogTitle" width="420px" :close-on-click-modal="false">
      <el-form ref="deptFormRef" :model="deptForm" :rules="deptRules" label-width="80px">
        <el-form-item label="部门名称" prop="name"><el-input v-model="deptForm.name" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="deptForm.sortOrder" :min="0" /></el-form-item>
        <el-form-item v-if="deptForm.parentId" label="上级部门"><el-input :value="deptForm.parentName" disabled /></el-form-item>
        <el-form-item v-else label="上级"><el-input value="公司(一级部门)" disabled /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deptDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleDeptSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 弹窗: 职位 ==================== -->
    <el-dialog v-model="positionDialogVisible" :title="isEditPosition ? '编辑职位' : '新增职位'" width="420px" :close-on-click-modal="false">
      <el-form ref="positionFormRef" :model="positionForm" :rules="positionRules" label-width="80px">
        <el-form-item label="职位名称" prop="name"><el-input v-model="positionForm.name" /></el-form-item>
        <el-form-item label="职位编码" prop="code"><el-input v-model="positionForm.code" :disabled="isEditPosition" placeholder="如: team_lead" /></el-form-item>
        <el-form-item label="适用范围">
          <el-radio-group v-model="positionForm.scopeType">
            <el-radio value="global">全局</el-radio>
            <el-radio value="company">当前公司</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="排序"><el-input-number v-model="positionForm.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="positionDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handlePositionSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 弹窗: 菜单方案 ==================== -->
    <el-dialog v-model="menuSchemeDialogVisible" :title="isEditMenuScheme ? '编辑菜单方案' : '新增菜单方案'" width="620px" :close-on-click-modal="false">
      <el-form ref="menuSchemeFormRef" :model="menuSchemeForm" :rules="menuSchemeRules" label-width="80px">
        <el-form-item label="方案名称" prop="name"><el-input v-model="menuSchemeForm.name" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="menuSchemeForm.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="适用范围">
          <el-radio-group v-model="menuSchemeForm.scopeType">
            <el-radio value="global">全局</el-radio>
            <el-radio value="company">当前公司</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="菜单与范围">
          <div style="max-height:420px;overflow-y:auto;padding-right:6px">
            <div v-for="cat in menuCategories" :key="cat.category" class="menu-group" style="padding:4px 0">
              <div class="menu-group-title" style="font-size:12px">{{ cat.label }}</div>
              <div v-for="m in menusByCategory[cat.category]" :key="m.code" class="menu-item-row" style="padding:3px 0">
                <el-checkbox :model-value="menuSchemeForm.menuCodes.includes(m.code)"
                  @change="(val) => toggleSchemeMenu(m.code, val)">
                  {{ m.name }}
                </el-checkbox>
                <div v-if="menuSchemeForm.menuCodes.includes(m.code)" class="scope-config-compact" style="margin:4px 0 4px 20px;padding:8px 10px">
                  <div class="scope-row">
                    <span class="scope-label">方案</span>
                    <el-select v-model="menuSchemeForm.menuScopeSchemeIds[m.code]" placeholder="选方案" clearable
                      size="small" style="width:130px" @change="(val) => onSchemeItemScopeSchemeChange(m.code, val)">
                      <el-option v-for="s in scopeSchemeList" :key="s.id" :label="s.name" :value="s.id" />
                    </el-select>
                  </div>
                  <div class="scope-row">
                    <span class="scope-label">部门</span>
                    <el-select v-model="menuSchemeForm.menuScopeDeptIds[m.code]" multiple filterable collapse-tags
                      collapse-tags-tooltip placeholder="选部门" size="small" style="flex:1">
                      <el-option v-for="d in allDeptList" :key="d.id" :label="d.name" :value="d.id" />
                    </el-select>
                  </div>
                  <div class="scope-row">
                    <span class="scope-label">公司</span>
                    <el-select v-model="menuSchemeForm.menuScopeCompanyIds[m.code]" multiple filterable collapse-tags
                      collapse-tags-tooltip placeholder="选公司" size="small" style="flex:1">
                      <el-option v-for="c in companyList" :key="c.id" :label="c.name" :value="c.id" />
                    </el-select>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="menuSchemeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleMenuSchemeSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- ==================== 弹窗: 数据范围方案 ==================== -->
    <el-dialog v-model="scopeSchemeDialogVisible" :title="isEditScopeScheme ? '编辑数据范围方案' : '新增数据范围方案'" width="520px" :close-on-click-modal="false">
      <el-form ref="scopeSchemeFormRef" :model="scopeSchemeForm" :rules="scopeSchemeRules" label-width="80px">
        <el-form-item label="方案名称" prop="name"><el-input v-model="scopeSchemeForm.name" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="scopeSchemeForm.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="适用范围">
          <el-radio-group v-model="scopeSchemeForm.scopeType">
            <el-radio value="global">全局</el-radio>
            <el-radio value="company">当前公司</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="目标部门">
          <el-select v-model="scopeSchemeForm.deptIds" multiple filterable collapse-tags collapse-tags-tooltip
            placeholder="选择部门" style="width:100%">
            <el-option v-for="d in allDeptList" :key="d.id" :label="d.name" :value="d.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标公司">
          <el-select v-model="scopeSchemeForm.companyIds" multiple filterable collapse-tags collapse-tags-tooltip
            placeholder="选择公司" style="width:100%">
            <el-option v-for="c in companyList" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="scopeSchemeDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleScopeSchemeSubmit">确定</el-button>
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
  getDeptTree, getDeptList, addDept, updateDept, deleteDept,
  getPositionList, addPosition, updatePosition, deletePosition,
  getMenuList, getMenusByDept, assignMenus,
  getAllScopesByDept, saveScope,
  getMenuSchemeList, addMenuScheme, updateMenuScheme, deleteMenuScheme,
  getScopeSchemeList, addScopeScheme, updateScopeScheme, deleteScopeScheme
} from '@/api/org'

const userStore = useUserStore()
const activeTab = ref('dept')

// ========== 公司 ==========
const companyList = ref([])
const currentCompanyId = ref(null)

// ========== 部门 ==========
const deptTree = ref([])
const allDeptList = ref([])
const selectedDept = ref(null)

// ========== 职位 ==========
const positionList = ref([])

// ========== 菜单 ==========
const allMenus = ref([])
const selectedMenuCodes = ref([])
const menuLoading = ref(false)
const assigning = ref(false)

// ========== 菜单方案 ==========
const menuSchemeList = ref([])
const selectedMenuSchemeId = ref(null)

// ========== 数据范围方案 ==========
const scopeSchemeList = ref([])
// 每个菜单code对应的 { deptIds: [], companyIds: [], schemeId: null }
const scopeDeptMap = ref({})     // { menuCode: [deptId, ...] }
const scopeCompanyMap = ref({})  // { menuCode: [companyId, ...] }
const scopeSchemeMap = ref({})   // { menuCode: schemeId }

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

// ========== 公司弹窗 ==========
const companyDialogVisible = ref(false)
const isEditCompany = ref(false)
const companyFormRef = ref()
const companyForm = reactive({ id: null, name: '', code: '', sortOrder: 0 })
const companyRules = { name: [{ required: true, message: '请输入公司名称', trigger: 'blur' }] }

// ========== 部门弹窗 ==========
const deptDialogVisible = ref(false)
const deptFormRef = ref()
const deptForm = reactive({ id: null, name: '', parentId: null, parentName: '', sortOrder: 0, companyId: null })
const deptRules = { name: [{ required: true, message: '请输入部门名称', trigger: 'blur' }] }
const isEditDept = ref(false)
const deptDialogTitle = computed(() => isEditDept.value ? '编辑部门' : '新增部门')

// ========== 职位弹窗 ==========
const positionDialogVisible = ref(false)
const isEditPosition = ref(false)
const positionFormRef = ref()
const positionForm = reactive({ id: null, name: '', code: '', scopeType: 'global', sortOrder: 0 })
const positionRules = {
  name: [{ required: true, message: '请输入职位名称', trigger: 'blur' }],
  code: [{ required: true, message: '请输入职位编码', trigger: 'blur' }]
}

// ========== 菜单方案弹窗 ==========
const menuSchemeDialogVisible = ref(false)
const isEditMenuScheme = ref(false)
const menuSchemeFormRef = ref()
const menuSchemeForm = reactive({
  id: null, name: '', description: '', scopeType: 'global', menuCodes: [],
  // 每个菜单的数据范围配置
  menuScopeSchemeIds: {},   // { menuCode: scopeSchemeId }
  menuScopeDeptIds: {},     // { menuCode: [deptId, ...] }
  menuScopeCompanyIds: {}   // { menuCode: [companyId, ...] }
})
const menuSchemeRules = { name: [{ required: true, message: '请输入方案名称', trigger: 'blur' }] }

// ========== 数据范围方案弹窗 ==========
const scopeSchemeDialogVisible = ref(false)
const isEditScopeScheme = ref(false)
const scopeSchemeFormRef = ref()
const scopeSchemeForm = reactive({ id: null, name: '', description: '', scopeType: 'global', deptIds: [], companyIds: [] })
const scopeSchemeRules = { name: [{ required: true, message: '请输入方案名称', trigger: 'blur' }] }

function isL1(node) { return !node.parentId || node.parentId === 0 }

function getMenuName(code) { return allMenus.value.find(m => m.code === code)?.name || code }
function getCompanyName(id) { return companyList.value.find(c => c.id === id)?.name || `公司#${id}` }
function getDeptName(id) { return allDeptList.value.find(d => d.id === id)?.name || `部门#${id}` }

// ========== 加载 ==========
async function fetchCompanies() {
  const res = await getCompanyList()
  companyList.value = res.data || []
  if (userStore.isSuperAdmin) {
    if (!currentCompanyId.value && companyList.value.length) currentCompanyId.value = companyList.value[0].id
  } else {
    currentCompanyId.value = userStore.companyId
  }
  if (currentCompanyId.value) {
    await fetchDeptTree()
    await fetchAllDeptList()
  }
}

async function fetchDeptTree() {
  if (!currentCompanyId.value) return
  const res = await getDeptTree(currentCompanyId.value)
  deptTree.value = res.data || []
  selectedDept.value = null
}

async function fetchAllDeptList() {
  if (!currentCompanyId.value) return
  const res = await getDeptList(currentCompanyId.value)
  allDeptList.value = res.data || []
}

function onCompanyChange() {
  fetchDeptTree()
  fetchAllDeptList()
  fetchPositions()
  fetchMenuSchemes()
  fetchScopeSchemes()
}

async function fetchAllMenus() {
  const res = await getMenuList()
  allMenus.value = res.data || []
}

async function fetchPositions() {
  const res = await getPositionList(currentCompanyId.value)
  positionList.value = res.data || []
}

async function fetchMenuSchemes() {
  const res = await getMenuSchemeList(currentCompanyId.value)
  menuSchemeList.value = res.data || []
}

async function fetchScopeSchemes() {
  const res = await getScopeSchemeList(currentCompanyId.value)
  scopeSchemeList.value = res.data || []
}

// ========== 部门菜单加载 ==========
async function onDeptClick(data) {
  selectedDept.value = data
  selectedMenuSchemeId.value = null
  await loadDeptMenus(data.id)
  await loadDeptScopes(data.id)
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

async function loadDeptScopes(deptId) {
  const res = await getAllScopesByDept(deptId)
  const scopes = res.data || []
  scopeDeptMap.value = {}
  scopeCompanyMap.value = {}
  scopeSchemeMap.value = {}
  for (const s of scopes) {
    if (s.targetType === 'dept') {
      if (!scopeDeptMap.value[s.menuCode]) scopeDeptMap.value[s.menuCode] = []
      scopeDeptMap.value[s.menuCode].push(s.targetId)
    } else if (s.targetType === 'company') {
      if (!scopeCompanyMap.value[s.menuCode]) scopeCompanyMap.value[s.menuCode] = []
      scopeCompanyMap.value[s.menuCode].push(s.targetId)
    }
    if (s.schemeId) scopeSchemeMap.value[s.menuCode] = s.schemeId
  }
}

function toggleMenu(code, checked) {
  if (checked) {
    if (!selectedMenuCodes.value.includes(code)) selectedMenuCodes.value.push(code)
  } else {
    selectedMenuCodes.value = selectedMenuCodes.value.filter(c => c !== code)
  }
}

// 菜单方案弹窗中切换菜单项
function toggleSchemeMenu(code, checked) {
  if (checked) {
    if (!menuSchemeForm.menuCodes.includes(code)) menuSchemeForm.menuCodes.push(code)
    // 首次选中时初始化 map 中的数组（如果没有）
    if (!menuSchemeForm.menuScopeDeptIds[code]) menuSchemeForm.menuScopeDeptIds[code] = []
    if (!menuSchemeForm.menuScopeCompanyIds[code]) menuSchemeForm.menuScopeCompanyIds[code] = []
  } else {
    menuSchemeForm.menuCodes = menuSchemeForm.menuCodes.filter(c => c !== code)
    // 取消勾选时清理配置
    delete menuSchemeForm.menuScopeSchemeIds[code]
    delete menuSchemeForm.menuScopeDeptIds[code]
    delete menuSchemeForm.menuScopeCompanyIds[code]
  }
}

// 菜单方案弹窗中：某个菜单选择数据范围方案 -> 自动填充目标到直接选择中
function onSchemeItemScopeSchemeChange(menuCode, schemeId) {
  if (!schemeId) return
  const scheme = scopeSchemeList.value.find(s => s.id === schemeId)
  if (!scheme || !scheme.items) return
  const deptIds = scheme.items.filter(i => i.targetType === 'dept').map(i => i.targetId)
  const companyIds = scheme.items.filter(i => i.targetType === 'company').map(i => i.targetId)
  menuSchemeForm.menuScopeDeptIds[menuCode] = [...deptIds]
  menuSchemeForm.menuScopeCompanyIds[menuCode] = [...companyIds]
}

// ========== 菜单方案快速应用 ==========
function onMenuSchemeChange(schemeId) {
  if (!schemeId) return
  const scheme = menuSchemeList.value.find(s => s.id === schemeId)
  if (!scheme || !scheme.menuCodes) return
  // 1. 应用菜单
  selectedMenuCodes.value = [...scheme.menuCodes]
  // 2. 应用每个菜单的数据范围
  scopeDeptMap.value = {}
  scopeCompanyMap.value = {}
  scopeSchemeMap.value = {}
  for (const code of scheme.menuCodes) {
    // 优先用 menuScopeSchemeIds + menuScopeDeptIds/menuScopeCompanyIds
    const schemeRef = scheme.menuScopeSchemeIds && scheme.menuScopeSchemeIds[code]
    const depts = scheme.menuScopeDeptIds && scheme.menuScopeDeptIds[code]
    const companies = scheme.menuScopeCompanyIds && scheme.menuScopeCompanyIds[code]
    if (schemeRef) {
      // 如果有引用范围方案，尝试从 scopeSchemeList 中找到并展开目标（也可保留引用）
      scopeSchemeMap.value[code] = schemeRef
      const ss = scopeSchemeList.value.find(s => s.id === schemeRef)
      if (ss && ss.items) {
        scopeDeptMap.value[code] = ss.items.filter(i => i.targetType === 'dept').map(i => i.targetId)
        scopeCompanyMap.value[code] = ss.items.filter(i => i.targetType === 'company').map(i => i.targetId)
      } else {
        scopeDeptMap.value[code] = [...(depts || [])]
        scopeCompanyMap.value[code] = [...(companies || [])]
      }
    } else {
      scopeDeptMap.value[code] = [...(depts || [])]
      scopeCompanyMap.value[code] = [...(companies || [])]
    }
  }
  ElMessage.success(`已应用方案「${scheme.name}」（含菜单和数据范围）`)
}

// ========== 数据范围方案快速应用 ==========
function onScopeSchemeChange(menuCode, schemeId) {
  if (!schemeId) return
  const scheme = scopeSchemeList.value.find(s => s.id === schemeId)
  if (!scheme || !scheme.items) return
  const deptIds = scheme.items.filter(i => i.targetType === 'dept').map(i => i.targetId)
  const companyIds = scheme.items.filter(i => i.targetType === 'company').map(i => i.targetId)
  scopeDeptMap.value[menuCode] = deptIds
  scopeCompanyMap.value[menuCode] = companyIds
  scopeSchemeMap.value[menuCode] = schemeId
  ElMessage.success(`菜单「${getMenuName(menuCode)}」已应用范围方案: ${scheme.name}`)
}

// ========== 保存全部配置 ==========
async function handleSaveAll() {
  if (!selectedDept.value) return
  assigning.value = true
  try {
    // 1. 保存菜单授权
    await assignMenus({
      deptId: selectedDept.value.id,
      menuCodes: selectedMenuCodes.value,
      schemeId: selectedMenuSchemeId.value
    })

    // 2. 保存每个菜单的数据范围
    for (const menuCode of selectedMenuCodes.value) {
      const deptIds = scopeDeptMap.value[menuCode] || []
      const companyIds = scopeCompanyMap.value[menuCode] || []
      const scopes = [
        ...deptIds.map(id => ({ targetType: 'dept', targetId: id })),
        ...companyIds.map(id => ({ targetType: 'company', targetId: id }))
      ]
      await saveScope({
        deptId: selectedDept.value.id,
        menuCode,
        scopes,
        schemeId: scopeSchemeMap.value[menuCode] || null
      })
    }

    ElMessage.success('配置保存成功')
  } finally {
    assigning.value = false
  }
}

// ========== 公司 CRUD ==========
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
    if (isEditCompany.value) await updateCompany(companyForm)
    else await addCompany(companyForm)
    ElMessage.success('保存成功')
    companyDialogVisible.value = false
    await fetchCompanies()
  } finally { submitting.value = false }
}

// ========== 部门 CRUD ==========
function showDeptDialog(parentNode) {
  isEditDept.value = false
  deptForm.id = null; deptForm.name = ''; deptForm.sortOrder = 0
  deptForm.companyId = currentCompanyId.value
  if (parentNode && isL1(parentNode)) {
    deptForm.parentId = parentNode.id; deptForm.parentName = parentNode.name
  } else {
    deptForm.parentId = null; deptForm.parentName = ''
  }
  deptDialogVisible.value = true
}

function showDeptEditDialog(node) {
  isEditDept.value = true
  deptForm.id = node.id; deptForm.name = node.name
  deptForm.sortOrder = node.sortOrder || 0; deptForm.companyId = node.companyId
  deptForm.parentId = node.parentId || null; deptForm.parentName = ''
  deptDialogVisible.value = true
}

async function handleDeptSubmit() {
  const valid = await deptFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = { id: deptForm.id, name: deptForm.name, sortOrder: deptForm.sortOrder, companyId: deptForm.companyId, parentId: deptForm.parentId || 0 }
    if (isEditDept.value) await updateDept(payload)
    else await addDept(payload)
    ElMessage.success('保存成功')
    deptDialogVisible.value = false
    await fetchDeptTree()
    await fetchAllDeptList()
  } finally { submitting.value = false }
}

async function handleDeleteDept(node) {
  await ElMessageBox.confirm(`确定删除部门「${node.name}」吗？`, '提示', { type: 'warning' })
  await deleteDept(node.id)
  ElMessage.success('删除成功')
  if (selectedDept.value && selectedDept.value.id === node.id) selectedDept.value = null
  await fetchDeptTree()
  await fetchAllDeptList()
}

// ========== 职位 CRUD ==========
function showPositionDialog(row) {
  isEditPosition.value = !!row
  if (row) {
    positionForm.id = row.id; positionForm.name = row.name; positionForm.code = row.code
    positionForm.scopeType = row.companyId ? 'company' : 'global'; positionForm.sortOrder = row.sortOrder || 0
  } else {
    positionForm.id = null; positionForm.name = ''; positionForm.code = ''
    positionForm.scopeType = 'global'; positionForm.sortOrder = 0
  }
  positionDialogVisible.value = true
}

async function handlePositionSubmit() {
  const valid = await positionFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const payload = {
      id: positionForm.id, name: positionForm.name, code: positionForm.code,
      sortOrder: positionForm.sortOrder,
      companyId: positionForm.scopeType === 'company' ? currentCompanyId.value : null
    }
    if (isEditPosition.value) await updatePosition(payload)
    else await addPosition(payload)
    ElMessage.success('保存成功')
    positionDialogVisible.value = false
    await fetchPositions()
  } finally { submitting.value = false }
}

async function handleDeletePosition(row) {
  await ElMessageBox.confirm(`确定删除职位「${row.name}」吗？`, '提示', { type: 'warning' })
  await deletePosition(row.id)
  ElMessage.success('删除成功')
  await fetchPositions()
}

// ========== 菜单方案 CRUD ==========
function showMenuSchemeDialog(row) {
  isEditMenuScheme.value = !!row
  // 重置配置
  menuSchemeForm.menuScopeSchemeIds = {}
  menuSchemeForm.menuScopeDeptIds = {}
  menuSchemeForm.menuScopeCompanyIds = {}
  if (row) {
    menuSchemeForm.id = row.id; menuSchemeForm.name = row.name
    menuSchemeForm.description = row.description || ''
    menuSchemeForm.scopeType = row.companyId ? 'company' : 'global'
    menuSchemeForm.menuCodes = row.menuCodes ? [...row.menuCodes] : []
    // 回显数据范围配置
    if (row.menuScopeSchemeIds) {
      Object.assign(menuSchemeForm.menuScopeSchemeIds, row.menuScopeSchemeIds)
    }
    if (row.menuScopeDeptIds) {
      Object.assign(menuSchemeForm.menuScopeDeptIds, row.menuScopeDeptIds)
    }
    if (row.menuScopeCompanyIds) {
      Object.assign(menuSchemeForm.menuScopeCompanyIds, row.menuScopeCompanyIds)
    }
    // 为每个 menuCode 初始化数组（防止未定义）
    for (const code of menuSchemeForm.menuCodes) {
      if (!menuSchemeForm.menuScopeDeptIds[code]) menuSchemeForm.menuScopeDeptIds[code] = []
      if (!menuSchemeForm.menuScopeCompanyIds[code]) menuSchemeForm.menuScopeCompanyIds[code] = []
    }
  } else {
    menuSchemeForm.id = null; menuSchemeForm.name = ''; menuSchemeForm.description = ''
    menuSchemeForm.scopeType = 'global'; menuSchemeForm.menuCodes = []
  }
  menuSchemeDialogVisible.value = true
}

async function handleMenuSchemeSubmit() {
  const valid = await menuSchemeFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    // 仅对选中的菜单项提交范围配置，过滤空内容
    const validCodes = menuSchemeForm.menuCodes
    const menuScopeSchemeIds = {}
    const menuScopeDeptIds = {}
    const menuScopeCompanyIds = {}
    for (const code of validCodes) {
      if (menuSchemeForm.menuScopeSchemeIds[code]) {
        menuScopeSchemeIds[code] = menuSchemeForm.menuScopeSchemeIds[code]
      }
      const depts = menuSchemeForm.menuScopeDeptIds[code]
      if (depts && depts.length) menuScopeDeptIds[code] = depts
      const companies = menuSchemeForm.menuScopeCompanyIds[code]
      if (companies && companies.length) menuScopeCompanyIds[code] = companies
    }
    const payload = {
      id: menuSchemeForm.id, name: menuSchemeForm.name, description: menuSchemeForm.description,
      companyId: menuSchemeForm.scopeType === 'company' ? currentCompanyId.value : null,
      menuCodes: validCodes,
      menuScopeSchemeIds: Object.keys(menuScopeSchemeIds).length ? menuScopeSchemeIds : null,
      menuScopeDeptIds: Object.keys(menuScopeDeptIds).length ? menuScopeDeptIds : null,
      menuScopeCompanyIds: Object.keys(menuScopeCompanyIds).length ? menuScopeCompanyIds : null
    }
    if (isEditMenuScheme.value) await updateMenuScheme(payload)
    else await addMenuScheme(payload)
    ElMessage.success('保存成功')
    menuSchemeDialogVisible.value = false
    await fetchMenuSchemes()
  } finally { submitting.value = false }
}

async function handleDeleteMenuScheme(row) {
  await ElMessageBox.confirm(`确定删除方案「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteMenuScheme(row.id)
  ElMessage.success('删除成功')
  await fetchMenuSchemes()
}

// ========== 数据范围方案 CRUD ==========
function showScopeSchemeDialog(row) {
  isEditScopeScheme.value = !!row
  if (row) {
    scopeSchemeForm.id = row.id; scopeSchemeForm.name = row.name
    scopeSchemeForm.description = row.description || ''
    scopeSchemeForm.scopeType = row.companyId ? 'company' : 'global'
    scopeSchemeForm.deptIds = row.items ? row.items.filter(i => i.targetType === 'dept').map(i => i.targetId) : []
    scopeSchemeForm.companyIds = row.items ? row.items.filter(i => i.targetType === 'company').map(i => i.targetId) : []
  } else {
    scopeSchemeForm.id = null; scopeSchemeForm.name = ''; scopeSchemeForm.description = ''
    scopeSchemeForm.scopeType = 'global'; scopeSchemeForm.deptIds = []; scopeSchemeForm.companyIds = []
  }
  scopeSchemeDialogVisible.value = true
}

async function handleScopeSchemeSubmit() {
  const valid = await scopeSchemeFormRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const items = [
      ...scopeSchemeForm.deptIds.map(id => ({ targetType: 'dept', targetId: id })),
      ...scopeSchemeForm.companyIds.map(id => ({ targetType: 'company', targetId: id }))
    ]
    const payload = {
      id: scopeSchemeForm.id, name: scopeSchemeForm.name, description: scopeSchemeForm.description,
      companyId: scopeSchemeForm.scopeType === 'company' ? currentCompanyId.value : null,
      items
    }
    if (isEditScopeScheme.value) await updateScopeScheme(payload)
    else await addScopeScheme(payload)
    ElMessage.success('保存成功')
    scopeSchemeDialogVisible.value = false
    await fetchScopeSchemes()
  } finally { submitting.value = false }
}

async function handleDeleteScopeScheme(row) {
  await ElMessageBox.confirm(`确定删除方案「${row.name}」吗？`, '提示', { type: 'warning' })
  await deleteScopeScheme(row.id)
  ElMessage.success('删除成功')
  await fetchScopeSchemes()
}

onMounted(() => {
  fetchAllMenus()
  fetchCompanies().then(() => {
    fetchPositions()
    fetchMenuSchemes()
    fetchScopeSchemes()
  })
})
</script>

<style scoped>
.org-tabs {
  padding: 0 20px 20px;
  background: var(--bg-card);
  border-radius: var(--radius-lg);
  border: 1px solid var(--border-light);
}

.dept-hint {
  color: var(--text-secondary);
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
  color: var(--color-danger);
  cursor: pointer;
}

/* 紧凑数据范围配置 - 替代原来的大块堆叠布局 */
.scope-config-compact {
  margin: 6px 0 6px 20px;
  padding: 10px 12px;
  background: var(--bg-hover);
  border-radius: var(--radius-md);
  border: 1px solid var(--border-light);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.scope-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.scope-row .scope-label {
  min-width: 64px;
  font-size: 12px;
  color: var(--text-secondary);
  white-space: nowrap;
  flex-shrink: 0;
}

/* 菜单分组 */
.menu-group {
  padding: 10px 0;
  border-bottom: 1px dashed var(--border-base);
}

.menu-group:last-child {
  border-bottom: none;
}

.menu-group-title {
  font-size: 13px;
  color: var(--text-primary);
  font-weight: 600;
  margin-bottom: 6px;
}

.menu-item-row {
  padding: 4px 0;
  font-size: 13px;
}

/* 表格列宽优化 */
.org-tabs :deep(.el-table) {
  width: 100%;
}

.org-tabs :deep(.el-table .el-table__cell) {
  padding: 8px 10px;
}

/* 空状态紧凑 */
.org-tabs :deep(.el-empty) {
  padding: 32px 0;
}
</style>
