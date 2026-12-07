import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
} from 'recharts';
import { Download, TriangleAlert, ArrowUp, ArrowDown, Table2, LineChart as LineIcon } from 'lucide-react';
import { api } from '../../services/api';
import { ErrorState, Skeleton, cn } from '../../components/ui';
import { getApiErrorMessage } from '../../utils/apiError';
import { devLog } from '../../utils/logger';
import { downloadCsv } from '../../utils/csv';
import {
  AI_SERVICE_LABEL,
  RANGE_OPTIONS,
  dayKey,
  shortDay,
  type AdminTriageSession,
  type AiUsage,
} from '../../types/admin';
import { AiControlPanel } from '../../components/admin/AiControlPanel';
import { AiTraceTable } from '../../components/admin/AiTraceTable';

const URGENCY_ROWS = [
  { key: 'HOME', label: 'Theo dõi tại nhà', levels: ['ROUTINE', 'SELF_CARE'] },
  { key: 'URGENT', label: 'Khám trong 1–3 ngày', levels: ['URGENT'] },
  { key: 'EMERGENCY', label: 'Cấp cứu ngay', levels: ['EMERGENCY'] },
];

const isEmergency = (s: AdminTriageSession) =>
  Boolean(s.emergency ?? s.isEmergency) || s.urgencyLevel === 'EMERGENCY';
const pct = (n: number, d: number) =>
  d > 0 ? `${((n / d) * 100).toLocaleString('vi-VN', { maximumFractionDigits: 1 })}%` : '—';

/** Small amounts keep 4 decimals so a real $0.0008 is never shown as "$0.00". */
const usd = (n: number, digits = 2) => {
  const d = n !== 0 && Math.abs(n) < 1 ? Math.max(digits, 4) : digits;
  return `$${n.toLocaleString('en-US', { minimumFractionDigits: d, maximumFractionDigits: d })}`;
};
const vnd = (n: number) => `${Math.round(n).toLocaleString('vi-VN')} ₫`;
const compact = (n: number) =>
  n >= 1_000_000
    ? `${(n / 1_000_000).toLocaleString('vi-VN', { maximumFractionDigits: 2 })} triệu`
    : n.toLocaleString('vi-VN');

