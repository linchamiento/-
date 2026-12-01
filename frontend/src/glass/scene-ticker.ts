/** Scheduler adapter for Liquid Glass 0.0.2; optics and spring animators stay in the SDK. */
type Step = (time: number) => boolean | { active: boolean; write?: () => void }
type Options = { root: Element | Document; ignore?: (target: Node) => boolean; onMutation?: () => void; heartbeat?: number }
type Task = { step: Step; idle: number; disposed: boolean }

const inputEvents = ['pointerdown', 'pointerup', 'pointercancel', 'pointermove', 'pointerenter', 'pointerleave', 'keydown', 'keyup', 'focusin', 'focusout']
const motionEvents = ['transitionrun', 'transitionstart', 'transitionend', 'transitioncancel', 'animationstart', 'animationiteration', 'animationend', 'animationcancel']

class FrameQueue {
  private frame = 0
  private pending = new Set<Task>()
  private view: Window
  constructor(view: Window) { this.view = view }
  schedule(task: Task) {
    if (task.disposed || this.view.document.hidden) return
    this.pending.add(task)
    this.frame ||= this.view.requestAnimationFrame(time => this.flush(time))
  }
  remove(task: Task) {
    this.pending.delete(task)
    if (!this.pending.size) { this.view.cancelAnimationFrame(this.frame); this.frame = 0 }
  }
  private flush(time: number) {
    this.frame = 0
    const tasks = [...this.pending]
    this.pending.clear()
    const writes: (() => void)[] = []
    for (const task of tasks) {
      if (task.disposed) continue
      try {
        const result = task.step(time)
        const active = typeof result === 'boolean' ? result : result.active
        if (typeof result !== 'boolean' && result.write) writes.push(() => { if (!task.disposed) result.write!() })
        task.idle = active ? 0 : task.idle + 1
        if (task.idle < 3) this.schedule(task)
      } catch (error) { queueMicrotask(() => { throw error }) }
    }
    for (const write of writes) {
      try { write() } catch (error) { queueMicrotask(() => { throw error }) }
    }
  }
}

const queues = new WeakMap<Window, FrameQueue>()

export function createTicker(step: Step, options: Options) {
  const { root, ignore, onMutation } = options
  const document = root.ownerDocument || root as Document
  const view = document.defaultView || window
  let queue = queues.get(view)
  if (!queue) { queue = new FrameQueue(view); queues.set(view, queue) }
  const task: Task = { step, idle: 0, disposed: false }
  const wake = () => queue!.schedule(task)
  // A scroll inside one scene cannot move a sibling scene. Ancestor/document
  // scrolling still affects this scene and must update its optical coordinates.
  const onScroll = (event: Event) => {
    const target = event.target
    if (!target || target === view || target === document || root.contains(target as Node) || (target as Node).contains?.(root)) wake()
  }
  const resize = new ResizeObserver(wake)
  const mutation = new MutationObserver(records => {
    if (!records.some(record => !ignore?.(record.target) &&
      (record.type !== 'attributes' || record.oldValue !== (record.target as Element).getAttribute(record.attributeName!)))) return
    onMutation?.()
    wake()
  })
  mutation.observe(root, {
    subtree: true,
    attributes: true,
    attributeOldValue: true,
    attributeFilter: ['class', 'data-lg-surface', 'data-lg-kind', 'data-lg-scene', 'hidden', 'aria-hidden'],
    childList: true,
  })
  for (const event of [...inputEvents, ...motionEvents]) root.addEventListener(event, wake, { capture: true, passive: true })
  view.addEventListener('scroll', onScroll, { capture: true, passive: true })
  view.addEventListener('resize', wake, { passive: true })
  const onVisibility = () => { if (document.hidden) queue!.remove(task); else wake() }
  document.addEventListener('visibilitychange', onVisibility)
  const heartbeat = view.setInterval(wake, options.heartbeat ?? 1000)
  wake()
  return {
    wake,
    observe(element: Element) { resize.observe(element) },
    unobserve(element: Element) { resize.unobserve(element) },
    dispose() {
      task.disposed = true
      queue!.remove(task)
      resize.disconnect(); mutation.disconnect()
      for (const event of [...inputEvents, ...motionEvents]) root.removeEventListener(event, wake, { capture: true })
      view.removeEventListener('scroll', onScroll, { capture: true })
      view.removeEventListener('resize', wake)
      document.removeEventListener('visibilitychange', onVisibility)
      view.clearInterval(heartbeat)
    },
  }
}
