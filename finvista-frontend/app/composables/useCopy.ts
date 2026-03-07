export const useCopy = () => {
  const authStore = useAuthStore()
  const { t } = useI18n()

  const isBn = computed(() => authStore.user?.language === 'bn')

  const l = (en: string, bn: string) => (isBn.value ? bn : en)

  return { isBn, l, t }
}
