import { test, expect } from '@playwright/test';
import { installMockApi, DOCTORS, type MockOverride } from './fixtures/mockApi';

/**
 * Faithful copy of ClinicalQueryDefenseEngine output (clause-level NegEx, red-flag and OOD strings)
 * stamped onto every DoctorMatchDto by DoctorSemanticSearchService.
 */
const DEFENSE_BY_QUERY: Record<string, Record<string, unknown>> = {
  'ho sốt nhưng không khó thở': {
    affirmedSymptoms: ['ho sốt'], negatedSymptoms: ['không khó thở'], normalizedClinicalQuery: 'ho sốt',
  },
  'đau ngực dữ dội': {
    affirmedSymptoms: ['đau ngực dữ dội'], negatedSymptoms: [], normalizedClinicalQuery: 'đau ngực dữ dội',
    emergencyRedFlag: true,
    emergencyWarning: "Phát hiện triệu chứng cấp cứu nguy kịch: 'đau ngực dữ dội'. Vui lòng gọi ngay Cấp Cứu 115 hoặc di chuyển tới Bệnh viện gần nhất lập tức! Không nên chờ lịch khám phòng khám thông thường.",
  },
  'khám hết bao nhiêu tiền': {
    affirmedSymptoms: [], negatedSymptoms: ['khám hết bao nhiêu tiền'], normalizedClinicalQuery: 'khám hết bao nhiêu tiền',
    outOfDomain: true,
    outOfDomainGuidance: 'Câu hỏi liên quan đến chi phí / viện phí / BHYT. Vui lòng tham khảo bảng giá dịch vụ hoặc liên hệ Bộ phận Thu ngân.',
  },
};

const semanticSearch: MockOverride = {
  respond: (query) => {
    const meta = DEFENSE_BY_QUERY[query.get('query') || ''] ?? {};
    // DoctorMatchDto: doctorId instead of id; both doctors returned so the specialty filter can hide one
    return DOCTORS.map(({ id, ...d }, i) => ({ ...d, doctorId: id, similarityScore: 0.8 - i * 0.1, ...meta }));
  },
};

test.describe('Doctor search', () => {
  test('patients cannot see the system-wide AI mode switch', async ({ page }) => {
    const calls: Array<{ method: string; path: string; body: unknown }> = [];
    await installMockApi(page, { role: 'PATIENT', calls });
    await page.goto('/patient/doctors');
    await expect(page.getByText('BS. Nguyễn Văn Tâm')).toBeVisible();
    await expect(page.getByRole('button', { name: /ngoại tuyến|Test Offline/i })).toHaveCount(0);
    expect(calls.some((c) => c.path.startsWith('/system/ai-mode'))).toBe(false);
  });

  test('admins see the AI mode switch behind a "technical details" section', async ({ page }) => {
    await installMockApi(page, { role: 'ADMIN' });
    await page.goto('/patient/doctors');
    await expect(page.getByRole('button', { name: /Chuyển AI sang ngoại tuyến|Bật lại AI/ })).toBeVisible();
    await expect(page.getByText(/Công cụ quản trị · Chế độ AI toàn hệ thống/i)).toBeVisible();
  });

  test('patient presses Ctrl+Shift+D in the search box → demo AI switch appears and calls the toggle API', async ({ page }) => {
    const calls: Array<{ method: string; path: string; body: unknown }> = [];
    await installMockApi(page, { role: 'PATIENT', calls });
    await page.goto('/patient/doctors');
    const search = page.getByRole('searchbox');
    await search.fill('ho');
    await search.press('Control+Shift+KeyD');
    await expect(search).toHaveValue('ho');
    await expect(page.getByText('Đã bật công cụ demo')).toBeVisible();
    await expect(page.getByText(/Công cụ demo · Chế độ AI toàn hệ thống/i)).toBeVisible();
    await expect(page.getByText('Ảnh hưởng tới mọi người dùng')).toBeVisible();
    await expect(page.getByText('Neural AI Trực Tuyến (Online Mode)')).toBeVisible();

    await page.getByRole('button', { name: 'Chuyển AI sang ngoại tuyến' }).click();
    await expect(page.getByRole('button', { name: 'Bật lại AI trực tuyến' })).toBeVisible();
    expect(calls.filter((c) => c.method === 'POST' && c.path === '/system/ai-mode/toggle')).toHaveLength(1);

    // Survives navigation within the tab, and the same combo turns it off again
    await page.reload();
    await expect(page.getByText(/Công cụ demo · Chế độ AI/i)).toBeVisible();
    await page.keyboard.press('Control+Shift+KeyD');
    await expect(page.getByText(/Công cụ demo · Chế độ AI/i)).toHaveCount(0);
  });

  test('demo toggle explains a 403 from the admin-only backend', async ({ page }) => {
    await installMockApi(page, { role: 'PATIENT', overrides: { 'POST /system/ai-mode/toggle': { status: 403 } } });
    await page.goto('/patient/doctors');
    await expect(page.getByText('BS. Nguyễn Văn Tâm')).toBeVisible();
    await page.keyboard.press('Control+Shift+KeyD');
    await page.getByRole('button', { name: 'Chuyển AI sang ngoại tuyến' }).click();
    await expect(page.getByText(/chỉ cho tài khoản quản trị/)).toBeVisible();
  });

  test('missing fee and reviews are shown honestly', async ({ page }) => {
    await installMockApi(page, { role: 'PATIENT' });
    await page.goto('/patient/doctors');
    const card = page.locator('div.rounded-3xl', { hasText: 'BS. Phạm Thu Hà' });
    await expect(card.getByText('Liên hệ')).toBeVisible();
    await expect(card.getByText('Chưa có đánh giá')).toBeVisible();
    await expect(card.getByText(/300\.000|350\.000|1\.250/)).toHaveCount(0);
  });

  test('?specialty= from the triage assistant pre-selects the filter', async ({ page }) => {
    await installMockApi(page, { role: 'PATIENT' });
    await page.goto('/patient/doctors?specialty=tieu-hoa');
    await expect(page.getByLabel('Lọc theo chuyên khoa')).toHaveValue('Tiêu hóa');
    await expect(page.getByText('BS. Phạm Thu Hà')).toBeVisible();
    await expect(page.getByText('BS. Nguyễn Văn Tâm')).toHaveCount(0);
  });
});

