<script setup lang="ts">
import type { Transaction, TransactionPayload, TransactionType } from '~/types/transaction'
import type { Category } from '~/types/category'
import type { DateValue } from '@internationalized/date'
import { parseDate } from '@internationalized/date'

definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const { t } = useI18n()
const { track } = useAnalytics()
const { currencyItems } = useCurrencies()
const { listTransactions, createTransaction, updateTransaction, deleteTransaction, uploadReceipt } = useTransactionApi()
const { listCategories } = useCategoryApi()

const loading = ref(false)
const submitting = ref(false)
const editingId = ref<string | null>(null)
const loadError = ref('')
const lastLoadedAt = ref<string | null>(null)
const deleteModalOpen = ref(false)
const pendingDeleteId = ref<string | null>(null)
const receiptUploading = ref(false)
const ALL_TYPES = 'ALL' as const
const ALL_CATEGORIES = 'ALL' as const

const filters = reactive({
  search: '',
  type: ALL_TYPES as typeof ALL_TYPES | TransactionType,
  category: ALL_CATEGORIES,
  dateFrom: '',
  dateTo: '',
  month: null as number | null,
  year: null as number | null,
  page: 0,
  size: 15
})

const transactions = ref<Transaction[]>([])
const categories = ref<Category[]>([])
const totalElements = ref(0)
const totalPages = ref(0)

const form = reactive({
  type: 'EXPENSE' as TransactionType,
  amount: '',
  currency: 'BDT',
  category: '',
  description: '',
  notes: '',
  receiptUrl: '',
  fromAccount: '',
  toAccount: '',
  transactionDate: new Date().toISOString().slice(0, 10)
})

const quickTemplates = [
  { label: 'template_lunch', type: 'EXPENSE' as TransactionType, category: 'Food', amount: '250', description: 'Lunch' },
  { label: 'template_ride', type: 'EXPENSE' as TransactionType, category: 'Transport', amount: '180', description: 'Ride fare' },
  { label: 'template_mobile_recharge', type: 'EXPENSE' as TransactionType, category: 'Mobile Recharge', amount: '300', description: 'Phone recharge' },
  { label: 'template_client_payment', type: 'INCOME' as TransactionType, category: 'Freelance', amount: '5000', description: 'Client payment' }
] as const

const filterDateFromValue = computed<DateValue | undefined>({
  get: () => (filters.dateFrom ? parseDate(filters.dateFrom) : undefined),
  set: (value) => {
    filters.dateFrom = value ? value.toString() : ''
  }
})

const filterDateToValue = computed<DateValue | undefined>({
  get: () => (filters.dateTo ? parseDate(filters.dateTo) : undefined),
  set: (value) => {
    filters.dateTo = value ? value.toString() : ''
  }
})

const transactionDateValue = computed<DateValue | undefined>({
  get: () => (form.transactionDate ? parseDate(form.transactionDate) : undefined),
  set: (value) => {
    form.transactionDate = value ? value.toString() : ''
  }
})

const displayDate = (value?: DateValue) => {
  if (!value) return t('text.select_date')
  return value.toString()
}

const fieldErrors = reactive({
  amount: '',
  category: '',
  transactionDate: '',
  transfer: ''
})

const typeItems = [
  { label: t('text.expense'), value: 'EXPENSE' },
  { label: t('text.income'), value: 'INCOME' },
  { label: t('text.transfer'), value: 'TRANSFER' }
] as const

const filterCategoryItems = computed(() => {
  const set = new Set(categories.value.map((item) => item.name))
  return [{ label: t('text.all_categories'), value: ALL_CATEGORIES }, ...Array.from(set).map((name) => ({ label: name, value: name }))]
})

const formCategoryItems = computed(() =>
  categories.value
    .filter((item) => item.type === form.type)
    .map((item) => ({ label: item.name, value: item.name }))
)

watch(
  () => form.type,
  () => {
    const valid = formCategoryItems.value.some((item) => item.value === form.category)
    if (!valid) {
      form.category = ''
    }
  }
)

