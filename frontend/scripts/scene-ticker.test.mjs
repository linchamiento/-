import assert from 'node:assert/strict'
import { createTicker } from '../src/glass/scene-ticker.ts'

class Target extends EventTarget {
  constructor(parent = null) { super(); this.parent = parent; this.ownerDocument = parent?.ownerDocument || parent; this.attrs = new Map() }
  contains(node) { for (let current = node; current; current = current.parent) if (current === this) return true; return false }
  getAttribute(name) { return this.attrs.get(name) ?? null }
}
const document = new Target()
document.ownerDocument = null
document.hidden = false
const view = new Target()
document.defaultView = view
view.document = document
let serial = 0
const frames = new Map(), intervals = new Map(), observers = []
view.requestAnimationFrame = callback => { frames.set(++serial, callback); return serial }
view.cancelAnimationFrame = id => frames.delete(id)
view.setInterval = callback => { intervals.set(++serial, callback); return serial }
view.clearInterval = id => intervals.delete(id)
globalThis.ResizeObserver = class { observe() {} unobserve() {} disconnect() {} }
globalThis.MutationObserver = class {
  constructor(callback) { this.callback = callback; observers.push(this) }
  observe(target, options) { this.options = options } disconnect() { this.disposed = true }
}
function flush() { const pending = [...frames.values()]; frames.clear(); for (const callback of pending) callback(100) }
function settle() { for (let i = 0; i < 4; i++) flush(); assert.equal(frames.size, 0) }
function scroll(target) { const event = new Event('scroll'); Object.defineProperty(event, 'target', { value: target }); view.dispatchEvent(event) }
const shell = new Target(document), composer = new Target(shell), library = new Target(shell), child = new Target(composer)
let composerReads = 0, libraryReads = 0
const order = []
const a = createTicker(() => { composerReads++; order.push('read-a'); return { active: false, write: () => order.push('write-a') } }, { root: composer })
const b = createTicker(() => { libraryReads++; order.push('read-b'); return { active: false, write: () => order.push('write-b') } }, { root: library })
flush()
assert.deepEqual(order, ['read-a', 'read-b', 'write-a', 'write-b'])
settle()
const baseline = libraryReads
scroll(child); flush()
assert.equal(libraryReads, baseline, 'sibling scroll does not wake library')
assert.equal(frames.size, 0, 'idle scene settles after scoped scroll')
scroll(shell); flush()
assert.equal(libraryReads, baseline + 1, 'ancestor scroll updates both scenes')
scroll(document); flush()
assert.equal(libraryReads, baseline + 2, 'document scroll updates both scenes')
scroll(view); flush()
assert.equal(libraryReads, baseline + 3, 'window scroll updates both scenes')
const observer = observers[0]
assert.ok(Array.isArray(observer.options?.attributeFilter), 'mutation observer uses explicit attributeFilter')
assert.ok(!observer.options.attributeFilter.includes('style'), 'style attribute ticks are excluded')
assert.ok(!observer.options.attributeFilter.includes('data-value'), 'slider data-value ticks are excluded')
child.attrs.set('class', 'same')
observer.callback([{ type: 'attributes', target: child, attributeName: 'class', oldValue: 'same' }])
assert.equal(frames.size, 0, 'same-value attribute writes do not schedule work')
observer.callback([{ type: 'attributes', target: child, attributeName: 'class', oldValue: 'different' }])
assert.equal(frames.size, 1, 'real attribute changes update scene')
flush()
observer.callback([{ type: 'childList', target: composer }]); flush()
document.hidden = true; a.wake(); b.wake()
assert.equal(frames.size, 0, 'hidden pages do not render')
document.hidden = false; document.dispatchEvent(new Event('visibilitychange'))
assert.equal(frames.size, 1, 'visible page resumes in shared frame')
flush()
a.wake(); b.wake(); a.dispose(); b.dispose()
assert.equal(frames.size, 0); assert.equal(intervals.size, 0)
scroll(child); view.dispatchEvent(new Event('resize')); a.wake()
assert.equal(frames.size, 0, 'disposed ticker cannot restart')
assert.ok(observers.every(observer => observer.disposed))
console.log('scene ticker: scoped scroll, batched reads/writes, mutations, visibility and disposal passed')
