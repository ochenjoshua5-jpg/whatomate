import { test, expect } from '@playwright/test'
import { loginAsAdmin } from '../helpers'

test.describe('Simple business shell', () => {
  test.beforeEach(async ({ page }) => {
    await loginAsAdmin(page)
  })

  test('shows five daily jobs and uses the logo for Home', async ({ page }) => {
    await page.goto('/')
    await expect(page.getByRole('heading', { name: /Good to see you/i })).toBeVisible()

    const sidebar = page.locator('aside[data-sidebar]')
    const mainNav = sidebar.getByRole('navigation', { name: 'Main navigation' })
    await expect(mainNav.getByRole('link')).toHaveCount(5)
    for (const name of ['Chats', 'Customers', 'Send messages', 'Automations', 'Results']) {
      await expect(mainNav.getByRole('link', { name })).toBeVisible()
    }
    await expect(sidebar.getByRole('link', { name: /Whatomate home/i })).toHaveAttribute('href', '/')
    await expect(sidebar.getByText('API keys')).toHaveCount(0)
  })

  test('keeps the five daily jobs in a mobile bottom bar', async ({ page }) => {
    await page.setViewportSize({ width: 390, height: 844 })
    await page.goto('/')
    const bottom = page.locator('[data-mobile-bottom-nav]')
    await expect(bottom).toBeVisible()
    await expect(bottom.getByRole('link')).toHaveCount(5)
    await bottom.getByRole('link', { name: 'Customers' }).click()
    await expect(page).toHaveURL(/\/contacts/)
  })

  test('reviews recipients, approved message and compliance before send', async ({ page }) => {
    await page.route('**/api/accounts', route => route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({ status: 'success', data: { accounts: [{ id: 'account-1', name: 'main', status: 'active', phone_number: '+256 700 123456' }] } }),
    }))
    await page.route('**/api/templates**', route => route.fulfill({
      status: 200,
      contentType: 'application/json',
      body: JSON.stringify({ status: 'success', data: { templates: [{ id: 'template-1', name: 'shop_update', display_name: 'Shop update', status: 'APPROVED', language: 'en', body_content: 'Our shop will open at 9 tomorrow.' }] } }),
    }))

    await page.goto('/send/new')
    await page.getByLabel('Customer phone numbers').fill('Amina, 256700123456\nJohn, +256 711 234567')
    await page.getByLabel(/These customers agreed/i).check()
    await page.getByRole('button', { name: /Choose message/i }).click()
    await page.getByLabel('Approved message').selectOption('template-1')
    await page.getByRole('button', { name: /Review/i }).click()

    await expect(page.getByRole('heading', { name: 'Review before sending' })).toBeVisible()
    await expect(page.getByText('2 opted-in customers')).toBeVisible()
    await expect(page.getByText('Cost estimate is not shown yet.')).toBeVisible()
    await expect(page.getByText('Nothing has been sent yet.')).toBeVisible()
  })

  test('activates a starter playbook with a safe handoff message', async ({ page }) => {
    let updatedBody = ''
    await page.route('**/api/chatbot/settings', async route => {
      if (route.request().method() === 'PUT') {
        updatedBody = route.request().postData() || ''
        await route.fulfill({ status: 200, contentType: 'application/json', body: JSON.stringify({ status: 'success', data: {} }) })
      } else {
        await route.fulfill({
          status: 200,
          contentType: 'application/json',
          body: JSON.stringify({ status: 'success', data: { settings: { enabled: false, greeting_message: '', fallback_message: '', ai_enabled: false }, stats: {} } }),
        })
      }
    })

    await page.goto('/automations')
    const card = page.locator('article.card').filter({ hasText: 'Appointment requests' })
    await card.getByRole('button', { name: 'Activate playbook' }).click()
    await expect(card.getByRole('button', { name: 'Active' })).toBeVisible()
    expect(updatedBody).toContain('A team member will check availability')
    expect(updatedBody).toContain('"enabled":true')
  })
})
