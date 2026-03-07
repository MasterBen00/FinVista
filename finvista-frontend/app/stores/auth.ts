import type { UserProfile } from '~/types/auth'

export const useAuthStore = defineStore(
  'auth',
  () => {
    const user = ref<UserProfile | null>(null)
    const loading = ref(false)
    const { register, login, logout: apiLogout, me, updateProfile } = useAuthApi()

    const isAuthenticated = computed(() => Boolean(user.value))

    const loginUser = async (payload: { email: string; password: string; rememberMe?: boolean }) => {
      loading.value = true
      try {
        const response = await login(payload)
        user.value = response.user
      } finally {
        loading.value = false
      }
    }

    const registerUser = async (payload: { fullName: string; email: string; password: string; referralCode?: string }) => {
      loading.value = true
      try {
        const response = await register(payload)
        user.value = response.user
      } finally {
        loading.value = false
      }
    }

    const fetchMe = async () => {
      try {
        user.value = await me()
      } catch {
        user.value = null
      }
    }

    const saveProfile = async (payload: { fullName: string; defaultCurrency: string; language: 'en' | 'bn' }) => {
      loading.value = true
      try {
        user.value = await updateProfile(payload)
      } finally {
        loading.value = false
      }
    }

    const logout = async () => {
      try {
        await apiLogout()
      } finally {
        user.value = null
      }
    }

    const setUser = (profile: UserProfile | null) => {
      user.value = profile
    }

    return { user, loading, isAuthenticated, loginUser, registerUser, fetchMe, saveProfile, logout, setUser }
  },
  {
    persist: true
  }
)
