import React, { useEffect, useMemo, useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  ArrowLeft,
  BookOpen,
  CheckCircle2,
  Cpu,
  Database,
  FileSpreadsheet,
  FlaskConical,
  HeartPulse,
  Layers,
  Search,
  ShieldCheck,
  Sparkles,
  Stethoscope,
} from 'lucide-react';
import { api } from '../../services/api';
import { cn } from '../../components/ui';

interface OntologySummary {
  standardName: string;
  version: string;
  authorities: string[];
  totalIcd10Count: number;
  totalLabIndicatorCount: number;
  totalTriageGuidelineCount: number;
  totalKnowledgeChunks: number;
  vectorizedKnowledgeChunks: number;
  vectorizedDoctorProfiles: number;
  vectorDimension: number;
  hnswIndexActive: boolean;
  specialtiesCount: number;
  embeddingEngine: string;
  chunksByType?: Record<string, number>;
}

interface KnowledgeChunk {
  id: string | null;
  chunkCode: string;
  chunkType: 'ICD10_DISEASE' | 'LOINC_LAB' | 'TRIAGE_GUIDELINE' | string;
  codeRef: string;
  title: string;
  specialtySlug: string;
  specialtyName: string;
  urgencyHint: string;
  content: string;
  sourceAuthority: string;
  hasEmbedding: boolean;
  similarityScore: number;
}

interface Icd10Diagnosis {
  code: string;
  nameVi: string;
  nameEn: string;
  chapter: string;
  specialtySlug: string;
  specialtyName: string;
  commonSymptoms: string[];
}

interface LabIndicator {
  id: string;
  loincCode: string;
  nameVi: string;
  nameEn: string;
  category: string;
  unit: string;
  refRangeMin?: number | null;
  refRangeMax?: number | null;
  refRangeText: string;
  clinicalRelevance: string;
  targetSpecialty: string;
  criticalLow?: number | null;
  criticalHigh?: number | null;
}

const SPECIALTY_OPTIONS: { slug: string; label: string }[] = [
  { slug: 'all', label: 'Tất cả chuyên khoa (12)' },
  { slug: 'cardiology', label: 'Tim Mạch (Cardiology)' },
  { slug: 'endocrinology', label: 'Nội Tiết & Đái Tháo Đường' },
  { slug: 'nephrology', label: 'Thận - Tiết Niệu' },
  { slug: 'gastroenterology', label: 'Tiêu Hóa - Gan Mật' },
  { slug: 'pulmonology', label: 'Hô Hấp & Phổi' },
  { slug: 'neurology', label: 'Thần Kinh' },
  { slug: 'orthopedics', label: 'Cơ Xương Khớp' },
  { slug: 'dermatology', label: 'Da Liễu' },
  { slug: 'pediatrics', label: 'Nhi Khoa' },
  { slug: 'obstetrics-gynecology', label: 'Sản Phụ Khoa' },
  { slug: 'ent', label: 'Tai Mũi Họng' },
  { slug: 'general-internal-medicine', label: 'Nội Tổng Quát' },
];

const SAMPLE_RETRIEVAL_QUERIES = [
  'đau thượng vị, ợ hơi ợ chua sau ăn',
  'hồi hộp đánh trống ngực, huyết áp tăng',
  'khát nước nhiều, tiểu đêm, chỉ số HbA1c tăng',
  'ho khò khè kéo dài kèm tức ngực nhẹ',
  'đau quặn vùng thắt lưng, tiểu buốt tiểu rắt',
];

const CHUNK_TYPE_META: Record<string, { label: string; badgeClass: string }> = {
  ICD10_DISEASE: {
    label: 'WHO ICD-10',
    badgeClass: 'bg-teal-50 text-teal-800 border-teal-200',
  },
  LOINC_LAB: {
    label: 'LOINC / QĐ 3280',
    badgeClass: 'bg-sky-50 text-sky-800 border-sky-200',
  },
  TRIAGE_GUIDELINE: {
    label: 'Phác đồ Phân luồng BYT',
    badgeClass: 'bg-emerald-50 text-emerald-800 border-emerald-200',
  },
};