const resetForm = () => {
  editingId.value = null
  form.type = 'EXPENSE'
  form.amount = ''
  form.currency = 'BDT'
  form.category = ''
  form.description = ''
  form.notes = ''
  form.receiptUrl = ''
  form.fromAccount = ''
  form.toAccount = ''
  form.transactionDate = new Date().toISOString().slice(0, 10)
  fieldErrors.amount = ''
  fieldErrors.category = ''
  fieldErrors.transactionDate = ''
  fieldErrors.transfer = ''
}

const toPayload = (): TransactionPayload => ({
  type: form.type,
  amount: Number(form.amount),
  currency: form.currency.trim().toUpperCase(),
  category: form.category.trim(),
  description: form.description.trim(),
  notes: form.notes.trim(),
  receiptUrl: form.receiptUrl.trim(),
  fromAccount: form.fromAccount.trim(),
  toAccount: form.toAccount.trim(),
  transactionDate: form.transactionDate
})

const buildQuery = () => {
  const query: Record<string, string | number> = {
    page: filters.page,
    size: filters.size
  }
  if (filters.search.trim()) query.search = filters.search.trim()
  if (filters.type !== ALL_TYPES) query.type = filters.type
  if (filters.category !== ALL_CATEGORIES) query.category = filters.category.trim()
  if (filters.dateFrom) query.dateFrom = filters.dateFrom
  if (filters.dateTo) query.dateTo = filters.dateTo
  if (filters.month) query.month = filters.month
  if (filters.year) query.year = filters.year
  return query
}

const loadTransactions = async () => {
  loading.value = true
  loadError.value = ''
  try {
    const page = await listTransactions(buildQuery())
    transactions.value = page.items
    totalElements.value = page.totalElements
    totalPages.value = page.totalPages
    lastLoadedAt.value = new Date().toISOString()
  } catch (error: any) {
    loadError.value = error?.message || t('text.try_again')
    toast.add({ title: t('text.failed_to_load_transactions'), description: loadError.value, color: 'error' })
  } finally {
    loading.value = false
  }
}

const loadCategories = async () => {
  try {
    categories.value = await listCategories()
  } catch (error: any) {
    toast.add({ title: t('text.failed_to_load_categories'), description: error?.message || t('text.try_again'), color: 'error' })
  }
}

const applyFilters = async () => {
  filters.page = 0
  await loadTransactions()
}

const clearFilters = async () => {
  filters.search = ''
  filters.type = ALL_TYPES
  filters.category = ALL_CATEGORIES
  filters.dateFrom = ''
  filters.dateTo = ''
  filters.month = null
  filters.year = null
  filters.page = 0
  await loadTransactions()
}

