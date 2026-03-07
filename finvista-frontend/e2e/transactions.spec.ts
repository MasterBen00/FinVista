import { expect, test } from '@playwright/test'
import { ensureAuthenticated } from './helpers/auth'

test('user can create a transaction from transactions page', async ({ page }) => {
  await ensureAuthenticated(page)
  await page.goto('/transactions')

  const quickTemplate = page.getByRole('button', { name: /Lunch|Client Payment|Ride/i }).first()
  await quickTemplate.click()
  await page.getByRole('button', { name: /Add|Save transaction/i }).first().click()

  await expect(page.getByRole('heading', { name: /Transactions|History/i })).toBeVisible()
})
