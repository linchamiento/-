import assert from 'node:assert/strict'
import { applyCreationTransfer, defaultCreationForm, hasCreationContent, normalizeTemplate, parseCreationTransfer, restoreCreationDraft } from '../src/data/creation-presets.ts'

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