test.describe('Smart Defense Bar (clinical query defense)', () => {
  test.beforeEach(async ({ page }) => {
    await installMockApi(page, { role: 'PATIENT', overrides: { 'GET /triage/search/semantic': semanticSearch } });
    await page.goto('/patient/doctors');
  });

  test('NegEx: affirmed clause is a green badge, negated clause is struck through', async ({ page }) => {
    await page.getByRole('searchbox').fill('ho sốt nhưng không khó thở');
    const bar = page.getByTestId('clinical-defense-bar');
    await expect(bar.getByText('AI đã hiểu triệu chứng của bạn:')).toBeVisible();
    await expect(bar.getByText('ho sốt', { exact: true }).first()).toBeVisible(); // .first(): also in the collapsed <details>
    const negated = bar.getByText('không khó thở', { exact: true });
    await expect(negated).toBeVisible();
    await expect(negated).toHaveCSS('text-decoration-line', 'line-through');
    await expect(bar.getByLabel('Đã loại trừ: không khó thở')).toHaveAttribute('title', /NegEx/);
    await expect(page.getByRole('alert')).toHaveCount(0);
  });

  test('red-flag query shows an emergency alert with the emergency number, doctors still listed', async ({ page }) => {
    await page.getByRole('searchbox').fill('đau ngực dữ dội');
    const alert = page.getByRole('alert');
    await expect(alert).toContainText('cấp cứu');
    await expect(alert.getByRole('link', { name: /115/ })).toHaveAttribute('href', 'tel:115');
    await expect(page.getByText('BS. Nguyễn Văn Tâm')).toBeVisible();
  });

  test('out-of-domain query shows the backend guidance and no symptom badges', async ({ page }) => {
    await page.getByRole('searchbox').fill('khám hết bao nhiêu tiền');
    await expect(page.getByTestId('out-of-domain-banner')).toContainText('Bộ phận Thu ngân');
    await expect(page.getByText('AI đã hiểu triệu chứng của bạn:')).toHaveCount(0);
  });

  test('changing the specialty filter keeps the bar; short query removes it', async ({ page }) => {
    await page.getByRole('searchbox').fill('ho sốt nhưng không khó thở');
    const bar = page.getByTestId('clinical-defense-bar');
    await expect(bar).toBeVisible();
    await page.getByLabel('Lọc theo chuyên khoa').selectOption('Tiêu hóa');
    await expect(page.getByText('BS. Nguyễn Văn Tâm')).toHaveCount(0);
    await expect(bar.getByText('không khó thở', { exact: true })).toBeVisible();
    await page.getByRole('searchbox').fill('ho');
    await expect(bar).toHaveCount(0);
  });
});

