<template>
  <div class="login-container">
    <!-- 左侧品牌区 -->
    <div class="brand-panel">
      <div class="brand-overlay"></div>
      <div class="brand-content">
        <div class="brand-logo">
          <div class="brand-logo-mark">OA</div>
          <div class="brand-logo-text">
            <span class="brand-name">协同办公平台</span>
            <span class="brand-en">Enterprise Workspace</span>
          </div>
        </div>
        <div class="brand-headline">
          <h1>企业分布式协同办公系统</h1>
          <p>一站式组织管理 · 考勤审批 · 文件协同 · 实时通知</p>
        </div>
        <ul class="brand-features">
          <li><el-icon><Check /></el-icon>四维权限模型，精细化的组织与数据管控</li>
          <li><el-icon><Check /></el-icon>微服务架构，高可用分布式部署</li>
          <li><el-icon><Check /></el-icon>实时消息推送，跨部门高效协同</li>
        </ul>
        <div class="brand-footer">
          <span>© 2026 Enterprise Workspace · 安全可信的协同办公平台</span>
        </div>
      </div>
    </div>

    <!-- 右侧登录区 -->
    <div class="form-panel">
      <div class="login-card">
        <div class="login-header">
          <h2>{{ isRegister ? '账号注册' : '欢迎登录' }}</h2>
          <p class="login-subtitle">{{ isRegister ? '创建您的协同办公账号' : '请使用您的企业账号登录系统' }}</p>
        </div>

        <el-form
          ref="formRef"
          :model="form"
          :rules="rules"
          label-width="0"
          size="large"
          class="login-form"
        >
          <el-form-item prop="username">
            <el-input
              v-model="form.username"
              placeholder="用户名"
              :prefix-icon="User"
            />
          </el-form-item>

          <el-form-item v-if="isRegister" prop="name">
            <el-input
              v-model="form.name"
              placeholder="真实姓名"
              :prefix-icon="EditPen"
            />
          </el-form-item>

          <el-form-item prop="password">
            <el-input
              v-model="form.password"
              type="password"
              placeholder="密码"
              show-password
              :prefix-icon="Lock"
            />
          </el-form-item>

          <el-form-item v-if="isRegister" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              placeholder="确认密码"
              show-password
              :prefix-icon="Lock"
            />
          </el-form-item>

          <el-form-item prop="email">
            <el-input
              v-model="form.email"
              placeholder="邮箱"
              :prefix-icon="Message"
            />
          </el-form-item>

          <el-form-item>
            <el-button
              type="primary"
              :loading="loading"
              class="login-btn"
              @click="handleSubmit"
            >
              {{ isRegister ? '注 册' : '登 录' }}
            </el-button>
          </el-form-item>
        </el-form>

        <div class="login-footer">
          <span v-if="!isRegister">
            还没有账号？
            <el-link type="primary" @click="isRegister = true">立即注册</el-link>
          </span>
          <span v-else>
            已有账号？
            <el-link type="primary" @click="isRegister = false">立即登录</el-link>
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock, Message, EditPen, Check } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { register } from '@/api/auth'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const isRegister = ref(false)

const form = reactive({
  username: '',
  name: '',
  password: '',
  confirmPassword: '',
  email: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 20, message: '用户名长度3-20个字符', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, message: '密码长度至少6位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认密码', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入正确的邮箱格式', trigger: 'blur' }
  ]
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    if (isRegister.value) {
      await register({
        username: form.username,
        realName: form.name,
        password: form.password,
        email: form.email
      })
      ElMessage.success('注册成功，请登录')
      isRegister.value = false
      form.password = ''
      form.confirmPassword = ''
    } else {
      await userStore.loginAction({
        username: form.username,
        password: form.password
      })
      ElMessage.success('登录成功')
      // 按角色跳转到首个可访问页面
      router.push(userStore.firstAllowedRoute())
    }
  } catch (e) {
    // 错误已在拦截器中处理
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  height: 100vh;
  display: flex;
  background: #f3f5f9;
}

