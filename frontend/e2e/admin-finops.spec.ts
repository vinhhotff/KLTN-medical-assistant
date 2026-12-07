import { test, expect } from '@playwright/test';
import { installMockApi } from './fixtures/mockApi';

const usage = (days: number) => ({
  success: true,
  data: {
    totalRequests: 40,
    totalTokens: 52000,
    totalCostUsd: 2,
    totalCostVnd: 50900, // → 25.450 ₫/USD derived by the dashboard
    errorRatePercent: 2.5,
    dailyStats: Array.from({ length: Math.min(days, 7) }, (_, i) => ({ date: `2026-10-0${i + 1}`, tokens: 5000 + i * 100, costUsd: 0.2 })),
    serviceStats: [
      { service: 'TRIAGE', tokens: 30000, costUsd: 1.2, requests: 25 },
      { service: 'DOCUMENT_ANALYSIS', tokens: 22000, costUsd: 0.8, requests: 15 },
    ],
  },
});

test.describe('UC-FIN-29: Admin AI cost analytics', () => {
  test('shows KPI, charts and the exchange rate derived from backend data', async ({ page }) => {
    const calls: Array<{ method: string; path: string; body: unknown }> = [];
    await installMockApi(page, { role: 'ADMIN', calls, overrides: { 'GET /admin/ai-usage': { body: usage(30) } } });
    await page.goto('/admin');
    await expect(page.getByText(/Tỷ giá 25\.450₫\/USD/)).toBeVisible();
    await expect(page.locator('.recharts-responsive-container').first()).toBeVisible();

    await page.getByRole('button', { name: '7 ngày' }).click();
    await expect.poll(() => calls.some((c) => c.path === '/admin/ai-usage')).toBe(true);
  });

  test('falls back to the configured rate when the backend reports no cost', async ({ page }) => {
    await installMockApi(page, {
      role: 'ADMIN',
      overrides: { 'GET /admin/ai-usage': { body: { success: true, data: { ...usage(30).data, totalCostUsd: 0, totalCostVnd: 0 } } } },
    });
    await page.goto('/admin');
    await expect(page.getByText(/Tỷ giá 25\.450₫\/USD/)).toBeVisible();
  });

  test('/admin/ai-cost renders unified telemetry, USD/VND conversion, per-unit metrics and range switching', async ({ page }) => {
    const calls: Array<{ method: string; path: string; body: unknown }> = [];
    await installMockApi(page, { role: 'ADMIN', calls, overrides: { 'GET /admin/ai-usage': { body: usage(30) } } });
    await page.goto('/admin/ai-cost');
    await expect(page.getByRole('heading', { name: 'Giám sát & Chi phí AI' })).toBeVisible();
    await expect(page.getByText('Phiên phân luồng', { exact: true }).first()).toBeVisible();
    await expect(page.getByText('Cảnh báo đỏ kích hoạt')).toBeVisible();
    await expect(page.getByText('Tỉ lệ lỗi gọi AI', { exact: true })).toBeVisible();
    await expect(page.getByRole('paragraph').filter({ hasText: '$2.00' })).toBeVisible();
    await expect(page.getByText(/50\.900 ₫/)).toBeVisible();
    await expect(page.getByText('Mỗi phiên phân luồng')).toBeVisible();

    await page.getByLabel('Khoảng thời gian').selectOption('7');
    await expect.poll(() => calls.filter((c) => c.path === '/admin/ai-usage').length).toBeGreaterThanOrEqual(2);
  });

  test('/admin/ai-cost renders AI runtime controls, toggle calls /system/ai-mode/control, and shows rotation traces', async ({ page }) => {
    const calls: Array<{ method: string; path: string; body: unknown }> = [];
    await installMockApi(page, { role: 'ADMIN', calls, overrides: { 'GET /admin/ai-usage': { body: usage(30) } } });
    await page.goto('/admin/ai-cost');

    await expect(page.getByText('Điều khiển chế độ AI (Runtime)')).toBeVisible();
    await expect(page.getByText('Google Gemini Direct', { exact: true })).toBeVisible();
    await expect(page.getByText('OpenRouter Pool', { exact: true })).toBeVisible();
    await expect(page.getByText('Nhật ký Trace Prompt, Lỗi & Xoay tua Model')).toBeVisible();
    await expect(page.getByText(/gemini-3-flash-preview \[429\]/)).toBeVisible();

    await page.getByRole('button', { name: 'Tắt AI toàn bộ (Offline)' }).click();
    await expect.poll(() => calls.some((c) => c.method === 'POST' && c.path === '/system/ai-mode/control')).toBe(true);
    await expect(page.getByRole('button', { name: 'Bật lại AI Online' })).toBeVisible();

    await page.getByLabel('Chỉ ca xoay tua / lỗi').check();
    await expect.poll(() => calls.filter((c) => c.path === '/admin/ai-traces').length).toBeGreaterThanOrEqual(2);
  });

  test('/admin/ai-stats redirects to unified /admin/ai-cost with triage telemetry and FinOps', async ({ page }) => {
    await installMockApi(page, { role: 'ADMIN', overrides: { 'GET /admin/ai-usage': { body: usage(30) } } });
    await page.goto('/admin/ai-stats');
    await expect(page).toHaveURL(/\/admin\/ai-cost$/);
    await expect(page.getByRole('heading', { name: 'Giám sát & Chi phí AI' })).toBeVisible();
    await expect(page.getByText('Phiên phân luồng', { exact: true }).first()).toBeVisible();
    await expect(page.getByText('Cảnh báo đỏ kích hoạt')).toBeVisible();
    await expect(page.getByText('Tỉ lệ lỗi gọi AI', { exact: true })).toBeVisible();
    await expect(page.getByRole('paragraph').filter({ hasText: '$2.00' })).toBeVisible();
    await page.getByLabel('Khoảng thời gian').selectOption('7');
  });
});
