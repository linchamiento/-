export interface InspirationState {
  tab: 'featured' | 'mine'
  q: string
  style: string
  mood: string
  page: number
}

function text(value: unknown, maxLength: number) {
  return typeof value === 'string' ? value.slice(0, maxLength) : ''
}

export function readInspirationState(query: Record<string, unknown>): InspirationState {
  const page = typeof query.page === 'string' && /^\d+$/.test(query.page) ? Number(query.page) : 1
  return {
    tab: query.tab === 'mine' ? 'mine' : 'featured',
    q: text(query.q, 200), style: text(query.style, 80), mood: text(query.mood, 40),
    page: Number.isSafeInteger(page) && page > 0 && page <= 1_000_000 ? page : 1,
  }
}

export function inspirationQuery(state: InspirationState) {
  const query: Record<string, string> = {}
  if (state.tab === 'mine') query.tab = 'mine'
  if (state.q) query.q = state.q
  if (state.style) query.style = state.style
  if (state.mood) query.mood = state.mood
  if (state.tab === 'mine' && state.page > 1) query.page = String(state.page)
  return query
}
