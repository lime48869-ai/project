<template>
  <div class="login-page">
    <section class="brand-panel">
      <div class="brand-lockup">
        <div class="brand-mark">黔</div>
        <div>
          <div class="brand-title">黔鲜校园</div>
          <div class="brand-sub">贵州山地农产品校园订购与配送平台</div>
        </div>
      </div>

      <h1>一篮黔山鲜品，<br />从基地直达校园餐桌</h1>
      <p class="brand-lead">
        覆盖学生下单、商户备货、骑手配送、管理员监管四条链路，
        订单明细固化 17 位溯源码快照，来源可查、去向可追。
      </p>

      <div class="brand-metrics">
        <div><strong>四类角色</strong><span>学生 · 商户 · 骑手 · 管理员</span></div>
        <div><strong>状态可追踪</strong><span>下单到签收全链路留痕</span></div>
        <div><strong>溯源联动</strong><span>与溯源平台双向核验</span></div>
      </div>
    </section>

    <section class="form-panel">
      <div class="form-box">
        <h2>登录</h2>
        <p class="form-sub">使用校园账号、商户账号或管理员账号进入平台</p>

        <el-form :model="form" label-position="top" size="large" @keyup.enter="handleSubmit">
          <el-form-item label="账号">
            <el-input v-model.trim="form.username" placeholder="请输入用户名" :prefix-icon="UserIcon" clearable />
          </el-form-item>
          <el-form-item label="密码">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" :prefix-icon="LockIcon" show-password />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" class="submit-btn" :loading="loading" @click="handleSubmit">进入平台</el-button>
          </el-form-item>
        </el-form>

        <p class="form-tip">认证接口尚未接入，当前为登录页界面骨架。</p>
      </div>
    </section>
  </div>
</template>

<script setup>
import { markRaw, reactive, ref } from 'vue'
import { Lock, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'

const form = reactive({ username: '', password: '' })
const loading = ref(false)
const UserIcon = markRaw(User)
const LockIcon = markRaw(Lock)

function handleSubmit() {
  if (!form.username || !form.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }
  ElMessage.info('登录认证将在后续版本接入')
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  background: var(--or-bg);
}

.brand-panel {
  flex: 1.1;
  background: #06301f;
  color: #eaf5ee;
  padding: 64px 56px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 18px;
}

.brand-lockup {
  display: flex;
  align-items: center;
  gap: 12px;
}

.brand-mark {
  width: 38px;
  height: 38px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-weight: 700;
  background: rgba(234, 245, 238, 0.14);
  border: 1px solid rgba(234, 245, 238, 0.24);
}

.brand-title {
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.brand-sub {
  font-size: 12px;
  color: rgba(234, 245, 238, 0.7);
  margin-top: 2px;
}

.brand-panel h1 {
  margin: 18px 0 0;
  font-size: 32px;
  line-height: 1.32;
  font-weight: 700;
}

.brand-lead {
  margin: 0;
  max-width: 460px;
  font-size: 14px;
  line-height: 1.8;
  color: rgba(234, 245, 238, 0.78);
}

.brand-metrics {
  margin-top: 26px;
  padding-top: 22px;
  border-top: 1px solid rgba(234, 245, 238, 0.16);
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 16px;
}

.brand-metrics strong {
  display: block;
  font-size: 14px;
  color: #ffffff;
}

.brand-metrics span {
  display: block;
  margin-top: 4px;
  font-size: 11.5px;
  color: rgba(234, 245, 238, 0.65);
}

.form-panel {
  flex: 0.9;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
}

.form-box {
  width: 100%;
  max-width: 400px;
  background: var(--or-surface);
  border: 1px solid var(--or-border);
  border-radius: 16px;
  padding: 32px;
  box-shadow: var(--or-shadow-sm);
}

.form-box h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: var(--or-text);
}

.form-sub {
  margin: 6px 0 22px;
  font-size: 13px;
  color: var(--or-text-secondary);
}

.submit-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.08em;
}

.form-tip {
  margin: 14px 0 0;
  font-size: 12px;
  color: var(--or-text-muted);
}

@media (max-width: 960px) {
  .brand-panel {
    display: none;
  }
}
</style>
