import type { TemplateInput } from '../types'

export const musicModels = [
  { id: 'suno-v6', name: 'V6', subtitle: '默认生成模型', description: '从歌曲描述或自填歌词开始，使用本站默认的 V6 模型创作。', recommended: true },
  { id: 'suno-v6-wild', name: 'V6 Wild', subtitle: 'V6 系列变体', description: '同一套创作工作流，另一个 V6 模型选项。可保留当前描述和风格直接切换。', recommended: false },
  { id: 'suno-v6-mini', name: 'V6 Mini', subtitle: 'V6 系列变体', description: '在熟悉的创作面板中使用 V6 Mini，继续调整歌曲描述、风格与歌词。', recommended: false },
] as const

export const templateStyles = ['Pop', 'Rock', 'HipHop', 'EDM', 'Lo-fi', '古风']
export const templateMoods = ['治愈', '忧郁', '浪漫', '热血', '轻松', '神秘', '夏日', '悲伤', '孤独', '怀旧', '梦幻', '宁静', '快乐']
export const styleLabels: Record<string, string> = { Pop: '流行', Rock: '摇滚', HipHop: '嘻哈', EDM: '电子', 'Lo-fi': 'Lo-fi', '古风': '古风' }

export function isMusicModel(value: unknown): value is string {
  return musicModels.some(model => model.id === value)
}

export function defaultCreationForm() {
  return { prompt: '', style: 'Pop', styleDescription: '', mood: '快乐', vocalType: 'AUTO', language: '中文', lyricsMode: 'AI', lyrics: '', songTitle: '', negativeTags: '', model: 'suno-v6', weirdness: 50, styleWeight: 50, duration: null as number | null, variety: null as number | null, sourceClipId: '', sourceAudioUrl: '', sourceTitle: '', audioWeight: 25, voiceId: '', soundType: '单次', soundBpm: 100, soundKey: '任意', soundLoop: false, instrumental: false, maxMode: false }
}

export function storedObject(raw: string | null): Record<string, unknown> | null {
  if (!raw) return null
  try {
    const value: unknown = JSON.parse(raw)
    return value && typeof value === 'object' && !Array.isArray(value) ? value as Record<string, unknown> : null
  } catch { return null }
}

export function restoreCreationDraft(raw: string | null) {
  const defaults = defaultCreationForm()
  const result: Record<string, unknown> = { ...defaults }
  const saved = storedObject(raw)
  if (saved) for (const [key, fallback] of Object.entries(defaults)) {
    const value = saved[key]
    if (fallback === null ? value === null || typeof value === 'number' && Number.isFinite(value) : typeof value === typeof fallback && (typeof value !== 'number' || Number.isFinite(value))) result[key] = value
  }
  if (!isMusicModel(result.model)) result.model = defaults.model
  return result as ReturnType<typeof defaultCreationForm>
}

export function hasCreationContent(raw: string | null) {
  if (!raw) return false
  if (!storedObject(raw)) return true
  const defaults = defaultCreationForm()
  const draft = restoreCreationDraft(raw)
  return (Object.keys(defaults) as Array<keyof typeof defaults>).some(key => draft[key] !== defaults[key])
}

export function normalizeTemplate(value: unknown): TemplateInput | null {
  if (!value || typeof value !== 'object' || Array.isArray(value)) return null
  const input = value as Record<string, unknown>
  const limits = { title: 80, prompt: 2000, style: 80, mood: 40 } as const
  const result: Record<string, string> = {}
  for (const [key, limit] of Object.entries(limits)) {
    if (typeof input[key] !== 'string') return null
    const text = (input[key] as string).trim()
    if (!text || text.length > limit) return null
    result[key] = text
  }
  const model = input.model === undefined ? 'suno-v6' : input.model
  if (!isMusicModel(model)) return null
  return { title: result.title!, prompt: result.prompt!, style: result.style!, mood: result.mood!, model }
}

export function templateFieldErrors(value: TemplateInput): Partial<Record<keyof TemplateInput, string>> {
  const errors: Partial<Record<keyof TemplateInput, string>> = {}
  const fields = [ ['title', '模板标题', 80], ['prompt', '灵感描述', 2000], ['style', '音乐风格', 80], ['mood', '情绪', 40] ] as const
  for (const [key, label, max] of fields) {
    if (!value[key].trim()) errors[key] = `请填写${label}`
    else if (value[key].length > max) errors[key] = `${label}不能超过 ${max} 个字符`
  }
  if (!isMusicModel(value.model)) errors.model = '请选择有效的生成模型'
  return errors
}

export type CreationTransfer = { kind: 'model'; model: string } | { kind: 'template'; template: TemplateInput }

export function parseCreationTransfer(raw: string | null): CreationTransfer | null {
  const value = storedObject(raw)
  if (!value) return null
  if (value.kind === 'model') return isMusicModel(value.model) ? { kind: 'model', model: value.model } : null
  const template = normalizeTemplate(value.kind === 'template' ? value.template : value)
  return template ? { kind: 'template', template } : null
}

export function applyCreationTransfer(draft: ReturnType<typeof defaultCreationForm>, transfer: CreationTransfer) {
  if (transfer.kind === 'model') return { ...draft, model: transfer.model }
  const { title, prompt, style, mood, model } = transfer.template
  return { ...defaultCreationForm(), songTitle: title, prompt, style, mood, model }
}
