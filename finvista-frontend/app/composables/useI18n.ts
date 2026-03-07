import en from '~/locales/en'
import bn from '~/locales/bn'
import textEn from '~/locales/text-en'
import textBn from '~/locales/text-bn'
import bnSource from '~/locales/bn-source'

type LocaleCode = 'en' | 'bn'

const messages = {
  en: {
    ...en,
    ...textEn
  },
  bn: {
    ...bn,
    ...textBn
  }
} as const

const lookup = (obj: Record<string, any>, key: string): string | undefined => {
  const value = key.split('.').reduce<any>((acc, part) => acc?.[part], obj)
  return typeof value === 'string' ? value : undefined
}

export const useI18n = () => {
  const authStore = useAuthStore()
  const locale = computed<LocaleCode>(() => (authStore.user?.language === 'bn' ? 'bn' : 'en'))

  const applyParams = (text: string, params?: Record<string, unknown>) => {
    if (!params) return text
    return text.replace(/\{(\w+)\}/g, (_, token) => String(params[token] ?? ''))
  }

  const t = (key: string, paramsOrFallback?: Record<string, unknown> | string) => {
    const params = typeof paramsOrFallback === 'string' ? undefined : paramsOrFallback
    const fallback = typeof paramsOrFallback === 'string' ? paramsOrFallback : undefined
    const current = messages[locale.value] as Record<string, any>
    const english = messages.en as Record<string, any>
    const keyed = lookup(current, key) || lookup(english, key)
    if (keyed) {
      return applyParams(keyed, params)
    }
    if (locale.value === 'bn' && (bnSource as Record<string, string>)[key]) {
      return applyParams((bnSource as Record<string, string>)[key], params)
    }
    return applyParams(fallback || key, params)
  }

  return { t, locale }
}
