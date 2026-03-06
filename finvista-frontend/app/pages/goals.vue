<script setup lang="ts">
import type { SavingsGoalPayload } from '~/types/goal'

definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const { listGoals, createGoal, contributeGoal, deleteGoal } = useGoalApi()
const goals = ref<any[]>([])
const loading = ref(false)

const form = reactive({
  name: '',
  targetAmount: '',
  currency: 'BDT',
  targetDate: '',
  status: 'ACTIVE' as const
})

const load = async () => {
  loading.value = true
  try {
    goals.value = await listGoals()
  } finally {
    loading.value = false
  }
}

const submit = async () => {
  const payload: SavingsGoalPayload = {
    name: form.name.trim(),
    targetAmount: Number(form.targetAmount || 0),
    currency: form.currency.trim().toUpperCase(),
    targetDate: form.targetDate || null,
    status: form.status
  }
  await createGoal(payload)
  form.name = ''
  form.targetAmount = ''
  form.targetDate = ''
  await load()
}

const addMoney = async (id: string) => {
  const value = prompt('Contribution amount')
  if (!value) return
  await contributeGoal(id, Number(value))
  toast.add({ title: 'Contribution added' })
  await load()
}

await load()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-xl font-semibold">Savings Goals</h1></template>
      <form class="grid gap-3 md:grid-cols-5" @submit.prevent="submit">
        <UInput v-model="form.name" placeholder="Goal name" />
        <UInput v-model="form.targetAmount" type="number" step="0.01" placeholder="Target amount" />
        <UInput v-model="form.currency" maxlength="3" placeholder="Currency" />
        <UInput v-model="form.targetDate" type="date" />
        <UButton type="submit">Create goal</UButton>
      </form>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">Goals</h2></template>
      <div v-if="loading" class="text-sm text-muted">Loading...</div>
      <div v-else-if="!goals.length" class="text-sm text-muted">No goals yet.</div>
      <div v-else class="space-y-2">
        <div v-for="g in goals" :key="g.id" class="rounded-xl border border-default p-3">
          <p class="font-medium">{{ g.name }} ({{ g.status }})</p>
          <p class="text-sm text-muted">{{ g.currentAmount }} / {{ g.targetAmount }} {{ g.currency }} ({{ g.progressPercent }}%)</p>
          <div class="mt-2 flex gap-2">
            <UButton size="xs" variant="soft" @click="addMoney(g.id)">Contribute</UButton>
            <UButton size="xs" color="error" variant="soft" @click="deleteGoal(g.id).then(load)">Delete</UButton>
          </div>
        </div>
      </div>
    </UCard>
  </div>
</template>
