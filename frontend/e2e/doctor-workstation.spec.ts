import { test, expect } from '@playwright/test';
import { installMockApi } from './fixtures/mockApi';

test.describe('UC-CLIN-28: Doctor workstation', () => {
  test('weekly calendar view lists the day columns', async ({ page }) => {
    await installMockApi(page, { role: 'DOCTOR' });
    await page.goto('/doctor');
    await page.getByRole('button', { name: /Lịch Tuần/ }).click();
    await expect(page.getByRole('columnheader', { name: /Thứ Hai/ })).toBeVisible();
    await expect(page.getByRole('columnheader', { name: /Chủ Nhật/ })).toBeVisible();
  });

  test('workstation does not render check-in, call-next, or no-show controls', async ({ page }) => {
    await installMockApi(page, { role: 'DOCTOR' });
    await page.goto('/doctor');
    await expect(page.getByText('APT-0001')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Check-in' })).toHaveCount(0);
    await expect(page.getByRole('button', { name: /Gọi bệnh nhân tiếp theo/i })).toHaveCount(0);
    await expect(page.getByRole('button', { name: /Vắng Mặt/i })).toHaveCount(0);
  });

  test('a SCHEDULED appointment transitions directly to IN_PROGRESS and can be signed without check-in', async ({ page }) => {
    const calls: Array<{ method: string; path: string; body: unknown }> = [];
    await installMockApi(page, { role: 'DOCTOR', calls });
    await page.goto('/doctor');

    const card = page.locator('div.rounded-2xl', { hasText: 'APT-0001' }).filter({ has: page.getByRole('button', { name: /Bắt Đầu Khám/ }) }).last();
    await card.getByRole('button', { name: /Bắt Đầu Khám/ }).click();

    await expect.poll(() =>
      calls.some((c) => c.method === 'PATCH' && c.path === '/appointments/ap-1/status' && (c.body as { status?: string })?.status === 'IN_PROGRESS')
    ).toBe(true);

    const blockers = page.getByTestId('sign-blockers');
    await expect(blockers).toBeVisible();
    await expect(blockers).not.toContainText(/check-in/i);

    await page.locator('#emr-chief').fill('Đau ngực khi gắng sức');
    await page.getByPlaceholder('I10').fill('I10');
    await page.getByPlaceholder('Nhập tên bệnh hoặc triệu chứng...').fill('Tăng huyết áp vô căn');

    const signButton = page.getByRole('button', { name: /Ký Duyệt & Hoàn Tất/ });
    await expect(signButton).toBeEnabled();
    await signButton.click();

    await expect.poll(() =>
      calls.some((c) => c.method === 'POST' && c.path === '/appointments/ap-1/complete-clinical')
    ).toBe(true);
  });
});