export const ClinicalKnowledgeBasePage: React.FC = () => {
  const navigate = useNavigate();

  const [activeTab, setActiveTab] = useState<'vectors' | 'icd10' | 'loinc'>('vectors');
  const [summary, setSummary] = useState<OntologySummary | null>(null);
  const [chunks, setChunks] = useState<KnowledgeChunk[]>([]);
  const [icdList, setIcdList] = useState<Icd10Diagnosis[]>([]);
  const [labList, setLabList] = useState<LabIndicator[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);

  // Filters
  const [searchQuery, setSearchQuery] = useState('');
  const [selectedSpecialty, setSelectedSpecialty] = useState('all');
  const [selectedChunkType, setSelectedChunkType] = useState('ALL');

  // Live Vector-RAG Simulator (Zero LLM call - demonstrates direct pgvector retrieval to Council)
  const [retrieveInput, setRetrieveInput] = useState('đau thượng vị, ợ hơi ợ chua sau ăn');
  const [retrieveLoading, setRetrieveLoading] = useState(false);
  const [retrievedChunks, setRetrievedChunks] = useState<KnowledgeChunk[]>([]);
  const [hasSimulated, setHasSimulated] = useState(false);

  useEffect(() => {
    let active = true;
    const loadAll = async () => {
      setLoading(true);
      setLoadError(null);
      try {
        const [sumRes, chunksRes, icdRes, labRes] = await Promise.all([
          api.get('/clinical/ontology/summary'),
          api.get('/clinical/ontology/knowledge-chunks'),
          api.get('/clinical/ontology/icd10'),
          api.get('/clinical/ontology/lab-indicators'),
        ]);
        if (!active) return;
        setSummary(sumRes.data?.data ?? null);
        setChunks(chunksRes.data?.data ?? []);
        setIcdList(icdRes.data?.data ?? []);
        setLabList(labRes.data?.data ?? []);
      } catch (err) {
        if (!active) return;
        console.error('Failed to load clinical ontology showcase:', err);
        setLoadError('Không thể tải dữ liệu từ API Kho Tri thức Y khoa. Vui lòng kiểm tra kết nối backend.');
      } finally {
        if (active) setLoading(false);
      }
    };
    void loadAll();
    return () => {
      active = false;
    };
  }, []);

  const handleSimulateVectorRetrieval = async (customQuery?: string) => {
    const q = (customQuery ?? retrieveInput).trim();
    if (!q) return;
    if (customQuery) setRetrieveInput(customQuery);
    setRetrieveLoading(true);
    try {
      const res = await api.get('/clinical/ontology/retrieve', {
        params: { query: q, limit: 4 },
      });
      setRetrievedChunks(res.data?.data ?? []);
      setHasSimulated(true);
    } catch (err) {
      console.error('Vector retrieval simulation failed:', err);
      setRetrievedChunks([]);
      setHasSimulated(true);
    } finally {
      setRetrieveLoading(false);
    }
  };

  const filteredChunks = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return chunks.filter((c) => {
      if (selectedChunkType !== 'ALL' && c.chunkType !== selectedChunkType) return false;
      if (selectedSpecialty !== 'all' && c.specialtySlug?.toLowerCase() !== selectedSpecialty) return false;
      if (!q) return true;
      return (
        c.title?.toLowerCase().includes(q) ||
        c.codeRef?.toLowerCase().includes(q) ||
        c.content?.toLowerCase().includes(q) ||
        c.specialtyName?.toLowerCase().includes(q)
      );
    });
  }, [chunks, selectedChunkType, selectedSpecialty, searchQuery]);

  const filteredIcd = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return icdList.filter((d) => {
      if (selectedSpecialty !== 'all' && d.specialtySlug?.toLowerCase() !== selectedSpecialty) return false;
      if (!q) return true;
      return (
        d.code.toLowerCase().includes(q) ||
        d.nameVi.toLowerCase().includes(q) ||
        d.nameEn.toLowerCase().includes(q) ||
        d.commonSymptoms.some((s) => s.toLowerCase().includes(q))
      );
    });
  }, [icdList, selectedSpecialty, searchQuery]);

  const filteredLabs = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return labList.filter((l) => {
      if (selectedSpecialty !== 'all' && l.targetSpecialty?.toLowerCase() !== selectedSpecialty) return false;
      if (!q) return true;
      return (
        l.loincCode.toLowerCase().includes(q) ||
        l.id.toLowerCase().includes(q) ||
        l.nameVi.toLowerCase().includes(q) ||
        l.nameEn.toLowerCase().includes(q) ||
        l.category.toLowerCase().includes(q) ||
        l.clinicalRelevance.toLowerCase().includes(q)
      );
    });
  }, [labList, selectedSpecialty, searchQuery]);

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 font-sans">
      {/* Top sticky header */}
      <header className="sticky top-0 z-30 bg-white/95 backdrop-blur-md border-b border-slate-200/90 shadow-clinical-sm">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between gap-4">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => navigate(-1)}
              className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg border border-slate-200 bg-white text-xs sm:text-sm font-medium text-slate-700 hover:bg-slate-100 transition cursor-pointer shrink-0"
            >
              <ArrowLeft className="w-4 h-4" aria-hidden />
              Quay lại
            </button>
            <div className="hidden sm:flex items-center gap-2 min-w-0">
              <span className="w-8 h-8 rounded-lg bg-teal-600 text-white flex items-center justify-center shrink-0">
                <Database className="w-4 h-4" aria-hidden />
              </span>
              <span className="font-display font-bold text-slate-900 truncate">
                Kho Dữ Liệu Y Khoa Chuẩn · MediAssist-AI
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            <Link
              to="/"
              className="px-3 py-1.5 rounded-lg text-xs sm:text-sm font-medium text-slate-600 hover:text-slate-900 hover:bg-slate-100 transition"
            >
              Trang chủ
            </Link>
            <Link
              to="/patient/triage"
              className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-lg bg-teal-600 hover:bg-teal-700 text-white text-xs sm:text-sm font-semibold shadow-clinical-sm transition"
            >
              <Stethoscope className="w-4 h-4" aria-hidden />
              Thử Luồng Phân Luồng AI
            </Link>
          </div>
        </div>
      </header>

      <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8 space-y-8">
        {/* Hero / Council Overview Banner */}
        <section className="rounded-2xl bg-gradient-to-br from-slate-900 via-teal-950 to-slate-900 text-white p-6 sm:p-8 shadow-clinical-md border border-teal-800/40">
          <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-6">
            <div className="max-w-3xl space-y-3">
              <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-teal-500/20 border border-teal-400/30 text-teal-200 text-xs font-semibold uppercase tracking-wider">
                <ShieldCheck className="w-3.5 h-3.5 text-teal-300" aria-hidden />
                Trình Chiếu Hội Đồng · Strict Vector-RAG Grounding
              </div>
              <h1 className="font-display text-2xl sm:text-3xl font-bold tracking-tight">
                Kho Tri Thức Y Khoa Chuẩn Hóa &amp; Vector Hóa (`pgvector` HNSW)
              </h1>
              <p className="text-sm sm:text-base text-slate-300 leading-relaxed">
                Hệ thống{' '}
                <strong className="text-white">không gọi LLM trả lời tự do</strong>. Toàn bộ danh mục bệnh{' '}
                <strong className="text-teal-300">WHO ICD-10</strong>, chỉ số xét nghiệm{' '}
                <strong className="text-teal-300">LOINC / QĐ 3280/QĐ-BYT</strong>, phác đồ phân luồng và{' '}
                <strong className="text-teal-300">Hồ sơ Bác sĩ thực tế</strong> đều được vector hóa 1536 chiều trong PostgreSQL. Khi có prompt triệu chứng, hệ thống{' '}
                <em>Retrieve</em> chứng cứ chuẩn trước, sau đó LLM chỉ chuẩn hóa lại câu trả lời tiếng Việt và gợi ý bác sĩ khớp chuyên khoa.
              </p>
            </div>

            <div className="grid grid-cols-2 gap-3 shrink-0 lg:w-80">
              <div className="rounded-xl bg-white/10 backdrop-blur border border-white/10 p-3.5">
                <p className="text-[11px] uppercase tracking-wider text-teal-200 font-semibold">Vector DB Chunks</p>
                <p className="mt-1 font-display text-2xl font-bold">
                  {summary ? summary.totalKnowledgeChunks : '—'}
                </p>
                <p className="text-xs text-slate-300 mt-0.5">
                  {summary ? `${summary.vectorizedKnowledgeChunks} đã nhúng 1536-d` : 'Đang đồng bộ...'}
                </p>
              </div>
              <div className="rounded-xl bg-white/10 backdrop-blur border border-white/10 p-3.5">
                <p className="text-[11px] uppercase tracking-wider text-teal-200 font-semibold">Mã Bệnh ICD-10</p>
                <p className="mt-1 font-display text-2xl font-bold">
                  {summary ? summary.totalIcd10Count : '—'}
                </p>
                <p className="text-xs text-slate-300 mt-0.5">
                  {summary ? `${summary.specialtiesCount} chuyên khoa BYT` : 'WHO & Bộ Y Tế'}
                </p>
              </div>
              <div className="rounded-xl bg-white/10 backdrop-blur border border-white/10 p-3.5">
                <p className="text-[11px] uppercase tracking-wider text-teal-200 font-semibold">Xét Nghiệm LOINC</p>
                <p className="mt-1 font-display text-2xl font-bold">
                  {summary ? summary.totalLabIndicatorCount : '—'}
                </p>
                <p className="text-xs text-slate-300 mt-0.5">QĐ 3280/QĐ-BYT</p>
              </div>
              <div className="rounded-xl bg-white/10 backdrop-blur border border-white/10 p-3.5">
                <p className="text-[11px] uppercase tracking-wider text-teal-200 font-semibold">Bác Sĩ Vector Hóa</p>
                <p className="mt-1 font-display text-2xl font-bold">
                  {summary ? summary.vectorizedDoctorProfiles : '—'}
                </p>
                <p className="text-xs text-slate-300 mt-0.5">
                  {summary?.hnswIndexActive ? 'HNSW Cosine Active' : 'pgvector 1536-d'}
                </p>
              </div>
            </div>
          </div>

          {/* 4-step Pipeline Explanation Bar */}
          <div className="mt-6 pt-5 border-t border-white/10 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3 text-xs">
            {[
              {
                step: 'Bước 1 · Safety Shield (0ms)',
                desc: 'Kiểm tra dấu hiệu Cấp cứu Cờ Đỏ 115 trước khi chạm Vector DB hay LLM.',
              },
              {
                step: 'Bước 2 · pgvector Retrieve',
                desc: 'Tìm Top-K chứng cứ ICD-10 / LOINC / Phác đồ + Hồ sơ Bác sĩ qua HNSW Cosine.',
              },
              {
                step: 'Bước 3 · LLM Biên tập Chuẩn',
                desc: 'LLM chỉ diễn đạt lại mượt mà từ chứng cứ đã truy xuất (Zero-Prescription).',
              },
              {
                step: 'Bước 4 · Output + Bác sĩ',
                desc: 'Trả SBAR, lời khuyên kèm nguồn trích dẫn xác thực & top bác sĩ phù hợp.',
              },
            ].map((item) => (
              <div key={item.step} className="rounded-xl bg-white/5 border border-white/10 px-3.5 py-2.5">
                <p className="font-semibold text-teal-300">{item.step}</p>
                <p className="mt-1 text-slate-300 leading-relaxed">{item.desc}</p>
              </div>
            ))}
          </div>
        </section>

        {/* Engine & Authorities Strip */}
        {summary && (
          <section className="grid grid-cols-1 lg:grid-cols-3 gap-4">
            <div className="lg:col-span-2 bg-white rounded-2xl border border-slate-200 p-4 sm:p-5 flex flex-wrap items-center gap-2.5">
              <span className="text-xs font-semibold uppercase tracking-wider text-slate-500 mr-1">
                Nguồn chuẩn xác thực:
              </span>
              {(summary.authorities || []).map((auth) => (
                <span
                  key={auth}
                  className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-teal-50 border border-teal-200 text-teal-800 text-xs font-medium"
                >
                  <CheckCircle2 className="w-3.5 h-3.5 text-teal-600" aria-hidden />
                  {auth}
                </span>
              ))}
            </div>
            <div className="bg-white rounded-2xl border border-slate-200 p-4 sm:p-5 flex items-center gap-3">
              <span className="w-10 h-10 rounded-xl bg-emerald-50 text-emerald-700 flex items-center justify-center shrink-0">
                <Cpu className="w-5 h-5" aria-hidden />
              </span>
              <div className="min-w-0">
                <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  Embedding Engine Active
                </p>
                <p className="text-sm font-semibold text-slate-900 truncate" title={summary.embeddingEngine}>
                  {summary.embeddingEngine}
                </p>
              </div>
            </div>
          </section>
        )}

        {/* Council Live Vector Retrieval Simulator */}
        <section className="bg-white rounded-2xl border border-teal-200 shadow-clinical-sm overflow-hidden">
          <div className="px-5 py-4 bg-teal-50/70 border-b border-teal-100 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
            <div className="flex items-center gap-2.5">
              <span className="w-8 h-8 rounded-lg bg-teal-600 text-white flex items-center justify-center shrink-0">
                <Layers className="w-4 h-4" aria-hidden />
              </span>
              <div>
                <h2 className="font-display font-bold text-slate-900 text-base">
                  Kiểm Chứng Trực Tiếp Truy Xuất Vector DB (Không Gọi LLM)
                </h2>
                <p className="text-xs text-slate-600">
                  Nhập triệu chứng bất kỳ để xem hệ thống truy xuất khối tri thức y khoa gốc từ PostgreSQL `pgvector` trước khi gửi LLM biên tập.
                </p>
              </div>
            </div>
            <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-white border border-teal-200 text-teal-800 text-xs font-semibold shrink-0">
              <Sparkles className="w-3.5 h-3.5 text-teal-600" aria-hidden />
              Strict RAG Pre-LLM
            </span>
          </div>

          <div className="p-5 space-y-4">
            <div className="flex flex-col sm:flex-row gap-2.5">
              <input
                type="text"
                value={retrieveInput}
                onChange={(e) => setRetrieveInput(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') void handleSimulateVectorRetrieval();
                }}
                placeholder="Nhập triệu chứng thử nghiệm, ví dụ: đau thượng vị ợ chua sau ăn..."
                className="flex-1 px-4 py-2.5 rounded-xl border border-slate-300 text-sm focus:outline-none focus:ring-2 focus:ring-teal-500 focus:border-transparent"
              />
              <button
                type="button"
                onClick={() => void handleSimulateVectorRetrieval()}
                disabled={retrieveLoading || !retrieveInput.trim()}
                className="inline-flex items-center justify-center gap-2 px-5 py-2.5 rounded-xl bg-teal-600 hover:bg-teal-700 disabled:bg-slate-300 text-white text-sm font-semibold transition cursor-pointer shrink-0"
              >
                <Search className="w-4 h-4" aria-hidden />
                {retrieveLoading ? 'Đang truy xuất...' : 'Truy xuất Vector DB'}
              </button>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <span className="text-xs font-medium text-slate-500">Mẫu thử nhanh:</span>
              {SAMPLE_RETRIEVAL_QUERIES.map((sample) => (
                <button
                  key={sample}
                  type="button"
                  onClick={() => void handleSimulateVectorRetrieval(sample)}
                  className="px-3 py-1 rounded-full border border-slate-200 bg-slate-50 hover:bg-teal-50 hover:border-teal-300 hover:text-teal-800 text-xs text-slate-700 transition cursor-pointer"
                >
                  {sample}
                </button>
              ))}
            </div>

            {hasSimulated && (
              <div className="pt-2 space-y-2.5">
                <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                  Kết quả Top-{retrievedChunks.length} chứng cứ truy xuất từ `clinical_knowledge_chunks` (pgvector HNSW):
                </p>
                {retrievedChunks.length === 0 ? (
                  <p className="text-sm text-slate-500 italic">Không tìm thấy khối tri thức phù hợp.</p>
                ) : (
                  <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                    {retrievedChunks.map((item) => {
                      const typeMeta = CHUNK_TYPE_META[item.chunkType] ?? {
                        label: item.chunkType,
                        badgeClass: 'bg-slate-100 text-slate-700 border-slate-200',
                      };
                      return (
                        <div
                          key={item.chunkCode}
                          className="rounded-xl border border-slate-200 bg-slate-50/70 p-4 space-y-2"
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2">
                            <div className="flex items-center gap-2 min-w-0">
                              <span className="px-2 py-0.5 rounded bg-slate-900 text-white text-xs font-mono font-bold">
                                {item.codeRef}
                              </span>
                              <span
                                className={cn(
                                  'px-2 py-0.5 rounded-full border text-[11px] font-semibold',
                                  typeMeta.badgeClass,
                                )}
                              >
                                {typeMeta.label}
                              </span>
                            </div>
                            <span className="px-2 py-0.5 rounded-full bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold">
                              Khớp {(item.similarityScore * 100).toFixed(1)}%
                            </span>
                          </div>
                          <h3 className="font-semibold text-sm text-slate-900">{item.title}</h3>
                          <p className="text-xs text-slate-700 leading-relaxed">{item.content}</p>
                          <div className="pt-1 flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-500 border-t border-slate-200/80">
                            <span>Chuyên khoa: {item.specialtyName || item.specialtySlug}</span>
                            <span className="font-medium text-teal-700">{item.sourceAuthority}</span>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            )}
          </div>
        </section>

        {/* Full Data Explorer Tabs */}
        <section className="bg-white rounded-2xl border border-slate-200 shadow-clinical-sm overflow-hidden">
          <div className="px-5 py-4 border-b border-slate-200 flex flex-col lg:flex-row lg:items-center justify-between gap-4">
            <div className="flex flex-wrap gap-2" role="tablist" aria-label="Phân loại kho dữ liệu chuẩn">
              <button
                type="button"
                role="tab"
                aria-selected={activeTab === 'vectors'}
                onClick={() => setActiveTab('vectors')}
                className={cn(
                  'inline-flex items-center gap-2 px-4 py-2 rounded-xl text-sm font-semibold transition cursor-pointer',
                  activeTab === 'vectors'
                    ? 'bg-teal-600 text-white shadow-clinical-sm'
                    : 'bg-slate-100 text-slate-700 hover:bg-slate-200',
                )}
              >
                <Database className="w-4 h-4" aria-hidden />
                Kho Vector Chunks ({chunks.length})
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={activeTab === 'icd10'}
                onClick={() => setActiveTab('icd10')}
                className={cn(
                  'inline-flex items-center gap-2 px-4 py-2 rounded-xl text-sm font-semibold transition cursor-pointer',
                  activeTab === 'icd10'
                    ? 'bg-teal-600 text-white shadow-clinical-sm'
                    : 'bg-slate-100 text-slate-700 hover:bg-slate-200',
                )}
              >
                <BookOpen className="w-4 h-4" aria-hidden />
                Mã Bệnh WHO ICD-10 ({icdList.length})
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={activeTab === 'loinc'}
                onClick={() => setActiveTab('loinc')}
                className={cn(
                  'inline-flex items-center gap-2 px-4 py-2 rounded-xl text-sm font-semibold transition cursor-pointer',
                  activeTab === 'loinc'
                    ? 'bg-teal-600 text-white shadow-clinical-sm'
                    : 'bg-slate-100 text-slate-700 hover:bg-slate-200',
                )}
              >
                <FlaskConical className="w-4 h-4" aria-hidden />
                Chỉ Số LOINC / BYT ({labList.length})
              </button>
            </div>

            {/* Search & Filters */}
            <div className="flex flex-wrap items-center gap-2.5">
              {activeTab === 'vectors' && (
                <select
                  aria-label="Lọc loại khối tri thức"
                  value={selectedChunkType}
                  onChange={(e) => setSelectedChunkType(e.target.value)}
                  className="px-3 py-2 rounded-xl border border-slate-300 bg-white text-xs sm:text-sm text-slate-800 focus:outline-none focus:ring-2 focus:ring-teal-500"
                >
                  <option value="ALL">Tất cả loại tri thức</option>
                  <option value="TRIAGE_GUIDELINE">Phác đồ Phân luồng BYT</option>
                  <option value="ICD10_DISEASE">Danh mục WHO ICD-10</option>
                  <option value="LOINC_LAB">Chỉ số Xét nghiệm LOINC</option>
                </select>
              )}

              <select
                aria-label="Lọc theo chuyên khoa"
                value={selectedSpecialty}
                onChange={(e) => setSelectedSpecialty(e.target.value)}
                className="px-3 py-2 rounded-xl border border-slate-300 bg-white text-xs sm:text-sm text-slate-800 focus:outline-none focus:ring-2 focus:ring-teal-500"
              >
                {SPECIALTY_OPTIONS.map((sp) => (
                  <option key={sp.slug} value={sp.slug}>
                    {sp.label}
                  </option>
                ))}
              </select>

              <div className="relative flex-1 min-w-[200px]">
                <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2" aria-hidden />
                <input
                  type="text"
                  value={searchQuery}
                  onChange={(e) => setSearchQuery(e.target.value)}
                  placeholder="Tìm mã, tên bệnh, chỉ số..."
                  className="w-full pl-9 pr-3 py-2 rounded-xl border border-slate-300 text-xs sm:text-sm focus:outline-none focus:ring-2 focus:ring-teal-500"
                />
              </div>
            </div>
          </div>

          <div className="p-5">
            {loading ? (
              <div className="py-12 text-center text-sm text-slate-500">Đang tải dữ liệu y khoa chuẩn...</div>
            ) : loadError ? (
              <div className="p-4 rounded-xl bg-rose-50 border border-rose-200 text-sm text-rose-800">{loadError}</div>
            ) : (
              <>
                {activeTab === 'vectors' && (
                  <div className="space-y-3">
                    <p className="text-xs text-slate-500">
                      Hiển thị <strong>{filteredChunks.length}</strong> / {chunks.length} vector chunks trong bảng PostgreSQL{' '}
                      <code className="px-1.5 py-0.5 rounded bg-slate-100 text-slate-800 font-mono">
                        clinical_knowledge_chunks
                      </code>
                    </p>
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                      {filteredChunks.map((chunk) => {
                        const meta = CHUNK_TYPE_META[chunk.chunkType] ?? {
                          label: chunk.chunkType,
                          badgeClass: 'bg-slate-100 text-slate-700 border-slate-200',
                        };
                        return (
                          <div
                            key={chunk.chunkCode}
                            className="rounded-xl border border-slate-200 p-4 hover:border-teal-300 transition space-y-2"
                          >
                            <div className="flex flex-wrap items-center justify-between gap-2">
                              <div className="flex items-center gap-2">
                                <span className="px-2 py-0.5 rounded bg-slate-900 text-white text-xs font-mono font-bold">
                                  {chunk.codeRef}
                                </span>
                                <span
                                  className={cn(
                                    'px-2 py-0.5 rounded-full border text-[11px] font-semibold',
                                    meta.badgeClass,
                                  )}
                                >
                                  {meta.label}
                                </span>
                              </div>
                              <span
                                className={cn(
                                  'px-2 py-0.5 rounded-full text-[11px] font-semibold border',
                                  chunk.hasEmbedding
                                    ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                                    : 'bg-amber-50 text-amber-800 border-amber-200',
                                )}
                              >
                                {chunk.hasEmbedding ? 'Đã Vector Hóa 1536-d' : 'Chờ Vector Hóa'}
                              </span>
                            </div>
                            <h3 className="font-semibold text-sm text-slate-900">{chunk.title}</h3>
                            <p className="text-xs text-slate-600 leading-relaxed">{chunk.content}</p>
                            <div className="pt-1.5 border-t border-slate-100 flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-500">
                              <span className="inline-flex items-center gap-1">
                                <HeartPulse className="w-3.5 h-3.5 text-teal-600" aria-hidden />
                                {chunk.specialtyName || chunk.specialtySlug}
                              </span>
                              <span>{chunk.sourceAuthority}</span>
                            </div>
                          </div>
                        );
                      })}
                    </div>
                  </div>
                )}

                {activeTab === 'icd10' && (
                  <div className="overflow-x-auto">
                    <table className="w-full text-left border-collapse text-sm">
                      <thead>
                        <tr className="border-b border-slate-200 bg-slate-50 text-xs uppercase tracking-wider text-slate-500">
                          <th className="py-3 px-4 font-semibold">Mã ICD-10</th>
                          <th className="py-3 px-4 font-semibold">Tên bệnh (Tiếng Việt / Tiếng Anh)</th>
                          <th className="py-3 px-4 font-semibold">Chuyên khoa</th>
                          <th className="py-3 px-4 font-semibold">Triệu chứng lâm sàng điển hình</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {filteredIcd.map((d) => (
                          <tr key={d.code} className="hover:bg-slate-50/80 transition">
                            <td className="py-3.5 px-4 align-top">
                              <span className="inline-block px-2.5 py-1 rounded-lg bg-teal-50 border border-teal-200 text-teal-900 font-mono text-xs font-bold">
                                {d.code}
                              </span>
                            </td>
                            <td className="py-3.5 px-4 align-top">
                              <p className="font-semibold text-slate-900">{d.nameVi}</p>
                              <p className="text-xs text-slate-500 mt-0.5">{d.nameEn}</p>
                              <p className="text-[11px] text-teal-700 mt-1">{d.chapter}</p>
                            </td>
                            <td className="py-3.5 px-4 align-top">
                              <span className="inline-block px-2.5 py-1 rounded-full bg-slate-100 text-slate-800 text-xs font-medium">
                                {d.specialtyName}
                              </span>
                            </td>
                            <td className="py-3.5 px-4 align-top">
                              <div className="flex flex-wrap gap-1.5">
                                {d.commonSymptoms.map((sym) => (
                                  <span
                                    key={sym}
                                    className="px-2 py-0.5 rounded bg-slate-100 text-slate-700 text-xs"
                                  >
                                    {sym}
                                  </span>
                                ))}
                              </div>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}

                {activeTab === 'loinc' && (
                  <div className="overflow-x-auto">
                    <table className="w-full text-left border-collapse text-sm">
                      <thead>
                        <tr className="border-b border-slate-200 bg-slate-50 text-xs uppercase tracking-wider text-slate-500">
                          <th className="py-3 px-4 font-semibold">Mã LOINC</th>
                          <th className="py-3 px-4 font-semibold">Chỉ số xét nghiệm</th>
                          <th className="py-3 px-4 font-semibold">Khoảng tham chiếu &amp; Nguy kịch</th>
                          <th className="py-3 px-4 font-semibold">Ý nghĩa lâm sàng (QĐ 3280/QĐ-BYT)</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {filteredLabs.map((l) => (
                          <tr key={l.id} className="hover:bg-slate-50/80 transition">
                            <td className="py-3.5 px-4 align-top">
                              <span className="inline-flex items-center gap-1 px-2.5 py-1 rounded-lg bg-sky-50 border border-sky-200 text-sky-900 font-mono text-xs font-bold">
                                <FileSpreadsheet className="w-3.5 h-3.5" aria-hidden />
                                {l.loincCode}
                              </span>
                              <p className="text-[11px] font-mono text-slate-400 mt-1">{l.id}</p>
                            </td>
                            <td className="py-3.5 px-4 align-top">
                              <p className="font-semibold text-slate-900">
                                {l.nameVi} ({l.unit})
                              </p>
                              <p className="text-xs text-slate-500 mt-0.5">
                                {l.nameEn} · {l.category}
                              </p>
                            </td>
                            <td className="py-3.5 px-4 align-top text-xs space-y-1">
                              <p className="font-medium text-emerald-800">{l.refRangeText}</p>
                              {(l.criticalLow != null || l.criticalHigh != null) && (
                                <p className="text-rose-700 font-medium">
                                  Nguy kịch: {l.criticalLow != null ? `< ${l.criticalLow}` : '—'} /{' '}
                                  {l.criticalHigh != null ? `> ${l.criticalHigh}` : '—'} {l.unit}
                                </p>
                              )}
                            </td>
                            <td className="py-3.5 px-4 align-top text-xs text-slate-700 leading-relaxed max-w-md">
                              {l.clinicalRelevance}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </>
            )}
          </div>
        </section>
      </main>
    </div>
  );
};
