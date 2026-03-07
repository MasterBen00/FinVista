<script setup lang="ts">
definePageMeta({ middleware: ['guest'] })

const authStore = useAuthStore()
const toast = useToast()
const form = reactive({
  email: '',
  password: '',
  rememberMe: false
})
const errors = reactive({
  email: '',
  password: ''
})

const submitting = ref(false)
const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

const validateField = (field: 'email' | 'password') => {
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
  errors.password = ''
}

const validateForm = () => {
  validateField('email')
  validateField('password')
  return !errors.email && !errors.password
}

const submit = async () => {
  if (!validateForm()) {
    toast.add({ title: 'Validation failed', description: 'Please fix the highlighted fields.', color: 'error' })
    return
  }

  submitting.value = true
  try {
    await authStore.loginUser({
      email: form.email.trim(),
      password: form.password,
      rememberMe: form.rememberMe
    })
    toast.add({ title: 'Welcome back', description: 'You are logged in.' })
    await navigateTo('/dashboard')
  } catch (error: any) {
    toast.add({ title: 'Login failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <div class="mx-auto w-full max-w-2xl">
    <UCard class="shadow-sm">
      <template #header>
        <div class="space-y-1">
          <h1 class="text-xl font-semibold">Login</h1>
          <p class="text-sm text-muted">Sign in to continue tracking your money.</p>
        </div>
      </template>
      <form class="space-y-4" @submit.prevent="submit">
        <div class="grid gap-2 sm:grid-cols-[140px_minmax(0,1fr)] sm:items-center">
          <label for="login-email" class="text-sm font-medium sm:text-right">Email</label>
          <div class="space-y-1">
            <UInput
              id="login-email"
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
          <label for="login-password" class="text-sm font-medium sm:text-right">Password</label>
          <div class="space-y-1">
            <UInput
              id="login-password"
              v-model="form.password"
              type="password"
              autocomplete="current-password"
              required
              placeholder="Your password"
              :color="errors.password ? 'error' : 'neutral'"
              @blur="validateField('password')"
            />
            <p v-if="errors.password" class="text-xs text-red-600 dark:text-red-400">{{ errors.password }}</p>
          </div>
        </div>
        <div class="pt-2 sm:pl-[148px]">
          <USwitch v-model="form.rememberMe" class="mb-3" label="Remember me on this device" />
          <UButton type="submit" :loading="submitting || authStore.loading" block>Login</UButton>
          <NuxtLink class="mt-2 inline-block text-xs text-primary-600 hover:underline" to="/forgot-password">
            Forgot password?
          </NuxtLink>
        </div>
      </form>
      <template #footer>
        <p class="text-sm text-muted">
          No account?
          <NuxtLink class="text-primary-600 hover:underline" to="/register">Create one</NuxtLink>
        </p>
      </template>
    </UCard>
  </div>
</template>
