import { afterEach, describe, expect, it, vi } from 'vitest'
import { generateMemoryId } from './memoryId'

afterEach(() => {
  vi.restoreAllMocks()
})

describe('generateMemoryId', () => {
  it('generates a 32-bit safe positive integer', () => {
    vi.spyOn(Date, 'now').mockReturnValue(1760000000000)
    vi.spyOn(Math, 'random').mockReturnValue(0.42)

    const id = generateMemoryId()

    expect(Number.isInteger(id)).toBe(true)
    expect(id).toBeGreaterThanOrEqual(0)
    expect(id).toBeLessThanOrEqual(2147483647)
  })

  it('changes with different random values', () => {
    vi.spyOn(Date, 'now').mockReturnValue(1760000000000)

    vi.spyOn(Math, 'random').mockReturnValueOnce(0.001).mockReturnValueOnce(0.999)
    const a = generateMemoryId()
    const b = generateMemoryId()

    expect(a).not.toBe(b)
  })
})

