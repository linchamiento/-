import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath } from 'node:url'

// Keep the pinned SDK's renderer, replacing only its global event scheduler.
const glassTicker = {
  name: 'scoped-glass-ticker',
  enforce: 'pre' as const,
  resolveId(source: string, importer?: string) {
    if (importer?.replaceAll('\\', '/').includes('/@glass-sdk/liquid-glass/dist/') &&
      (source === './dom/ticker.js' || source === './ticker.js')) {
      return fileURLToPath(new URL('./src/glass/scene-ticker.ts', import.meta.url))
    }
  },
}

export default defineConfig({
  plugins: [glassTicker, vue()],
  optimizeDeps: { exclude: ['@glass-sdk/liquid-glass'] },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          const normalized = id.replaceAll('\\', '/')
          if (normalized.includes('/node_modules/')) {
            if (
              normalized.includes('/vue/') ||
              normalized.includes('/@vue/') ||
              normalized.includes('/vue-router/') ||
              normalized.includes('/pinia/') ||
              normalized.includes('/element-plus/') ||
              normalized.includes('/@element-plus/')
            ) {
              return 'vendor-framework'
            }
            if (normalized.includes('/@glass-sdk/liquid-glass/')) {
              return 'vendor-glass'
            }
            if (normalized.includes('/axios/')) {
              return 'vendor-axios'
            }
          }
        }
      }
    }
  },
  server: {
    port: 5180,
    proxy: {
      '/api': { target: 'http://localhost:8090', changeOrigin: true },
      '/uploads': { target: 'http://localhost:8090' }
    }
  }
})
