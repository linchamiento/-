import type { App } from 'vue'
import { createGlassScene, attachSelectionLens, resolveMotion, type GlassSceneController, type SurfaceOptions } from '@glass-sdk/liquid-glass/dom'
import { glassPolicy, nextEnabledIndex } from './policy'

type Entry = { signature: string; remove: () => void }
type Scene = { controller: GlassSceneController; refresh: () => void; dispose: () => void }
const scenes = new Map<HTMLElement, Scene>()
const tabsSelector = '.workbench-nav,.studio-mode-toggle,.studio-mobile-tabs,.library-tabs,.category-tabs,.cost-tabs,.style-picker-categories,.style-picker-groups,.glass-lab-tabs'
const toolbarSelector = '.composer-actions,.qq-controls,.qq-actions,.now-playing-controls,.now-playing-actions'
const sceneSelector = '[data-lg-scene],.unified-shell.ui-glass,.auth-page,.share-page,.admin-page,.el-dialog,.el-message-box,.el-drawer,.el-select-dropdown,.el-dropdown-menu,.el-popper[role="tooltip"],.player-drawer,.now-playing-panel,.lyrics-tool-popover'
const controlsSelector = 'button,a[href],.el-select__wrapper,.lg-control-lens,[data-lg-surface]'

function owns(root: HTMLElement, el: HTMLElement) { return el.closest(sceneSelector) === root }
function visible(el: HTMLElement) { return el.isConnected && el.getClientRects().length > 0 }
function classes(el: HTMLElement, ...names: string[]) { for (const name of names) if (!el.classList.contains(name)) el.classList.add(name) }
function attribute(el: HTMLElement, name: string, value: string) { if (el.getAttribute(name) !== value) el.setAttribute(name, value) }

export function sceneFor(element: HTMLElement) {
  const root = element.closest<HTMLElement>(sceneSelector)
  return root ? scenes.get(root)?.controller : undefined
}

