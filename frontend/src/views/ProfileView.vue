<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { api } from '../api'
import { useAuthStore } from '../store/auth'
import { ElMessage } from 'element-plus/es/components/message/index'

const auth = useAuthStore()
const username = ref(auth.user?.username || '')
const records = ref<any[]>([])
const recordsLoading = ref(false)
const recordsFailed = ref(false)
const saving = ref(false)
const uploadingAvatar = ref(false)

async function loadRecords() {
  recordsLoading.value = true
  recordsFailed.value = false
  try {
    records.value = (await api.creditRecords()).items || []
  } catch {
    recordsFailed.value = true
  } finally {
    recordsLoading.value = false
  }
}

onMounted(loadRecords)

async function save() {
  const trimmed = username.value.trim()
  if (trimmed.length < 2 || trimmed.length > 40) {
    ElMessage.warning('创作者名称长度应为 2–40 个字符')
    return
  }
  saving.value = true
  try {
    auth.user = await api.updateMe(trimmed)
    username.value = auth.user?.username || trimmed
    ElMessage.success('资料已保存')
  } catch {
    // http interceptor displays error
  } finally {
    saving.value = false
  }
}

async function avatar(e: Event) {
  const input = e.target as HTMLInputElement
  const f = input.files?.[0]
  input.value = ''
  if (!f) return
  if (f.size > 3 * 1024 * 1024) {
    ElMessage.warning('头像图片不能超过 3 MB')
    return
  }
  uploadingAvatar.value = true
  try {
    const r = await api.uploadAvatar(f)
    if (auth.user) auth.user.avatarUrl = r.avatarUrl
    ElMessage.success('头像已更新')
  } catch {
    // http interceptor displays error
  } finally {
    uploadingAvatar.value = false
  }
}
</script>

<template>
  <div class="page profile-page">
    <header class="page-title"><span class="eyebrow">CREATOR PROFILE</span><h1>个人中心</h1><p>管理创作者身份与积分记录。</p></header>
    <div class="profile-grid">
      <section class="profile-card">
        <div class="profile-identity">
          <label class="avatar large" for="profile-avatar-input">
            <img v-if="auth.user?.avatarUrl" :src="auth.user.avatarUrl" :alt="`${auth.user?.username || '用户'} 头像`" />
            <span v-else>{{ auth.user?.username?.slice(0, 1) }}</span>
            <input id="profile-avatar-input" type="file" accept="image/png,image/jpeg,image/webp" :disabled="uploadingAvatar" @change="avatar" />
            <i>{{ uploadingAvatar ? '上传中' : '更换' }}</i>
          </label>
          <div>
            <h2>{{ auth.user?.username }}</h2>
            <p>{{ auth.user?.email }}</p>
            <small>创作者 ID · {{ auth.user?.id }}</small>
          </div>
        </div>
        <div class="profile-form">
          <label for="profile-username">创作者名称</label>
          <el-input id="profile-username" v-model="username" maxlength="40" />
          <label for="profile-email">邮箱</label>
          <el-input id="profile-email" :model-value="auth.user?.email" disabled />
          <el-button type="primary" :loading="saving" @click="save">保存资料</el-button>
        </div>
      </section>
      <aside>
        <div class="balance-card">
          <span>可用积分</span>
          <strong>{{ auth.user?.creditBalance }}</strong>
          <p>普通生成 10 积分，Max Mode 20 积分</p>
        </div>
        <div class="records" v-loading="recordsLoading">
          <div class="section-head"><h3>积分记录</h3><small>最近变动</small></div>
          <p v-if="recordsFailed" class="muted">积分记录加载失败，<button type="button" class="link-button" @click="loadRecords">重试</button></p>
          <p v-else-if="!recordsLoading && !records.length" class="muted">暂无积分变动记录。</p>
          <article v-for="r in records" :key="r.id">
            <div><strong>{{ r.remark }}</strong><small>{{ new Date(r.createdAt).toLocaleString() }}</small></div>
            <b :class="{ plus: r.amount > 0 }">{{ r.amount > 0 ? '+' : '' }}{{ r.amount }}</b>
          </article>
        </div>
      </aside>
    </div>
  </div>
</template>
