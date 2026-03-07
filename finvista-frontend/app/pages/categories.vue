<script setup lang="ts">
import type { Category, CategoryPayload } from '~/types/category'
import type { TransactionType } from '~/types/transaction'

definePageMeta({ middleware: ['auth'] })

const toast = useToast()
const { listCategories, createCategory, updateCategory, deleteCategory } = useCategoryApi()

const loading = ref(false)
const submitting = ref(false)
const editingId = ref<string | null>(null)
const categories = ref<Category[]>([])
const deleteModalOpen = ref(false)
const pendingDeleteCategory = ref<Category | null>(null)

const form = reactive({
  name: '',
  type: 'EXPENSE' as TransactionType,
  color: '#3B82F6',
  icon: 'tag'
})

const typeItems = [
  { label: 'Expense', value: 'EXPENSE' },
  { label: 'Income', value: 'INCOME' },
  { label: 'Transfer', value: 'TRANSFER' }
] as const

const iconSuggestions = ['tag', 'utensils', 'shopping-cart', 'bus', 'house', 'briefcase-business', 'gift', 'piggy-bank']

const resetForm = () => {
  editingId.value = null
  form.name = ''
  form.type = 'EXPENSE'
  form.color = '#3B82F6'
  form.icon = 'tag'
}

const toPayload = (): CategoryPayload => ({
  name: form.name.trim(),
  type: form.type,
  color: form.color.trim(),
  icon: form.icon.trim()
})

const loadCategories = async () => {
  loading.value = true
  try {
    categories.value = await listCategories()
  } catch (error: any) {
    toast.add({ title: 'Failed to load categories', description: error?.message || 'Try again', color: 'error' })
  } finally {
    loading.value = false
  }
}

const saveCategory = async () => {
  if (!form.name.trim()) {
    toast.add({ title: 'Category name is required', color: 'error' })
    return
  }
  submitting.value = true
  try {
    if (editingId.value) {
      await updateCategory(editingId.value, toPayload())
      toast.add({ title: 'Category updated' })
    } else {
      await createCategory(toPayload())
      toast.add({ title: 'Category created' })
    }
    resetForm()
    await loadCategories()
  } catch (error: any) {
    toast.add({ title: 'Save failed', description: error?.message || 'Try again', color: 'error' })
  } finally {
    submitting.value = false
  }
}

const editCategory = (category: Category) => {
  if (category.isDefault) {
    toast.add({ title: 'Default categories cannot be edited', color: 'warning' })
    return
  }
  editingId.value = category.id
  form.name = category.name
  form.type = category.type
  form.color = category.color
  form.icon = category.icon
}

const removeCategory = async (category: Category) => {
  if (category.isDefault) {
    toast.add({ title: 'Default categories cannot be deleted', color: 'warning' })
    return
  }
  pendingDeleteCategory.value = category
  deleteModalOpen.value = true
}

const confirmDeleteCategory = async () => {
  if (!pendingDeleteCategory.value) return
  try {
    await deleteCategory(pendingDeleteCategory.value.id)
    toast.add({ title: 'Category deleted' })
    deleteModalOpen.value = false
    pendingDeleteCategory.value = null
    await loadCategories()
  } catch (error: any) {
    toast.add({ title: 'Delete failed', description: error?.message || 'Try again', color: 'error' })
  }
}

const closeDeleteModal = () => {
  deleteModalOpen.value = false
  pendingDeleteCategory.value = null
}

await loadCategories()
</script>

<template>
  <div class="space-y-6">
    <UCard>
      <template #header>
        <h1 class="text-xl font-semibold">Categories</h1>
      </template>
      <form class="grid gap-3 md:grid-cols-2" @submit.prevent="saveCategory">
        <UInput v-model="form.name" placeholder="Category name" maxlength="60" required />
        <USelect v-model="form.type" :items="typeItems" />
        <UInput v-model="form.color" type="text" placeholder="#3B82F6" maxlength="7" required />
        <UInput v-model="form.icon" placeholder="Icon name (e.g. utensils)" maxlength="80" required />
        <div class="md:col-span-2 flex flex-wrap gap-2">
          <UButton type="submit" :loading="submitting">{{ editingId ? 'Update' : 'Create' }}</UButton>
          <UButton v-if="editingId" type="button" color="neutral" variant="soft" @click="resetForm">Cancel edit</UButton>
        </div>
      </form>
      <p class="mt-3 text-xs text-muted">
        Icon examples:
        {{ iconSuggestions.join(', ') }}
      </p>
    </UCard>

    <UCard>
      <template #header>
        <div class="flex items-center justify-between">
          <h2 class="text-lg font-semibold">All categories</h2>
          <UBadge color="neutral" variant="soft">{{ categories.length }} total</UBadge>
        </div>
      </template>

      <div v-if="loading" class="space-y-2">
        <USkeleton class="h-14 w-full" />
        <USkeleton class="h-14 w-full" />
      </div>

      <div v-else-if="!categories.length" class="py-8 text-sm text-muted">
        No categories found.
      </div>

      <div v-else class="space-y-3">
        <div v-for="category in categories" :key="category.id" class="rounded-xl border border-default p-3">
          <div class="flex flex-wrap items-center justify-between gap-3">
            <div class="flex items-center gap-3">
              <span class="h-4 w-4 rounded-full border border-default" :style="{ backgroundColor: category.color }" />
              <div>
                <p class="font-medium">{{ category.name }}</p>
                <p class="text-xs text-muted">{{ category.type }} · icon: {{ category.icon }}</p>
              </div>
              <UBadge v-if="category.isDefault" color="neutral" variant="soft">Default</UBadge>
            </div>
            <div class="flex items-center gap-2">
              <UButton size="xs" color="neutral" variant="soft" :disabled="category.isDefault" @click="editCategory(category)">Edit</UButton>
              <UButton size="xs" color="error" variant="soft" :disabled="category.isDefault" @click="removeCategory(category)">Delete</UButton>
            </div>
          </div>
        </div>
      </div>
    </UCard>

    <UModal v-model:open="deleteModalOpen" title="Delete category">
      <template #body>
        <p class="text-sm text-muted">
          Are you sure you want to delete
          <span class="font-semibold text-default">{{ pendingDeleteCategory?.name }}</span>?
          This action cannot be undone.
        </p>
      </template>
      <template #footer>
        <div class="flex w-full justify-end gap-2">
          <UButton
            color="neutral"
            variant="soft"
            @click="closeDeleteModal"
          >
            Cancel
          </UButton>
          <UButton color="error" @click="confirmDeleteCategory">Delete</UButton>
        </div>
      </template>
    </UModal>
  </div>
</template>
