<template>
  <div class="register-page">
    <div class="register-card">
      <div class="brand-row">
        <svg viewBox="0 0 36 36" width="30" height="30" fill="none">
          <rect width="36" height="36" rx="9" fill="#047857" />
          <path d="M10 19.5H26L24.2 27.5H11.8L10 19.5Z" fill="#fef3c7" />
          <path d="M13.5 19.5V14.5C13.5 12 15.5 10 18 10C20.5 10 22.5 12 22.5 14.5V19.5" stroke="#ffffff" stroke-width="2.2" stroke-linecap="round" />
        </svg>
        <span>黔鲜校园 · 校园农产品订购与配送平台</span>
      </div>

      <h2>注册新账号</h2>
      <p class="sub">选择身份后即可体验校园生鲜直配与溯源核验</p>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <el-form-item label="用户名" prop="username">
          <el-input v-model.trim="form.username" placeholder="4-20 位字母、数字或下划线" />
        </el-form-item>
        <el-form-item label="密码" prop="password">
          <el-input v-model="form.password" type="password" show-password placeholder="6-32 位密码" />
        </el-form-item>
        <div class="grid-two">
          <el-form-item label="姓名" prop="realName">
            <el-input v-model.trim="form.realName" placeholder="真实姓名" />
          </el-form-item>
          <el-form-item label="账号角色" prop="role">
            <el-select v-model="form.role" style="width: 100%">
              <el-option label="学生消费者" value="STUDENT" />
              <el-option label="直供商户" value="MERCHANT" />
              <el-option label="校园骑手" value="RIDER" />
            </el-select>
          </el-form-item>
        </div>
        <div class="grid-two">
          <el-form-item label="手机号" prop="phone">
            <el-input v-model.trim="form.phone" maxlength="11" placeholder="选填" />
          </el-form-item>
          <el-form-item label="学院 / 商户名称">
            <el-input v-model.trim="form.orgName" placeholder="选填" />
          </el-form-item>
        </div>
        <el-button type="primary" class="submit-btn" :loading="loading" @click="submit">完成注册</el-button>
      </el-form>

      <div class="foot">已有账号？<router-link to="/login">返回登录</router-link></div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { register } from '@/api/auth'

const router = useRouter()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  realName: '',
  role: 'STUDENT',
  phone: '',
  orgName: ''
})

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 4, max: 20, message: '长度 4-20 位', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]+$/, message: '只能包含字母、数字和下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 32, message: '长度 6-32 位', trigger: 'blur' }
  ],
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

const submit = () => {
  formRef.value.validate(async valid => {
    if (!valid) return
    loading.value = true
    try {
      await register(form)
      ElMessage.success('注册成功，请登录')
      router.push('/login')
    } catch (e) {
      // 拦截器已提示
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.register-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: var(--or-bg);
  padding: 28px 16px;
}

.register-card {
  width: 100%;
  max-width: 480px;
  background: var(--or-surface);
  border: 1px solid var(--or-border);
  border-radius: 16px;
  padding: 32px 34px 28px;
  box-shadow: var(--or-shadow-sm);
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  font-weight: 600;
  color: var(--or-emerald);
  margin-bottom: 18px;
}

.register-card h2 { margin: 0; font-size: 23px; font-weight: 700; }
.sub { margin: 6px 0 22px; font-size: 13px; color: var(--or-text-secondary); }
.grid-two { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.submit-btn { width: 100%; height: 44px; margin-top: 6px; font-size: 15px; font-weight: 600; }
.foot { margin-top: 18px; text-align: center; font-size: 13px; color: var(--or-text-secondary); }

@media (max-width: 560px) {
  .grid-two { grid-template-columns: 1fr; gap: 0; }
}
</style>
