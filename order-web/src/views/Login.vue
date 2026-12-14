<template>
  <div class="login-page">
    <!-- 左侧明朗鲜农视觉橱窗（真实贵州产品图拼贴，与溯源深林风形成鲜明对比） -->
    <section class="market-showcase">
      <div class="showcase-inner">
        <div class="brand-lockup">
          <svg viewBox="0 0 36 36" width="38" height="38" fill="none">
            <rect width="36" height="36" rx="10" fill="#047857" />
            <path d="M10 19.5H26L24.2 27.5H11.8L10 19.5Z" fill="#fef3c7" />
            <path d="M13.5 19.5V14.5C13.5 12 15.5 10 18 10C20.5 10 22.5 12 22.5 14.5V19.5" stroke="#ffffff" stroke-width="2.2" stroke-linecap="round" />
            <circle cx="24" cy="12" r="3" fill="#fb923c" />
          </svg>
          <div>
            <div class="lockup-title">黔鲜校园</div>
            <div class="lockup-sub">贵州山地特色农产品校园订购与配送平台</div>
          </div>
        </div>

        <h1>从黔山晨采到宿舍楼下，<br />每一份生鲜都可溯源</h1>
        <p class="lead">
          商户按 17 位溯源批次入库上架，学生在线下单、骑手校园极速达；
          严格隐私脱敏与订单状态机驱动，异常自动退补闭环。
        </p>

        <!-- 精选贵州风物照片 Bento -->
        <div class="photo-bento">
          <div class="bento-main">
            <img src="/products/kiwi.jpg" alt="修文贵长猕猴桃" />
            <div class="bento-caption">
              <strong>修文贵长猕猴桃</strong>
              <span>谷堡镇直采 · 扫码验真</span>
            </div>
          </div>
          <div class="bento-stack">
            <div class="bento-tile">
              <img src="/products/blueberry.jpg" alt="麻江蓝莓" />
              <span class="tile-tag">麻江高山蓝莓</span>
            </div>
            <div class="bento-tile">
              <img src="/products/maojian.jpg" alt="都匀毛尖" />
              <span class="tile-tag">都匀明前毛尖</span>
            </div>
          </div>
        </div>

        <div class="pillars">
          <div class="pillar">
            <strong>一码直连溯源</strong>
            <span>商品与订单直查「黔源溯」全链路档案</span>
          </div>
          <div class="pillar">
            <strong>FEFO 条件锁库存</strong>
            <span>先到期先出库，并发下单防超卖</span>
          </div>
          <div class="pillar">
            <strong>多角色隐私脱敏</strong>
            <span>平台配送隐藏门牌，评价支持匿名</span>
          </div>
        </div>
      </div>
    </section>

    <!-- 右侧登录表单 -->
    <section class="form-panel">
      <div class="form-box">
        <div class="top-row">
          <span class="campus-badge">贵州大学校园生鲜试点</span>
          <a :href="TRACE_WEB_URL" target="_blank" rel="noopener" class="trace-link">溯源查询平台</a>
        </div>

        <h2>账号登录</h2>
        <p class="sub">学生选购下单、商户批次备货、骑手抢单配送、管理员全盘监管</p>

        <el-form ref="formRef" :model="form" :rules="rules" size="large" label-position="top" @keyup.enter="submit">
          <el-form-item label="用户名" prop="username">
            <el-input v-model.trim="form.username" placeholder="请输入用户名" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" :prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" class="submit-btn" :loading="loading" @click="submit">登 录</el-button>
          </el-form-item>
        </el-form>

        <div class="links">
          <span>还没有账号？<router-link to="/register">立即注册</router-link></span>
          <span class="muted">支持学生 / 商户 / 骑手</span>
        </div>

        <div class="demo-panel">
          <div class="demo-head">
            <span>四角色演示账号</span>
            <span class="mono">统一密码 123456</span>
          </div>
          <div class="demo-grid">
            <button
              v-for="acc in demos"
              :key="acc.username"
              type="button"
              class="demo-chip"
              :class="{ selected: form.username === acc.username }"
              @click="fill(acc.username)"
            >
              <span class="chip-role">{{ acc.role }}</span>
              <span class="chip-user mono">{{ acc.username }}</span>
            </button>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/user'
import { TRACE_WEB_URL } from '@/utils/format'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const demos = [
  { role: '在校学生', username: 'stu_lisiyuan' },
  { role: '直供商户', username: 'merchant_qiandao' },
  { role: '校园骑手', username: 'rider_xiaoliu' },
  { role: '平台管理员', username: 'admin' }
]

