<template>
  <div class="page-container">
    <div class="page-header">
      <div>
        <h2>个人中心</h2>
        <div class="subtitle">维护个人资料，头像与联系方式会展示在订单中</div>
      </div>
    </div>

    <div class="profile-grid">
      <div class="card">
        <div class="card-title">基本资料</div>
        <div class="head">
          <div class="big-avatar">{{ (form.realName || userStore.user?.username || 'U').slice(0, 1) }}</div>
          <div>
            <div class="uname">{{ userStore.user?.username }}</div>
            <el-tag effect="plain" size="small">{{ userStore.roleName }}</el-tag>
          </div>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
          <el-form-item label="姓名" prop="realName">
            <el-input v-model.trim="form.realName" />
          </el-form-item>
          <el-form-item label="平台昵称" prop="nickname">
            <el-input v-model.trim="form.nickname" maxlength="20" show-word-limit
                      placeholder="评价时对外显示，留空则用姓名" />
            <div class="field-tip">实名评价会显示这个昵称，手机号不会公开。</div>
          </el-form-item>
          <el-form-item label="手机号" prop="phone">
            <el-input v-model.trim="form.phone" maxlength="11" />
          </el-form-item>
          <el-form-item label="所属机构">
            <el-input v-model.trim="form.orgName" placeholder="学院班级 / 商户名称" />
          </el-form-item>
          <el-form-item label="头像">
            <ImageUpload v-model="form.avatar" :limit="1" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div class="card">
        <div class="card-title">账号信息</div>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="账号">{{ userStore.user?.username }}</el-descriptions-item>
          <el-descriptions-item label="角色">{{ userStore.roleName }}</el-descriptions-item>
          <el-descriptions-item label="注册时间">{{ userStore.user?.createdAt || '—' }}</el-descriptions-item>
          <el-descriptions-item label="账号状态">
            <el-tag :type="userStore.user?.status === 0 ? 'success' : 'danger'" size="small">
              {{ userStore.user?.status === 0 ? '正常' : '已禁用' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>

        <el-alert
          class="mt-16"
          type="info"
          :closable="false"
          show-icon
          title="关于角色"
          description="角色由管理员分配，如需调整请联系平台管理员。"
        />
      </div>
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { updateProfile } from '@/api/user'
import ImageUpload from '@/components/ImageUpload.vue'

const userStore = useUserStore()
const formRef = ref()
const saving = ref(false)
const form = reactive({ realName: '', nickname: '', phone: '', orgName: '', avatar: '' })

const rules = {
  realName: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }]
}

onMounted(() => {
  const u = userStore.user || {}
  form.realName = u.realName || ''
  form.nickname = u.nickname || ''
  form.phone = u.phone || ''
  form.orgName = u.orgName || ''
  form.avatar = u.avatar || ''
})

const save = () => {
  formRef.value.validate(async valid => {
    if (!valid) return
    saving.value = true
    try {
      await updateProfile(form)
      await userStore.fetchMe()
      ElMessage.success('资料已更新')
    } catch (e) {
      // 拦截器已提示
    } finally {
      saving.value = false
    }
  })
}
</script>

<style scoped>
.profile-grid { display: grid; grid-template-columns: 1.2fr 1fr; gap: 16px; align-items: start; }
@media (max-width: 1000px) { .profile-grid { grid-template-columns: 1fr; } }
.head {
  display: flex; align-items: center; gap: 14px; padding-bottom: 18px; margin-bottom: 18px;
  border-bottom: 1px dashed var(--oc-border);
}
.big-avatar {
  width: 56px; height: 56px; border-radius: 50%; background: var(--oc-primary); color: #fff;
  display: flex; align-items: center; justify-content: center; font-size: 22px; font-weight: 600;
}
.uname { font-size: 16px; font-weight: 600; margin-bottom: 6px; }
.field-tip { font-size: 12px; color: var(--oc-text-secondary); line-height: 1.5; margin-top: 4px; }
</style>
