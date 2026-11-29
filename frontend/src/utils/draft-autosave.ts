// Delay serialization and synchronous storage until typing pauses. Lifecycle
// events can flush pending work; maxWait also saves during continuous editing.
export function createDraftAutosave(persist: () => void, delay = 250, maxWait = 1000) {
  let pending = false
  let debounce: ReturnType<typeof setTimeout> | undefined
  let deadline: ReturnType<typeof setTimeout> | undefined
  function cancel() {
    clearTimeout(debounce); clearTimeout(deadline)
    debounce = deadline = undefined
    pending = false
  }
  function flush() {
    const shouldSave = pending
    cancel()
    if (shouldSave) persist()
  }
  function schedule() {
    pending = true
    clearTimeout(debounce)
    debounce = setTimeout(flush, delay)
    deadline ??= setTimeout(flush, maxWait)
  }
  return { schedule, flush, cancel }
}
