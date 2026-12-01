<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../store/auth'

type SavedAccount = { username: string; email: string }

const savedKey = 'shengxu.saved-login-accounts'
const loginMode = ref(true)
const loading = ref(false)
const rememberAccount = ref(true)
const form = reactive({ username: '', email: '', password: '' })
const savedAccounts = ref<Record<string, SavedAccount>>({})
const auth = useAuthStore()
const router = useRouter()
const route = useRoute()

const accountList = computed(() => Object.values(savedAccounts.value).slice(0, 3))

function readSaved(): Record<string, SavedAccount> {
  try {
    const raw = JSON.parse(localStorage.getItem(savedKey) || '{}') as Record<string, Record<string, unknown>>
    const sanitized: Record<string, SavedAccount> = {}
    let hadLegacyPassword = false
    for (const [email, entry] of Object.entries(raw || {})) {
      if (!entry || typeof entry !== 'object') continue
      if ('password' in entry) hadLegacyPassword = true
      const safeEmail = typeof entry.email === 'string' && entry.email ? entry.email : email
      const safeUsername = typeof entry.username === 'string' && entry.username ? entry.username : safeEmail
      sanitized[safeEmail] = { username: safeUsername, email: safeEmail }
    }
    if (hadLegacyPassword) {
      localStorage.setItem(savedKey, JSON.stringify(sanitized))
    }
    return sanitized
  } catch {
    return {}
  }
}

function persistSaved() {
  try {
    localStorage.setItem(savedKey, JSON.stringify(savedAccounts.value))
  } catch {
    // Ignore storage quota errors
  }
}

function removeSaved(email: string) {
  const next = { ...savedAccounts.value }
  delete next[email]
  savedAccounts.value = next
  persistSaved()
}

function isSafeRedirect(value: unknown): value is string {
  return typeof value === 'string' && value.startsWith('/') && !value.startsWith('//') && !value.startsWith('/login')
}

onMounted(() => {
  savedAccounts.value = readSaved()
})

function chooseAccount(account: SavedAccount) {
  form.email = account.email
  form.password = ''
  rememberAccount.value = true
}

async function submit() {
  loading.value = true
  try {
    loginMode.value ? await auth.login(form) : await auth.register(form)
    const emailKey = form.email.trim().toLowerCase()
    if (rememberAccount.value && emailKey) {
      savedAccounts.value = {
        ...savedAccounts.value,
        [emailKey]: {
          username: auth.user?.username || form.username || emailKey,
          email: emailKey
        }
      }
      persistSaved()
    } else if (emailKey) {
      removeSaved(emailKey)
    }
    const target = isSafeRedirect(route.query.redirect) ? route.query.redirect : '/create'
    router.push(target)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page auth-balanced">
    <header class="auth-topbar">
      <div class="auth-brand"><span class="brand-mark" aria-hidden="true"><i></i><i></i><i></i></span><b>声序</b></div>
      <span class="auth-topbar-note">每个声音，都值得被听见</span>
    </header>
    <div class="auth-content">
      <section class="auth-art" aria-label="声序创作空间">
        <div class="auth-copy">
          <span>YOUR NEXT SONG STARTS HERE</span>
          <h1>让灵感，<br />有自己的声音。</h1>
          <p>一种情绪，一段故事。<br />把脑海里的声音，变成下一首歌。</p>
          <div class="auth-story-note">AI MUSIC WORKSPACE</div>
        </div>
      </section>
      <section class="auth-form" aria-labelledby="auth-heading">
        <div class="form-wrap">
          <div class="auth-panel">
            <div class="auth-heading">
              <h2 id="auth-heading">{{ loginMode ? '继续你的创作' : '创建创作者账户' }}</h2>
              <p>{{ loginMode ? '登录声序，让灵感接着发生。' : '从这里开始，让灵感拥有自己的声音。' }}</p>
            </div>
            <el-form label-position="top" @submit.prevent="submit">
              <el-form-item v-if="!loginMode" label="用户名">
                <el-input v-model="form.username" minlength="2" maxlength="40" placeholder="你的创作者名称" autocomplete="nickname" />
              </el-form-item>
              <el-form-item label="邮箱">
                <el-input v-model="form.email" type="email" placeholder="name@example.com" autocomplete="username" />
              </el-form-item>
              <el-form-item label="密码">
                <el-input v-model="form.password" type="password" show-password placeholder="至少 8 位字符" :autocomplete="loginMode ? 'current-password' : 'new-password'" />
              </el-form-item>
              <label v-if="loginMode" class="remember-password">
                <input v-model="rememberAccount" type="checkbox" /> <span>在此浏览器记住账号</span>
              </label>
              <el-button
                class="auth-submit"
                native-type="submit"
                type="primary"
                size="large"
                :loading="loading"
                :disabled="!form.email || form.password.length < 8 || (!loginMode && !form.username)"
              >{{ loginMode ? '登录' : '创建账户' }}</el-button>
            </el-form>
            <p class="auth-register">
              {{ loginMode ? '还没有账户？' : '已经有账户？' }}
              <button type="button" class="auth-mode-switch" @click="loginMode = !loginMode">{{ loginMode ? '立即注册' : '返回登录' }}</button>
            </p>
            <div v-if="loginMode && accountList.length" class="recent-accounts" aria-label="历史账号">
              <span>常用本机账号</span>
              <div>
                <div v-for="account in accountList" :key="account.email" class="recent-account-row">
                  <button
                    type="button"
                    class="recent-account"
                    :aria-label="'选择 ' + account.username + '，' + account.email"
                    :aria-pressed="form.email === account.email"
                    :title="account.username + ' · ' + account.email"
                    @click="chooseAccount(account)"
                  >
                    <span class="recent-account-avatar" aria-hidden="true">{{ account.username.slice(0, 2) }}</span>
                    <strong>{{ account.username }}</strong>
                  </button>
                  <button
                    type="button"
                    class="remove-saved-account"
                    :aria-label="'移除 ' + account.username + ' 的本机记录'"
                    title="移除本机记录"
                    @click="removeSaved(account.email)"
                  >×</button>
                </div>
              </div>
            </div>
          </div>
          <p class="fineprint">继续即表示你同意合理使用 AI 音乐服务。</p>
        </div>
      </section>
    </div>
  </main>
</template>
