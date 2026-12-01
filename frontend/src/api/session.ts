import { ElMessage } from 'element-plus/es/components/message/index'
import router from '../router'
import { useAuthStore } from '../store/auth'
import { usePlayerStore } from '../store/player'

let lastUnauthorizedToastAt = 0

export function handleUnauthorized(requestUrl?: string) {
  const url = String(requestUrl || '')
  if (url.includes('/users/me') || url.includes('/auth/login') || url.includes('/auth/logout')) {
    return
  }
  const auth = useAuthStore()
  const hadSession = !!auth.user
  auth.user = null
  usePlayerStore().reset()

  const current = router.currentRoute.value
  if (current.path !== '/login' && !current.meta?.public) {
    const now = Date.now()
    if (hadSession && now - lastUnauthorizedToastAt > 3000) {
      lastUnauthorizedToastAt = now
      ElMessage.warning('登录状态已过期，请重新登录')
    }
    void router.replace({ path: '/login', query: { redirect: current.fullPath } })
  }
}