export const AiCostPage: React.FC = () => {
  const [days, setDays] = useState<number>(30);
  const [sessions, setSessions] = useState<AdminTriageSession[]>([]);
  const [usage, setUsage] = useState<AiUsage | null>(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [asTable, setAsTable] = useState(false);
  const [specNames, setSpecNames] = useState<Record<string, string>>({});

  // primarySpecialty may hold a slug (e.g. general-internal-medicine) — show the catalog name
  useEffect(() => {
    api
      .get('/specialties')
      .then((res) => {
        const list: { slug: string; name: string }[] = Array.isArray(res.data?.data) ? res.data.data : [];
        setSpecNames(Object.fromEntries(list.map((s) => [s.slug.toLowerCase(), s.name])));
      })
      .catch(() => undefined);
  }, []);

  const load = useCallback(async () => {
    setLoading(true);
    setLoadError(null);
    const [s, u] = await Promise.allSettled([
      api.get('/admin/triage-sessions'),
      api.get(`/admin/ai-usage?days=${days}`),
    ]);

    const errors: string[] = [];
    if (s.status === 'fulfilled' && Array.isArray(s.value.data?.data)) {
      setSessions(s.value.data.data);
    } else {
      devLog.warn('triage-sessions failed', s.status === 'rejected' ? s.reason : s.value.data);
      errors.push('Không tải được danh sách phiên phân luồng.');
    }

    if (u.status === 'fulfilled') {
      setUsage(u.value.data?.data ?? null);
    } else {
      devLog.warn('ai-usage failed', u.reason);
      errors.push(getApiErrorMessage(u.reason, 'Không tải được số liệu chi phí AI.'));
    }

    if (errors.length > 0) setLoadError(errors.join(' '));
    setLoading(false);
  }, [days]);

  useEffect(() => {
    void load();
  }, [load]);

  const triageView = useMemo(() => {
    const now = new Date();
    const start = new Date(now);
    start.setHours(0, 0, 0, 0);
    start.setDate(start.getDate() - (days - 1));
    const prevStart = new Date(start);
    prevStart.setDate(prevStart.getDate() - days);

    const inRange = sessions.filter((s) => new Date(s.createdAt) >= start);
    const prev = sessions.filter((s) => {
      const t = new Date(s.createdAt);
      return t >= prevStart && t < start;
    });

    const daily: { day: string; label: string; sessions: number }[] = [];
    for (let i = 0; i < days; i++) {
      const d = new Date(start);
      d.setDate(d.getDate() + i);
      daily.push({ day: dayKey(d), label: shortDay(dayKey(d)), sessions: 0 });
    }
    const idx = new Map(daily.map((d, i) => [d.day, i]));
    inRange.forEach((s) => {
      const i = idx.get(dayKey(new Date(s.createdAt)));
      if (i !== undefined) daily[i].sessions += 1;
    });

    const emergencies = inRange.filter(isEmergency);
    const urgency = URGENCY_ROWS.map((r) => ({
      ...r,
      count:
        r.key === 'EMERGENCY'
          ? emergencies.length
          : inRange.filter((s) => !isEmergency(s) && r.levels.includes(s.urgencyLevel || '')).length,
    }));

    const specCount = new Map<string, number>();
    inRange
      .filter((s) => !isEmergency(s) && s.primarySpecialty)
      .forEach((s) => {
        const name = specNames[s.primarySpecialty!.toLowerCase()] || s.primarySpecialty!;
        specCount.set(name, (specCount.get(name) || 0) + 1);
      });
    const specialties = [...specCount.entries()].sort((a, b) => b[1] - a[1]).slice(0, 6);
    const nonEmergency = inRange.length - emergencies.length;

    return { inRange, prev, daily, emergencies, urgency, specialties, nonEmergency };
  }, [sessions, days, specNames]);

  const totalUsd = Number(usage?.totalCostUsd ?? 0);
  const totalVnd = Number(usage?.totalCostVnd ?? 0);
  const rate = totalUsd > 0 ? totalVnd / totalUsd : null;
  const services = usage?.serviceStats ?? [];
  const docRequests = usage ? services.find((s) => s.service === 'DOCUMENT_ANALYSIS')?.requests ?? 0 : null;
  const delta =
    triageView.prev.length > 0
      ? Math.round(((triageView.inRange.length - triageView.prev.length) / triageView.prev.length) * 100)
      : null;

  const perUnit = (code: string) => {
    const s = services.find((x) => x.service === code);
    return s && s.requests > 0 ? Number(s.costUsd) / s.requests : null;
  };

  const dailyCost = useMemo(
    () =>
      (usage?.dailyStats ?? []).map((d) => ({
        ...d,
        day: String(d.date).slice(0, 10),
        costUsd: Number(d.costUsd),
        label: shortDay(String(d.date).slice(0, 10)),
      })),
    [usage],
  );
  const activeDays = dailyCost.filter((d) => d.costUsd > 0).length;

  const exportCsv = () => {
    const costByDay = new Map(dailyCost.map((d) => [d.day, d]));
    const rows = triageView.daily.map((d) => {
      const c = costByDay.get(d.day);
      return [d.day, d.sessions, c?.tokens ?? 0, (c?.costUsd ?? 0).toFixed(6)];
    });
    downloadCsv(
      `giam-sat-chi-phi-ai-${days}-ngay.csv`,
      ['Ngày', 'Số phiên phân luồng', 'Token', 'Chi phí (USD)'],
      rows,
    );
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
        <div>
          <h1 className="font-display text-2xl sm:text-3xl font-bold text-slate-900">Giám sát &amp; Chi phí AI</h1>
          <p className="mt-1.5 text-slate-600">
            Theo dõi hoạt động phân luồng triệu chứng, cảnh báo đỏ an toàn, chi phí token và chuỗi xoay tua mô hình AI.
          </p>
        </div>
        <div className="flex items-center gap-2">
          <select
            value={days}
            onChange={(e) => setDays(Number(e.target.value))}
            aria-label="Khoảng thời gian"
            className="px-3.5 py-2.5 rounded-lg border border-slate-200 bg-white text-sm font-medium text-slate-800"
          >
            {RANGE_OPTIONS.map((d) => (
              <option key={d} value={d}>
                {d} ngày qua
              </option>
            ))}
          </select>
          <button
            type="button"
            onClick={exportCsv}
            disabled={loading}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg border border-slate-200 bg-white text-sm font-medium text-slate-800 hover:bg-slate-50 disabled:opacity-50 cursor-pointer"
          >
            <Download className="w-4 h-4" /> Xuất CSV
          </button>
        </div>
      </div>

      {loadError && <ErrorState message={loadError} onRetry={() => void load()} retrying={loading} />}

      {/* Single AI Runtime Control & Formula Explainer */}
      <AiControlPanel />

      {/* Triage & Safety KPI tiles */}
      <div className="grid grid-cols-2 xl:grid-cols-4 gap-3">
        <Tile label="Phiên phân luồng" loading={loading} value={triageView.inRange.length.toLocaleString('vi-VN')}>
          {delta !== null && (
            <span className={cn('inline-flex items-center gap-1 font-medium', delta >= 0 ? 'text-emerald-700' : 'text-slate-600')}>
              {delta >= 0 ? <ArrowUp className="w-3.5 h-3.5" /> : <ArrowDown className="w-3.5 h-3.5" />}
              {Math.abs(delta)}% so với {days} ngày trước
            </span>
          )}
        </Tile>
        <Tile
          label="Lượt giải nghĩa tài liệu"
          loading={loading}
          value={docRequests === null ? '—' : docRequests.toLocaleString('vi-VN')}
        >
          Lượt gọi AI đọc xét nghiệm trong {days} ngày
        </Tile>
        <Tile
          label="Cảnh báo đỏ kích hoạt"
          loading={loading}
          value={triageView.emergencies.length.toLocaleString('vi-VN')}
        >
          {pct(triageView.emergencies.length, triageView.inRange.length)} số phiên
        </Tile>
        <Tile
          label="Tỉ lệ lỗi gọi AI"
          loading={loading}
          value={
            usage ? `${(usage.errorRatePercent ?? 0).toLocaleString('vi-VN', { maximumFractionDigits: 1 })}%` : '—'
          }
        >
          {usage ? `${usage.totalRequests.toLocaleString('vi-VN')} lượt gọi` : 'Chưa tải được'}
        </Tile>
      </div>

      {/* FinOps Cost Headline */}
      <section className="bg-white rounded-2xl border border-slate-200 p-5 sm:p-6 grid grid-cols-1 lg:grid-cols-[1fr_auto] gap-6">
        <div>
          <p className="text-sm text-slate-600">Chi phí ước tính {days} ngày qua</p>
          {loading ? (
            <Skeleton className="mt-2 h-12 w-40" />
          ) : (
            <>
              <p className="mt-1 font-display text-5xl font-bold text-slate-900 tabular-nums">{usd(totalUsd)}</p>
              <p className="mt-2 text-sm text-slate-600">
                ≈ <strong className="text-slate-900">{vnd(totalVnd)}</strong>
                {rate && <> · tỷ giá {Math.round(rate).toLocaleString('vi-VN')}₫/USD</>}
                {activeDays > 0 && <> · trung bình {usd(totalUsd / activeDays, 3)} mỗi ngày có phát sinh</>}
              </p>
            </>
          )}
        </div>
        <div className="grid grid-cols-2 gap-2 min-w-0 lg:min-w-[320px]">
          <Mini label="Lượt gọi AI" value={loading ? null : (usage?.totalRequests ?? 0).toLocaleString('vi-VN')} />
          <Mini label="Tổng token" value={loading ? null : compact(usage?.totalTokens ?? 0)} />
          <Mini
            label="Mỗi phiên phân luồng"
            value={loading ? null : perUnit('TRIAGE') === null ? '—' : usd(perUnit('TRIAGE')!, 4)}
          />
          <Mini
            label="Mỗi tài liệu"
            value={loading ? null : perUnit('DOCUMENT_ANALYSIS') === null ? '—' : usd(perUnit('DOCUMENT_ANALYSIS')!, 4)}
          />
        </div>
      </section>

      {/* Daily triage sessions (LineChart / Table toggle) */}
      <section className="bg-white rounded-2xl border border-slate-200 p-5">
        <div className="flex items-center justify-between gap-3">
          <h2 className="font-semibold text-slate-900">Số phiên phân luồng mỗi ngày</h2>
          <button
            type="button"
            onClick={() => setAsTable((v) => !v)}
            className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-slate-200 text-sm text-slate-700 hover:bg-slate-50 cursor-pointer"
          >
            {asTable ? <LineIcon className="w-4 h-4" /> : <Table2 className="w-4 h-4" />}
            {asTable ? 'Xem biểu đồ' : 'Xem dạng bảng'}
          </button>
        </div>
        {loading ? (
          <Skeleton className="mt-4 h-64 w-full" />
        ) : asTable ? (
          <div className="mt-4 max-h-72 overflow-y-auto">
            <table className="w-full text-sm">
              <thead className="sticky top-0 bg-white">
                <tr className="text-left text-xs uppercase tracking-wider text-slate-500 border-b border-slate-200">
                  <th className="py-2 font-semibold">Ngày</th>
                  <th className="py-2 font-semibold text-right">Phiên</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {triageView.daily.map((d) => (
                  <tr key={d.day}>
                    <td className="py-2 text-slate-700">{d.label}</td>
                    <td className="py-2 text-right font-medium text-slate-900 tabular-nums">{d.sessions}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="mt-4 h-64">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={triageView.daily} margin={{ top: 8, right: 16, bottom: 0, left: -16 }}>
                <CartesianGrid stroke="#E2E8F0" vertical={false} />
                <XAxis
                  dataKey="label"
                  tick={{ fontSize: 12, fill: '#64748B' }}
                  tickLine={false}
                  axisLine={{ stroke: '#CBD5E1' }}
                  minTickGap={24}
                />
                <YAxis allowDecimals={false} tick={{ fontSize: 12, fill: '#64748B' }} tickLine={false} axisLine={false} />
                <Tooltip
                  cursor={{ stroke: '#94A3B8', strokeDasharray: '3 3' }}
                  formatter={(v) => [`${v} phiên`, 'Phân luồng']}
                  labelStyle={{ color: '#0F172A', fontWeight: 600 }}
                  contentStyle={{ borderRadius: 8, borderColor: '#E2E8F0', fontSize: 13 }}
                />
                <Line
                  type="monotone"
                  dataKey="sessions"
                  stroke="#0d9488"
                  strokeWidth={2}
                  dot={false}
                  activeDot={{ r: 5, stroke: '#fff', strokeWidth: 2 }}
                />
              </LineChart>
            </ResponsiveContainer>
          </div>
        )}
      </section>

      {/* Urgency distribution & Top suggested specialties */}
      <div className="grid grid-cols-1 xl:grid-cols-2 gap-5">
        <section className="bg-white rounded-2xl border border-slate-200 p-5">
          <h2 className="font-semibold text-slate-900">Mức khẩn cấp do AI đánh giá</h2>
          <p className="text-sm text-slate-500">{triageView.inRange.length.toLocaleString('vi-VN')} phiên phân luồng</p>
          <ul className="mt-4 space-y-3">
            {triageView.urgency.map((r) => {
              const max = Math.max(1, ...triageView.urgency.map((x) => x.count));
              const isEm = r.key === 'EMERGENCY';
              return (
                <li key={r.key} className="grid grid-cols-[150px_1fr_96px] items-center gap-3 text-sm">
                  <span className={cn('flex items-center gap-1.5', isEm ? 'font-semibold text-rose-800' : 'text-slate-800')}>
                    {isEm && <TriangleAlert className="w-4 h-4 text-rose-600" aria-hidden />}
                    {r.label}
                  </span>
                  <span className="h-4 rounded-sm bg-slate-100">
                    <span
                      className={cn('block h-full rounded-sm', isEm ? 'bg-rose-600' : 'bg-slate-500')}
                      style={{ width: `${(r.count / max) * 100}%`, minWidth: r.count ? 4 : 0 }}
                    />
                  </span>
                  <span className="text-slate-700 tabular-nums">
                    <strong className="text-slate-900">{r.count}</strong> · {pct(r.count, triageView.inRange.length)}
                  </span>
                </li>
              );
            })}
          </ul>
          <p className="mt-4 text-xs text-slate-500">
            Phiên cấp cứu không được gợi ý chuyên khoa vì hệ thống dừng hội thoại ngay.
          </p>
        </section>

        <section className="bg-white rounded-2xl border border-slate-200 p-5">
          <h2 className="font-semibold text-slate-900">Chuyên khoa được gợi ý</h2>
          <p className="text-sm text-slate-500">{triageView.nonEmergency.toLocaleString('vi-VN')} phiên không cấp cứu</p>
          {triageView.specialties.length === 0 ? (
            <p className="mt-4 text-sm text-slate-500">Chưa có dữ liệu trong khoảng thời gian này.</p>
          ) : (
            <ul className="mt-4 space-y-3">
              {triageView.specialties.map(([name, n]) => (
                <li key={name} className="grid grid-cols-[200px_1fr_48px] items-center gap-3 text-sm">
                  <span className="text-slate-800 truncate" title={name}>
                    {name}
                  </span>
                  <span className="h-4 rounded-sm bg-slate-100">
                    <span
                      className="block h-full rounded-sm bg-teal-600"
                      style={{ width: `${(n / triageView.specialties[0][1]) * 100}%`, minWidth: 4 }}
                    />
                  </span>
                  <span className="font-semibold text-slate-900 tabular-nums">{n}</span>
                </li>
              ))}
            </ul>
          )}
        </section>
      </div>

      {/* Daily cost bar chart */}
      <section className="bg-white rounded-2xl border border-slate-200 p-5">
        <div className="flex flex-wrap items-baseline justify-between gap-2">
          <h2 className="font-semibold text-slate-900">Chi phí mỗi ngày (USD)</h2>
          <p className="text-xs text-slate-500">Backend chưa tách chi phí theo tính năng cho từng ngày</p>
        </div>
        {loading ? (
          <Skeleton className="mt-4 h-64 w-full" />
        ) : dailyCost.length === 0 ? (
          <p className="mt-4 text-sm text-slate-500">Chưa có lượt gọi AI nào trong khoảng thời gian này.</p>
        ) : (
          <div className="mt-4 h-64">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={dailyCost} margin={{ top: 8, right: 8, bottom: 0, left: -8 }} barCategoryGap={2}>
                <CartesianGrid stroke="#E2E8F0" vertical={false} />
                <XAxis
                  dataKey="label"
                  tick={{ fontSize: 12, fill: '#64748B' }}
                  tickLine={false}
                  axisLine={{ stroke: '#CBD5E1' }}
                  minTickGap={16}
                />
                <YAxis tickFormatter={(v) => `$${v}`} tick={{ fontSize: 12, fill: '#64748B' }} tickLine={false} axisLine={false} />
                <Tooltip
                  cursor={{ fill: '#F1F5F9' }}
                  formatter={(v, _n, item) => [
                    `${usd(Number(v), 4)} · ${Number(item.payload.tokens).toLocaleString('vi-VN')} token`,
                    'Chi phí',
                  ]}
                  labelStyle={{ color: '#0F172A', fontWeight: 600 }}
                  contentStyle={{ borderRadius: 8, borderColor: '#E2E8F0', fontSize: 13 }}
                />
                <Bar dataKey="costUsd" fill="#0d9488" radius={[4, 4, 0, 0]} maxBarSize={28} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        )}
      </section>

      {/* Cost by feature */}
      <section className="bg-white rounded-2xl border border-slate-200 overflow-hidden">
        <h2 className="px-5 py-4 font-semibold text-slate-900">Theo tính năng</h2>
        {loading ? (
          <Skeleton className="mx-5 mb-5 h-24" />
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm min-w-[560px]">
              <thead>
                <tr className="bg-slate-50 text-left text-[11px] uppercase tracking-wider text-slate-500">
                  <th className="py-2.5 px-5 font-semibold">Tính năng</th>
                  <th className="py-2.5 px-3 font-semibold text-right">Lượt gọi</th>
                  <th className="py-2.5 px-3 font-semibold text-right">Token</th>
                  <th className="py-2.5 px-5 font-semibold text-right">Chi phí</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {services.length === 0 ? (
                  <tr>
                    <td colSpan={4} className="py-4 px-5 text-slate-500">
                      Chưa có dữ liệu.
                    </td>
                  </tr>
                ) : (
                  services.map((s) => {
                    const meta = AI_SERVICE_LABEL[s.service];
                    return (
                      <tr key={s.service}>
                        <td className="py-3 px-5">
                          <p className="font-medium text-slate-900">{meta?.label ?? s.service}</p>
                          <p className="text-xs font-code text-slate-500">{s.service}</p>
                        </td>
                        <td className="py-3 px-3 text-right tabular-nums text-slate-800">
                          {s.requests.toLocaleString('vi-VN')}
                        </td>
                        <td className="py-3 px-3 text-right tabular-nums text-slate-800">{compact(s.tokens)}</td>
                        <td className="py-3 px-5 text-right tabular-nums">
                          <p className="font-semibold text-slate-900">{usd(Number(s.costUsd))}</p>
                          <p className="text-xs text-slate-500">
                            {totalUsd > 0 ? `${Math.round((Number(s.costUsd) / totalUsd) * 100)}%` : '—'}
                          </p>
                        </td>
                      </tr>
                    );
                  })
                )}
              </tbody>
              {services.length > 0 && (
                <tfoot>
                  <tr className="border-t border-slate-200 bg-slate-50 font-semibold text-slate-900">
                    <td className="py-3 px-5">Tổng</td>
                    <td className="py-3 px-3 text-right tabular-nums">
                      {(usage?.totalRequests ?? 0).toLocaleString('vi-VN')}
                    </td>
                    <td className="py-3 px-3 text-right tabular-nums">{compact(usage?.totalTokens ?? 0)}</td>
                    <td className="py-3 px-5 text-right tabular-nums">{usd(totalUsd)}</td>
                  </tr>
                </tfoot>
              )}
            </table>
          </div>
        )}
        {!loading && usage && (
          <p className="px-5 py-3 border-t border-slate-200 text-sm text-slate-600">
            Tỉ lệ lỗi gọi AI:{' '}
            <strong className="text-slate-900">
              {(usage.errorRatePercent ?? 0).toLocaleString('vi-VN', { maximumFractionDigits: 1 })}%
            </strong>
            . Khi mô hình AI lỗi, hệ thống chuyển sang mô hình dự phòng hoặc chế độ ngoại tuyến.
          </p>
        )}
      </section>

      {/* Recent red flags */}
      <section className="bg-white rounded-2xl border border-slate-200 overflow-hidden">
        <div className="flex items-center justify-between gap-3 px-5 py-4">
          <div>
            <h2 className="font-semibold text-slate-900">Cảnh báo đỏ gần đây</h2>
            <p className="text-sm text-slate-500">Do bộ lọc quy tắc phát hiện, trước khi gọi AI</p>
          </div>
          <Link to="/admin/triage" className="text-sm font-medium text-teal-700 underline underline-offset-2">
            Xem các phiên
          </Link>
        </div>
        {triageView.emergencies.length === 0 ? (
          <p className="px-5 pb-5 text-sm text-slate-500">Không có cảnh báo đỏ trong {days} ngày qua.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm min-w-[560px]">
              <thead>
                <tr className="bg-slate-50 text-left text-[11px] uppercase tracking-wider text-slate-500">
                  <th className="py-2.5 px-5 font-semibold">Thời gian</th>
                  <th className="py-2.5 px-3 font-semibold">Bệnh nhân</th>
                  <th className="py-2.5 px-5 font-semibold">Triệu chứng</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {[...triageView.emergencies]
                  .sort((a, b) => (a.createdAt < b.createdAt ? 1 : -1))
                  .slice(0, 8)
                  .map((s) => (
                    <tr key={s.id}>
                      <td className="py-3 px-5 text-slate-700 whitespace-nowrap">
                        {new Date(s.createdAt).toLocaleString('vi-VN')}
                      </td>
                      <td className="py-3 px-3 font-medium text-slate-900">{s.patientName || '—'}</td>
                      <td className="py-3 px-5 text-slate-700">
                        {s.symptomsText.length > 90 ? `${s.symptomsText.slice(0, 90)}…` : s.symptomsText}
                      </td>
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* AI Execution & Model Rotation Trace Table */}
      <AiTraceTable days={days} />
    </div>
  );
};

const Tile: React.FC<{ label: string; value: string; loading: boolean; children?: React.ReactNode }> = ({
  label,
  value,
  loading,
  children,
}) => (
  <div className="bg-white rounded-2xl border border-slate-200 p-4">
    <p className="text-sm text-slate-600">{label}</p>
    {loading ? (
      <Skeleton className="mt-2 h-8 w-20" />
    ) : (
      <p className="mt-1 font-display text-3xl font-bold text-slate-900 tabular-nums">{value}</p>
    )}
    {!loading && children && <p className="mt-1 text-xs text-slate-500">{children}</p>}
  </div>
);

const Mini: React.FC<{ label: string; value: string | null }> = ({ label, value }) => (
  <div className="p-3 rounded-xl bg-slate-50">
    <p className="text-xs text-slate-500">{label}</p>
    {value === null ? (
      <Skeleton className="mt-1 h-6 w-16" />
    ) : (
      <p className="mt-0.5 text-xl font-bold text-slate-900 tabular-nums">{value}</p>
    )}
  </div>
);
