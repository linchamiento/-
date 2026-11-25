<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'
import type { EntityId, InspirationTemplate, TemplateInput } from '../types'
import { musicModels, normalizeTemplate, styleLabels, templateMoods, templateStyles } from '../data/creation-presets'

const props = defineProps<{ modelValue: boolean; initial?: Partial<TemplateInput>; templateId?: EntityId }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; saved: [template: InspirationTemplate] }>()
const open = computed({ get: () => props.modelValue, set: value => { if (!saving.value) emit('update:modelValue', value) } })
const form = reactive<TemplateInput>({ title: '', prompt: '', style: 'Pop', mood: '快乐', model: 'suno-v6' })
const saving = ref(false)
const error = ref('')
watch(() => props.modelValue, value => {
  if (value) {
    Object.assign(form, { title: '', prompt: '', style: 'Pop', mood: '快乐', model: 'suno-v6' }, props.initial)
    error.value = ''
  }
})
async function save() {
  if (saving.value) return
  const payload = normalizeTemplate(form)
  if (!payload) { error.value = '请填写标题和描述，并检查风格、情绪及模型是否有效。'; return }
  saving.value = true
  error.value = ''
  try {
    const result = props.templateId != null ? await api.updateTemplate(props.templateId, payload) : await api.createTemplate(payload)
    ElMessage.success(props.templateId != null ? '模板已更新' : '已保存到我的模板')
    emit('saved', result)
    emit('update:modelValue', false)
  } catch { error.value = '保存失败，填写内容已保留，请稍后重试。' }
  finally { saving.value = false }
}
</script>

<template>
  <el-dialog v-model="open" :title="templateId != null ? '编辑个人模板' : '保存个人模板'" width="min(560px, calc(100vw - 32px))" class="template-editor-dialog" append-to-body :close-on-click-modal="false" :close-on-press-escape="!saving" :show-close="!saving">
    <p class="template-editor-note">仅自己可见，保存灵感描述与风格，随时开启下一次创作。</p>
    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon role="alert" />
    <el-form label-position="top" :disabled="saving" @submit.prevent="save">
      <el-form-item label="模板标题" for="template-title" required><el-input id="template-title" v-model="form.title" maxlength="80" show-word-limit placeholder="给这次灵感起个名字" /></el-form-item>
      <el-form-item label="灵感描述" for="template-prompt" required><el-input id="template-prompt" v-model="form.prompt" type="textarea" :rows="5" maxlength="2000" show-word-limit placeholder="描述音乐的主题、氛围、乐器或编曲想法…" /></el-form-item>
      <div class="template-editor-fields">
        <el-form-item label="音乐风格" for="template-style" required><el-select id="template-style" v-model="form.style" filterable allow-create default-first-option aria-label="音乐风格"><el-option v-for="style in templateStyles" :key="style" :value="style" :label="styleLabels[style] || style" /></el-select></el-form-item>
        <el-form-item label="情绪" for="template-mood" required><el-select id="template-mood" v-model="form.mood" filterable allow-create default-first-option aria-label="情绪"><el-option v-for="mood in templateMoods" :key="mood" :value="mood" :label="mood" /></el-select></el-form-item>
      </div>
      <el-form-item label="生成模型" for="template-model"><el-select id="template-model" v-model="form.model" aria-label="生成模型"><el-option v-for="model in musicModels" :key="model.id" :value="model.id" :label="model.name" /></el-select></el-form-item>
    </el-form>
    <template #footer><el-button :disabled="saving" @click="open = false">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存模板</el-button></template>
  </el-dialog>
</template>
