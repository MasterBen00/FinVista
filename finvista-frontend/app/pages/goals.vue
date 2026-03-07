<script setup lang="ts">
import type { SavingsGoalPayload } from '~/types/goal'

definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const { t } = useI18n()
const { currencyItems } = useCurrencies()
const { listGoals, createGoal, contributeGoal, deleteGoal } = useGoalApi()
const goals = ref<any[]>([])
const loading = ref(false)
const contributeOpen = ref(false)
const contributing = ref(false)
const contributionAmount = ref('')
const contributionGoalId = ref<string | null>(null)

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
  try {
    await createGoal(payload)
    form.name = ''
    form.targetAmount = ''
    form.targetDate = ''
    toast.add({ title: t('goals.goalCreated') })
    await load()
  } catch (error: any) {
    toast.add({ title: t('goals.goalCreateFailed'), description: error?.message || t('common.tryAgain'), color: 'error' })
  }
}

const openContribute = (id: string) => {
  contributionGoalId.value = id
  contributionAmount.value = ''
  contributeOpen.value = true
}

const addMoney = async () => {
  if (!contributionGoalId.value) return
  if (!contributionAmount.value || Number(contributionAmount.value) <= 0) {
    toast.add({ title: t('goals.invalidAmount'), description: t('goals.amountGreaterThanZero'), color: 'error' })
    return
  }
  contributing.value = true
  try {
    await contributeGoal(contributionGoalId.value, Number(contributionAmount.value))
    toast.add({ title: t('goals.contributionAdded') })
    contributeOpen.value = false
    contributionGoalId.value = null
    contributionAmount.value = ''
    await load()
  } catch (error: any) {
    toast.add({ title: t('goals.contributionFailed'), description: error?.message || t('common.tryAgain'), color: 'error' })
  } finally {
    contributing.value = false
  }
}

await load()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header><h1 class="text-xl font-semibold">{{ t('goals.title') }}</h1></template>
      <form class="grid gap-3 md:grid-cols-5" @submit.prevent="submit">
        <UInput v-model="form.name" :placeholder="t('goals.goalName')" />
        <UInput v-model="form.targetAmount" type="number" step="0.01" :placeholder="t('goals.targetAmount')" />
        <USelect v-model="form.currency" :items="currencyItems" />
        <UInput v-model="form.targetDate" type="date" />
        <UButton type="submit">{{ t('goals.createGoal') }}</UButton>
      </form>
    </UCard>

    <UCard>
      <template #header><h2 class="text-lg font-semibold">{{ t('goals.listTitle') }}</h2></template>
      <div v-if="loading" class="text-sm text-muted">{{ t('common.loading') }}</div>
      <div v-else-if="!goals.length" class="text-sm text-muted">{{ t('goals.noGoals') }}</div>
      <div v-else class="space-y-2">
        <div v-for="g in goals" :key="g.id" class="rounded-xl border border-default p-3">
          <p class="font-medium">{{ g.name }} ({{ g.status }})</p>
          <p class="text-sm text-muted">{{ g.currentAmount }} / {{ g.targetAmount }} {{ g.currency }} ({{ g.progressPercent }}%)</p>
          <div class="mt-2 flex gap-2">
            <UButton size="xs" variant="soft" @click="openContribute(g.id)">{{ t('goals.contribute') }}</UButton>
            <UButton size="xs" color="error" variant="soft" @click="deleteGoal(g.id).then(load)">{{ t('common.delete') }}</UButton>
          </div>
        </div>
      </div>
    </UCard>

    <UModal v-model:open="contributeOpen" :title="t('goals.addContribution')">
      <template #body>
        <div class="space-y-3">
          <UInput v-model="contributionAmount" type="number" min="0.01" step="0.01" :placeholder="t('goals.contributionAmount')" />
        </div>
      </template>
      <template #footer>
        <div class="flex w-full justify-end gap-2">
          <UButton color="neutral" variant="soft" @click="contributeOpen = false">{{ t('common.cancel') }}</UButton>
          <UButton :loading="contributing" @click="addMoney">{{ t('common.save') }}</UButton>
        </div>
      </template>
    </UModal>
  </div>
</template>
