import { expect, test } from '@playwright/test'
import { ensureAuthenticated } from './helpers/auth'

test('user can submit support ticket', async ({ page }) => {
  await ensureAuthenticated(page)
  await page.goto('/support')

  await page.getByLabel('Support ticket subject').fill(`E2E ticket ${Date.now()}`)
  await page.getByLabel('Support ticket message').fill('This is an automated smoke test ticket body with enough text.')
  await page.getByRole('button', { name: /submit ticket/i }).click()

  await expect(page.getByRole('heading', { name: /My Tickets/i })).toBeVisible()
})
