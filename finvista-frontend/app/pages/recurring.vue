<script setup lang="ts">
import type { RecurringPayload } from '~/types/recurring'

definePageMeta({ middleware: ['auth'] })

const { listRecurring, createRecurring, runDueRecurring, deleteRecurring } = useRecurringApi()
const { listAccounts } = useAccountApi()
const items = ref<any[]>([])
const accounts = ref<any[]>([])

const form = reactive({
  type: 'EXPENSE',
  amount: '',
  currency: 'BDT',
  category: '',
  description: '',
  notes: '',
  accountId: null as string | null,
  toAccountId: null as string | null,
  frequency: 'MONTHLY',
  nextRunDate: new Date().toISOString().slice(0, 10),
  active: true
})

const accountItems = computed(() => accounts.value.map((a: any) => ({ label: a.name, value: a.id })))

const load = async () => {
  const [r, a] = await Promise.all([listRecurring(), listAccounts()])
  items.value = r
  accounts.value = a
}

const submit = async () => {
  const payload: RecurringPayload = {
    type: form.type as any,
    amount: Number(form.amount || 0),
    currency: form.currency.trim().toUpperCase(),
    category: form.category.trim(),
    description: form.description.trim(),
    notes: form.notes.trim(),
    accountId: form.accountId,
    toAccountId: form.toAccountId,
    frequency: form.frequency as any,
    nextRunDate: form.nextRunDate,
    active: form.active
  }
  await createRecurring(payload)
  await load()
}

await load()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-xl font-semibold">Recurring Transactions</h1></template>
      <form class="grid gap-3 md:grid-cols-5" @submit.prevent="submit">
        <USelect v-model="form.type" :items="[{label:'Expense',value:'EXPENSE'},{label:'Income',value:'INCOME'},{label:'Transfer',value:'TRANSFER'}]" />
        <UInput v-model="form.amount" type="number" step="0.01" placeholder="Amount" />
        <UInput v-model="form.category" placeholder="Category" />
        <USelect v-model="form.frequency" :items="[{label:'Daily',value:'DAILY'},{label:'Weekly',value:'WEEKLY'},{label:'Monthly',value:'MONTHLY'}]" />
        <UInput v-model="form.nextRunDate" type="date" />
        <USelect v-model="form.accountId" :items="accountItems" placeholder="Source account" />
        <USelect v-model="form.toAccountId" :items="accountItems" placeholder="Destination account (transfer)" />
        <UInput v-model="form.description" placeholder="Description" />
        <UInput v-model="form.notes" placeholder="Notes" />
        <UButton type="submit">Save recurring</UButton>
      </form>
      <div class="mt-3">
        <UButton size="sm" variant="soft" @click="runDueRecurring().then(load)">Run due now</UButton>
      </div>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">Recurring list</h2></template>
      <div v-if="!items.length" class="text-sm text-muted">No recurring items.</div>
      <div v-else class="space-y-2">
        <div v-for="i in items" :key="i.id" class="rounded-xl border border-default p-3 flex items-center justify-between">
          <div>
            <p class="font-medium">{{ i.category }} - {{ i.amount }} {{ i.currency }} ({{ i.frequency }})</p>
            <p class="text-sm text-muted">Next run: {{ i.nextRunDate }}</p>
          </div>
          <UButton size="xs" color="error" variant="soft" @click="deleteRecurring(i.id).then(load)">Delete</UButton>
        </div>
      </div>
    </UCard>
  </div>
</template>
