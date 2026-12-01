<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { api } from '../api'
import type { Track } from '../types'
import TrackCard from '../components/TrackCard.vue'
import { usePlayerStore } from '../store/player'
import { Search } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus/es/components/message/index'
import { ElMessageBox } from 'element-plus/es/components/message-box/index'

const route = useRoute()
const player = usePlayerStore()
const items = ref<Track[]>([])
const q = ref(typeof route.query.q === 'string' ? route.query.q : '')
const page = ref(1)
const total = ref(0)
const detail = ref<Track | null>(null)
const loading = ref(false)
const failed = ref(false)
let debounce: number | undefined
let requestId = 0
let alive = true

async function load() {
  clearTimeout(debounce)
  const id = ++requestId
  loading.value = true
  failed.value = false
  try {
    const result = await api.library(q.value, page.value)
    if (alive && id === requestId) {
      items.value = result.items
      total.value = result.total
    }
  } catch {
    if (alive && id === requestId) failed.value = true
  } finally {
    if (alive && id === requestId) loading.value = false
  }
}

watch(() => route.query.q, next => {
  const normalized = typeof next === 'string' ? next : ''
  if (normalized !== q.value) {
    q.value = normalized
  }
})

watch(q, () => {
  ++requestId
  clearTimeout(debounce)
  loading.value = true
  failed.value = false
  debounce = window.setTimeout(() => {
    page.value = 1
    void load()
  }, 300)
})

async function remove(track: Track) {
  try {
    await ElMessageBox.confirm(`确定删除《${track.title}》吗？`, '删除作品', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  try {
    await api.deleteTrack(track.id)
    player.removeFromQueue(track.id)
    if (detail.value?.id === track.id) detail.value = null
    ElMessage.success('作品已删除')
    await load()
  } catch {
    // http interceptor displays error
  }
}

onMounted(load)
onBeforeUnmount(() => {
  alive = false
  ++requestId
  clearTimeout(debounce)
})
</script>

<template>
  <div class="page library-page">
    <header class="page-title inline">
      <div><span class="eyebrow">YOUR ARCHIVE</span><h1>我的音乐库</h1><p>收藏每一次灵感落地的声音。</p></div>
      <el-input v-model="q" class="search" placeholder="搜索作品标题" clearable><template #prefix><el-icon><Search /></el-icon></template></el-input>
    </header>
    <el-alert v-if="failed" title="作品加载失败，请重试" type="error" :closable="false" show-icon><el-button @click="load">重试</el-button></el-alert>
    <div v-loading="loading" class="track-grid library-grid" data-lg-scene="library">
      <TrackCard v-for="t in items" :key="t.id" :track="t" @details="detail = $event" @remove="remove" />
      <div v-if="!loading && !failed && !items.length" class="empty-library">
        <span>♪</span>
        <h3>{{ q ? '没有找到相关作品' : '音乐库还是空的' }}</h3>
        <p>{{ q ? '换一个标题试试。' : '完成第一次创作后，作品会出现在这里。' }}</p>
        <router-link v-if="!q" to="/create">开始创作</router-link>
      </div>
    </div>
    <el-pagination v-if="total > 12" v-model:current-page="page" layout="prev, pager, next" :page-size="12" :total="total" @change="load" />
    <el-drawer :model-value="detail !== null" size="min(460px, 92vw)" title="作品详情" @update:model-value="(v: boolean) => { if (!v) detail = null }">
      <template v-if="detail">
        <div class="detail-cover"><img v-if="detail.coverUrl" :src="detail.coverUrl" :alt="`${detail.title} 封面`" /><span v-else>♪</span></div>
        <h2>{{ detail.title }}</h2>
        <p class="tags">{{ detail.styleTags || '暂无风格信息' }}</p>
        <dl>
          <div><dt>模型</dt><dd>{{ detail.modelVersion || '—' }}</dd></div>
          <div><dt>时长</dt><dd>{{ detail.duration ? `${Math.round(detail.duration)} 秒` : '—' }}</dd></div>
          <div><dt>创建时间</dt><dd>{{ new Date(detail.createdAt).toLocaleString() }}</dd></div>
        </dl>
        <h3>歌词</h3>
        <pre>{{ detail.lyrics || '这首作品没有歌词。' }}</pre>
      </template>
    </el-drawer>
  </div>
</template>
