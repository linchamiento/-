import assert from 'node:assert/strict'
import { applyCreationTransfer, defaultCreationForm, hasCreationContent, normalizeTemplate, parseCreationTransfer, restoreCreationDraft, templateFieldErrors } from '../src/data/creation-presets.ts'
import { inspirationQuery, readInspirationState } from '../src/data/inspiration-state.ts'

const saved = { ...defaultCreationForm(), prompt: 'Keep my draft', sourceAudioUrl: 'https://example.invalid/source.mp3', voiceId: 'private-voice', maxMode: true, lyrics: 'Private lyrics', instrumental: true, duration: 180 }
const restored = restoreCreationDraft(JSON.stringify({ ...saved, unknown: 'discard', styleWeight: 'bad type' }))
assert.equal(restored.prompt, saved.prompt)
assert.equal(restored.styleWeight, 50)
assert.equal('unknown' in restored, false)
for (const raw of ['{bad', 'null', '[]', '42']) assert.deepEqual(restoreCreationDraft(raw), defaultCreationForm())
assert.equal(hasCreationContent(null), false)
assert.equal(hasCreationContent(JSON.stringify(defaultCreationForm())), false)
assert.equal(hasCreationContent(JSON.stringify(saved)), true)
assert.equal(hasCreationContent('{bad'), true)

const template = { title: 'Coast', prompt: 'A bright summer song', style: 'Pop', mood: 'Happy', model: 'suno-v6-mini' }
const modelTransfer = parseCreationTransfer(JSON.stringify({ kind: 'model', model: 'suno-v6-wild', prompt: 'must not override' }))
assert.ok(modelTransfer)
assert.deepEqual(applyCreationTransfer(saved, modelTransfer), { ...saved, model: 'suno-v6-wild' })
const templateTransfer = parseCreationTransfer(JSON.stringify({ kind: 'template', template: { ...template, voiceId: 'not-allowed', maxMode: true } }))
assert.ok(templateTransfer)
const applied = applyCreationTransfer(saved, templateTransfer)
assert.deepEqual(applied, { ...defaultCreationForm(), songTitle: template.title, prompt: template.prompt, style: template.style, mood: template.mood, model: template.model })
assert.equal(saved.maxMode, true)
assert.equal(saved.sourceAudioUrl, 'https://example.invalid/source.mp3')
assert.equal(parseCreationTransfer('{bad'), null)
assert.equal(parseCreationTransfer(JSON.stringify({ kind: 'model', model: 'unknown' })), null)
assert.equal(parseCreationTransfer(JSON.stringify({ kind: 'template', template: { ...template, title: ' ' } })), null)
assert.equal(normalizeTemplate({ ...template, prompt: 'x'.repeat(2001) }), null)
assert.equal(normalizeTemplate({ ...template, title: 'x'.repeat(81) }), null)
assert.equal(normalizeTemplate({ ...template, mood: 'x'.repeat(41) }), null)
assert.deepEqual(normalizeTemplate({ ...template, title: '  Coast  ', userId: 'not-allowed' }), template)
assert.equal(normalizeTemplate({ title: 'Legacy', prompt: 'Idea', style: 'Pop', mood: 'Happy' }).model, 'suno-v6')
console.log('Creation draft preservation, safe template handoff, hidden-state reset and validation checks passed')

const filterState = { tab: 'mine', q: 'coastal & night', style: 'Dream Pop', mood: 'Calm', page: 3 }
assert.deepEqual(readInspirationState(inspirationQuery(filterState)), filterState)
assert.deepEqual(inspirationQuery({ tab: 'featured', q: '', style: '', mood: '', page: 1 }), {})
assert.equal(inspirationQuery({ ...filterState, tab: 'featured' }).page, undefined)
for (const page of ['0', '-2', '2.5', '1e4', 'Infinity', '9007199254740993', '1000001', ['2'], null]) {
  assert.equal(readInspirationState({ page }).page, 1)
}
assert.equal(readInspirationState({ page: '2' }).page, 2)
assert.equal(readInspirationState({ q: ['wrong'], style: {}, tab: 'invalid', mood: 22 }).tab, 'featured')
assert.equal(readInspirationState({ q: ['wrong'], style: {}, mood: 22 }).q, '')
assert.equal(readInspirationState({ q: 'x'.repeat(201), style: 's'.repeat(81), mood: 'm'.repeat(41) }).q.length, 200)
assert.equal(readInspirationState({ style: 's'.repeat(81) }).style.length, 80)
assert.equal(readInspirationState({ mood: 'm'.repeat(41) }).mood.length, 40)
assert.deepEqual(templateFieldErrors(template), {})
for (const field of ['title', 'prompt', 'style', 'mood']) {
  assert.deepEqual(Object.keys(templateFieldErrors({ ...template, [field]: '   ' })), [field])
}
assert.equal(Object.keys(templateFieldErrors({ ...template, title: 'x'.repeat(81) }))[0], 'title')
assert.equal(Object.keys(templateFieldErrors({ ...template, model: 'unknown' }))[0], 'model')
assert.deepEqual(templateFieldErrors({ ...template, title: '  Coast  ' }), {})
console.log('Inspiration URL round-trip, malformed filters, pagination bounds and field-specific validation checks passed')
