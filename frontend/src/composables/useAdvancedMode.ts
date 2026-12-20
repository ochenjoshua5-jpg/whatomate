import { readonly, ref } from 'vue'

const STORAGE_KEY = 'whatomate-advanced-mode'
const advancedMode = ref(typeof window !== 'undefined' && localStorage.getItem(STORAGE_KEY) === 'true')

export function useAdvancedMode() {
  function setAdvancedMode(enabled: boolean) {
    advancedMode.value = enabled
    localStorage.setItem(STORAGE_KEY, String(enabled))
  }

  return {
    advancedMode: readonly(advancedMode),
    setAdvancedMode,
  }
}
