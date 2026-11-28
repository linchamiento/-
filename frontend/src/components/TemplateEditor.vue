<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave } from 'vue-router'
import { ElMessage } from 'element-plus/es/components/message/index'; import { ElMessageBox } from 'element-plus/es/components/message-box/index'; import { type FormInstance, type FormRules } from 'element-plus'
import { api } from '../api'
import type { EntityId, InspirationTemplate, TemplateInput } from '../types'
import { musicModels, normalizeTemplate, styleLabels, templateFieldErrors, templateMoods, templateStyles } from '../data/creation-presets'

const props = defineProps<{ modelValue: boolean; initial?: Partial<TemplateInput>; templateId?: EntityId }>()
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; saved: [template: InspirationTemplate] }>()
const form = reactive<TemplateInput>({ title: '', prompt: '', style: 'Pop', mood: '快乐', model: 'suno-v6' })
const formRef = ref<FormInstance>()
const baseline = ref('')
const dirty = computed(() => props.modelValue && JSON.stringify(form) !== baseline.value)
const saving = ref(false)
const error = ref('')
let closeCheck: Promise<boolean> | undefined
const rules: FormRules<TemplateInput> = Object.fromEntries((['title', 'prompt', 'style', 'mood', 'model'] as const).map(field => [field, [{
  trigger: ['blur', 'change'],
  validator: (_rule: unknown, _value: unknown, callback: (error?: Error) => void) => {
    const message = templateFieldErrors(form)[field]
    callback(message ? new Error(message) : undefined)
  },
}]]))
watch(() => props.modelValue, value => {
  if (value) {
    Object.assign(form, { title: '', prompt: '', style: 'Pop', mood: '快乐', model: 'suno-v6' }, props.initial)
    baseline.value = JSON.stringify(form)
    error.value = ''
    void nextTick(() => formRef.value?.clearValidate())
  }
})
async function canClose() {
  if (saving.value) return false
  if (!dirty.value) return true
  if (!closeCheck) {
    closeCheck = ElMessageBox.confirm('模板还有未保存的修改。离开后这些修改将不会保留。', '放弃模板修改？', {
      confirmButtonText: '放弃修改', cancelButtonText: '继续编辑', type: 'warning', closeOnClickModal: false,
    }).then(() => true, () => false).finally(() => { closeCheck = undefined })
  }
  return closeCheck
}
async function requestClose() { if (await canClose()) emit('update:modelValue', false) }
onBeforeRouteLeave(() => !props.modelValue ? true : canClose())
function protectUnload(event: BeforeUnloadEvent) {
  if (dirty.value || saving.value) { event.preventDefault(); event.returnValue = '' }
}
watch(() => props.modelValue && (dirty.value || saving.value), protect => {
  if (protect) window.addEventListener('beforeunload', protectUnload)
  else window.removeEventListener('beforeunload', protectUnload)
})
onBeforeUnmount(() => window.removeEventListener('beforeunload', protectUnload))
async function save() {
  if (saving.value) return
  saving.value = true
  error.value = ''
  try {
    try { await formRef.value?.validate() } catch {
      saving.value = false
      const field = Object.keys(templateFieldErrors(form))[0]
      if (field) {
        formRef.value?.scrollToField(field)
        await nextTick()
        document.getElementById(`template-${field}`)?.focus()
      }
      return
    }
    const payload = normalizeTemplate(form)
    if (!payload) return
    const result = props.templateId != null ? await api.updateTemplate(props.templateId, payload) : await api.createTemplate(payload)
    baseline.value = JSON.stringify(form)
    ElMessage.success(props.templateId != null ? '模板已更新' : '已保存到我的模板')
    emit('saved', result)
    emit('update:modelValue', false)
  } catch { error.value = '保存失败，填写内容已保留，请稍后重试。' }
  finally { saving.value = false }
}
</script>

<template>
  <el-dialog :model-value="modelValue" :before-close="requestClose" :title="templateId != null ? '编辑个人模板' : '保存个人模板'" width="min(560px, calc(100vw - 32px))" class="template-editor-dialog" append-to-body :close-on-click-modal="false" :close-on-press-escape="!saving" :show-close="!saving" @keydown.ctrl.enter.prevent="save" @keydown.meta.enter.prevent="save">
    <p class="template-editor-note">仅自己可见，保存灵感描述与风格，随时开启下一次创作。</p>
    <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon role="alert" />
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" :disabled="saving" @submit.prevent="save">
      <el-form-item label="模板标题" for="template-title" prop="title" required><el-input id="template-title" v-model="form.title" maxlength="80" show-word-limit placeholder="给这次灵感起个名字" /></el-form-item>
      <el-form-item label="灵感描述" for="template-prompt" prop="prompt" required><el-input id="template-prompt" v-model="form.prompt" type="textarea" :rows="5" maxlength="2000" show-word-limit placeholder="描述音乐的主题、氛围、乐器或编曲想法…" /></el-form-item>
      <div class="template-editor-fields">
        <el-form-item label="音乐风格" for="template-style" prop="style" required><el-select id="template-style" v-model="form.style" filterable allow-create default-first-option aria-label="音乐风格"><el-option v-for="style in templateStyles" :key="style" :value="style" :label="styleLabels[style] || style" /></el-select></el-form-item>
        <el-form-item label="情绪" for="template-mood" prop="mood" required><el-select id="template-mood" v-model="form.mood" filterable allow-create default-first-option aria-label="情绪"><el-option v-for="mood in templateMoods" :key="mood" :value="mood" :label="mood" /></el-select></el-form-item>
      </div>
      <el-form-item label="生成模型" for="template-model" prop="model"><el-select id="template-model" v-model="form.model" aria-label="生成模型"><el-option v-for="model in musicModels" :key="model.id" :value="model.id" :label="model.name" /></el-select></el-form-item>
    </el-form>
    <template #footer><span class="template-editor-status" role="status">{{ saving ? '正在保存…' : dirty ? '有未保存的修改' : '仅自己可见' }}</span><el-button :disabled="saving" @click="requestClose">取消</el-button><el-button type="primary" :loading="saving" @click="save">保存模板</el-button></template>
  </el-dialog>
</template>
