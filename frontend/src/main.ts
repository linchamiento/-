import {createApp} from 'vue';import {createPinia} from 'pinia';import ElementPlus from 'element-plus';import 'element-plus/dist/index.css';import '@glass-sdk/liquid-glass/styles.css';import './assets/main.css';import './assets/studio.css';import './assets/workbench.css';import './assets/studio-layout.css';import './assets/player-qq.css';import './assets/ui1.css';import './assets/studio-fixes.css';import './assets/monochrome-theme.css';import './assets/glass-theme.css';import './assets/liquid-glass-workbench.css';import './assets/cinematic-glass.css';import './assets/twilight-visual.css';import App from './App.vue';import router from './router';import { installGlass } from './glass/runtime'
import './assets/reference-workbench.css'
import './assets/auth-fixes.css'
import './assets/create-left-glass.css'
import './assets/discovery.css'
const app=createApp(App);installGlass(app);app.use(createPinia()).use(router).use(ElementPlus).mount('#app')
