import React, { useEffect, useState } from 'react';
import {
  Activity,
  BookOpen,
  CheckCircle2,
  ExternalLink,
  HeartPulse,
  Info,
  Scale,
  Stethoscope,
  X,
} from 'lucide-react';
import {
  CLINICAL_GUIDELINES,
  type BloodPressureEvaluation,
  type BmiEvaluation,
  type HeartRateEvaluation,
  type News2Evaluation,
  type News2SubScores,
  type SpO2Evaluation,
} from '../../utils/clinicalStaging';

export type ClinicalReferenceTab = 'news2' | 'bp' | 'bmi' | 'aux';

export interface ClinicalReferenceModalProps {
  open: boolean;
  initialTab: ClinicalReferenceTab;
  onClose: () => void;
  vitals: {
    bpSystolic: string;
    bpDiastolic: string;
    heartRate: string;
    temperature: string;
    spO2: string;
    respiratoryRate: string;
    height: string;
    weight: string;
  };
  bpEvaluation: BloodPressureEvaluation;
  bmiEvaluation: BmiEvaluation;
  spo2Evaluation: SpO2Evaluation;
  hrEvaluation: HeartRateEvaluation;
  news2Evaluation: News2Evaluation;
}

function parseNumeric(raw: string): number | null {
  if (!raw || !raw.trim()) return null;
  const n = Number(raw.trim().replace(',', '.'));
  return Number.isFinite(n) ? n : null;
}

/**
 * Returns the column index (0..6 corresponding to scores [3, 2, 1, 0, 1, 2, 3])
 * for the patient's entered physiological parameter, or null if not entered.
 */
function getActiveNews2ColumnIndex(
  key: keyof News2SubScores,
  vitals: ClinicalReferenceModalProps['vitals']
): number | null {
  switch (key) {
    case 'respiratoryRate': {
      const rr = parseNumeric(vitals.respiratoryRate) ?? 16;
      if (rr <= 8) return 0;
      if (rr <= 11) return 2;
      if (rr <= 20) return 3;
      if (rr <= 24) return 5;
      return 6;
    }
    case 'spO2': {
      const v = parseNumeric(vitals.spO2);
      if (v === null) return null;
      if (v <= 91) return 0;
      if (v <= 93) return 1;
      if (v <= 95) return 2;
      return 3;
    }
    case 'systolicBp': {
      const v = parseNumeric(vitals.bpSystolic);
      if (v === null) return null;
      if (v <= 90) return 0;
      if (v <= 100) return 1;
      if (v <= 110) return 2;
      if (v <= 219) return 3;
      return 6;
    }
    case 'heartRate': {
      const v = parseNumeric(vitals.heartRate);
      if (v === null) return null;
      if (v <= 40) return 0;
      if (v <= 50) return 2;
      if (v <= 90) return 3;
      if (v <= 110) return 4;
      if (v <= 130) return 5;
      return 6;
    }
    case 'temperature': {
      const v = parseNumeric(vitals.temperature);
      if (v === null) return null;
      if (v <= 35.0) return 0;
      if (v <= 36.0) return 2;
      if (v <= 38.0) return 3;
      if (v <= 39.0) return 4;
      return 5;
    }
  }
}

