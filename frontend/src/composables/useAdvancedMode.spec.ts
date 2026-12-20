// @vitest-environment happy-dom

import { beforeEach, describe, expect, it } from 'vitest'
import { useAdvancedMode } from './useAdvancedMode'

describe('useAdvancedMode', () => {
  beforeEach(() => {
    localStorage.clear()
    useAdvancedMode().setAdvancedMode(false)
  })

  it('starts in simple mode and persists an explicit choice', () => {
    const { advancedMode, setAdvancedMode } = useAdvancedMode()
    expect(advancedMode.value).toBe(false)

    setAdvancedMode(true)
    expect(advancedMode.value).toBe(true)
    expect(localStorage.getItem('whatomate-advanced-mode')).toBe('true')
  })
})
