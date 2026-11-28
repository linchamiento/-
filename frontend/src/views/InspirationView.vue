<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus/es/components/message/index'; import { ElMessageBox } from 'element-plus/es/components/message-box/index'
import { ArrowRight, CollectionTag, DocumentCopy, Edit, Lock, MagicStick, Plus, Search } from '@element-plus/icons-vue'
import { api } from '../api'
import type { EntityId, InspirationTemplate, TemplateInput } from '../types'
import TemplateEditor from '../components/TemplateEditor.vue'
import { normalizeTemplate, styleLabels, templateMoods, templateStyles } from '../data/creation-presets'
import { openCreation } from '../utils/open-creation'
import { inspirationQuery, readInspirationState, type InspirationState } from '../data/inspiration-state'

const router = useRouter()
const route = useRoute()
const state = computed(() => readInspirationState(route.query))
function updateState(patch: Partial<InspirationState>, history = false) {
  const query = { ...route.query }
  for (const key of ['tab', 'q', 'style', 'mood', 'page']) delete query[key]
  Object.assign(query, inspirationQuery({ ...state.value, ...patch }))
  return history ? router.push({ query }) : router.replace({ query })
}
const tab = computed({ get: () => state.value.tab, set: value => { void updateState({ tab: value, page: 1 }, true) } })
const q = computed({ get: () => state.value.q, set: value => { void updateState({ q: value, page: 1 }) } })
const style = computed({ get: () => state.value.style, set: value => { void updateState({ style: value || '', page: 1 }) } })
const mood = computed({ get: () => state.value.mood, set: value => { void updateState({ mood: value || '', page: 1 }) } })
const page = computed({ get: () => state.value.page, set: value => { void updateState({ page: value }, true) } })
const featured = ref<InspirationTemplate[]>([]); const mine = ref<InspirationTemplate[]>([]); const total = ref(0)
const loading = ref(false); const failed = ref(false); const deleting = ref<EntityId | null>(null)
const detail = ref<InspirationTemplate | null>(null)
function setDetailOpen(value: boolean) { if (!value) detail.value = null }
async function selectTab(value: 'featured' | 'mine') { await updateState({ tab: value, page: 1 }, true); await nextTick(); document.getElementById(value === 'featured' ? 'featured-tab' : 'mine-tab')?.focus() }
const editorOpen = ref(false); const editorInitial = ref<Partial<TemplateInput>>({}); const editorId = ref<EntityId>()
let requestId = 0; let debounce: number | undefined; let alive = true
const knownStyles = ref<string[]>([]); const knownMoods = ref<string[]>([])
const filteredFeatured = computed(() => {
  const query = q.value.trim().toLocaleLowerCase()
  return featured.value.filter(item => (!query || `${item.title} ${item.prompt}`.toLocaleLowerCase().includes(query)) && (!style.value || item.style === style.value) && (!mood.value || item.mood === mood.value))
})
const items = computed(() => tab.value === 'featured' ? filteredFeatured.value : mine.value)
const hasFilter = computed(() => !!(q.value.trim() || style.value || mood.value))
const styleOptions = computed(() => [...new Set([...templateStyles, ...knownStyles.value, style.value].filter(Boolean))])
const moodOptions = computed(() => [...new Set([...templateMoods, ...knownMoods.value, mood.value].filter(Boolean))])
async function load() {
  window.clearTimeout(debounce)
  const id = ++requestId
  const source = tab.value
  loading.value = true; failed.value = false
  try {
    if (source === 'featured') {
      if (!featured.value.length) {
        const result = await api.templates()
        if (alive && id === requestId) featured.value = result.map(item => normalizeTemplate(item)).filter((item): item is TemplateInput => item !== null)
      }
    } else {
      const result = await api.personalTemplates({ q: q.value.trim(), style: style.value, mood: mood.value, page: page.value, pageSize: 12 })
      if (alive && id === requestId) {
        mine.value = result.items; total.value = Number(result.total)
        knownStyles.value = [...new Set([...knownStyles.value, ...result.items.map(item => item.style)])]
        knownMoods.value = [...new Set([...knownMoods.value, ...result.items.map(item => item.mood)])]
        if (!result.items.length && page.value > 1 && total.value <= (page.value - 1) * 12) { await updateState({ page: Math.max(1, Math.ceil(total.value / 12)) }); return }
      }
    }
  } catch { if (alive && id === requestId) failed.value = true }
  finally { if (alive && id === requestId) loading.value = false }
}
function resetFilters() { void updateState({ q: '', style: '', mood: '', page: 1 }) }
function editTemplate(item?: InspirationTemplate, edit = false) {
  editorId.value = edit ? item?.id : undefined
  editorInitial.value = item ? { title: item.title, prompt: item.prompt, style: item.style, mood: item.mood, model: item.model } : {}
  editorOpen.value = true
}
async function saved() {
  detail.value = null
  if (editorId.value != null) { await load(); return }
  const unchanged = tab.value === 'mine' && !hasFilter.value && page.value === 1
  await updateState({ tab: 'mine', q: '', style: '', mood: '', page: 1 })
  if (unchanged) await load()
}
async function remove(item: InspirationTemplate) {
  if (item.id == null || deleting.value !== null) return
  try { await ElMessageBox.confirm(`删除“${item.title}”后无法恢复，是否继续？`, '删除个人模板', { confirmButtonText: '删除模板', cancelButtonText: '取消', type: 'warning' }) } catch { return }
  deleting.value = item.id
  try { await api.deleteTemplate(item.id); if (detail.value?.id === item.id) detail.value = null; ElMessage.success('模板已删除'); await load() } catch { /* The HTTP client displays the error; keep the template available for retry. */ }
  finally { deleting.value = null }
}
async function copy(item: InspirationTemplate) {
  try { await navigator.clipboard.writeText(item.prompt); ElMessage.success('灵感描述已复制') }
  catch { detail.value = item; ElMessage.info('无法访问剪贴板，可在详情中选择描述并手动复制') }
}
watch(state, (value, previous) => {
  window.clearTimeout(debounce); ++requestId
  const typing = previous && value.tab === 'mine' && previous.tab === value.tab && value.q !== previous.q
  if (typing) { loading.value = true; failed.value = false; debounce = window.setTimeout(() => void load(), 260) }
  else void load()
}, { immediate: true })
onBeforeUnmount(() => { alive = false; ++requestId; window.clearTimeout(debounce) })
</script>

