import { expect, test } from '@playwright/test'
import { ensureAuthenticated } from './helpers/auth'

test('authenticated user can open key pages', async ({ page }) => {
  await ensureAuthenticated(page)

  const routes = ['/dashboard', '/transactions', '/reports', '/support', '/profile']
  for (const route of routes) {
    await page.goto(route)
    await expect(page.getByRole('main')).toBeVisible()
  }
})
