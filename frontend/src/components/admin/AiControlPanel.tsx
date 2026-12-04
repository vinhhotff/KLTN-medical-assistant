import React, { useCallback, useEffect, useState } from 'react';
import { Cpu, Power, RefreshCw, ShieldCheck, Info } from 'lucide-react';
import { api } from '../../services/api';
import { Skeleton, cn } from '../ui';
import { getApiErrorMessage } from '../../utils/apiError';
import type { AiSystemMode } from '../../types/admin';

interface AiControlPanelProps {
  compact?: boolean;
}

const MODE_BADGE: Record<string, { label: string; cls: string }> = {
  ONLINE: { label: 'LLM Online (Gemini + Dự phòng)', cls: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  DEGRADED: { label: 'LLM Dự phòng (1 tầng đang tắt)', cls: 'bg-amber-50 text-amber-800 border-amber-200' },
  OFFLINE: { label: 'Offline Engine (0₫ / Không gọi LLM)', cls: 'bg-slate-100 text-slate-700 border-slate-300' },
};

export const AiControlPanel: React.FC<AiControlPanelProps> = ({ compact = false }) => {
  const [mode, setMode] = useState<AiSystemMode | null>(null);
  const [loading, setLoading] = useState(true);
  const [updatingKey, setUpdatingKey] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);
  const [error, setError] = useState<string | null>(null);

  const loadMode = useCallback(async () => {
    try {
      setLoading(true);
      setError(null);
      const res = await api.get('/system/ai-mode');
      setMode(res.data?.data ?? null);
    } catch (err) {
      setError(getApiErrorMessage(err, 'Không tải được trạng thái động cơ AI.'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    void loadMode();
  }, [loadMode]);

  const applyControl = async (key: string, payload: Record<string, boolean>) => {
    try {
      setUpdatingKey(key);
      setError(null);
      setNotice(null);
      const res = await api.post('/system/ai-mode/control', payload);
      if (res.data?.data) {
        setMode(res.data.data);
        setNotice(res.data.data.message || 'Đã cập nhật cấu hình AI thành công.');
      }
    } catch (err) {
      setError(getApiErrorMessage(err, 'Không thể thay đổi trạng thái AI.'));
    } finally {
      setUpdatingKey(null);
    }
  };

  const syncVectors = async () => {
    try {
      setUpdatingKey('sync');
      setError(null);
      setNotice(null);
      const res = await api.post('/system/ai-mode/sync-vectors');
      if (res.data?.data) {
        setMode(res.data.data);
        setNotice(res.data.data.message || 'Đã đồng bộ vector bác sĩ.');
      }
    } catch (err) {
      setError(getApiErrorMessage(err, 'Không thể đồng bộ vector bác sĩ.'));
    } finally {
      setUpdatingKey(null);
    }
  };

  const isAllOffline = Boolean(mode?.forceOfflineLlm && mode?.forcedOfflineSimulation);
  const llmKey = mode?.llmMode && MODE_BADGE[mode.llmMode] ? mode.llmMode : (mode?.onlineNeuralActive ? 'ONLINE' : 'OFFLINE');
  const badge = MODE_BADGE[llmKey] ?? MODE_BADGE.OFFLINE;

  if (compact) {
    return (
      <section className="bg-white rounded-2xl border border-slate-200 p-4 sm:px-5 flex flex-wrap items-center justify-between gap-3">
        <div className="flex flex-wrap items-center gap-3">
          <span className="inline-flex items-center gap-1.5 text-sm font-semibold text-slate-900">
            <Cpu className="w-4 h-4 text-teal-600" />
            Trạng thái AI hiện tại:
          </span>
          {loading ? (
            <Skeleton className="h-6 w-48" />
          ) : mode ? (
            <>
              <span className={cn('px-2.5 py-1 rounded-full text-xs font-semibold border', badge.cls)}>
                {badge.label}
              </span>
              <span className="text-xs text-slate-600">
                Gemini: <strong>{mode.geminiActive ? 'Bật' : 'Tắt'}</strong> · OpenRouter:{' '}
                <strong>{mode.openRouterActive ? 'Bật' : 'Tắt'}</strong> · Vector:{' '}
                <strong>{mode.onlineNeuralActive ? 'Neural Online' : 'Offline Hashing'}</strong>
              </span>
            </>
          ) : null}
        </div>
        {mode && (
          <button
            type="button"
            disabled={updatingKey !== null}
            onClick={() => void applyControl('all', { allOffline: !isAllOffline })}
            className={cn(
              'inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold border cursor-pointer disabled:opacity-50 transition-colors',
              isAllOffline
                ? 'bg-emerald-600 text-white border-emerald-600 hover:bg-emerald-700'
                : 'bg-white text-slate-800 border-slate-300 hover:bg-slate-50',
            )}
          >
            <Power className="w-3.5 h-3.5" />
            {isAllOffline ? 'Bật lại toàn bộ AI' : 'Ép chế độ Offline'}
          </button>
        )}
      </section>
    );
  }

  return (
    <section className="bg-white rounded-2xl border border-slate-200 p-5 space-y-4">
      <div className="flex flex-wrap items-start justify-between gap-3">
        <div>
          <div className="flex flex-wrap items-center gap-2.5">
            <h2 className="font-semibold text-slate-900 flex items-center gap-2">
              <Cpu className="w-4 h-4 text-teal-600" />
              Điều khiển chế độ AI (Runtime)
            </h2>
            {mode && (
              <span className={cn('px-2.5 py-0.5 rounded-full text-xs font-semibold border', badge.cls)}>
                {badge.label}
              </span>
            )}
          </div>
          <p className="mt-1 text-xs text-slate-500">
            Bật/tắt chủ động từng tầng AI ngay lập tức để kiểm thử failover hoặc tiết kiệm chi phí (có hiệu lực trên RAM cho tới khi restart backend).
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <button
            type="button"
            onClick={() => void loadMode()}
            disabled={loading || updatingKey !== null}
            className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg border border-slate-200 bg-white text-xs font-medium text-slate-700 hover:bg-slate-50 cursor-pointer disabled:opacity-50"
          >
            <RefreshCw className={cn('w-3.5 h-3.5', loading && 'animate-spin')} /> Làm mới
          </button>
          {mode && (
            <button
              type="button"
              disabled={updatingKey !== null}
              onClick={() => void applyControl('all', { allOffline: !isAllOffline })}
              className={cn(
                'inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg text-xs font-semibold border cursor-pointer disabled:opacity-50 transition-colors',
                isAllOffline
                  ? 'bg-emerald-600 text-white border-emerald-600 hover:bg-emerald-700'
                  : 'bg-rose-50 text-rose-700 border-rose-200 hover:bg-rose-100',
              )}
            >
              <Power className="w-3.5 h-3.5" />
              {isAllOffline ? 'Bật lại AI Online' : 'Tắt AI toàn bộ (Offline)'}
            </button>
          )}
        </div>
      </div>

      {error && <p className="text-xs text-rose-700 bg-rose-50 border border-rose-200 rounded-lg px-3 py-2">{error}</p>}
      {notice && <p className="text-xs text-teal-800 bg-teal-50 border border-teal-200 rounded-lg px-3 py-2">{notice}</p>}

      {loading || !mode ? (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          <Skeleton className="h-24 rounded-xl" />
          <Skeleton className="h-24 rounded-xl" />
          <Skeleton className="h-24 rounded-xl" />
        </div>
      ) : (
        <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
          {/* Priority 1: Google Gemini */}
          <div className="p-4 rounded-xl border border-slate-200 bg-slate-50/70 flex flex-col justify-between gap-3">
            <div>
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">Ưu tiên 1 · LLM chính</span>
                <span className={cn('px-2 py-0.5 rounded-full text-[11px] font-semibold', mode.geminiActive ? 'bg-emerald-100 text-emerald-700' : 'bg-slate-200 text-slate-600')}>
                  {mode.geminiActive ? 'Đang bật' : mode.forceOfflineLlm ? 'Ép Offline' : !mode.geminiConfigured ? 'Thiếu API Key' : 'Đang tắt'}
                </span>
              </div>
              <p className="mt-1 font-semibold text-slate-900">Google Gemini Direct</p>
              <p className="mt-0.5 text-xs font-code text-slate-600 truncate" title={mode.geminiModel}>
                {mode.geminiModel || 'gemini-3-flash-preview'}
              </p>
            </div>
            <button
              type="button"
              disabled={!mode.geminiConfigured || Boolean(mode.forceOfflineLlm) || updatingKey !== null}
              onClick={() => void applyControl('gemini', { geminiEnabled: !mode.geminiEnabled })}
              className="w-full px-3 py-1.5 rounded-lg border border-slate-300 bg-white text-xs font-semibold text-slate-800 hover:bg-slate-100 disabled:opacity-50 cursor-pointer"
            >
              {mode.geminiEnabled ? 'Tắt Gemini (ép xoay tua)' : 'Bật lại Gemini'}
            </button>
          </div>

          {/* Priority 2: OpenRouter Pool */}
          <div className="p-4 rounded-xl border border-slate-200 bg-slate-50/70 flex flex-col justify-between gap-3">
            <div>
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">Ưu tiên 2 · Xoay tua Free</span>
                <span className={cn('px-2 py-0.5 rounded-full text-[11px] font-semibold', mode.openRouterActive ? 'bg-emerald-100 text-emerald-700' : 'bg-slate-200 text-slate-600')}>
                  {mode.openRouterActive ? 'Sẵn sàng' : mode.forceOfflineLlm ? 'Ép Offline' : !mode.openRouterConfigured ? 'Thiếu API Key' : 'Đang tắt'}
                </span>
              </div>
              <p className="mt-1 font-semibold text-slate-900">OpenRouter Pool</p>
              <p className="mt-0.5 text-xs font-code text-slate-600 truncate" title={(mode.openRouterModels ?? []).join(', ')}>
                {(mode.openRouterModels ?? []).length > 0 ? `${mode.openRouterModels!.length} models (${mode.openRouterModels![0]})` : 'Chưa cấu hình pool'}
              </p>
            </div>
            <button
              type="button"
              disabled={!mode.openRouterConfigured || Boolean(mode.forceOfflineLlm) || updatingKey !== null}
              onClick={() => void applyControl('openrouter', { openRouterEnabled: !mode.openRouterEnabled })}
              className="w-full px-3 py-1.5 rounded-lg border border-slate-300 bg-white text-xs font-semibold text-slate-800 hover:bg-slate-100 disabled:opacity-50 cursor-pointer"
            >
              {mode.openRouterEnabled ? 'Tắt OpenRouter Pool' : 'Bật OpenRouter Pool'}
            </button>
          </div>

          {/* Vector Embedding Engine */}
          <div className="p-4 rounded-xl border border-slate-200 bg-slate-50/70 flex flex-col justify-between gap-3">
            <div>
              <div className="flex items-center justify-between gap-2">
                <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">Vector pgvector ({mode.vectorDimensions}d)</span>
                <span className={cn('px-2 py-0.5 rounded-full text-[11px] font-semibold', mode.onlineNeuralActive ? 'bg-emerald-100 text-emerald-700' : 'bg-amber-100 text-amber-800')}>
                  {mode.onlineNeuralActive ? 'Neural Online' : 'Offline Hashing'}
                </span>
              </div>
              <p className="mt-1 font-semibold text-slate-900">Embedding Engine</p>
              <p className="mt-0.5 text-xs font-code text-slate-600 truncate" title={mode.modelName}>
                {mode.modelName}
              </p>
            </div>
            <div className="flex items-center gap-2">
              <button
                type="button"
                disabled={updatingKey !== null}
                onClick={() => void applyControl('embedding', { forceOfflineEmbedding: !mode.forcedOfflineSimulation })}
                className="flex-1 px-2.5 py-1.5 rounded-lg border border-slate-300 bg-white text-xs font-semibold text-slate-800 hover:bg-slate-100 disabled:opacity-50 cursor-pointer"
              >
                {mode.forcedOfflineSimulation ? 'Bật Neural' : 'Tắt Neural'}
              </button>
              <button
                type="button"
                disabled={updatingKey !== null}
                onClick={() => void syncVectors()}
                className="px-2.5 py-1.5 rounded-lg border border-teal-200 bg-teal-50 text-xs font-semibold text-teal-800 hover:bg-teal-100 disabled:opacity-50 cursor-pointer"
              >
                Đồng bộ
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Token & Cost Formula Explainer */}
      <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200 flex items-start gap-2.5 text-xs text-slate-600">
        <Info className="w-4 h-4 text-teal-600 shrink-0 mt-0.5" />
        <div className="space-y-1">
          <p className="font-semibold text-slate-800 flex items-center gap-1.5">
            <ShieldCheck className="w-3.5 h-3.5 text-teal-600" />
            Nguồn lấy Token &amp; Công thức tính chi phí:
          </p>
          <p>
            • <strong>Số token:</strong> ưu tiên đọc trực tiếp từ phản hồi nhà cung cấp (<code className="font-code">usageMetadata</code> của Gemini / <code className="font-code">usage</code> của OpenRouter — gắn nhãn <strong>API thật</strong>); chỉ khi không có metadata mới ước lượng theo độ dài ký tự (<code className="font-code">chars/4</code>).
          </p>
          <p>
            • <strong>Đơn giá áp dụng:</strong> Gemini tính <code className="font-code">$0.00125 / 1K input</code> + <code className="font-code">$0.005 / 1K output</code>; các model <strong><code className="font-code">:free</code></strong> trên OpenRouter và <strong>Offline Engine</strong> tự động tính <strong>$0 (0₫)</strong>.
          </p>
        </div>
      </div>
    </section>
  );
};
