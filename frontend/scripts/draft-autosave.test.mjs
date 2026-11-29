import assert from 'node:assert/strict'
import { mock } from 'node:test'
import { createDraftAutosave } from '../src/utils/draft-autosave.ts'

mock.timers.enable({ apis: ['setTimeout'] })
try {
  let text = '', writes = []
  const saver = createDraftAutosave(() => writes.push(text))
  for (let i = 0; i < 12; i++) { text = `draft ${i}`; saver.schedule(); mock.timers.tick(25) }
  assert.equal(writes.length, 0, 'typing must not synchronously serialize and write storage')
  mock.timers.tick(250)
  assert.deepEqual(writes, ['draft 11'], 'persist the latest input once after a pause')
  for (let i = 0; i < 12; i++) { text = `continuous ${i}`; saver.schedule(); mock.timers.tick(100) }
  assert.equal(writes.length, 2, 'continuous input must save within the maximum wait')
  assert.equal(writes[1], 'continuous 9')
  saver.flush()
  assert.equal(writes.at(-1), 'continuous 11', 'leaving must persist the latest pending change immediately')
  const count = writes.length
  saver.flush(); mock.timers.tick(2000)
  assert.equal(writes.length, count, 'flushing or waiting again must not duplicate the save')
  text = 'cleared'; saver.schedule(); saver.cancel(); mock.timers.tick(2000)
  assert.equal(writes.length, count, 'reset must cancel pending writes')
} finally { mock.timers.reset() }
console.log('Draft batching, maximum wait, leave flush and reset cancellation passed')