export const ClinicalReferenceModal: React.FC<ClinicalReferenceModalProps> = ({
  open,
  initialTab,
  onClose,
  vitals,
  bpEvaluation,
  bmiEvaluation,
  spo2Evaluation,
  hrEvaluation,
  news2Evaluation,
}) => {
  const [activeTab, setActiveTab] = useState<ClinicalReferenceTab>(initialTab);

  useEffect(() => {
    if (open) {
      setActiveTab(initialTab);
    }
  }, [open, initialTab]);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.stopPropagation();
        onClose();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [open, onClose]);

  if (!open) return null;

  const tabs: Array<{ id: ClinicalReferenceTab; label: string; icon: React.ReactNode }> = [
    { id: 'news2', label: 'NEWS-2 (RCP UK)', icon: <Activity className="w-3.5 h-3.5" /> },
    { id: 'bp', label: 'Huyết áp (VNHA/ESC)', icon: <HeartPulse className="w-3.5 h-3.5" /> },
    { id: 'bmi', label: 'BMI (WHO Châu Á / BYT)', icon: <Scale className="w-3.5 h-3.5" /> },
    { id: 'aux', label: 'SpO₂ & Nhịp tim (BTS/AHA)', icon: <Stethoscope className="w-3.5 h-3.5" /> },
  ];

  const activeNews2TierKey =
    news2Evaluation.riskLevel === 'HIGH'
      ? 'HIGH'
      : news2Evaluation.riskLevel === 'MEDIUM'
      ? news2Evaluation.hasSingleScore3 && news2Evaluation.totalScore < 5
        ? 'MEDIUM_SINGLE'
        : 'MEDIUM'
      : 'LOW';

  return (
    <div
      className="fixed inset-0 z-[60] flex items-center justify-center p-2 sm:p-4 bg-slate-900/60 backdrop-blur-xs animate-fadeIn"
      onClick={onClose}
    >
      <div
        role="dialog"
        aria-modal="true"
        aria-labelledby="clinical-ref-modal-title"
        data-testid="clinical-reference-modal"
        onClick={(e) => e.stopPropagation()}
        className="bg-white w-full max-w-5xl rounded-3xl border border-slate-200 shadow-2xl overflow-hidden max-h-[92vh] flex flex-col animate-scaleUp"
      >
        {/* Header */}
        <div className="bg-slate-900 text-white px-6 py-4 flex items-center justify-between gap-4 shrink-0 border-b border-slate-800">
          <div className="flex items-center gap-3">
            <div className="w-10 h-10 rounded-xl bg-teal-500/20 text-teal-300 border border-teal-500/30 flex items-center justify-center shrink-0">
              <BookOpen className="w-5 h-5" />
            </div>
            <div>
              <div className="text-[10px] uppercase font-bold text-teal-300 tracking-wider">
                Evidence-Based Clinical Reference
              </div>
              <h3 id="clinical-ref-modal-title" className="text-base sm:text-lg font-black text-white">
                Bảng Ngưỡng Phân Độ &amp; Dẫn Chứng Y Khoa Chính Thống
              </h3>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            data-testid="close-clinical-reference"
            className="text-slate-400 hover:text-white p-2 rounded-xl bg-slate-800 hover:bg-slate-700 transition cursor-pointer"
            title="Đóng bảng dẫn chứng (Esc)"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Navigation Tabs */}
        <div className="px-6 pt-3 bg-slate-50 border-b border-slate-200 flex flex-wrap items-center gap-2 shrink-0">
          {tabs.map((tab) => (
            <button
              key={tab.id}
              type="button"
              onClick={() => setActiveTab(tab.id)}
              data-testid={`ref-tab-${tab.id}`}
              className={`pb-2.5 px-3 text-xs font-bold border-b-2 transition flex items-center gap-1.5 cursor-pointer ${
                activeTab === tab.id
                  ? 'border-teal-600 text-teal-800'
                  : 'border-transparent text-slate-600 hover:text-slate-900'
              }`}
            >
              {tab.icon}
              <span>{tab.label}</span>
            </button>
          ))}
        </div>

        {/* Body */}
        <div className="flex-1 overflow-y-auto p-5 sm:p-6 space-y-5 text-xs text-slate-800">
          {/* TAB 1: NEWS-2 */}
          {activeTab === 'news2' && (
            <div className="space-y-4">
              {/* Official Citation Card */}
              <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 flex flex-wrap items-start justify-between gap-3">
                <div className="space-y-1 max-w-3xl">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-teal-700">
                    Tổ chức ban hành: {CLINICAL_GUIDELINES.news2.organization}
                  </div>
                  <h4 className="font-black text-sm text-slate-900">
                    {CLINICAL_GUIDELINES.news2.title}
                  </h4>
                  <p className="text-[11px] text-slate-600">
                    Tài liệu chuẩn: <span className="font-medium text-slate-800">{CLINICAL_GUIDELINES.news2.documentName}</span>
                  </p>
                </div>
                <a
                  href={CLINICAL_GUIDELINES.news2.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-white border border-slate-300 hover:border-teal-500 text-teal-700 font-bold text-[11px] transition shrink-0"
                >
                  <span>Nguồn RCP UK</span>
                  <ExternalLink className="w-3.5 h-3.5" />
                </a>
              </div>

              {/* Current Patient Summary */}
              <div className={`p-4 rounded-2xl border ${news2Evaluation.bgClass} ${news2Evaluation.borderClass}`}>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-bold text-slate-700">Kết quả bệnh nhân hiện tại:</span>
                    <span className="font-mono font-black text-sm text-slate-900">
                      {news2Evaluation.totalScore} / 20 điểm
                    </span>
                    <span className={`px-2.5 py-0.5 rounded-full text-[11px] font-black ${news2Evaluation.badgeClass}`}>
                      {news2Evaluation.label}
                    </span>
                  </div>
                  {news2Evaluation.hasSingleScore3 && (
                    <span className="text-[10px] font-bold px-2.5 py-0.5 rounded-lg bg-amber-100 text-amber-900 border border-amber-300">
                      Kích hoạt quy tắc: Có chỉ số đơn lẻ đạt 3 điểm
                    </span>
                  )}
                </div>
                <p className={`mt-1.5 text-[11px] font-medium ${news2Evaluation.textClass}`}>
                  {news2Evaluation.recommendation}
                </p>
              </div>

              {/* Full NEWS-2 Scoring Matrix */}
              <div>
                <h5 className="font-bold text-slate-900 text-xs uppercase tracking-wider mb-2">
                  Ma Trận Chấm Điểm Sinh Hiệu NEWS-2 (Scale 1)
                </h5>
                <div className="border border-slate-200 rounded-2xl overflow-x-auto">
                  <table className="w-full text-center border-collapse">
                    <thead>
                      <tr className="bg-slate-100 text-slate-700 border-b border-slate-200 text-[11px] font-bold">
                        <th className="p-2.5 text-left min-w-[140px]">Thông số sinh hiệu</th>
                        <th className="p-2 bg-rose-100/80 text-rose-900 min-w-[78px]">+3đ</th>
                        <th className="p-2 bg-amber-100/80 text-amber-900 min-w-[78px]">+2đ</th>
                        <th className="p-2 bg-yellow-100/80 text-yellow-900 min-w-[78px]">+1đ</th>
                        <th className="p-2 bg-emerald-100/70 text-emerald-900 min-w-[92px]">0đ (Bình thường)</th>
                        <th className="p-2 bg-yellow-100/80 text-yellow-900 min-w-[78px]">+1đ</th>
                        <th className="p-2 bg-amber-100/80 text-amber-900 min-w-[78px]">+2đ</th>
                        <th className="p-2 bg-rose-100/80 text-rose-900 min-w-[78px]">+3đ</th>
                        <th className="p-2.5 text-left min-w-[150px] bg-slate-50">Giá trị đang nhập</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-200 text-[11px]">
                      {CLINICAL_GUIDELINES.news2.matrix.map((row) => {
                        const activeCol = getActiveNews2ColumnIndex(row.key, vitals);
                        const subScore = news2Evaluation.subScores[row.key];
                        const reason = news2Evaluation.subScoreReasons[row.key];
                        return (
                          <tr key={row.key} className="hover:bg-slate-50/70">
                            <td className="p-2.5 text-left font-bold text-slate-800">
                              {row.label}
                              <span className="block text-[10px] font-normal text-slate-500">({row.unit})</span>
                            </td>
                            {row.cells.map((cell, colIdx) => {
                              const isMatched = activeCol === colIdx;
                              const scoreVal = CLINICAL_GUIDELINES.news2.scoreColumns[colIdx];
                              const matchedClass =
                                scoreVal === 3
                                  ? 'bg-rose-600 text-white font-black ring-2 ring-rose-300'
                                  : scoreVal === 2
                                  ? 'bg-amber-500 text-white font-black ring-2 ring-amber-200'
                                  : scoreVal === 1
                                  ? 'bg-yellow-500 text-white font-black ring-2 ring-yellow-200'
                                  : 'bg-emerald-600 text-white font-black ring-2 ring-emerald-200';
                              return (
                                <td
                                  key={colIdx}
                                  className={`p-2 font-mono transition ${
                                    isMatched
                                      ? matchedClass
                                      : cell === '—'
                                      ? 'text-slate-300 bg-slate-50/40'
                                      : 'text-slate-700'
                                  }`}
                                >
                                  {cell}
                                </td>
                              );
                            })}
                            <td className="p-2.5 text-left bg-slate-50/80">
                              <div className="font-mono font-bold text-slate-900">
                                {subScore} điểm
                              </div>
                              <div className="text-[10px] text-slate-600">{reason}</div>
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              </div>

              {/* Risk Escalation Thresholds */}
              <div>
                <h5 className="font-bold text-slate-900 text-xs uppercase tracking-wider mb-2">
                  Ngưỡng Phân Tầng Nguy Cơ &amp; Phản Ứng Lâm Sàng (RCP Clinical Response)
                </h5>
                <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
                  {CLINICAL_GUIDELINES.news2.riskTiers.map((tier) => {
                    const isCurrent = activeNews2TierKey === tier.riskLevel;
                    return (
                      <div
                        key={tier.riskLevel}
                        className={`p-3 rounded-xl border transition ${
                          isCurrent
                            ? 'bg-teal-50/80 border-teal-500 ring-2 ring-teal-500/20'
                            : 'bg-white border-slate-200'
                        }`}
                      >
                        <div className="flex items-center justify-between gap-2">
                          <span className="font-bold text-slate-900">{tier.range}</span>
                          {isCurrent && (
                            <span className="px-2 py-0.5 rounded-full bg-teal-600 text-white text-[10px] font-bold">
                              Hiện tại
                            </span>
                          )}
                        </div>
                        <div className="text-[11px] font-semibold text-teal-800 mt-0.5">{tier.label}</div>
                        <p className="text-[11px] text-slate-600 mt-1">{tier.action}</p>
                      </div>
                    );
                  })}
                </div>
              </div>

              {/* Scope Transparency Box */}
              <div className="p-3.5 rounded-2xl bg-amber-50/70 border border-amber-200 flex items-start gap-2.5 text-[11px] text-amber-950">
                <Info className="w-4 h-4 text-amber-700 shrink-0 mt-0.5" />
                <div>
                  <span className="font-bold">Lưu ý phạm vi áp dụng tại phòng khám ngoại trú: </span>
                  <span>{CLINICAL_GUIDELINES.news2.scopeNote}</span>
                </div>
              </div>
            </div>
          )}

          {/* TAB 2: BLOOD PRESSURE */}
          {activeTab === 'bp' && (
            <div className="space-y-4">
              <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 flex flex-wrap items-start justify-between gap-3">
                <div className="space-y-1 max-w-3xl">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-teal-700">
                    Tổ chức ban hành: {CLINICAL_GUIDELINES.bp.organization}
                  </div>
                  <h4 className="font-black text-sm text-slate-900">
                    {CLINICAL_GUIDELINES.bp.title}
                  </h4>
                  <p className="text-[11px] text-slate-600">
                    Tài liệu chuẩn: <span className="font-medium text-slate-800">{CLINICAL_GUIDELINES.bp.documentName}</span>
                  </p>
                </div>
                <a
                  href={CLINICAL_GUIDELINES.bp.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-white border border-slate-300 hover:border-teal-500 text-teal-700 font-bold text-[11px] transition shrink-0"
                >
                  <span>Hội Tim Mạch VNHA</span>
                  <ExternalLink className="w-3.5 h-3.5" />
                </a>
              </div>

              <div className={`p-4 rounded-2xl border ${bpEvaluation.bgClass} ${bpEvaluation.borderClass}`}>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-bold text-slate-700">Huyết áp hiện tại:</span>
                    <span className="font-mono font-black text-sm text-slate-900">
                      {vitals.bpSystolic || '--'}/{vitals.bpDiastolic || '--'} mmHg
                    </span>
                    <span className={`px-2.5 py-0.5 rounded-full text-[11px] font-black ${bpEvaluation.badgeBgClass} ${bpEvaluation.badgeTextClass}`}>
                      {bpEvaluation.badgeText}
                    </span>
                  </div>
                  <span className="text-[11px] font-semibold text-slate-700">
                    Tiêu chí khớp: <strong className="font-mono">{bpEvaluation.matchedRule}</strong>
                  </span>
                </div>
                <p className={`mt-1.5 text-[11px] font-medium ${bpEvaluation.textClass}`}>
                  {bpEvaluation.advice}
                </p>
              </div>

              <div className="border border-slate-200 rounded-2xl overflow-hidden">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="bg-slate-100 text-slate-700 border-b border-slate-200 text-[11px] font-bold">
                      <th className="p-3">Phân độ huyết áp</th>
                      <th className="p-3 text-center">HA tâm thu — SBP (mmHg)</th>
                      <th className="p-3 text-center">Điều kiện</th>
                      <th className="p-3 text-center">HA tâm trương — DBP (mmHg)</th>
                      <th className="p-3 text-center">Trạng thái BN</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-200 text-[11px]">
                    {CLINICAL_GUIDELINES.bp.rows.map((row) => {
                      const isCurrent = bpEvaluation.stage === row.stage;
                      return (
                        <tr
                          key={row.stage}
                          className={isCurrent ? 'bg-teal-50/90 font-semibold' : 'hover:bg-slate-50'}
                        >
                          <td className="p-3 text-slate-900 font-bold">{row.label}</td>
                          <td className="p-3 text-center font-mono text-slate-800">{row.sbp}</td>
                          <td className="p-3 text-center text-slate-500">{row.logic}</td>
                          <td className="p-3 text-center font-mono text-slate-800">{row.dbp}</td>
                          <td className="p-3 text-center">
                            {isCurrent ? (
                              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-teal-600 text-white text-[10px] font-bold">
                                <CheckCircle2 className="w-3 h-3" /> Hiện tại
                              </span>
                            ) : (
                              <span className="text-slate-300">—</span>
                            )}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>

              <div className="p-3.5 rounded-2xl bg-slate-50 border border-slate-200 flex items-start gap-2.5 text-[11px] text-slate-700">
                <Info className="w-4 h-4 text-teal-600 shrink-0 mt-0.5" />
                <span>{CLINICAL_GUIDELINES.bp.ruleNote}</span>
              </div>
            </div>
          )}

          {/* TAB 3: BMI */}
          {activeTab === 'bmi' && (
            <div className="space-y-4">
              <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 flex flex-wrap items-start justify-between gap-3">
                <div className="space-y-1 max-w-3xl">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-teal-700">
                    Tổ chức ban hành: {CLINICAL_GUIDELINES.bmi.organization}
                  </div>
                  <h4 className="font-black text-sm text-slate-900">
                    {CLINICAL_GUIDELINES.bmi.title}
                  </h4>
                  <p className="text-[11px] text-slate-600">
                    Tài liệu chuẩn: <span className="font-medium text-slate-800">{CLINICAL_GUIDELINES.bmi.documentName}</span>
                  </p>
                </div>
                <a
                  href={CLINICAL_GUIDELINES.bmi.url}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-white border border-slate-300 hover:border-teal-500 text-teal-700 font-bold text-[11px] transition shrink-0"
                >
                  <span>WHO WPRO Report</span>
                  <ExternalLink className="w-3.5 h-3.5" />
                </a>
              </div>

              <div className={`p-4 rounded-2xl border ${bmiEvaluation.bgClass} ${bmiEvaluation.borderClass}`}>
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-bold text-slate-700">Thể trạng hiện tại:</span>
                    <span className="font-mono font-black text-sm text-slate-900">
                      BMI {bmiEvaluation.bmi || '--'} kg/m²
                    </span>
                    <span className={`px-2.5 py-0.5 rounded-full text-[11px] font-black ${bmiEvaluation.badgeBgClass} ${bmiEvaluation.badgeTextClass}`}>
                      {bmiEvaluation.badgeText}
                    </span>
                  </div>
                  <span className="text-[11px] font-semibold text-slate-700">
                    Tiêu chí khớp: <strong className="font-mono">{bmiEvaluation.matchedRule}</strong>
                  </span>
                </div>
                <p className={`mt-1.5 text-[11px] font-medium ${bmiEvaluation.textClass}`}>
                  Công thức: <span className="font-mono">{CLINICAL_GUIDELINES.bmi.formula}</span> — {bmiEvaluation.advice}
                </p>
              </div>

              <div className="border border-slate-200 rounded-2xl overflow-hidden">
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="bg-slate-100 text-slate-700 border-b border-slate-200 text-[11px] font-bold">
                      <th className="p-3">Phân loại (WHO Châu Á / IDI &amp; WPRO)</th>
                      <th className="p-3 text-center">Ngưỡng BMI</th>
                      <th className="p-3">Nguy cơ bệnh kèm theo</th>
                      <th className="p-3 text-center">Trạng thái BN</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-200 text-[11px]">
                    {CLINICAL_GUIDELINES.bmi.rows.map((row) => {
                      const isCurrent = bmiEvaluation.stage === row.stage;
                      return (
                        <tr
                          key={row.stage}
                          className={isCurrent ? 'bg-teal-50/90 font-semibold' : 'hover:bg-slate-50'}
                        >
                          <td className="p-3 font-bold text-slate-900">{row.label}</td>
                          <td className="p-3 text-center font-mono text-slate-800">{row.range}</td>
                          <td className="p-3 text-slate-600">{row.risk}</td>
                          <td className="p-3 text-center">
                            {isCurrent ? (
                              <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-teal-600 text-white text-[10px] font-bold">
                                <CheckCircle2 className="w-3 h-3" /> Hiện tại
                              </span>
                            ) : (
                              <span className="text-slate-300">—</span>
                            )}
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>

              <div className="p-3.5 rounded-2xl bg-slate-50 border border-slate-200 flex items-start gap-2.5 text-[11px] text-slate-700">
                <Info className="w-4 h-4 text-teal-600 shrink-0 mt-0.5" />
                <span>{CLINICAL_GUIDELINES.bmi.rationale}</span>
              </div>
            </div>
          )}

          {/* TAB 4: SPO2 & HEART RATE */}
          {activeTab === 'aux' && (
            <div className="space-y-5">
              {/* SpO2 */}
              <div className="space-y-3">
                <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 flex flex-wrap items-start justify-between gap-3">
                  <div className="space-y-1 max-w-3xl">
                    <div className="text-[10px] font-bold uppercase tracking-wider text-teal-700">
                      Tổ chức ban hành: {CLINICAL_GUIDELINES.aux.spo2.organization}
                    </div>
                    <h4 className="font-black text-sm text-slate-900">
                      {CLINICAL_GUIDELINES.aux.spo2.title}
                    </h4>
                    <p className="text-[11px] text-slate-600">
                      Tài liệu chuẩn: <span className="font-medium text-slate-800">{CLINICAL_GUIDELINES.aux.spo2.documentName}</span>
                    </p>
                  </div>
                  <a
                    href={CLINICAL_GUIDELINES.aux.spo2.url}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-white border border-slate-300 hover:border-teal-500 text-teal-700 font-bold text-[11px] transition shrink-0"
                  >
                    <span>BTS Guidelines</span>
                    <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                </div>

                <div className="border border-slate-200 rounded-2xl overflow-hidden">
                  <table className="w-full text-left border-collapse">
                    <thead>
                      <tr className="bg-slate-100 text-slate-700 border-b border-slate-200 text-[11px] font-bold">
                        <th className="p-3">Mức độ SpO2</th>
                        <th className="p-3 text-center">Ngưỡng</th>
                        <th className="p-3">Ý nghĩa lâm sàng</th>
                        <th className="p-3 text-center">Giá trị BN ({vitals.spO2 ? `${vitals.spO2}%` : '--'})</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-200 text-[11px]">
                      {CLINICAL_GUIDELINES.aux.spo2.rows.map((row) => {
                        const isCurrent = Boolean(vitals.spO2) && spo2Evaluation.severity === row.severity;
                        return (
                          <tr key={row.range} className={isCurrent ? 'bg-teal-50/90 font-semibold' : ''}>
                            <td className="p-3 font-bold text-slate-900">{row.label}</td>
                            <td className="p-3 text-center font-mono text-slate-800">{row.range}</td>
                            <td className="p-3 text-slate-600">{row.note}</td>
                            <td className="p-3 text-center">
                              {isCurrent ? (
                                <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-teal-600 text-white text-[10px] font-bold">
                                  <CheckCircle2 className="w-3 h-3" /> {spo2Evaluation.matchedRule}
                                </span>
                              ) : (
                                <span className="text-slate-300">—</span>
                              )}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              </div>

              {/* Heart Rate */}
              <div className="space-y-3">
                <div className="p-4 rounded-2xl bg-slate-50 border border-slate-200 flex flex-wrap items-start justify-between gap-3">
                  <div className="space-y-1 max-w-3xl">
                    <div className="text-[10px] font-bold uppercase tracking-wider text-teal-700">
                      Tổ chức ban hành: {CLINICAL_GUIDELINES.aux.hr.organization}
                    </div>
                    <h4 className="font-black text-sm text-slate-900">
                      {CLINICAL_GUIDELINES.aux.hr.title}
                    </h4>
                    <p className="text-[11px] text-slate-600">
                      Tài liệu chuẩn: <span className="font-medium text-slate-800">{CLINICAL_GUIDELINES.aux.hr.documentName}</span>
                    </p>
                  </div>
                  <a
                    href={CLINICAL_GUIDELINES.aux.hr.url}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-white border border-slate-300 hover:border-teal-500 text-teal-700 font-bold text-[11px] transition shrink-0"
                  >
                    <span>AHA Reference</span>
                    <ExternalLink className="w-3.5 h-3.5" />
                  </a>
                </div>

                <div className="border border-slate-200 rounded-2xl overflow-hidden">
                  <table className="w-full text-left border-collapse">
                    <thead>
                      <tr className="bg-slate-100 text-slate-700 border-b border-slate-200 text-[11px] font-bold">
                        <th className="p-3">Phân loại nhịp tim</th>
                        <th className="p-3 text-center">Ngưỡng</th>
                        <th className="p-3">Ý nghĩa lâm sàng</th>
                        <th className="p-3 text-center">Giá trị BN ({vitals.heartRate ? `${vitals.heartRate} bpm` : '--'})</th>
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-200 text-[11px]">
                      {CLINICAL_GUIDELINES.aux.hr.rows.map((row) => {
                        const isCurrent = Boolean(vitals.heartRate) && hrEvaluation.severity === row.severity;
                        return (
                          <tr key={row.range} className={isCurrent ? 'bg-teal-50/90 font-semibold' : ''}>
                            <td className="p-3 font-bold text-slate-900">{row.label}</td>
                            <td className="p-3 text-center font-mono text-slate-800">{row.range}</td>
                            <td className="p-3 text-slate-600">{row.note}</td>
                            <td className="p-3 text-center">
                              {isCurrent ? (
                                <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-teal-600 text-white text-[10px] font-bold">
                                  <CheckCircle2 className="w-3 h-3" /> {hrEvaluation.matchedRule}
                                </span>
                              ) : (
                                <span className="text-slate-300">—</span>
                              )}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              </div>
            </div>
          )}
        </div>

        {/* Footer */}
        <div className="px-6 py-3 bg-slate-50 border-t border-slate-200 flex flex-wrap items-center justify-between gap-3 shrink-0 text-[11px] text-slate-600">
          <span>
            Hệ thống tính toán bằng quy tắc y khoa tất định (deterministic rule-based), không qua suy đoán AI.
          </span>
          <button
            type="button"
            onClick={onClose}
            className="px-4 py-1.5 rounded-xl bg-slate-900 hover:bg-slate-800 text-white font-bold transition cursor-pointer"
          >
            Đóng
          </button>
        </div>
      </div>
    </div>
  );
};
