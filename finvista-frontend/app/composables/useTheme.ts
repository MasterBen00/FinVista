type ThemePreference = 'system' | 'light' | 'dark'

const STORAGE_KEY = 'finvista-theme'

export const useTheme = () => {
  const preference = useState<ThemePreference>('theme-preference', () => 'system')
  const systemPrefersDark = useState<boolean>('theme-system-dark', () => false)
  let media: MediaQueryList | null = null
  const onChange = (event: MediaQueryListEvent) => {
    systemPrefersDark.value = event.matches
    if (preference.value === 'system') {
      applyTheme()
    }
  }

  const applyTheme = () => {
    if (!import.meta.client) return
    const dark = preference.value === 'dark' || (preference.value === 'system' && systemPrefersDark.value)
    document.documentElement.classList.toggle('dark', dark)
    document.documentElement.style.colorScheme = dark ? 'dark' : 'light'
  }

  const setPreference = (mode: ThemePreference) => {
    preference.value = mode
    if (import.meta.client) {
      localStorage.setItem(STORAGE_KEY, mode)
    }
    applyTheme()
  }

  onMounted(() => {
    media = window.matchMedia('(prefers-color-scheme: dark)')
    systemPrefersDark.value = media.matches

    const stored = localStorage.getItem(STORAGE_KEY)
    if (stored === 'light' || stored === 'dark' || stored === 'system') {
      preference.value = stored
    }
    applyTheme()
    media.addEventListener('change', onChange)
  })

  onBeforeUnmount(() => {
    if (!media) return
    media.removeEventListener('change', onChange)
  })

  return {
    preference,
    setPreference
  }
}
