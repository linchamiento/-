<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Check, Headset, MagicStick } from '@element-plus/icons-vue'
import { musicModels, restoreCreationDraft, storedObject } from '../data/creation-presets'
import { openCreation } from '../utils/open-creation'

const router = useRouter()
const detail = ref<typeof musicModels[number] | null>(null)
function setDetailOpen(value: boolean) { if (!value) detail.value = null }
const draftModel = ref('')
function refreshDraftModel() {
  try { const raw = localStorage.getItem('shengxu-draft'); draftModel.value = storedObject(raw) ? restoreCreationDraft(raw).model : '' }
  catch { draftModel.value = '' }
}
onMounted(() => { refreshDraftModel(); window.addEventListener('storage', refreshDraftModel); window.addEventListener('focus', refreshDraftModel) })
onBeforeUnmount(() => { window.removeEventListener('storage', refreshDraftModel); window.removeEventListener('focus', refreshDraftModel) })
</script>

<template>
  <div class="page discovery-page models-page">
    <header class="discovery-heading"><div><span class="eyebrow">FIND YOUR SOUND</span><h1>模型广场</h1><p>选择一个音乐模型，把脑海里的声音变成作品。</p></div><span class="discovery-count">3 个生成模型</span></header>
    <div class="model-grid">
      <article v-for="(model, index) in musicModels" :key="model.id" class="discovery-card model-card" :class="{ 'model-recommended': model.recommended }">
        <div class="model-card-top"><span class="model-number">0{{ index + 1 }}</span><span class="discovery-badge" :class="{ 'model-draft-badge': draftModel === model.id }">{{ draftModel === model.id ? '草稿已选' : model.recommended ? '默认推荐' : 'V6 系列' }}</span></div>
        <div class="model-art" aria-hidden="true"><span v-for="bar in 11" :key="bar" :style="{ '--bar': `${18 + ((bar * 17 + index * 13) % 57)}%` }"></span></div>
        <p class="model-family">SUNO MUSIC MODEL</p><h2>{{ model.name }}</h2><p class="model-subtitle">{{ model.subtitle }}</p><p class="model-description">{{ model.description }}</p>
        <div class="discovery-tags"><span>描述创作</span><span>自填歌词</span></div>
        <div class="discovery-card-actions"><el-button @click="detail = model">模型说明</el-button><el-button type="primary" @click="openCreation(router, { kind: 'model', model: model.id })">{{ draftModel === model.id ? '继续创作' : '使用此模型' }}<el-icon><ArrowRight /></el-icon></el-button></div>
      </article>
    </div>
    <section class="discovery-card model-compare" aria-labelledby="model-compare-title"><div class="discovery-section-heading"><el-icon><Headset /></el-icon><div><h2 id="model-compare-title">熟悉的创作方式，自由选择模型</h2><p>三个模型都通过本站现有工作台创作，切换模型不会清空草稿。</p></div></div>
      <div class="model-comparison"><div class="model-comparison-row model-comparison-head"><span>模型</span><span>描述创作</span><span>自填歌词</span><span>默认选择</span></div><div v-for="model in musicModels" :key="model.id" class="model-comparison-row"><strong>{{ model.name }}</strong><span aria-label="支持"><Check /></span><span aria-label="支持"><Check /></span><span>{{ model.recommended ? '推荐' : '可选变体' }}</span></div></div>
      <p class="discovery-footnote">模型名称与支持范围以本站接入配置为准。选择模型只准备创作，点击生成后才会按工作台显示的积分规则提交任务。</p>
    </section>
    <section class="discovery-tip"><el-icon><MagicStick /></el-icon><p>还没想好写什么？从灵感模板开始。</p><router-link to="/inspiration">寻找灵感<ArrowRight /></router-link></section>
    <el-dialog :model-value="detail !== null" title="模型说明" width="min(520px, calc(100vw - 32px))" class="discovery-detail-dialog" append-to-body @update:model-value="setDetailOpen">
      <template v-if="detail"><span class="discovery-badge">{{ detail.subtitle }}</span><h2>{{ detail.name }}</h2><p>{{ detail.description }}</p><dl class="discovery-details"><div><dt>模型标识</dt><dd>{{ detail.id }}</dd></div><div><dt>使用方式</dt><dd>歌曲描述 / 自填歌词</dd></div><div><dt>创作入口</dt><dd>本站音乐创作工作台</dd></div></dl><p class="discovery-footnote">本站暂未提供变体间的速度或音质测评，具体生成效果以实际返回为准。</p></template>
      <template #footer><el-button @click="detail = null">关闭</el-button><el-button v-if="detail" type="primary" @click="openCreation(router, { kind: 'model', model: detail.id })">使用此模型</el-button></template>
    </el-dialog>
  </div>
</template>
