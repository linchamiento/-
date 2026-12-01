<script setup lang="ts">
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api'
import type { SharedTrack } from '../types'

const route = useRoute()
const track = ref<SharedTrack | null>(null)
const loading = ref(true)
const error = ref('')
let requestId = 0

async function loadShared(token: string) {
  const id = ++requestId
  loading.value = true
  error.value = ''
  track.value = null
  try {
    const result = await api.sharedTrack(token)
    if (id === requestId) track.value = result
  } catch {
    if (id === requestId) error.value = '分享链接不存在或已过期'
  } finally {
    if (id === requestId) loading.value = false
  }
}

watch(() => route.params.token, token => {
  void loadShared(String(token || ''))
}, { immediate: true })
</script>

<template>
  <main class="share-page">
    <div v-if="loading" class="share-state">正在加载分享作品…</div>
    <div v-else-if="error" class="share-state"><strong>{{ error }}</strong><router-link to="/create">返回声序</router-link></div>
    <article v-else-if="track" class="share-card">
      <div class="share-cover"><img v-if="track.coverUrl" :src="track.coverUrl" alt="" /><span v-else>♪</span></div>
      <span class="eyebrow">SHARED TRACK</span>
      <h1>{{ track.title }}</h1>
      <p class="share-author">{{ track.username }} · {{ track.styleTags || 'AI 音乐作品' }}</p>
      <audio :src="track.audioUrl" controls preload="metadata" aria-label="试听分享作品"></audio>
      <p class="muted">此链接仅展示公开作品信息，有效期 7 天。</p>
      <router-link class="dark-button share-home" to="/create">进入声序</router-link>
    </article>
  </main>
</template>
