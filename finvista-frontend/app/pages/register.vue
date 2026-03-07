<script setup lang="ts">
definePageMeta({ middleware: ['guest'] })

const authStore = useAuthStore()
const toast = useToast()
const route = useRoute()
const { track } = useAnalytics()
const form = reactive({
  fullName: '',
  email: '',
  password: '',
  referralCode: ''
})
const errors = reactive({
  fullName: '',
  email: '',
  password: '',
  referralCode: ''
})

const submitting = ref(false)
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const PASSWORD_REGEX = /^(?=.*[A-Za-z])(?=.*\d).+$/

const validateField = (field: 'fullName' | 'email' | 'password' | 'referralCode') => {
  if (field === 'fullName') {
    const value = form.fullName.trim()
    if (!value) {
      errors.fullName = 'Full name is required'
      return
    }
    if (value.length < 2 || value.length > 120) {
      errors.fullName = 'Full name must be between 2 and 120 characters'
      return
    }
    errors.fullName = ''
    return
  }

  if (field === 'referralCode') {
    const value = form.referralCode.trim()
    if (!value) {
      errors.referralCode = ''
      return
    }
    if (!/^[A-Za-z0-9]{4,32}$/.test(value)) {
      errors.referralCode = 'Referral code should be 4-32 letters/numbers'
      return
    }
    errors.referralCode = ''
    return
  }

  if (field === 'email') {
    const value = form.email.trim()
    if (!value) {
      errors.email = 'Email is required'
      return
    }
    if (value.length > 255) {
      errors.email = 'Email must be at most 255 characters'
      return
    }
    if (!EMAIL_REGEX.test(value)) {
      errors.email = 'Enter a valid email address'
      return
    }
    errors.email = ''
    return
  }

  const value = form.password
  if (!value) {
    errors.password = 'Password is required'
    return
  }
  if (value.length < 8 || value.length > 72) {
    errors.password = 'Password must be between 8 and 72 characters'
    return
  }
  if (!PASSWORD_REGEX.test(value)) {
    errors.password = 'Password must include at least one letter and one number'
    return
  }
  errors.password = ''
}

const validateForm = () => {
  validateField('fullName')
  validateField('email')
  validateField('password')
  validateField('referralCode')
  return !errors.fullName && !errors.email && !errors.password && !errors.referralCode
}

const submit = async () => {
  if (!validateForm()) {
    toast.add({ title: 'Validation failed', description: 'Please fix the highlighted fields.', color: 'error' })
    return
  }

  submitting.value = true
  try {
    await authStore.registerUser({
      fullName: form.fullName.trim(),
      email: form.email.trim(),
      password: form.password,
      referralCode: form.referralCode.trim() || undefined
    })
    await track('signup_completed', { usedReferral: Boolean(form.referralCode.trim()) })
    toast.add({ title: 'Account created', description: 'Welcome to FinVista.' })
    await navigateTo('/dashboard')
  } catch (error: any) {
    toast.add({ title: 'Registration failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  const refCode = typeof route.query.ref === 'string' ? route.query.ref : ''
  if (refCode && !form.referralCode) {
    form.referralCode = refCode.toUpperCase()
    validateField('referralCode')
  }
})
</script>

<template>
  <div class="mx-auto w-full max-w-2xl">
    <UCard class="shadow-sm">
      <template #header>
        <div class="space-y-1">
          <h1 class="text-xl font-semibold">Create account</h1>
          <p class="text-sm text-muted">Start organizing your expenses in minutes.</p>
        </div>
      </template>
      <form class="space-y-4" @submit.prevent="submit">
        <div class="grid gap-2 sm:grid-cols-[140px_minmax(0,1fr)] sm:items-center">
          <label for="register-name" class="text-sm font-medium sm:text-right">Full name</label>
          <div class="space-y-1">
            <UInput
              id="register-name"
              v-model="form.fullName"
              autocomplete="name"
              required
              placeholder="Your name"
              :color="errors.fullName ? 'error' : 'neutral'"
              @blur="validateField('fullName')"
            />
            <p v-if="errors.fullName" class="text-xs text-red-600 dark:text-red-400">{{ errors.fullName }}</p>
          </div>
        </div>
        <div class="grid gap-2 sm:grid-cols-[140px_minmax(0,1fr)] sm:items-center">
          <label for="register-email" class="text-sm font-medium sm:text-right">Email</label>
          <div class="space-y-1">
            <UInput
              id="register-email"
              v-model="form.email"
              type="email"
              autocomplete="email"
              required
              placeholder="you@example.com"
              :color="errors.email ? 'error' : 'neutral'"
              @blur="validateField('email')"
            />
            <p v-if="errors.email" class="text-xs text-red-600 dark:text-red-400">{{ errors.email }}</p>
          </div>
        </div>
        <div class="grid gap-2 sm:grid-cols-[140px_minmax(0,1fr)] sm:items-center">
          <label for="register-password" class="text-sm font-medium sm:text-right">Password</label>
          <div class="space-y-1">
            <UInput
              id="register-password"
              v-model="form.password"
              type="password"
              autocomplete="new-password"
              required
              placeholder="At least 8 characters"
              :color="errors.password ? 'error' : 'neutral'"
              @blur="validateField('password')"
            />
            <p v-if="errors.password" class="text-xs text-red-600 dark:text-red-400">{{ errors.password }}</p>
          </div>
        </div>
        <div class="grid gap-2 sm:grid-cols-[140px_minmax(0,1fr)] sm:items-center">
          <label for="register-referral" class="text-sm font-medium sm:text-right">Referral (optional)</label>
          <div class="space-y-1">
            <UInput
              id="register-referral"
              v-model="form.referralCode"
              autocomplete="off"
              placeholder="Referral code"
              :color="errors.referralCode ? 'error' : 'neutral'"
              @blur="validateField('referralCode')"
            />
            <p v-if="errors.referralCode" class="text-xs text-red-600 dark:text-red-400">{{ errors.referralCode }}</p>
          </div>
        </div>
        <div class="pt-2 sm:pl-[148px]">
          <UButton type="submit" :loading="submitting || authStore.loading" block>Register</UButton>
        </div>
      </form>
      <template #footer>
        <p class="text-sm text-muted">
          Already have an account?
          <NuxtLink class="text-primary-600 hover:underline" to="/login">Login</NuxtLink>
        </p>
      </template>
    </UCard>
  </div>
</template>
