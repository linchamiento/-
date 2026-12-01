import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '../store/auth'

// Warm existing lazy loaders without running guards, page setup or API calls.
const warming = new Set<string>()
export function warmRoute(path: string) {
  if (warming.has(path) || (navigator as Navigator & { connection?: { saveData?: boolean } }).connection?.saveData) return
  const component = router.getRoutes().find(record => record.path === path)?.components?.default
  if (typeof component !== 'function') return
  warming.add(path)
  Promise.resolve((component as () => Promise<unknown>)()).catch(() => { warming.delete(path) })
}

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', component: () => import('../views/AuthView.vue'), meta: { public: true } },
    { path: '/share/:token', component: () => import('../views/ShareView.vue'), meta: { public: true } },
    { path: '/glass-lab', component: () => import('../views/GlassLabView.vue'), meta: { public: true, devOnly: true } },
    { path: '/', redirect: '/create' },
    { path: '/create', component: () => import('../views/CreateView.vue') },
    { path: '/library', component: () => import('../views/LibraryView.vue') },
    { path: '/models', component: () => import('../views/ModelsView.vue') },
    { path: '/inspiration', component: () => import('../views/InspirationView.vue') },
    { path: '/profile', component: () => import('../views/ProfileView.vue') },
    { path: '/admin-test', name: 'admin-test', component: () => import('../views/AdminTestView.vue'), meta: { requiresAdmin: true } },
    { path: '/:pathMatch(.*)*', redirect: '/create' }
  ]
})

router.beforeEach(async to => {
  if (to.meta.devOnly && !import.meta.env.DEV) return '/create'
  const auth = useAuthStore()
  if (!auth.ready) await auth.restore()
  if (!to.meta.public && !auth.user) return { path: '/login', query: { redirect: to.fullPath } }
  if (to.meta.requiresAdmin && auth.user?.role !== 'ADMIN') return '/create'
  if (to.path === '/login' && auth.user) return '/create'
})

export default router
