import React, { useCallback, useEffect, useState } from 'react';
import { RefreshCw, AlertTriangle, CheckCircle2, ArrowRightLeft } from 'lucide-react';
import { api } from '../../services/api';
import { Skeleton, cn } from '../ui';
import { getApiErrorMessage } from '../../utils/apiError';
import { AI_SERVICE_LABEL, type AiTraceItem } from '../../types/admin';

interface AiTraceTableProps {
  days: number;
}

const STATUS_BADGE: Record<string, { label: string; cls: string }> = {
  SUCCESS: { label: 'Thành công', cls: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  FALLBACK: { label: 'Xoay tua / Fallback', cls: 'bg-amber-50 text-amber-800 border-amber-200' },
  TIMEOUT: { label: 'Timeout', cls: 'bg-orange-50 text-orange-800 border-orange-200' },
  ERROR: { label: 'Lỗi', cls: 'bg-rose-50 text-rose-700 border-rose-200' },
};

const SOURCE_BADGE: Record<string, { label: string; cls: string }> = {
  PROVIDER_API: { label: 'API thật', cls: 'bg-teal-50 text-teal-700' },
  ESTIMATED: { label: 'Ước lượng', cls: 'bg-slate-100 text-slate-600' },
  LOCAL_ZERO: { label: 'Offline 0₫', cls: 'bg-slate-100 text-slate-700' },
};

const formatTime = (iso: string) => {
  try {
    return new Date(iso).toLocaleString('vi-VN', {
      day: '2-digit',
      month: '2-digit',
      hour: '2-digit',
      minute: '2-digit',
      second: '2-digit',
    });
  } catch {
    return iso;
  }
};

export const AiTraceTable: React.FC<AiTraceTableProps> = ({ days }) => {
  const [traces, setTraces] = useState<AiTraceItem[]>([]);
  const [statusFilter, setStatusFilter] = useState<string>('ALL');
  const [serviceFilter, setServiceFilter] = useState<string>('ALL');
  const [onlyRotated, setOnlyRotated] = useState<boolean>(false);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const loadTraces = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const params = new URLSearchParams({
        days: String(days),
        limit: '50',
        onlyRotated: String(onlyRotated),
      });
      if (statusFilter !== 'ALL') params.set('status', statusFilter);
      if (serviceFilter !== 'ALL') params.set('serviceType', serviceFilter);

      const res = await api.get(`/admin/ai-traces?${params.toString()}`);
      setTraces(Array.isArray(res.data?.data) ? res.data.data : []);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Không tải được nhật ký trace AI.'));
    } finally {
      setLoading(false);
    }
  }, [days, statusFilter, serviceFilter, onlyRotated]);

  useEffect(() => {
    void loadTraces();
  }, [loadTraces]);

  return (
    <section className="bg-white rounded-2xl border border-slate-200 overflow-hidden">
      <div className="px-5 py-4 border-b border-slate-100 flex flex-wrap items-center justify-between gap-3">
        <div>
          <h2 className="font-semibold text-slate-900 flex items-center gap-2">
            <ArrowRightLeft className="w-4 h-4 text-teal-600" />
            Nhật ký Trace Prompt, Lỗi &amp; Xoay tua Model
          </h2>
          <p className="mt-0.5 text-xs text-slate-500">
            Theo dõi từng lượt gọi AI: model thực chạy, chuỗi failover, lỗi API (429/408), nguồn đo token và đoạn prompt đã ẩn PII.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2">
          <select
            value={serviceFilter}
            onChange={(e) => setServiceFilter(e.target.value)}
            aria-label="Lọc theo tính năng"
            className="px-2.5 py-1.5 rounded-lg border border-slate-200 bg-white text-xs font-medium text-slate-700"
          >
            <option value="ALL">Tất cả tính năng</option>
            <option value="TRIAGE">Phân luồng (Triage)</option>
            <option value="DOCUMENT_ANALYSIS">Đọc tài liệu (OCR/RAG)</option>
          </select>

          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value)}
            aria-label="Lọc theo trạng thái AI"
            className="px-2.5 py-1.5 rounded-lg border border-slate-200 bg-white text-xs font-medium text-slate-700"
          >
            <option value="ALL">Mọi trạng thái</option>
            <option value="SUCCESS">Thành công</option>
            <option value="FALLBACK">Xoay tua / Fallback</option>
            <option value="ERROR">Lỗi</option>
            <option value="TIMEOUT">Timeout</option>
          </select>

          <label className="inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg border border-slate-200 bg-slate-50 text-xs font-medium text-slate-700 cursor-pointer select-none">
            <input
              type="checkbox"
              checked={onlyRotated}
              onChange={(e) => setOnlyRotated(e.target.checked)}
              className="rounded border-slate-300 text-teal-600 focus:ring-teal-500"
            />
            Chỉ ca xoay tua / lỗi
          </label>

          <button
            type="button"
            onClick={() => void loadTraces()}
            disabled={loading}
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 bg-white text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer disabled:opacity-50"
          >
            <RefreshCw className={cn('w-3.5 h-3.5', loading && 'animate-spin')} /> Làm mới
          </button>
        </div>
      </div>

      {error && (
        <p className="m-4 text-xs text-rose-700 bg-rose-50 border border-rose-200 rounded-lg px-3 py-2">{error}</p>
      )}

      {loading ? (
        <div className="p-5 space-y-2">
          <Skeleton className="h-12 w-full" />
          <Skeleton className="h-12 w-full" />
          <Skeleton className="h-12 w-full" />
        </div>
      ) : traces.length === 0 ? (
        <p className="px-5 py-6 text-sm text-slate-500">Chưa có bản ghi trace AI nào khớp bộ lọc trong {days} ngày qua.</p>
      ) : (
        <div className="overflow-x-auto">
          <table className="w-full text-sm min-w-[820px]">
            <thead>
              <tr className="bg-slate-50 text-left text-[11px] uppercase tracking-wider text-slate-500">
                <th className="py-2.5 px-4 font-semibold">Thời gian &amp; Tính năng</th>
                <th className="py-2.5 px-3 font-semibold">Prompt (đã ẩn PII)</th>
                <th className="py-2.5 px-3 font-semibold">Model &amp; Chuỗi xoay tua</th>
                <th className="py-2.5 px-3 font-semibold text-right">Token / Chi phí</th>
                <th className="py-2.5 px-4 font-semibold text-right">Trạng thái</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 align-top">
              {traces.map((t) => {
                const st = STATUS_BADGE[t.requestStatus] ?? STATUS_BADGE.SUCCESS;
                const src = SOURCE_BADGE[t.tokenSource ?? 'ESTIMATED'] ?? SOURCE_BADGE.ESTIMATED;
                const svc = AI_SERVICE_LABEL[t.serviceType]?.label ?? t.serviceType;
                return (
                  <tr key={t.id} className="hover:bg-slate-50/70">
                    <td className="py-3 px-4 whitespace-nowrap">
                      <p className="text-xs font-medium text-slate-900 tabular-nums">{formatTime(t.createdAt)}</p>
                      <p className="text-xs text-slate-600">{svc}</p>
                      {t.userEmail && <p className="text-[11px] text-slate-400 truncate max-w-[160px]">{t.userEmail}</p>}
                    </td>

                    <td className="py-3 px-3 max-w-[260px]">
                      {t.promptPreview ? (
                        <p className="text-xs text-slate-700 line-clamp-2 break-words" title={t.promptPreview}>
                          {t.promptPreview}
                        </p>
                      ) : (
                        <span className="text-xs text-slate-400 italic">Bản ghi tổng hợp trước V35</span>
                      )}
                    </td>

                    <td className="py-3 px-3 max-w-[300px]">
                      <div className="flex flex-wrap items-center gap-1.5">
                        <span className="text-xs font-code font-semibold text-slate-900 break-all">{t.modelName}</span>
                        {t.latencyMs != null && (
                          <span className="text-[11px] text-slate-500 tabular-nums">({t.latencyMs}ms)</span>
                        )}
                      </div>
                      {t.rotationTrace && (
                        <p className="mt-1 text-[11px] font-code text-slate-600 break-words bg-slate-100 rounded px-1.5 py-0.5">
                          {t.rotationTrace}
                        </p>
                      )}
                      {t.errorMessage && (
                        <p className="mt-1 text-[11px] text-rose-700 break-words flex items-start gap-1">
                          <AlertTriangle className="w-3.5 h-3.5 shrink-0 mt-0.5" />
                          <span>{t.errorMessage}</span>
                        </p>
                      )}
                    </td>

                    <td className="py-3 px-3 text-right whitespace-nowrap tabular-nums">
                      <p className="text-xs font-semibold text-slate-900">
                        {t.totalTokens.toLocaleString('vi-VN')} tok
                      </p>
                      <p className="text-[11px] text-slate-500">
                        {t.promptTokens}/{t.completionTokens} · ${Number(t.costUsd ?? 0).toFixed(4)}
                      </p>
                      <span className={cn('inline-block mt-0.5 px-1.5 py-0.5 rounded text-[10px] font-semibold', src.cls)}>
                        {src.label}
                      </span>
                    </td>

                    <td className="py-3 px-4 text-right whitespace-nowrap">
                      <span className={cn('inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[11px] font-semibold border', st.cls)}>
                        {t.requestStatus === 'SUCCESS' ? (
                          <CheckCircle2 className="w-3 h-3" />
                        ) : (
                          <AlertTriangle className="w-3 h-3" />
                        )}
                        {st.label}
                      </span>
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      )}
    </section>
  );
};