const saveTransaction = async () => {
  fieldErrors.amount = ''
  fieldErrors.category = ''
  fieldErrors.transactionDate = ''
  fieldErrors.transfer = ''

  if (!form.amount || Number(form.amount) <= 0) {
    fieldErrors.amount = t('text.enter_amount_greater_than_0')
  }
  if (!form.category.trim()) {
    fieldErrors.category = t('text.category_required')
  }
  if (!form.transactionDate) {
    fieldErrors.transactionDate = t('text.date_required')
  }
  if (form.type === 'TRANSFER') {
    if (!form.fromAccount.trim() || !form.toAccount.trim()) {
      fieldErrors.transfer = t('text.transfer_from_to_required')
    } else if (form.fromAccount.trim().toLowerCase() === form.toAccount.trim().toLowerCase()) {
      fieldErrors.transfer = t('text.from_to_must_be_different')
    }
  }
  if (fieldErrors.amount || fieldErrors.category || fieldErrors.transactionDate || fieldErrors.transfer) {
    toast.add({ title: t('text.invalid_transaction'), description: t('text.fix_highlighted_fields'), color: 'error' })
    return
  }
  submitting.value = true
  try {
    if (editingId.value) {
      await updateTransaction(editingId.value, toPayload())
      await track('transaction_updated', { type: form.type, currency: form.currency.trim().toUpperCase() })
      toast.add({ title: t('text.transaction_updated') })
    } else {
      await createTransaction(toPayload())
      await track('transaction_created', { type: form.type, currency: form.currency.trim().toUpperCase() })
      toast.add({ title: t('text.transaction_added') })
    }
    if (import.meta.client) {
      localStorage.setItem(
        'finvista_tx_defaults',
        JSON.stringify({
          type: form.type,
          category: form.category,
          currency: form.currency.trim().toUpperCase(),
          transactionDate: form.transactionDate
        })
      )
    }
    resetForm()
    await loadTransactions()
  } catch (error: any) {
    toast.add({ title: t('text.save_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    submitting.value = false
  }
}

const uploadReceiptFile = async (event: Event) => {
  const target = event.target as HTMLInputElement
  const file = target.files?.[0]
  if (!file) return
  receiptUploading.value = true
  try {
    const uploaded = await uploadReceipt(file)
    form.receiptUrl = uploaded.url
    toast.add({ title: t('text.receipt_uploaded') })
  } catch (error: any) {
    toast.add({ title: t('text.receipt_upload_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  } finally {
    receiptUploading.value = false
    target.value = ''
  }
}

const clearReceipt = () => {
  form.receiptUrl = ''
}

const editTransaction = (tx: Transaction) => {
  editingId.value = tx.id
  form.type = tx.type
  form.amount = tx.amount
  form.currency = tx.currency
  form.category = tx.category
  form.description = tx.description || ''
  form.notes = tx.notes || ''
  form.receiptUrl = tx.receiptUrl || ''
  form.fromAccount = tx.fromAccount || ''
  form.toAccount = tx.toAccount || ''
  form.transactionDate = tx.transactionDate
}

const removeTransaction = async (id: string) => {
  pendingDeleteId.value = id
  deleteModalOpen.value = true
}

const confirmDeleteTransaction = async () => {
  if (!pendingDeleteId.value) return
  try {
    await deleteTransaction(pendingDeleteId.value)
    await track('transaction_deleted')
    toast.add({ title: t('text.transaction_deleted') })
    deleteModalOpen.value = false
    pendingDeleteId.value = null
    await loadTransactions()
  } catch (error: any) {
    toast.add({ title: t('text.delete_failed'), description: error?.message || t('text.try_again'), color: 'error' })
  }
}

const applyTemplate = (item: typeof quickTemplates[number]) => {
  form.type = item.type
  form.category = item.category
  form.amount = item.amount
  form.description = item.description
}

const previousPage = async () => {
  if (filters.page <= 0) return
  filters.page -= 1
  await loadTransactions()
}

const nextPage = async () => {
  if (filters.page + 1 >= totalPages.value) return
  filters.page += 1
  await loadTransactions()
}

const formatAmount = (tx: Transaction) =>
  `${tx.currency} ${Number(tx.amount).toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`

await Promise.all([loadTransactions(), loadCategories()])

onMounted(() => {
  if (!import.meta.client) return
  try {
    const raw = localStorage.getItem('finvista_tx_defaults')
    if (!raw) return
    const parsed = JSON.parse(raw)
    if (parsed?.type) form.type = parsed.type
    if (parsed?.category) form.category = parsed.category
    if (parsed?.currency) form.currency = parsed.currency
    if (parsed?.transactionDate) form.transactionDate = parsed.transactionDate
  } catch {
    // noop
  }
})
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <div class="flex flex-wrap items-center justify-between gap-2">
          <h1 class="text-xl font-semibold">{{ t('text.transactions') }}</h1>
          <AppFreshnessBadge :at="lastLoadedAt" :label="t('text.synced')" />
        </div>
      </template>
      <div class="grid gap-3 md:grid-cols-3">
        <UInput v-model="filters.search" :placeholder="t('text.search_description_notes')" />
        <USelect v-model="filters.type" :items="[{ label: t('text.all_types'), value: ALL_TYPES }, ...typeItems]" />
        <USelect v-model="filters.category" :items="filterCategoryItems" />
        <UPopover>
          <UButton color="neutral" variant="outline" class="justify-start font-normal">
            {{ filters.dateFrom ? `${t('text.from')}: ${displayDate(filterDateFromValue)}` : t('text.from_date') }}
          </UButton>
          <template #content>
            <UCalendar v-model="filterDateFromValue" class="p-2" />
          </template>
        </UPopover>
        <UPopover>
          <UButton color="neutral" variant="outline" class="justify-start font-normal">
            {{ filters.dateTo ? `${t('text.to')}: ${displayDate(filterDateToValue)}` : t('text.to_date') }}
          </UButton>
          <template #content>
            <UCalendar v-model="filterDateToValue" class="p-2" />
          </template>
        </UPopover>
        <div class="grid grid-cols-2 gap-3">
          <UInput v-model="filters.month" type="number" min="1" max="12" :placeholder="t('text.month')" />
          <UInput v-model="filters.year" type="number" min="1970" max="2200" :placeholder="t('text.year')" />
        </div>
      </div>
      <div class="mt-3 flex flex-wrap gap-2">
        <UButton color="neutral" variant="soft" @click="clearFilters">{{ t('text.reset') }}</UButton>
        <UButton @click="applyFilters">{{ t('text.apply_filters') }}</UButton>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <h2 class="text-lg font-semibold">{{ editingId ? t('text.edit_transaction') : t('text.add_transaction') }}</h2>
      </template>
      <div class="mb-3 flex flex-wrap gap-2">
        <UButton
          v-for="item in quickTemplates"
          :key="item.label"
          size="xs"
          color="neutral"
          variant="soft"
          @click="applyTemplate(item)"
        >
          {{ t(`text.${item.label}`) }}
        </UButton>
      </div>
      <form class="grid gap-3 md:grid-cols-2" @submit.prevent="saveTransaction">
        <USelect v-model="form.type" :items="typeItems" />
        <UInput v-model="form.amount" type="number" min="0.01" step="0.01" :placeholder="t('text.amount')" required />
        <p v-if="fieldErrors.amount" class="text-xs text-red-500 md:col-span-2">{{ fieldErrors.amount }}</p>
        <USelect v-model="form.currency" :items="currencyItems" />
        <USelect v-model="form.category" :items="formCategoryItems" :placeholder="t('text.select_category')" required />
        <p v-if="fieldErrors.category" class="text-xs text-red-500 md:col-span-2">{{ fieldErrors.category }}</p>
        <template v-if="form.type === 'TRANSFER'">
          <UInput v-model="form.fromAccount" :placeholder="t('text.from_account_eg_cash')" />
          <UInput v-model="form.toAccount" :placeholder="t('text.to_account_eg_bank')" />
          <p v-if="fieldErrors.transfer" class="text-xs text-red-500 md:col-span-2">{{ fieldErrors.transfer }}</p>
        </template>
        <UPopover>
          <UButton color="neutral" variant="outline" class="justify-start font-normal">
            {{ form.transactionDate ? displayDate(transactionDateValue) : t('text.transaction_date') }}
          </UButton>
          <template #content>
            <UCalendar v-model="transactionDateValue" class="p-2" />
          </template>
        </UPopover>
        <p v-if="fieldErrors.transactionDate" class="text-xs text-red-500 md:col-span-2">{{ fieldErrors.transactionDate }}</p>
        <UInput v-model="form.description" :placeholder="t('text.description_optional')" />
        <div class="space-y-2">
          <UInput type="file" accept=".pdf,image/*" :disabled="receiptUploading" @change="uploadReceiptFile" />
          <div class="flex items-center gap-2 text-xs">
            <UBadge v-if="receiptUploading" color="info" variant="soft">{{ t('text.uploading') }}</UBadge>
            <a
              v-if="form.receiptUrl"
              :href="form.receiptUrl"
              target="_blank"
              rel="noopener noreferrer"
              class="text-primary-600 hover:underline"
            >
              {{ t('text.view_uploaded_receipt') }}
            </a>
            <UButton
              v-if="form.receiptUrl"
              size="xs"
              color="neutral"
              variant="soft"
              @click="clearReceipt"
            >
              {{ t('text.remove') }}
            </UButton>
          </div>
        </div>
        <UTextarea v-model="form.notes" class="md:col-span-2" :placeholder="t('text.notes_optional')" :rows="3" />
        <div class="md:col-span-2 flex flex-wrap gap-2">
          <UButton type="submit" :loading="submitting">{{ editingId ? t('text.update') : t('text.add') }}</UButton>
          <UButton v-if="editingId" type="button" color="neutral" variant="soft" @click="resetForm">{{ t('text.cancel_edit') }}</UButton>
        </div>
      </form>
      <div class="sticky bottom-0 mt-3 border-t border-default bg-default/90 py-2 backdrop-blur md:hidden">
        <UButton block :loading="submitting" @click="saveTransaction">
          {{ editingId ? t('text.update_transaction') : t('text.save_transaction') }}
        </UButton>
      </div>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between gap-3">
          <h2 class="text-lg font-semibold">{{ t('text.history') }}</h2>
          <UBadge color="neutral" variant="soft">{{ totalElements }} {{ t('text.total') }}</UBadge>
        </div>
      </template>

      <AppErrorState
        v-if="loadError && !loading"
        :title="t('text.could_not_load_transactions')"
        :description="loadError"
        @retry="loadTransactions"
      />

      <div v-else-if="loading" class="space-y-2">
        <USkeleton class="h-16 w-full" />
        <USkeleton class="h-16 w-full" />
      </div>

      <div v-else-if="!transactions.length" class="py-8 text-sm text-muted">
        {{ t('text.no_transactions_found_add_first') }}
      </div>

      <div v-else class="space-y-3">
        <div
          v-for="tx in transactions"
          :key="tx.id"
          class="rounded-xl border border-default p-3"
        >
          <div class="flex flex-wrap items-start justify-between gap-3">
            <div class="space-y-1">
              <div class="flex items-center gap-2">
                <UBadge :color="tx.type === 'INCOME' ? 'success' : tx.type === 'EXPENSE' ? 'error' : 'info'" variant="soft">
                  {{ tx.type }}
                </UBadge>
                <span class="text-sm text-muted">{{ tx.category }}</span>
              </div>
              <p class="font-semibold">{{ formatAmount(tx) }}</p>
              <p v-if="tx.description" class="text-sm text-muted">{{ tx.description }}</p>
              <p v-if="tx.notes" class="text-sm text-muted">{{ tx.notes }}</p>
              <a
                v-if="tx.receiptUrl"
                :href="tx.receiptUrl"
                target="_blank"
                rel="noopener noreferrer"
                class="text-sm text-primary-600 hover:underline"
              >
                {{ t('text.view_receipt') }}
              </a>
              <p v-if="tx.type === 'TRANSFER' && (tx.fromAccount || tx.toAccount)" class="text-sm text-muted">
                {{ tx.fromAccount || '-' }} -> {{ tx.toAccount || '-' }}
              </p>
            </div>
            <div class="flex flex-wrap items-center gap-2">
              <span class="text-xs text-muted">{{ tx.transactionDate }}</span>
              <UButton size="xs" color="neutral" variant="soft" @click="editTransaction(tx)">{{ t('text.edit') }}</UButton>
              <UButton size="xs" color="error" variant="soft" @click="removeTransaction(tx.id)">{{ t('text.delete') }}</UButton>
            </div>
          </div>
        </div>
      </div>

      <div class="mt-4 flex items-center justify-between">
        <UButton size="sm" color="neutral" variant="soft" :disabled="filters.page <= 0" @click="previousPage">{{ t('text.previous') }}</UButton>
        <span class="text-sm text-muted">
          {{ t('text.page') }} {{ filters.page + 1 }} / {{ Math.max(totalPages, 1) }}
        </span>
        <UButton size="sm" color="neutral" variant="soft" :disabled="filters.page + 1 >= totalPages" @click="nextPage">{{ t('text.next') }}</UButton>
      </div>
    </UCard>

    <UModal v-model:open="deleteModalOpen" :title="t('text.delete_transaction')">
      <template #body>
        <p class="text-sm text-muted">{{ t('text.delete_transaction_confirm') }}</p>
      </template>
      <template #footer>
        <div class="flex w-full justify-end gap-2">
          <UButton color="neutral" variant="soft" @click="deleteModalOpen = false">{{ t('text.cancel') }}</UButton>
          <UButton color="error" @click="confirmDeleteTransaction">{{ t('text.delete') }}</UButton>
        </div>
      </template>
    </UModal>
  </div>
</template>