function createScene(root: HTMLElement, invalidate: () => void): Scene {
  root.classList.add('lg-scene', 'glass-host')
  root.dataset.lgState = 'loading'
  const background = document.createElement('div')
  background.className = 'lg-content glass-scene-content'
  background.setAttribute('aria-hidden', 'true')
  root.prepend(background)
  let destroyed = false
  const entries = new Map<HTMLElement, Entry>()
  const groups = new Map<HTMLElement, { indicator: HTMLElement; cleanup: () => void }>()
  const foregrounds = new Map<HTMLElement, () => void>()
  const edges = new Map<HTMLElement, () => void>()
  const toolbarKeys = new Map<HTMLElement, () => void>()
  // The creation column can contain a long advanced form. Offscreen controls
  // need no optical filter branches; prewarm them before they enter the viewport.
  const opticalRange = new Map<HTMLElement, boolean>()
  let viewport: IntersectionObserver | undefined
  let viewportRoot: HTMLElement | null | undefined
  const onIntersections = (records: IntersectionObserverEntry[]) => {
    let changed = false
    for (const record of records) {
      const el = record.target as HTMLElement
      if (opticalRange.get(el) !== record.isIntersecting) changed = true
      opticalRange.set(el, record.isIntersecting)
    }
    if (changed && !destroyed) invalidate()
  }
  const syncViewport = () => {
    if (!root.matches('.composer-column[data-lg-scroll]')) return
    // Phones scroll the document; desktop uses the bounded creation column.
    const nextRoot = root.scrollHeight > root.clientHeight + 1 ? root : null
    if (viewport && viewportRoot === nextRoot) return
    viewport?.disconnect(); viewportRoot = nextRoot
    viewport = new IntersectionObserver(onIntersections, { root: nextRoot, rootMargin: '96px 0px' })
    for (const el of opticalRange.keys()) viewport.observe(el)
  }
  const controller = createGlassScene(root, {
    maxSurfaces: glassPolicy.maxSurfaces,
    onDiagnostic(info) {
      if (destroyed) return
      attribute(root, 'data-lg-state', info.error ? 'fallback' : info.surfaces > 0 && info.maps === info.surfaces ? 'ready' : 'loading')
      attribute(root, 'data-lg-maps', `${info.maps}/${info.surfaces}`)
      entries.forEach((_, el) => { attribute(el, 'data-lg-optics', !info.error && info.maps === info.surfaces ? 'ready' : 'fallback') })
      if (info.error) root.dataset.lgError = info.error.message
      else delete root.dataset.lgError
    },
  })
  controller.setContent(background)
  const supported = globalThis.isSecureContext && 'gpu' in navigator && !matchMedia('(forced-colors: active)').matches
  if (!supported) root.dataset.lgState = 'fallback'

  function register(el: HTMLElement, options: SurfaceOptions, kind: string) {
    const signature = `${kind}:${options.radius}:${options.material}:${options.refraction}:${options.interactive}`
    const previous = entries.get(el)
    if (viewport && !opticalRange.has(el)) { opticalRange.set(el, false); viewport.observe(el) }
    if (viewport && !opticalRange.get(el)) {
      previous?.remove(); entries.delete(el)
      classes(el, 'lg-surface')
      attribute(el, 'data-lg-kind', kind)
      attribute(el, 'data-lg-optics', 'fallback')
      return
    }
    if (previous?.signature === signature) return
    previous?.remove()
    entries.delete(el)
    classes(el, 'lg-surface')
    el.dataset.lgKind = kind
    el.dataset.lgOptics = 'fallback'
    if (!supported || entries.size >= glassPolicy.maxSurfaces - 1) return
    const remove = controller.addSurface(el, { ...glassPolicy, ...options })
    entries.set(el, { signature, remove })
  }

  function refresh() {
    if (destroyed) return
    syncViewport()
    for (const el of opticalRange.keys()) if (!root.contains(el)) { viewport?.unobserve(el); opticalRange.delete(el) }
    // Read geometry once before applying classes or registering optical surfaces.
    const controls = [...root.querySelectorAll<HTMLElement>(controlsSelector)]
    const lists = [...root.querySelectorAll<HTMLElement>(tabsSelector)]
    const toolbars = [...root.querySelectorAll<HTMLElement>(toolbarSelector)]
    const foregroundElements = [...root.querySelectorAll<HTMLElement>('[data-lg-foreground]')]
    const scrollElements = [root, ...root.querySelectorAll<HTMLElement>('[data-lg-scroll]')]
    const candidates = new Set([root, ...controls, ...lists, ...toolbars, ...foregroundElements,
      ...scrollElements, ...entries.keys(), ...groups.keys(), ...foregrounds.keys(), ...edges.keys(), ...toolbarKeys.keys()])
    const eligible = new Set([...candidates].filter(el => owns(root, el) && visible(el)))
    const itemBounds = new Map<HTMLElement, { left: number; top: number; width: number; height: number }>()
    for (const list of lists) if (eligible.has(list)) {
      for (const item of list.querySelectorAll<HTMLElement>('button,a')) if (item.parentElement === list) {
        itemBounds.set(item, { left: item.offsetLeft, top: item.offsetTop, width: item.offsetWidth, height: item.offsetHeight })
      }
    }
    for (const [el, entry] of entries) if (!eligible.has(el)) { entry.remove(); delete el.dataset.lgOptics; entries.delete(el) }
    for (const [el, group] of groups) if (!eligible.has(el)) { group.cleanup(); group.indicator.remove(); groups.delete(el) }
    for (const [el, remove] of foregrounds) if (!eligible.has(el)) { remove(); foregrounds.delete(el) }
    for (const [el, remove] of edges) if (!eligible.has(el)) { remove(); edges.delete(el) }
    for (const [el, remove] of toolbarKeys) if (!eligible.has(el)) { remove(); toolbarKeys.delete(el) }

    if (root.matches('.el-dialog,.el-message-box,.el-drawer,.player-drawer,.now-playing-panel,.el-select-dropdown,.el-popper,.lyrics-tool-popover')) {
      register(root, { material: 'regular', radius: 28 }, 'panel')
    }
    for (const list of lists) {
      if (!eligible.has(list)) continue
      classes(list, 'lg-tabs-list')
      // Route navigation remains navigation; section selectors retain tab semantics.
      const navigation = list.matches('.workbench-nav')
      if (!navigation) attribute(list, 'role', 'tablist')
      const items = [...list.querySelectorAll<HTMLElement>('button,a')].filter(item => item.parentElement === list)
      if (!items.length) continue
      for (const item of items) {
        classes(item, 'lg-tab')
        const active = item.classList.contains('active')
        if (navigation) attribute(item, 'aria-current', active ? 'page' : 'false')
        else { attribute(item, 'role', 'tab'); attribute(item, 'aria-selected', String(active)); attribute(item, 'tabindex', active ? '0' : '-1') }
      }
      register(list, { radius: 'capsule', interactive: true }, 'tabs')
      if (!groups.has(list)) {
        const indicator = document.createElement('span')
        indicator.className = 'lg-tab-indicator'
        indicator.setAttribute('aria-hidden', 'true')
        list.prepend(indicator)
        // The official selection lens discovers role=tab. Route navigation uses a
        // measured indicator instead, preserving link/navigation accessibility.
        const dispose = !navigation && supported ? controller.addAnimator(attachSelectionLens(indicator, () => resolveMotion('full'))) : () => {}
        const keydown = (event: KeyboardEvent) => {
          if (navigation || !['ArrowLeft','ArrowRight','Home','End'].includes(event.key)) return
          const buttons = [...list.querySelectorAll<HTMLElement>('[role="tab"]')]
          const current = buttons.indexOf(document.activeElement as HTMLElement)
          const disabled = buttons.map(item => item.matches(':disabled,[aria-disabled="true"]'))
          const index = event.key === 'Home' ? disabled.indexOf(false) : event.key === 'End' ? disabled.lastIndexOf(false) : nextEnabledIndex(disabled, current, event.key === 'ArrowLeft' ? -1 : 1)
          if (index >= 0) { event.preventDefault(); buttons[index].focus(); buttons[index].click() }
        }
        list.addEventListener('keydown', keydown)
        groups.set(list, { indicator, cleanup: () => { dispose(); list.removeEventListener('keydown', keydown) } })
      }
      const indicator = groups.get(list)!.indicator
      if (navigation || !supported) {
        const item = items.find(item => item.classList.contains('active')) || items[0]
        const bounds = itemBounds.get(item)!
        for (const key of ['left', 'top', 'width', 'height'] as const) {
          const value = `${bounds[key]}px`
          if (indicator.style[key] !== value) indicator.style[key] = value
        }
      }
      register(indicator, { radius: 'capsule' }, 'indicator')
    }
    for (const toolbar of toolbars) {
      if (!eligible.has(toolbar)) continue
      classes(toolbar, 'lg-toolbar')
      attribute(toolbar, 'role', 'toolbar')
      if (!toolbar.hasAttribute('aria-label')) toolbar.setAttribute('aria-label', toolbar.matches('.composer-actions') ? '创作工具' : '播放工具')
      // Creation tools are separate buttons rather than one shared optical strip.
      if (!toolbar.matches('.composer-actions')) register(toolbar, { radius: 'capsule', interactive: true }, 'toolbar')
      if (!toolbarKeys.has(toolbar)) {
        const keys = (event: KeyboardEvent) => {
          if (!['ArrowLeft','ArrowRight','Home','End'].includes(event.key)) return
          if ((event.target as Element).matches('input')) return
          const buttons = [...toolbar.querySelectorAll<HTMLElement>('button,a')].filter(item=>!item.closest('.glass-menu'))
          const disabled = buttons.map(item=>item.matches(':disabled,[aria-disabled="true"]'))
          const current = buttons.indexOf(document.activeElement as HTMLElement)
          const index = event.key==='Home' ? disabled.indexOf(false) : event.key==='End' ? disabled.lastIndexOf(false) : nextEnabledIndex(disabled,current,event.key==='ArrowLeft'?-1:1)
          if (index>=0) { event.preventDefault(); buttons[index].focus() }
        }
        toolbar.addEventListener('keydown',keys)
        toolbarKeys.set(toolbar,()=>toolbar.removeEventListener('keydown',keys))
      }
    }
    for (const el of controls) {
      if (!eligible.has(el) || el.closest('[data-lg-manual]')) continue
      // Auth actions and account cards own their layout and contrast. The SDK's
      // compact capsule geometry would clip account names and email addresses.
      if (el.matches('.auth-submit,.auth-mode-switch,.recent-account,.remove-saved-account')) {
        el.classList.remove('lg-button', 'lg-surface')
        delete el.dataset.lgKind
        delete el.dataset.lgOptics
        delete el.dataset.lgContainer
        delete el.dataset.lgContainerRadius
        delete el.dataset.glassInteractive
        delete el.dataset.glassAppearance
        el.style.removeProperty('clip-path')
        el.style.removeProperty('border-radius')
        el.style.removeProperty('--lg-radius')
        continue
      }
      if (el.matches('.advanced-section-toggle,.voice-item-copy,.queue-title,.source-picker-card,.voice-choice-card,.upload-source-option,.queue-play,.clip-main,.workbench-brand,.el-input-number__increase,.el-input-number__decrease,.el-input__clear,.el-input__password')) {
        classes(el, 'glass-content-action'); continue
      }
      if (el.closest(tabsSelector) && !el.matches('.lg-control-lens')) continue
      if (el.closest(toolbarSelector) && !el.matches('.lg-control-lens')) { classes(el, 'lg-toolbar-button'); continue }
      if (el.closest('[role="menu"],.el-select-dropdown') && !el.matches('.lg-control-lens')) { classes(el, 'glass-menu-action'); continue }
      const icon = !el.textContent?.trim() || el.matches('.header-icon,.user-pill,.player-button,.icon-button,.ghost,.cover-play,.clear-button,.queue-move')
      const thumb = el.classList.contains('lg-control-lens')
      if (!thumb) classes(el, 'lg-button')
      if (icon && !thumb) el.dataset.size = 'icon'
      const refraction = thumb ? Number(el.dataset.refraction || 5) : undefined
      register(el, { radius: icon ? 'circle' : 'capsule', interactive: !thumb, refraction }, thumb ? 'thumb' : 'button')
    }
    for (const el of foregroundElements) {
      if (supported && eligible.has(el) && !foregrounds.has(el)) foregrounds.set(el, controller.addForeground(el))
    }
    for (const el of scrollElements) {
      if (!el.matches('[data-lg-scroll]') && !root.matches('[data-lg-scroll]')) continue
      if (eligible.has(el) && !edges.has(el)) edges.set(el, controller.addScrollEdges({ target: el, size: 28, blur: 12 }))
    }
  }

  return {
    controller, refresh,
    dispose() {
      destroyed = true
      viewport?.disconnect(); opticalRange.clear()
      entries.forEach(entry => entry.remove())
      groups.forEach(group => { group.cleanup(); group.indicator.remove() })
      toolbarKeys.forEach(remove => remove())
      edges.forEach(remove => remove()); foregrounds.forEach(remove => remove())
      controller.dispose(); background.remove()
      root.classList.remove('glass-host','lg-scene')
      delete root.dataset.lgState; delete root.dataset.lgMaps; delete root.dataset.lgError
    },
  }
}