test.describe('Facebook-style Doctor Public Profile & No-Auto-Booking', () => {
  test('Appointment detail "Xem hồ sơ bác sĩ" opens profile page without auto-opening BookingModal', async ({ page }) => {
    await installMockApi(page, { role: 'PATIENT' });
    await page.goto('/patient/appointments/ap-4');

    const profileLink = page.getByRole('link', { name: 'Xem hồ sơ bác sĩ' });
    await expect(profileLink).toBeVisible();
    await profileLink.click();

    await expect(page).toHaveURL(/\/patient\/doctors\/44444444-4444-4444-4444-444444444444$/);
    await expect(page.getByRole('heading', { level: 1, name: /Nguyễn Văn Tâm/ })).toBeVisible();
    await expect(page.getByRole('heading', { name: 'Giới thiệu' })).toBeVisible();
    await expect(page.getByText('Quá trình công tác & kinh nghiệm lâm sàng')).toBeVisible();
    await expect(page.getByRole('dialog')).toHaveCount(0);

    // Switching Facebook-style tabs renders Credentials, Schedule preview & Reviews cleanly
    await page.getByRole('button', { name: 'Chứng chỉ & Chuyên môn', exact: true }).click();
    await expect(page.getByText('Thông tin hành nghề & Bằng cấp')).toBeVisible();
    await expect(page.getByText('CCHN-001')).toBeVisible();

    await page.getByRole('button', { name: /Đánh giá người bệnh/ }).click();
    await expect(page.getByText(/Đánh giá xác thực sau ca khám/)).toBeVisible();

    // BookingModal ONLY opens on explicit user click
    await page.getByRole('button', { name: 'Đặt lịch khám' }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
  });

  test('Legacy ?doctorId=... without book=1 opens profile instead of auto-booking; book=1 opens BookingModal', async ({ page }) => {
    await installMockApi(page, { role: 'PATIENT' });
    await page.goto('/patient/doctors?doctorId=44444444-4444-4444-4444-444444444444');
    await expect(page).toHaveURL(/\/patient\/doctors\/44444444-4444-4444-4444-444444444444$/);
    await expect(page.getByRole('dialog')).toHaveCount(0);

    await page.goto('/patient/doctors?doctorId=44444444-4444-4444-4444-444444444444&book=1');
    await expect(page.getByRole('dialog')).toBeVisible();
  });

  test('Public /doctors/:doctorId parses structured clinical bio and loads without login', async ({ page }) => {
    await installMockApi(page, {
      role: null,
      overrides: {
        'GET /doctors/44444444-4444-4444-4444-444444444444': {
          respond: () => ({
            ...DOCTORS[0],
            bio: [
              '[HỒ SƠ BÁC SĨ CHUYÊN KHOA LÂM SÀNG]',
              '• Bác sĩ: ThS.BS Nguyễn Văn Tâm',
              '• Nơi công tác: BV Tim Tâm Đức - Khoa Tim mạch',
              '• Kinh nghiệm lâm sàng: 12 năm chuyên sâu can thiệp mạch vành.',
              '• Mã chẩn đoán ICD-10 thường gặp: I10, I25',
              '• Triệu chứng lâm sàng tiếp nhận & xử trí: đau ngực, hồi hộp, khó thở',
              '• Tóm tắt tiểu sử chuyên môn: Chuyên gia tim mạch với hơn 12 năm kinh nghiệm.',
            ].join('\n'),
          }),
        },
      },
    });

    await page.goto('/doctors/44444444-4444-4444-4444-444444444444');
    await expect(page.getByRole('heading', { name: 'Giới thiệu' })).toBeVisible();
    await expect(page.getByText('I10', { exact: true })).toBeVisible();
    await expect(page.getByText('I25', { exact: true })).toBeVisible();
    await expect(page.getByText('đau ngực', { exact: true })).toBeVisible();
    await expect(page.getByRole('dialog')).toHaveCount(0);
  });
});

