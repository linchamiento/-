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
export default defineConfig({plugins:[glassTicker,vue()],optimizeDeps:{exclude:['@glass-sdk/liquid-glass']},server:{port:5180,proxy:{'/api':{target:'http://localhost:8090',changeOrigin:true},'/uploads':{target:'http://localhost:8090'}}}})
