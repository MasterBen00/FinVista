<script setup lang="ts">
definePageMeta({ middleware: ['auth'] })

const { listNotifications, markNotificationRead, sendEmailStub } = useNotificationApi()
const items = ref<any[]>([])
const form = reactive({
  toEmail: '',
  subject: '',
  body: ''
})

const load = async () => {
  items.value = await listNotifications()
}

const markRead = async (id: string) => {
  await markNotificationRead(id)
  await load()
}

const sendEmail = async () => {
  await sendEmailStub(form.toEmail.trim(), form.subject.trim(), form.body.trim())
  form.toEmail = ''
  form.subject = ''
  form.body = ''
  await load()
}

await load()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-xl font-semibold">Notifications</h1></template>
      <form class="grid gap-3 md:grid-cols-4" @submit.prevent="sendEmail">
        <UInput v-model="form.toEmail" placeholder="Email" />
        <UInput v-model="form.subject" placeholder="Subject" />
        <UInput v-model="form.body" placeholder="Body" />
        <UButton type="submit">Send email stub</UButton>
      </form>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">In-app feed</h2></template>
      <div v-if="!items.length" class="text-sm text-muted">No notifications.</div>
      <div v-else class="space-y-2">
        <div v-for="n in items" :key="n.id" class="rounded-xl border border-default p-3">
          <div class="flex items-center justify-between gap-2">
            <p class="font-medium">{{ n.title }}</p>
            <UBadge :color="n.readAt ? 'neutral' : 'warning'" variant="soft">{{ n.type }}</UBadge>
          </div>
          <p class="text-sm text-muted">{{ n.message }}</p>
          <div class="mt-2 flex justify-end">
            <UButton v-if="!n.readAt" size="xs" variant="soft" @click="markRead(n.id)">Mark read</UButton>
          </div>
        </div>
      </div>
    </UCard>
  </div>
</template>
