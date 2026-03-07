import type { Page } from '@playwright/test'
import { expect } from '@playwright/test'

const randomEmail = () => `qa_${Date.now()}_${Math.floor(Math.random() * 10000)}@example.com`

export const ensureAuthenticated = async (page: Page) => {
  const existingEmail = process.env.E2E_EMAIL
  const existingPassword = process.env.E2E_PASSWORD

  if (existingEmail && existingPassword) {
    await page.goto('/login')
    await page.getByLabel('Email').fill(existingEmail)
    await page.getByLabel('Password').fill(existingPassword)
    await page.getByRole('button', { name: /login/i }).click()
    await expect(page).toHaveURL(/\/(dashboard|onboarding)/)
    return
  }

  const email = randomEmail()
  const password = 'Pass1234'
  await page.goto('/register')
  await page.getByLabel('Full name').fill('QA User')
  await page.getByLabel('Email').fill(email)
  await page.getByLabel('Password').fill(password)
  await page.getByRole('button', { name: /register/i }).click()
  await expect(page).toHaveURL(/\/(dashboard|onboarding)/)

  if (page.url().includes('/onboarding')) {
    await page.getByRole('button', { name: /^Next$/ }).click()
    await page.getByRole('button', { name: /^Next$/ }).click()
    await page.getByRole('button', { name: /Finish setup/i }).click()
    await expect(page).toHaveURL(/\/dashboard/)
  }
}
