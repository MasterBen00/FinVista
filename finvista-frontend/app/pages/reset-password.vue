<script setup lang="ts">
definePageMeta({ middleware: ['guest'] })

const route = useRoute()
const toast = useToast()
const { confirmPasswordReset } = useAuthApi()

const token = computed(() => String(route.query.token || ''))
const form = reactive({
  newPassword: '',
  confirmPassword: ''
})
const submitting = ref(false)

const submit = async () => {
  if (!token.value) {
    toast.add({ title: 'Invalid reset link', description: 'Token is missing.', color: 'error' })
    return
  }
  if (form.newPassword.length < 8) {
    toast.add({ title: 'Password too short', description: 'Use at least 8 characters.', color: 'error' })
    return
  }
  if (form.newPassword !== form.confirmPassword) {
    toast.add({ title: 'Passwords do not match', color: 'error' })
    return
  }
  submitting.value = true
  try {
    const response = await confirmPasswordReset({
      token: token.value,
      newPassword: form.newPassword
    })
    toast.add({ title: 'Password updated', description: response.message })
    await navigateTo('/login')
  } catch (error: any) {
    toast.add({ title: 'Reset failed', description: error?.message || 'Try again', color: 'error' })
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
          <h1 class="text-xl font-semibold">Reset password</h1>
          <p class="text-sm text-muted">Set a new password for your account.</p>
        </div>
      </template>
      <form class="space-y-4" @submit.prevent="submit">
        <UInput v-model="form.newPassword" type="password" placeholder="New password" required />
        <UInput v-model="form.confirmPassword" type="password" placeholder="Confirm new password" required />
        <UButton type="submit" :loading="submitting" block>Reset password</UButton>
      </form>
      <template #footer>
        <NuxtLink class="text-sm text-primary-600 hover:underline" to="/login">Back to login</NuxtLink>
      </template>
    </UCard>
  </div>
</template>
