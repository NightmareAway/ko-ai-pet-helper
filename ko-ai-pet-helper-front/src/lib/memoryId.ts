const MEMORY_ID_STORAGE_KEY = 'ai_pet_helper_memory_id'

export function generateMemoryId() {
  const seconds = Math.floor(Date.now() / 1000)
  const timePart = seconds % 2000000
  const randPart = Math.floor(Math.random() * 1000)
  return timePart * 1000 + randPart
}

export function readMemoryIdFromUrl() {
  const url = new URL(window.location.href)
  const raw = url.searchParams.get('memoryId')
  const num = raw ? Number(raw) : NaN
  return Number.isFinite(num) ? Math.floor(num) : null
}

export function readMemoryIdFromStorage() {
  const raw = window.localStorage.getItem(MEMORY_ID_STORAGE_KEY)
  const num = raw ? Number(raw) : NaN
  return Number.isFinite(num) ? Math.floor(num) : null
}

export function writeMemoryIdToStorage(memoryId: number) {
  window.localStorage.setItem(MEMORY_ID_STORAGE_KEY, String(memoryId))
}

export function writeMemoryIdToUrl(memoryId: number) {
  const url = new URL(window.location.href)
  url.searchParams.set('memoryId', String(memoryId))
  window.history.replaceState({}, '', url.toString())
}