export function installGlass(app: App) {
  let observer: MutationObserver | undefined
  let resize: ResizeObserver | undefined
  let frame = 0
  let active = false
  const dirty = new Set<HTMLElement>()
  const discover = new Set<HTMLElement>()
  const internalSelector = 'svg,.glass-scene-content,.lg-glass-layer,.lg-tab-indicator'
  const classKey = (value: string | null) => (value || '').split(/\s+/).filter(name =>
    name && !name.startsWith('lg-') && !['glass-host','glass-content-action','glass-menu-action'].includes(name)).sort().join(' ')
  const mark = (element: HTMLElement) => {
    const root = element.closest<HTMLElement>(sceneSelector)
    if (root) dirty.add(root)
    for (const sceneRoot of scenes.keys()) if (element.contains(sceneRoot)) dirty.add(sceneRoot)
  }
  const scrollTimers = new Map<HTMLElement, number>()
  const onScroll = (event: Event) => {
    const el = event.target
    if (!(el instanceof HTMLElement) || !el.matches('.composer-column,.clip-list,.library-page')) return
    if (el.dataset.scrollActive !== 'true') el.dataset.scrollActive = 'true'
    clearTimeout(scrollTimers.get(el))
    scrollTimers.set(el, window.setTimeout(() => { delete el.dataset.scrollActive; scrollTimers.delete(el) }, 800))
  }
  const sync = () => {
    frame = 0
    const scopes = [...discover]; discover.clear()
    for (const scope of scopes) {
      if (!scope.isConnected) continue
      if (scope.matches(sceneSelector)) dirty.add(scope)
      for (const root of scope.querySelectorAll<HTMLElement>(sceneSelector)) dirty.add(root)
    }
    for (const [root, scene] of scenes) if (!root.matches(sceneSelector) || !visible(root)) {
      scene.dispose(); resize?.unobserve(root); scenes.delete(root); dirty.delete(root)
    }
    const pending = [...dirty]; dirty.clear()
    for (const root of pending) {
      if (!root.matches(sceneSelector) || !visible(root)) continue
      if (!scenes.has(root)) { scenes.set(root, createScene(root, () => { dirty.add(root); schedule() })); resize?.observe(root) }
      scenes.get(root)!.refresh()
    }
  }
  const schedule = () => { if (active && !frame) frame = requestAnimationFrame(sync) }
  const start = () => {
    active = true
    document.addEventListener('scroll', onScroll, { capture: true, passive: true })
    observer = new MutationObserver(records => {
      for (const record of records) {
        const target = record.target
        if (!(target instanceof HTMLElement) || target.closest(internalSelector)) continue
        if (record.type === 'childList') {
          const nodes = [...record.addedNodes, ...record.removedNodes].filter((node): node is HTMLElement =>
            node instanceof HTMLElement && !node.matches(internalSelector))
          if (!nodes.length) continue
          mark(target)
          for (const node of nodes) if (node.isConnected) discover.add(node)
        } else {
          if (record.attributeName === 'class' && classKey(record.oldValue) === classKey(target.getAttribute('class'))) continue
          if (record.attributeName === 'style') {
            // v-show changes visibility; SDK geometry and slider styles do not.
            const before = record.oldValue?.match(/(?:^|;)\s*(?:display|visibility)\s*:[^;]*/g)?.join('') || ''
            const after = target.getAttribute('style')?.match(/(?:^|;)\s*(?:display|visibility)\s*:[^;]*/g)?.join('') || ''
            if (before === after) continue
            discover.add(target)
          }
          mark(target)
          if (target.matches(sceneSelector)) discover.add(target)
        }
      }
      if (dirty.size || discover.size) schedule()
    })
    observer.observe(document.body, { childList: true, subtree: true, attributes: true, attributeOldValue: true, attributeFilter: ['class','disabled','aria-expanded','style'] })
    resize = new ResizeObserver(records => { for (const record of records) mark(record.target as HTMLElement); schedule() })
    window.addEventListener('resize', onResize)
    discover.add(document.body)
    schedule()
  }
  const onResize = () => { for (const root of scenes.keys()) dirty.add(root); schedule() }
  const stop = () => {
    active = false; cancelAnimationFrame(frame); frame = 0
    document.removeEventListener('scroll', onScroll, true)
    scrollTimers.forEach(timer => clearTimeout(timer)); scrollTimers.clear()
    observer?.disconnect(); resize?.disconnect()
    window.removeEventListener('resize', onResize)
    scenes.forEach(scene => scene.dispose()); scenes.clear()
    dirty.clear(); discover.clear()
  }
  // Element Plus message boxes share this app context but have their own root.
  // Their unmount must not dispose the application's glass scenes.
  app.mixin({ mounted() { if (this === this.$root && !active) start() } })
  app.onUnmount(stop)
  if (import.meta.hot) import.meta.hot.dispose(stop)
}