<template>
  <div class="page discovery-page inspiration-page">
    <header class="discovery-heading"><div><span class="eyebrow">A PLACE FOR YOUR IDEAS</span><h1>灵感模板库</h1><p>收藏一个念头，让下一首歌有迹可循。</p></div><el-button type="primary" class="new-template-button" @click="editTemplate()"><el-icon><Plus /></el-icon>新建模板</el-button></header>
    <section class="discovery-card inspiration-toolbar" aria-label="模板筛选">
      <div class="inspiration-toolbar-top"><div class="inspiration-tabs" role="tablist" aria-label="模板来源"><button id="featured-tab" type="button" role="tab" :aria-selected="tab === 'featured'" :tabindex="tab === 'featured' ? 0 : -1" :class="{active:tab === 'featured'}" aria-controls="template-results" @click="tab = 'featured'" @keydown.right.prevent="selectTab('mine')" @keydown.left.prevent="selectTab('mine')">内置精选</button><button id="mine-tab" type="button" role="tab" :aria-selected="tab === 'mine'" :tabindex="tab === 'mine' ? 0 : -1" :class="{active:tab === 'mine'}" aria-controls="template-results" @click="tab = 'mine'" @keydown.left.prevent="selectTab('featured')" @keydown.right.prevent="selectTab('featured')">我的模板</button></div><span class="template-privacy-note"><el-icon><Lock /></el-icon>个人模板仅自己可见</span></div>
      <div class="inspiration-filters"><el-input v-model="q" maxlength="200" clearable placeholder="搜索模板标题或灵感描述" aria-label="搜索模板"><template #prefix><el-icon><Search /></el-icon></template></el-input><el-select v-model="style" clearable filterable allow-create default-first-option placeholder="全部风格" aria-label="筛选风格"><el-option v-for="value in styleOptions" :key="value" :value="value" :label="styleLabels[value] || value" /></el-select><el-select v-model="mood" clearable filterable allow-create default-first-option placeholder="全部情绪" aria-label="筛选情绪"><el-option v-for="value in moodOptions" :key="value" :value="value" :label="value" /></el-select></div>
      <div v-if="hasFilter" class="active-template-filters" aria-label="已选筛选条件"><span>已筛选</span><el-tag v-if="q.trim()" closable @close="q = ''">关键词：{{ q.trim() }}</el-tag><el-tag v-if="style" closable @close="style = ''">{{ styleLabels[style] || style }}</el-tag><el-tag v-if="mood" closable @close="mood = ''">{{ mood }}</el-tag><button type="button" data-lg-manual @click="resetFilters">清除全部</button></div>
    </section>
    <div class="template-results-heading"><span>{{ tab === 'featured' ? '为下一次创作，留一点灵感' : '你的灵感，随时继续' }}</span><span role="status" aria-live="polite">{{ loading ? '正在加载…' : failed ? '加载失败' : `${tab === 'featured' ? items.length : total} 个模板` }}</span></div>
    <section id="template-results" role="tabpanel" :aria-labelledby="tab === 'featured' ? 'featured-tab' : 'mine-tab'" :aria-busy="loading">
      <div v-if="loading" class="template-grid"><div v-for="n in 6" :key="n" class="discovery-card template-skeleton" aria-hidden="true"><span></span><span></span><span></span></div></div>
      <div v-else-if="failed" class="discovery-card discovery-empty" role="alert"><el-icon><CollectionTag /></el-icon><h2>暂时无法加载模板</h2><p>你的内容没有丢失，请稍后再试。</p><el-button @click="load">重新加载</el-button></div>
      <div v-else-if="!items.length" class="discovery-card discovery-empty"><el-icon><MagicStick /></el-icon><h2>{{ hasFilter ? '没有找到匹配的灵感' : '留住你的第一个灵感' }}</h2><p>{{ hasFilter ? '试试其他关键词，或清除筛选条件。' : '新建一个模板，或从内置精选中挑选喜欢的想法。' }}</p><el-button v-if="hasFilter" @click="resetFilters">清除筛选</el-button><template v-else><el-button @click="tab = 'featured'">浏览精选</el-button><el-button type="primary" @click="editTemplate()">新建模板</el-button></template></div>
      <div v-else class="template-grid"><article v-for="(item, index) in items" :key="item.id ?? item.title" class="discovery-card template-card"><div class="template-card-top"><span class="template-glyph" aria-hidden="true"><MagicStick v-if="tab === 'featured'"/><Edit v-else /></span><span class="template-card-number">{{ tab === 'featured' ? `灵感 0${index + 1}` : '私有模板' }}</span></div><div class="discovery-tags"><span>{{ styleLabels[item.style] || item.style }}</span><span>{{ item.mood }}</span></div><h2><button class="template-title-button" type="button" data-lg-manual @click="detail = item">{{ item.title }}</button></h2><p class="template-excerpt">{{ item.prompt }}</p><div class="template-meta"><span>{{ item.model.replace('suno-', '').toUpperCase() }}</span><span>{{ item.updatedAt ? '更新于 ' + new Date(item.updatedAt).toLocaleDateString() : '声序精选' }}</span></div><div class="discovery-card-actions"><el-button @click="detail = item">查看详情</el-button><el-button type="primary" @click="openCreation(router, {kind:'template',template:item})">使用模板<el-icon><ArrowRight /></el-icon></el-button></div></article></div>
    </section>
    <el-pagination v-if="tab === 'mine' && total > 12 && !failed" v-model:current-page="page" :disabled="loading" :page-size="12" :total="total" layout="prev, pager, next" class="template-pagination" />
    <el-dialog :model-value="detail !== null" title="灵感详情" width="min(600px, calc(100vw - 32px))" class="discovery-detail-dialog" append-to-body @update:model-value="setDetailOpen"><template v-if="detail"><div class="discovery-tags"><span>{{ styleLabels[detail.style] || detail.style }}</span><span>{{ detail.mood }}</span><span>{{ detail.model.replace('suno-', '').toUpperCase() }}</span></div><h2>{{ detail.title }}</h2><p class="template-full-prompt">{{ detail.prompt }}</p><div class="template-detail-tools"><el-button @click="copy(detail)"><el-icon><DocumentCopy /></el-icon>复制描述</el-button><el-button @click="editTemplate(detail)">{{ detail.id == null ? '存为我的模板' : '另存一份' }}</el-button><template v-if="detail.id != null"><el-button @click="editTemplate(detail, true)">编辑模板</el-button><el-button :loading="deleting === detail.id" @click="remove(detail)">删除模板</el-button></template></div></template><template #footer><el-button @click="detail = null">关闭</el-button><el-button v-if="detail" type="primary" @click="openCreation(router, {kind:'template',template:detail})">使用模板</el-button></template></el-dialog>
    <TemplateEditor v-model="editorOpen" :initial="editorInitial" :template-id="editorId" @saved="saved" />
  </div>
</template>
