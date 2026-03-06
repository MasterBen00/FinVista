<script setup lang="ts">
definePageMeta({ middleware: ['guest'] })

const toast = useToast()
const { requestPasswordReset } = useAuthApi()
const email = ref('')
const submitting = ref(false)

const submit = async () => {
  if (!email.value.trim()) {
    toast.add({ title: 'Email required', color: 'error' })
    return
  }
  submitting.value = true
  try {
    const response = await requestPasswordReset(email.value.trim())
    toast.add({ title: 'Request received', description: response.message })
  } catch (error: any) {
    toast.add({ title: 'Request failed', description: error?.message || 'Try again', color: 'error' })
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
          <h1 class="text-xl font-semibold">Forgot password</h1>
          <p class="text-sm text-muted">Enter your email and we will send a reset link.</p>
        </div>
      </template>
      <form class="space-y-4" @submit.prevent="submit">
        <UInput v-model="email" type="email" placeholder="you@example.com" required />
        <UButton type="submit" :loading="submitting" block>Send reset link</UButton>
      </form>
      <template #footer>
        <NuxtLink class="text-sm text-primary-600 hover:underline" to="/login">Back to login</NuxtLink>
      </template>
    </UCard>
  </div>
</template>