/* 左侧品牌区 */
.brand-panel {
  flex: 1;
  position: relative;
  background:
    linear-gradient(135deg, rgba(13, 43, 84, 0.92) 0%, rgba(21, 69, 124, 0.88) 100%),
    radial-gradient(circle at 20% 80%, rgba(200, 164, 92, 0.25) 0%, transparent 50%),
    radial-gradient(circle at 80% 20%, rgba(26, 90, 158, 0.4) 0%, transparent 50%),
    #0d2b54;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.brand-overlay {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.03) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.03) 1px, transparent 1px);
  background-size: 40px 40px;
  pointer-events: none;
}

.brand-content {
  position: relative;
  z-index: 2;
  padding: 60px;
  max-width: 560px;
  color: #fff;
}

.brand-logo {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 64px;
}

.brand-logo-mark {
  width: 48px;
  height: 48px;
  border-radius: 10px;
  background: linear-gradient(135deg, #c8a45c 0%, #e0c489 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #0d2b54;
  font-weight: 700;
  font-size: 20px;
  letter-spacing: 1px;
  box-shadow: 0 4px 16px rgba(200, 164, 92, 0.4);
}

.brand-logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.3;
}

.brand-name {
  font-size: 20px;
  font-weight: 600;
  letter-spacing: 0.5px;
}

.brand-en {
  color: rgba(200, 164, 92, 0.85);
  font-size: 11px;
  letter-spacing: 1.5px;
  text-transform: uppercase;
  margin-top: 2px;
}

.brand-headline {
  margin-bottom: 40px;
}

.brand-headline h1 {
  font-size: 32px;
  font-weight: 600;
  line-height: 1.4;
  margin-bottom: 14px;
  letter-spacing: 0.5px;
}

.brand-headline p {
  font-size: 14px;
  color: rgba(235, 240, 248, 0.7);
  letter-spacing: 0.3px;
}

.brand-features {
  list-style: none;
  padding: 0;
  margin: 0 0 60px 0;
}

.brand-features li {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
  color: rgba(235, 240, 248, 0.85);
  padding: 10px 0;
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
}

.brand-features li:last-child {
  border-bottom: none;
}

.brand-features .el-icon {
  color: #c8a45c;
  font-size: 16px;
  flex-shrink: 0;
}

.brand-footer {
  font-size: 12px;
  color: rgba(235, 240, 248, 0.4);
  letter-spacing: 0.3px;
}

/* 右侧表单区 */
.form-panel {
  width: 480px;
  display: flex;
  align-items: center;
  justify-content: center;
  background: #fff;
  flex-shrink: 0;
}

.login-card {
  width: 100%;
  max-width: 360px;
  padding: 0 32px;
}

.login-header {
  margin-bottom: 32px;
}

.login-header h2 {
  font-size: 26px;
  color: #1f2733;
  margin-bottom: 8px;
  font-weight: 600;
  letter-spacing: 0.3px;
}

.login-subtitle {
  font-size: 13px;
  color: #6b7785;
}

.login-form {
  margin-bottom: 18px;
}

.login-form :deep(.el-input__wrapper) {
  padding: 6px 12px;
  box-shadow: 0 0 0 1px #e3e8ef inset;
  transition: box-shadow 0.2s;
}

.login-form :deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px var(--brand-primary-hover) inset;
}

.login-form :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--brand-primary) inset;
}

.login-btn {
  width: 100%;
  height: 46px;
  font-size: 15px;
  font-weight: 500;
  letter-spacing: 4px;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(21, 69, 124, 0.24);
}

.login-footer {
  text-align: center;
  font-size: 13px;
  color: #6b7785;
}

/* 响应式 - 小屏隐藏品牌区 */
@media (max-width: 900px) {
  .brand-panel {
    display: none;
  }
  .form-panel {
    width: 100%;
  }
}
</style>