const fill = username => {
  form.username = username
  form.password = '123456'
}

const submit = () => {
  formRef.value.validate(async valid => {
    if (!valid) return
    loading.value = true
    try {
      await userStore.login(form)
      ElMessage.success('登录成功')
      router.replace(route.query.redirect || '/dashboard')
    } catch (e) {
      // 拦截器已提示
    } finally {
      loading.value = false
    }
  })
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  background: var(--or-surface);
}

.market-showcase {
  flex: 1.15;
  background: linear-gradient(155deg, #f0fdf6 0%, #f8fafc 58%, #fff7ed 100%);
  border-right: 1px solid var(--or-border);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 52px;
}

.showcase-inner {
  width: 100%;
  max-width: 540px;
}

.brand-lockup {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 28px;
}

.lockup-title {
  font-size: 20px;
  font-weight: 700;
  color: var(--or-text);
}

.lockup-sub {
  font-size: 12px;
  color: var(--or-text-secondary);
}

.market-showcase h1 {
  margin: 0;
  font-size: 31px;
  line-height: 1.3;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: var(--or-text);
}

.lead {
  margin: 12px 0 24px;
  font-size: 14px;
  line-height: 1.7;
  color: var(--or-text-secondary);
}

.photo-bento {
  display: grid;
  grid-template-columns: 1.35fr 1fr;
  gap: 12px;
}

.bento-main {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid var(--or-border);
  box-shadow: var(--or-shadow-sm);
  height: 232px;
}

.bento-main img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.bento-caption {
  position: absolute;
  left: 10px;
  right: 10px;
  bottom: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  background: rgba(17, 24, 39, 0.72);
  backdrop-filter: blur(8px);
  color: #ffffff;
}

.bento-caption strong {
  display: block;
  font-size: 13.5px;
}

.bento-caption span {
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.8);
}

.bento-stack {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.bento-tile {
  position: relative;
  border-radius: 14px;
  overflow: hidden;
  border: 1px solid var(--or-border);
  box-shadow: var(--or-shadow-xs);
  height: 110px;
}

.bento-tile img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.tile-tag {
  position: absolute;
  left: 8px;
  bottom: 8px;
  padding: 3px 9px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.92);
  color: var(--or-text);
  font-size: 11.5px;
  font-weight: 600;
}

.pillars {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid var(--or-border);
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.pillar strong {
  display: block;
  font-size: 13px;
  color: var(--or-emerald);
}

.pillar span {
  display: block;
  margin-top: 3px;
  font-size: 11.5px;
  color: var(--or-text-secondary);
  line-height: 1.5;
}

.form-panel {
  flex: 0.9;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 32px;
  background: var(--or-bg);
}

.form-box {
  width: 100%;
  max-width: 410px;
  background: var(--or-surface);
  border: 1px solid var(--or-border);
  border-radius: 16px;
  padding: 32px 32px 28px;
  box-shadow: var(--or-shadow-sm);
}

.top-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.campus-badge {
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--or-citrus-soft);
  color: var(--or-citrus);
  font-size: 12px;
  font-weight: 600;
}

.trace-link {
  font-size: 12.5px;
  font-weight: 600;
}

.form-box h2 {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
}

.sub {
  margin: 6px 0 22px;
  color: var(--or-text-secondary);
  font-size: 13px;
}

.submit-btn {
  width: 100%;
  height: 44px;
  font-size: 15px;
  font-weight: 600;
  letter-spacing: 0.08em;
}

.links {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  color: var(--or-text-secondary);
}

.demo-panel {
  margin-top: 22px;
  padding-top: 18px;
  border-top: 1px solid var(--or-border);
}

.demo-head {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--or-text-muted);
  margin-bottom: 10px;
}

.demo-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.demo-chip {
  text-align: left;
  padding: 9px 11px;
  border-radius: 9px;
  border: 1px solid var(--or-border);
  background: var(--or-surface-subtle);
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 2px;
  font-family: inherit;
  transition: border-color 0.15s ease, background-color 0.15s ease;
}

.demo-chip:hover,
.demo-chip.selected {
  border-color: var(--or-emerald);
  background: var(--or-emerald-soft);
}

.chip-role {
  font-size: 12px;
  font-weight: 600;
  color: var(--or-text);
}

.chip-user {
  font-size: 11.5px;
  color: var(--or-text-secondary);
}

@media (max-width: 960px) {
  .market-showcase {
    display: none;
  }

  .form-panel {
    padding: 24px 16px;
  }
}
</style>
