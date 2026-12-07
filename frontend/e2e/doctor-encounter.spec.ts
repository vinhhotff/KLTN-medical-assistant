import { test, expect } from '@playwright/test';
import { installMockApi } from './fixtures/mockApi';

test.describe('UC-CLIN: Doctor clinical encounter sign-off', () => {
  test('only enables signing when Chief Complaint and ICD-10 diagnosis are valid (no vitals or prescriptions)', async ({ page }) => {
    const calls: Array<{ method: string; path: string; body: unknown }> = [];
    await installMockApi(page, { role: 'DOCTOR', calls });
    await page.goto('/doctor');

    // APT-0002 is CHECKED_IN with an AI Triage SBAR summary
    const card = page.locator('div.rounded-2xl', { hasText: 'APT-0002' }).filter({ has: page.getByRole('button', { name: /Bắt Đầu Khám/ }) }).last();
    await card.getByRole('button', { name: /Bắt Đầu Khám/ }).click();

    // Vital Signs, NEWS-2, and E-Prescription controls are removed from the encounter form
    await expect(page.locator('#vs-bp-sys')).toHaveCount(0);
    await expect(page.locator('#vs-hr')).toHaveCount(0);
    await expect(page.getByTestId('news2-badge')).toHaveCount(0);
    await expect(page.getByRole('button', { name: /Thêm Thuốc/ })).toHaveCount(0);
    await expect(page.locator('#emr-room')).toHaveValue('');

    // SBAR + urgency arrive via the appointment's triageSessionId (AppointmentDto), not via notes
    await expect(page.getByText('Phiên Phân Luồng AI Triage:')).toBeVisible();
    await expect(page.getByText(/S: Đau thượng vị\. B: Tiền sử viêm dạ dày\. A: Nghi GERD/).first()).toBeVisible();

    const signButton = page.getByRole('button', { name: /Ký Duyệt & Hoàn Tất/ });
    await expect(signButton).toBeDisabled();
    const blockers = page.getByTestId('sign-blockers');
    await expect(blockers).toContainText('Chưa nhập lý do vào khám');
    await expect(blockers).toContainText('Chưa có chẩn đoán');

    await page.locator('#emr-chief').fill('Đau thượng vị sau ăn');
    await page.getByPlaceholder('Tình trạng tri giác, tim phổi, bụng...').fill('Bụng mềm, ấn tức nhẹ vùng thượng vị');
    await page.getByPlaceholder('I10').fill('K21.0');
    await page.getByPlaceholder('Nhập tên bệnh hoặc triệu chứng...').fill('Trào ngược dạ dày - thực quản');
    await page.getByPlaceholder('Chế độ ăn, nghỉ ngơi, theo dõi huyết áp...').fill('Tránh ăn chua cay, không nằm ngay sau ăn 2 giờ');

    // Follow-up date cannot be in the past
    const min = await page.locator('#emr-followup-date').getAttribute('min');
    expect(min).toMatch(/^\d{4}-\d{2}-\d{2}$/);

    await expect(signButton).toBeEnabled();
    await signButton.click();

    const submit = calls.find((c) => c.path === '/appointments/ap-2/complete-clinical');
    expect(submit).toBeTruthy();
    const body = submit!.body as Record<string, unknown>;
    expect(body.chiefComplaint).toBe('Đau thượng vị sau ăn');
    expect(body.icd10Code).toBe('K21.0');
    expect(body.icd10Name).toBe('Trào ngược dạ dày - thực quản');
    expect(body.consultationNotes).toBe('Bụng mềm, ấn tức nhẹ vùng thượng vị');
    expect(body.treatmentPlan).toBe('Tránh ăn chua cay, không nằm ngay sau ăn 2 giờ');
    expect(body.clinicRoom).toBeNull();
    expect(body).not.toHaveProperty('vitalSignsJson');
    expect(body).not.toHaveProperty('prescriptionJson');
  });

  test('cancel requires a reason of at least 10 characters (no window.prompt)', async ({ page }) => {
    const calls: Array<{ method: string; path: string; body: unknown }> = [];
    await installMockApi(page, { role: 'DOCTOR', calls });
    await page.goto('/doctor');

    await page.getByRole('button', { name: /Hủy Ca/ }).first().click();
    const dialog = page.getByRole('dialog', { name: 'Hủy ca khám' });
    await expect(dialog).toBeVisible();
    const confirm = dialog.getByRole('button', { name: 'Hủy ca khám' });
    await expect(confirm).toBeDisabled();
    await dialog.locator('#confirm-reason').fill('ngắn');
    await expect(confirm).toBeDisabled();
    await dialog.locator('#confirm-reason').fill('Bác sĩ có ca cấp cứu đột xuất');
    await confirm.click();
    await expect(dialog).toBeHidden();
    expect(calls.some((c) => c.method === 'PATCH' && /\/status$/.test(c.path) && (c.body as { status: string }).status === 'CANCELLED')).toBe(true);
  });

  test('completed record shows ICD-10 diagnosis, consultation notes, and treatment plan without vitals or prescriptions', async ({ page }) => {
    await installMockApi(page, { role: 'DOCTOR' });
    await page.goto('/doctor');
    await page.getByRole('button', { name: 'Tất Cả Ngày' }).click();
    await page.getByRole('button', { name: /Xem chi tiết hồ sơ bệnh án/ }).first().click();
    await expect(page.getByText('Hồi hộp, mệt').first()).toBeVisible();
    await expect(page.getByText('I10').first()).toBeVisible();
    await expect(page.getByText('Tăng huyết áp vô căn').first()).toBeVisible();
    await expect(page.getByText('Huyết áp ổn định, tiếp tục theo dõi định kỳ.').first()).toBeVisible();
    await expect(page.getByText('Hạn chế ăn mặn, tập thể dục nhẹ nhàng 30 phút mỗi ngày.').first()).toBeVisible();
    await expect(page.getByText('135/85')).toHaveCount(0);
    await expect(page.getByText('120/80')).toHaveCount(0);
    await expect(page.getByText('Amlodipin')).toHaveCount(0);
    await expect(page.getByText('Dấu Hiệu Sinh Tồn')).toHaveCount(0);
  });
});
