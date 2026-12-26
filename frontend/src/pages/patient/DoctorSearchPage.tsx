import React, { useState, useEffect, useMemo, useCallback, useRef } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router-dom';
import { Search, Calendar, Clock, TriangleAlert, BadgeCheck, CheckCircle2, Building2, MapPin, Navigation, Star, Filter, Sparkles, Loader2, Zap, PowerOff, Wrench, User } from 'lucide-react';
import gsap from 'gsap';
import { useGSAP } from '@gsap/react';
import { api } from '../../services/api';

gsap.registerPlugin(useGSAP);
import { useAuthStore } from '../../store/useAuthStore';
import { Pagination } from '../../components/common/Pagination';
import { DoctorReviewsListModal } from '../../components/common/DoctorReviewsListModal';
import { BookingModal } from '../../components/booking/BookingModal';
import { ClinicalDefenseBar, type ClinicalDefenseMeta } from '../../components/search/ClinicalDefenseBar';
import { EmptyState, ErrorState, SkeletonList, useToast } from '../../components/ui';
import { ENABLE_DEMO_AI_TOGGLE, ENABLE_DEV_TOOLS } from '../../config/app';
import { useDemoToolsHotkey } from '../../hooks/useDemoToolsHotkey';
import { formatRating, formatVnd } from '../../utils/display';
import { getDoctorAvatar, handleDoctorAvatarError, stripDuplicateAcademicTitle } from '../../utils/doctorDisplay';
import { getApiErrorMessage } from '../../utils/apiError';
import { devLog } from '../../utils/logger';
import type { PatientProfileData } from '../../types/patient';
import { getDoctorAvailabilityDisplay, type DoctorAvailabilityFields } from '../../types/doctor';

interface AiModeStatus {
  forcedOfflineSimulation: boolean;
  onlineNeuralActive: boolean;
  activeEngineDescription: string;
  vectorDimensions: number;
  modelName: string;
  statusLabel: string;
  message?: string;
}

interface DoctorDetail extends ClinicalDefenseMeta, DoctorAvailabilityFields {
  id: string;
  doctorId?: string;
  profileId?: string;
  fullName: string;
  email?: string;
  phone?: string;
  avatarUrl?: string;
  bio?: string | null;
  licenseNumber?: string | null;
  consultationFee?: number | null;
  yearsOfExperience?: number | null;
  specialties?: string[];
  verified?: boolean;
  academicTitle?: string | null;
  hospitalAffiliation?: string | null;
  clinicAddress?: string | null;
  department?: string | null;
  licenseIssuedBy?: string | null;
  rating?: number | null;
  totalConsultations?: number | null;
  reviewCount?: number | null;
  similarityScore?: number;
  city?: string | null;
  district?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  distanceKm?: number | null;
}

/** Semantic search returns DoctorMatchDto (doctorId) while /doctors returns DoctorDetailDto (id). */
const normalizeDoctor = (d: DoctorDetail): DoctorDetail => ({ ...d, id: d.id || d.doctorId || '' });

const CITY_OPTIONS: { value: string; keywords: string[] }[] = [
  { value: 'TP. Quy Nhơn', keywords: ['quy nhon', 'binh dinh'] },
  { value: 'TP. Hồ Chí Minh', keywords: ['ho chi minh', 'tphcm', 'tp hcm', 'hcm', 'sai gon'] },
  { value: 'Hà Nội', keywords: ['ha noi', 'hanoi'] },
  { value: 'Đà Nẵng', keywords: ['da nang', 'danang'] },
  { value: 'Cần Thơ', keywords: ['can tho'] },
  { value: 'Hải Phòng', keywords: ['hai phong'] },
  { value: 'Nha Trang', keywords: ['nha trang', 'khanh hoa'] },
  { value: 'Huế', keywords: ['hue', 'thua thien hue'] },
  { value: 'Đà Lạt', keywords: ['da lat', 'lam dong'] },
  { value: 'Bình Dương', keywords: ['binh duong', 'thu dau mot'] },
];

const normalizeGeoText = (value?: string | null): string =>
  (value || '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[đĐ]/g, 'd')
    .toLowerCase()
    .replace(/^(thanh pho|tp\.?|tinh)\s+/i, '')
    .trim();

const matchCityOptionFromAddress = (address?: string | null): string | null => {
  const norm = normalizeGeoText(address);
  if (!norm) return null;
  for (const opt of CITY_OPTIONS) {
    if (opt.keywords.some((kw) => norm.includes(kw))) {
      return opt.value;
    }
  }
  return null;
};

const doctorMatchesLocationCity = (d: DoctorDetail, selectedCity: string): boolean => {
  if (!selectedCity || selectedCity === 'GPS') return true;
  const normSelected = normalizeGeoText(selectedCity);
  const matchedOpt = CITY_OPTIONS.find((opt) => opt.value === selectedCity);
  const needles = matchedOpt ? Array.from(new Set([normSelected, ...matchedOpt.keywords])) : [normSelected];
  const fields = [d.city, d.clinicAddress, d.hospitalAffiliation].map((f) => normalizeGeoText(f)).filter(Boolean);
  return fields.some((field) => needles.some((needle) => field.includes(needle)));
};

export const DoctorSearchPage: React.FC = () => {
  const { user } = useAuthStore();
  const toast = useToast();
  const rootRef = useRef<HTMLDivElement>(null);

  useGSAP(
    () => {
      const mm = gsap.matchMedia();
      mm.add('(prefers-reduced-motion: no-preference)', () => {
        gsap.from('.gsap-doc-search', {
          y: 20,
          autoAlpha: 0,
          stagger: 0.08,
          duration: 0.48,
          ease: 'power3.out',
        });
      });
      return () => mm.revert();
    },
    { scope: rootRef }
  );
  const navigate = useNavigate();
  const [searchParams, setSearchParams] = useSearchParams();
  const queryDoctorId = searchParams.get('doctorId');
  const shouldAutoBook = searchParams.get('book') === '1';
  const querySpecialty = searchParams.get('specialty');
  const initialMode = searchParams.get('mode') === 'ONLINE' ? 'ONLINE' : 'IN_PERSON';
  const autoBookedIdRef = useRef<string | null>(null);

  const [doctors, setDoctors] = useState<DoctorDetail[]>([]);
  const [specialtiesList, setSpecialtiesList] = useState<{ id: string; name: string; slug: string }[]>([]);
  const [selectedSpecialty, setSelectedSpecialty] = useState<string>('ALL');
  const [locationCity, setLocationCity] = useState<string>('');
  const [isProfileAutoLocation, setIsProfileAutoLocation] = useState(false);
  const userChangedLocationRef = useRef(false);
  const [gpsCoords, setGpsCoords] = useState<{ lat: number; lng: number } | null>(null);
  const [locatingGps, setLocatingGps] = useState(false);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [searchTerm, setSearchTerm] = useState('');
  const [semanticResults, setSemanticResults] = useState<DoctorDetail[] | null>(null);
  /** Query that `semanticResults` answers — defense metadata is only shown for the current query */
  const [semanticQuery, setSemanticQuery] = useState<string | null>(null);
  const [searchingSemantic, setSearchingSemantic] = useState(false);

  // System-wide AI mode switch (affects every user): admin, explicit dev/demo build flag,
  // or demo tools unlocked with Ctrl+Shift+D for the capstone defense.
  const demoToolsUnlocked = useDemoToolsHotkey();
  const isAdmin = user?.role === 'ADMIN';
  const canToggleAiMode = isAdmin || ENABLE_DEV_TOOLS || ENABLE_DEMO_AI_TOGGLE || demoToolsUnlocked;
  const [aiModeStatus, setAiModeStatus] = useState<AiModeStatus | null>(null);
  const [togglingAiMode, setTogglingAiMode] = useState(false);

  const [bookingDoctor, setBookingDoctor] = useState<DoctorDetail | null>(null);
  const [viewingReviewsDoctor, setViewingReviewsDoctor] = useState<DoctorDetail | null>(null);

  const handleDetectGps = () => {
    if (!navigator.geolocation) {
      toast.info('Trình duyệt không hỗ trợ định vị GPS.');
      return;
    }
    setLocatingGps(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        userChangedLocationRef.current = true;
        setIsProfileAutoLocation(false);
        setGpsCoords({ lat: pos.coords.latitude, lng: pos.coords.longitude });
        setLocationCity('GPS');
        setLocatingGps(false);
        toast.success('Đã xác định vị trí GPS hiện tại để ưu tiên bác sĩ gần bạn.');
      },
      () => {
        setLocatingGps(false);
        toast.info('Không thể truy cập GPS. Bạn có thể chọn tỉnh/thành phố thủ công.');
      },
      { timeout: 8000 }
    );
  };

  const executeSemanticSearch = useCallback(async (query: string) => {
    const trimmed = query.trim();
    if (trimmed.length < 3 || !user) {
      setSemanticResults(null);
      return;
    }
    try {
      setSearchingSemantic(true);
      const params: Record<string, string | number> = { query: trimmed, limit: 12 };
      if (gpsCoords && locationCity === 'GPS') {
        params.latitude = gpsCoords.lat;
        params.longitude = gpsCoords.lng;
      } else if (locationCity && locationCity !== 'GPS') {
        params.location = locationCity;
      }
      const res = await api.get('/triage/search/semantic', { params });
      setSemanticResults(Array.isArray(res.data?.data) ? res.data.data.map(normalizeDoctor) : null);
      setSemanticQuery(trimmed);
    } catch (err) {
      devLog.warn('Semantic search fallback to keyword filter:', err);
      setSemanticResults(null);
      setSemanticQuery(null);
    } finally {
      setSearchingSemantic(false);
    }
  }, [user, gpsCoords, locationCity]);

  const loadAiModeStatus = useCallback(async () => {
    try {
      const res = await api.get('/system/ai-mode');
      if (res.data?.data) setAiModeStatus(res.data.data);
    } catch (err) {
      devLog.warn('Failed to load AI mode status:', err);
    }
  }, []);

  const handleToggleAiMode = async () => {
    if (togglingAiMode) return;
    try {
      setTogglingAiMode(true);
      const res = await api.post('/system/ai-mode/toggle');
      if (res.data?.data) {
        setAiModeStatus(res.data.data);
        toast.info(res.data.data.forcedOfflineSimulation ? 'Đã chuyển AI sang chế độ ngoại tuyến cho toàn hệ thống.' : 'Đã bật lại AI trực tuyến.');
        if (searchTerm.trim().length >= 3) executeSemanticSearch(searchTerm);
      }
    } catch (err) {
      // Backend restricts POST /system/** to ADMIN (BE-1); the demo exception is still pending.
      const status = (err as { response?: { status?: number } })?.response?.status;
      toast.error(
        status === 401 || status === 403
          ? 'Máy chủ chỉ cho tài khoản quản trị đổi chế độ AI. Hãy dùng tài khoản ADMIN cho bước demo này.'
          : getApiErrorMessage(err, 'Không đổi được chế độ AI.'),
      );
    } finally {
      setTogglingAiMode(false);
    }
  };

  // Semantic search when query >= 3 chars and user authenticated
  useEffect(() => {
    const trimmed = searchTerm.trim();
    if (trimmed.length < 3 || !user) {
      setSemanticResults(null);
      return;
    }
    const timer = setTimeout(() => executeSemanticSearch(trimmed), 350);
    return () => clearTimeout(timer);
  }, [searchTerm, user, executeSemanticSearch]);

  const fetchInitialData = useCallback(async () => {
    try {
      setLoading(true);
      setLoadError(null);
      const [docsRes, specsRes] = await Promise.allSettled([api.get('/doctors'), api.get('/specialties')]);
      if (docsRes.status === 'fulfilled' && Array.isArray(docsRes.value.data?.data)) {
        setDoctors(docsRes.value.data.data.map(normalizeDoctor));
      } else if (docsRes.status === 'rejected') {
        setLoadError(getApiErrorMessage(docsRes.reason, 'Không tải được danh sách bác sĩ.'));
      }
      if (specsRes.status === 'fulfilled' && Array.isArray(specsRes.value.data?.data)) {
        setSpecialtiesList(specsRes.value.data.data);
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchInitialData();
  }, [fetchInitialData]);

  useEffect(() => {
    if (canToggleAiMode) loadAiModeStatus();
  }, [canToggleAiMode, loadAiModeStatus]);

  // Auto-select patient's city from their profile address if they haven't manually chosen a location yet
  useEffect(() => {
    if (user?.role !== 'PATIENT') return;
    let cancelled = false;
    api
      .get('/patient/profile')
      .then((res) => {
        if (cancelled || userChangedLocationRef.current) return;
        const p = res.data?.data as PatientProfileData | undefined;
        const matchedCity = matchCityOptionFromAddress(p?.address);
        if (matchedCity) {
          setLocationCity(matchedCity);
          setIsProfileAutoLocation(true);
        }
      })
      .catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, [user?.id, user?.role]);

  // ?specialty=<slug|name> coming from the triage assistant
  useEffect(() => {
    if (!querySpecialty || specialtiesList.length === 0) return;
    const q = querySpecialty.toLowerCase();
    const match = specialtiesList.find((s) => s.slug.toLowerCase() === q || s.name.toLowerCase() === q);
    if (match) setSelectedSpecialty(match.name);
  }, [querySpecialty, specialtiesList]);

  // Navigate to Facebook-style profile by default for ?doctorId=...; only auto-open BookingModal once when ?book=1
  useEffect(() => {
    if (!queryDoctorId) {
      autoBookedIdRef.current = null;
      return;
    }
    if (!shouldAutoBook) {
      navigate(`/patient/doctors/${encodeURIComponent(queryDoctorId)}`, { replace: true });
      return;
    }
    if (doctors.length > 0 && autoBookedIdRef.current !== queryDoctorId) {
      const targetDoc = doctors.find((d) => d.id === queryDoctorId || d.profileId === queryDoctorId);
      if (targetDoc) {
        autoBookedIdRef.current = queryDoctorId;
        setBookingDoctor(targetDoc);
      }
    }
  }, [queryDoctorId, shouldAutoBook, doctors, navigate]);

  // Defense metadata comes from the raw API list (not filteredDoctors) so the specialty
  // filter never hides it; it is dropped as soon as the query changes or falls under 3 chars.
  const defense = useMemo<ClinicalDefenseMeta | null>(() => {
    if (semanticQuery === null || semanticQuery !== searchTerm.trim()) return null;
    return semanticResults?.[0] ?? null;
  }, [semanticResults, semanticQuery, searchTerm]);

  const displaySource = semanticResults !== null ? semanticResults : doctors;

  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(6);

  const filteredDoctors = useMemo(() => {
    return displaySource.filter((d) => {
      const matchesSpecialty =
        selectedSpecialty === 'ALL' ||
        d.specialties?.some((s) => s.toLowerCase().includes(selectedSpecialty.toLowerCase()));
      const matchesLocation = doctorMatchesLocationCity(d, locationCity);
      if (semanticResults !== null) return matchesSpecialty && matchesLocation;

      const term = searchTerm.toLowerCase();
      const matchesSearch =
        d.fullName?.toLowerCase().includes(term) ||
        d.bio?.toLowerCase().includes(term) ||
        d.hospitalAffiliation?.toLowerCase().includes(term) ||
        d.clinicAddress?.toLowerCase().includes(term) ||
        d.department?.toLowerCase().includes(term) ||
        d.specialties?.some((s) => s.toLowerCase().includes(term));
      return matchesSearch && matchesSpecialty && matchesLocation;
    });
  }, [displaySource, selectedSpecialty, locationCity, semanticResults, searchTerm]);

  useEffect(() => {
    setPage(1);
  }, [searchTerm, selectedSpecialty, locationCity, semanticResults]);

  const paginatedDoctors = useMemo(() => {
    const start = (page - 1) * pageSize;
    return filteredDoctors.slice(start, start + pageSize);
  }, [filteredDoctors, page, pageSize]);

  return (
    <div ref={rootRef} className="max-w-5xl mx-auto space-y-6">
      <div className="gsap-doc-search border-b-2 border-dashed border-slate-300 pb-5">
        <div className="font-mono text-[11px] uppercase tracking-widest text-teal-600 font-bold mb-1">
          MODULE 03 // MẠNG LƯỚI CHUYÊN GIA
        </div>
        <h1 className="font-display text-2xl sm:text-3xl font-bold text-slate-900 tracking-tight">
          Tìm &amp; Đặt Lịch <span className="font-bold text-teal-600">Bác Sĩ</span>
        </h1>
        <p className="text-slate-600 text-sm mt-1">
          Tìm bác sĩ theo tên, chuyên khoa hoặc mô tả triệu chứng — hệ thống sẽ gợi ý bác sĩ phù hợp nhất.
        </p>
      </div>

      {/* AI mode switch: affects the WHOLE system → admin, or demo tools for the defense */}
      {canToggleAiMode && (
        <div className="gsap-doc-search bg-white text-slate-900 rounded-2xl p-4 shadow-sm border border-slate-200/90 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3">
          <div className="flex items-center gap-3">
            <div className={`p-2.5 rounded-xl flex-shrink-0 ${aiModeStatus?.forcedOfflineSimulation ? 'bg-amber-50 text-amber-700 border border-amber-200' : 'bg-teal-50 text-teal-700 border border-teal-200'}`}>
              <Wrench className="w-5 h-5" />
            </div>
            <div>
              <div className="flex flex-wrap items-center gap-2">
                <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                  {isAdmin ? 'Công cụ quản trị' : 'Công cụ demo'} · Chế độ AI toàn hệ thống
                </span>
                <span className="px-2.5 py-0.5 rounded-full text-[11px] font-bold bg-slate-100 text-slate-700 border border-slate-200/80">{aiModeStatus?.statusLabel || 'Đang tải...'}</span>
              </div>
              <p className="text-[11px] text-amber-700 font-medium mt-0.5">Ảnh hưởng tới mọi người dùng</p>
              <details className="mt-1">
                <summary className="text-[11px] text-slate-500 hover:text-teal-700 cursor-pointer">Chi tiết kỹ thuật</summary>
                <p className="text-xs text-slate-700 mt-1 font-mono">{aiModeStatus?.activeEngineDescription || '—'}</p>
                {aiModeStatus && (
                  <p className="text-[11px] text-slate-500 mt-0.5 font-mono">
                    {aiModeStatus.modelName} · {aiModeStatus.vectorDimensions} chiều
                  </p>
                )}
              </details>
            </div>
          </div>
          <button
            type="button"
            onClick={handleToggleAiMode}
            disabled={togglingAiMode || (isAdmin && !aiModeStatus)}
            className={`px-3.5 py-2 rounded-xl text-xs font-bold transition flex items-center gap-2 cursor-pointer whitespace-nowrap shadow-xs disabled:opacity-50 text-white ${
              aiModeStatus?.forcedOfflineSimulation ? 'bg-emerald-600 hover:bg-emerald-700 shadow-emerald-600/20' : 'bg-amber-600 hover:bg-amber-700 shadow-amber-600/20'
            }`}
            title="Ảnh hưởng tới mọi người dùng"
          >
            {togglingAiMode ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : aiModeStatus?.forcedOfflineSimulation ? <Zap className="w-3.5 h-3.5" /> : <PowerOff className="w-3.5 h-3.5" />}
            {aiModeStatus?.forcedOfflineSimulation ? 'Bật lại AI trực tuyến' : 'Chuyển AI sang ngoại tuyến'}
          </button>
        </div>
      )}

      {/* Filter & Search Toolbar */}
      <div className="gsap-doc-search grid grid-cols-1 md:grid-cols-3 gap-3">
        <label className="md:col-span-2 bg-white p-3.5 rounded-2xl border border-slate-200/90 shadow-2xs flex items-center gap-3 focus-within:ring-2 focus-within:ring-teal-500">
          {searchingSemantic ? (
            <Loader2 className="w-5 h-5 text-teal-600 animate-spin flex-shrink-0" aria-hidden />
          ) : semanticResults !== null ? (
            <Sparkles className="w-5 h-5 text-teal-600 flex-shrink-0" aria-hidden />
          ) : (
            <Search className="w-5 h-5 text-slate-400 flex-shrink-0" aria-hidden />
          )}
          <span className="sr-only">Tìm bác sĩ</span>
          <input
            type="search"
            placeholder="VD: đau thắt ngực, Tim mạch, tên bác sĩ, bệnh viện..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full text-sm bg-transparent outline-none placeholder:text-slate-400 text-slate-900"
          />
          {semanticResults !== null && (
            <span className="hidden sm:inline-flex items-center gap-1 px-2 py-0.5 rounded-lg text-[11px] font-bold bg-teal-50 text-teal-700 border border-teal-200 whitespace-nowrap">
              <Sparkles className="w-3 h-3" /> Gợi ý theo triệu chứng
            </span>
          )}
        </label>

        <div className="bg-white p-2 rounded-2xl border border-slate-200/90 shadow-2xs flex items-center gap-2">
          <Filter className="w-4 h-4 text-teal-600 ml-2 flex-shrink-0" aria-hidden />
          <select
            aria-label="Lọc theo chuyên khoa"
            value={selectedSpecialty}
            onChange={(e) => setSelectedSpecialty(e.target.value)}
            className="w-full text-sm font-semibold text-slate-700 bg-transparent outline-none py-1.5 pr-2 cursor-pointer"
          >
            <option value="ALL">Tất cả chuyên khoa ({specialtiesList.length})</option>
            {specialtiesList.map((s) => (
              <option key={s.id} value={s.name}>
                {s.name}
              </option>
            ))}
          </select>
        </div>
      </div>

      {/* Location / GPS Proximity Toolbar */}
      <div className="gsap-doc-search flex flex-wrap items-center gap-2.5">
        <div className="bg-white px-3 py-2 rounded-2xl border border-slate-200/90 shadow-2xs flex items-center gap-2">
          <MapPin className="w-4 h-4 text-teal-600 flex-shrink-0" aria-hidden />
          <select
            aria-label="Chọn khu vực ưu tiên"
            value={locationCity}
            onChange={(e) => {
              const val = e.target.value;
              userChangedLocationRef.current = true;
              setIsProfileAutoLocation(false);
              if (val !== 'GPS') setGpsCoords(null);
              setLocationCity(val);
            }}
            className="text-xs font-semibold text-slate-700 bg-transparent outline-none cursor-pointer"
          >
            <option value="">Tất cả khu vực</option>
            {gpsCoords && <option value="GPS">Vị trí GPS hiện tại</option>}
            {CITY_OPTIONS.map((opt) => (
              <option key={opt.value} value={opt.value}>
                {opt.value}
              </option>
            ))}
          </select>
        </div>
        <button
          type="button"
          onClick={handleDetectGps}
          disabled={locatingGps}
          className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-2xl bg-teal-50 hover:bg-teal-100 text-teal-700 border border-teal-200 text-xs font-semibold transition cursor-pointer disabled:opacity-50"
          title="Tìm bác sĩ gần vị trí GPS hiện tại"
        >
          <Navigation className="w-3.5 h-3.5" />
          <span>{locatingGps ? 'Đang định vị...' : 'Gần tôi (GPS)'}</span>
        </button>
        {isProfileAutoLocation && locationCity && locationCity !== 'GPS' && (
          <div className="inline-flex items-center gap-2 px-3 py-1.5 rounded-2xl bg-teal-50/80 border border-teal-200 text-xs">
            <span className="font-semibold text-teal-800">Theo địa chỉ hồ sơ</span>
            <button
              type="button"
              onClick={() => {
                userChangedLocationRef.current = true;
                setIsProfileAutoLocation(false);
                setGpsCoords(null);
                setLocationCity('');
              }}
              className="font-semibold text-teal-700 hover:text-teal-900 underline underline-offset-2 cursor-pointer"
            >
              Xem tất cả khu vực
            </button>
          </div>
        )}
      </div>

      <ClinicalDefenseBar defense={defense} />

      {loading ? (
        <SkeletonList rows={3} />
      ) : loadError && doctors.length === 0 ? (
        <ErrorState message={loadError} onRetry={fetchInitialData} />
      ) : filteredDoctors.length === 0 ? (
        <EmptyState
          title={doctors.length === 0 ? 'Chưa có bác sĩ nào trong hệ thống' : 'Không tìm thấy bác sĩ phù hợp'}
          description={doctors.length === 0 ? undefined : 'Thử bỏ bộ lọc chuyên khoa hoặc mô tả triệu chứng theo cách khác.'}
        />
      ) : (
        <div className="space-y-4">
          {paginatedDoctors.map((doc, idx) => {
            const fee = formatVnd(doc.consultationFee);
            const rating = formatRating(doc.rating, doc.reviewCount);
            const displayName = stripDuplicateAcademicTitle(doc.fullName, doc.academicTitle);
            const availability = getDoctorAvailabilityDisplay(doc);
            return (
              <div
                key={doc.id}
                className="bg-white rounded-3xl border border-slate-200/90 p-5 sm:p-6 shadow-sm hover:-translate-y-0.5 hover:shadow-md transition-all duration-300 flex flex-col md:flex-row md:items-center justify-between gap-5"
              >
                <div className="flex items-start gap-4">
                  <Link to={`/patient/doctors/${encodeURIComponent(doc.id)}`} className="shrink-0">
                    <img
                      src={getDoctorAvatar(doc, idx)}
                      alt={displayName}
                      onError={(e) => handleDoctorAvatarError(e, doc.fullName, idx)}
                      loading="lazy"
                      className="w-14 h-14 sm:w-16 sm:h-16 rounded-2xl object-cover border border-teal-200/80 shadow-2xs bg-teal-50 flex-shrink-0 hover:border-teal-400 transition"
                    />
                  </Link>
                  <div className="space-y-1.5 min-w-0">
                    <div className="flex items-center gap-2 flex-wrap">
                      {doc.academicTitle && (
                        <span className="px-2 py-0.5 rounded-lg text-xs font-bold bg-slate-100 text-slate-700 border border-slate-200">{doc.academicTitle}</span>
                      )}
                      <h2 className="font-display text-base font-bold text-slate-900">
                        <Link to={`/patient/doctors/${encodeURIComponent(doc.id)}`} className="hover:text-teal-700 transition">
                          {displayName}
                        </Link>
                      </h2>
                      {doc.similarityScore != null && (
                        <span className="px-2 py-0.5 rounded-full text-xs font-bold bg-teal-50 text-teal-700 border border-teal-200 flex items-center gap-1">
                          <Sparkles className="w-3 h-3" />
                          Phù hợp {(doc.similarityScore * 100).toFixed(0)}%
                        </span>
                      )}
                      {doc.distanceKm != null && (
                        <span className="px-2 py-0.5 rounded-full text-xs font-semibold bg-sky-50 text-sky-700 border border-sky-200 flex items-center gap-1 tabular-nums">
                          <MapPin className="w-3 h-3" />~{doc.distanceKm.toFixed(1)} km
                        </span>
                      )}
                    </div>
                    <div className="flex items-center gap-1.5 flex-wrap">
                      {doc.specialties?.map((spec) => (
                        <span key={spec} className="px-2 py-0.5 rounded-full text-xs font-semibold bg-teal-50 text-teal-800 border border-teal-200">
                          {spec}
                        </span>
                      ))}
                      <span className="px-2 py-0.5 rounded-full text-xs font-semibold bg-emerald-50 text-emerald-800 border border-emerald-200 flex items-center gap-1">
                        <CheckCircle2 className="w-3 h-3" /> Đã thẩm định chứng chỉ hành nghề
                      </span>
                    </div>

                    {availability && (
                      <div className="flex flex-wrap items-center gap-1.5">
                        {availability.warningBadgeText && (
                          <span
                            title={availability.detailWarning ?? undefined}
                            className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                              availability.warningTone === 'rose'
                                ? 'bg-rose-50 text-rose-800 border-rose-200'
                                : 'bg-amber-50 text-amber-800 border-amber-200'
                            }`}
                          >
                            <TriangleAlert className="w-3 h-3 shrink-0" aria-hidden />
                            {availability.warningBadgeText}
                          </span>
                        )}
                        {availability.nextSlotText && (
                          <span
                            className={`inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-semibold border ${
                              availability.slotTone === 'emerald'
                                ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                                : 'bg-sky-50 text-sky-800 border-sky-200'
                            }`}
                          >
                            <Clock className="w-3 h-3 shrink-0" aria-hidden />
                            Slot trống kế tiếp: {availability.nextSlotText}
                          </span>
                        )}
                        {availability.slotsTodayText && (
                          <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-medium bg-teal-50 text-teal-800 border border-teal-200">
                            {availability.slotsTodayText}
                          </span>
                        )}
                        {!availability.nextSlotText &&
                          availability.detailWarning &&
                          availability.detailWarning !== availability.warningBadgeText && (
                            <span className="text-xs text-slate-600">{availability.detailWarning}</span>
                          )}
                      </div>
                    )}

                    {(doc.hospitalAffiliation || doc.clinicAddress) && (
                      <div className="space-y-1 text-xs text-slate-700 font-medium">
                        {doc.hospitalAffiliation && (
                          <div className="flex flex-wrap items-center gap-2">
                            <span className="inline-flex items-center gap-1 text-teal-800 font-semibold">
                              <Building2 className="w-3.5 h-3.5 text-teal-600 flex-shrink-0" />
                              {doc.hospitalAffiliation}
                            </span>
                            {doc.department && (
                              <>
                                <span className="text-slate-300">•</span>
                                <span className="text-slate-600">{doc.department}</span>
                              </>
                            )}
                          </div>
                        )}
                        {doc.clinicAddress && (
                          <div className="flex flex-wrap items-center gap-1.5 text-slate-600 font-normal">
                            <MapPin className="w-3.5 h-3.5 text-slate-400 shrink-0" aria-hidden />
                            <span>{doc.clinicAddress}</span>
                            <a
                              href={`https://maps.google.com/?q=${encodeURIComponent(doc.clinicAddress)}`}
                              target="_blank"
                              rel="noreferrer"
                              className="text-teal-700 font-semibold hover:underline ml-1"
                            >
                              Chỉ đường
                            </a>
                          </div>
                        )}
                      </div>
                    )}

                    {doc.bio && <p className="text-xs text-slate-600 leading-relaxed line-clamp-2">{doc.bio}</p>}

                    <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-xs text-slate-600 pt-1 border-t border-slate-100 mt-2">
                      {doc.licenseNumber && (
                        <span className="flex items-center gap-1 font-mono text-[11px]">
                          <BadgeCheck className="w-3.5 h-3.5 text-slate-400" /> CCHN: {doc.licenseNumber}
                        </span>
                      )}
                      {doc.yearsOfExperience ? <span>Kinh nghiệm: <strong className="text-slate-800">{doc.yearsOfExperience} năm</strong></span> : null}
                      {rating ? (
                        <button
                          type="button"
                          onClick={() => setViewingReviewsDoctor(doc)}
                          className="inline-flex items-center gap-1 text-amber-700 font-bold hover:underline cursor-pointer"
                          title="Xem nhận xét từ bệnh nhân"
                        >
                          <Star className="w-3.5 h-3.5 fill-amber-400 text-amber-400" aria-hidden />
                          <span>{rating}</span>
                          <span className="text-slate-500 font-normal">({doc.reviewCount} đánh giá)</span>
                        </button>
                      ) : (
                        <span className="text-slate-500 italic">Chưa có đánh giá</span>
                      )}
                    </div>
                  </div>
                </div>

                <div className="flex md:flex-col items-center md:items-end justify-between gap-3 border-t md:border-t-0 pt-4 md:pt-0 border-slate-100 flex-shrink-0">
                  <div className="text-left md:text-right">
                    <span className="text-[11px] text-slate-500 block font-medium">Phí khám:</span>
                    {fee ? (
                      <span className="text-lg font-bold text-teal-700">{fee}</span>
                    ) : (
                      <span className="text-sm font-semibold text-slate-600">Liên hệ</span>
                    )}
                  </div>
                  <div className="flex items-center gap-2 flex-wrap">
                    <Link
                      to={`/patient/doctors/${encodeURIComponent(doc.id)}`}
                      className="inline-flex items-center gap-1.5 px-3.5 py-2.5 border border-slate-200 bg-white hover:bg-slate-50 text-slate-700 rounded-xl text-sm font-semibold transition"
                    >
                      <User className="w-4 h-4 text-slate-500" /> Xem hồ sơ
                    </Link>
                    <button
                      type="button"
                      onClick={() => setBookingDoctor(doc)}
                      className="inline-flex items-center gap-2 px-5 py-2.5 bg-teal-600 hover:bg-teal-700 text-white rounded-xl text-sm font-bold transition shadow-xs cursor-pointer"
                    >
                      <Calendar className="w-4 h-4" /> Đặt khám
                    </button>
                  </div>
                </div>
              </div>
            );
          })}

          <div className="bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-xs">
            <Pagination
              currentPage={page}
              totalItems={filteredDoctors.length}
              pageSize={pageSize}
              onPageChange={setPage}
              onPageSizeChange={setPageSize}
              pageSizeOptions={[4, 6, 12, 20]}
              itemLabel="bác sĩ"
            />
          </div>
        </div>
      )}

      <BookingModal
        open={bookingDoctor !== null}
        doctor={bookingDoctor}
        initialConsultationType={initialMode}
        onClose={() => {
          setBookingDoctor(null);
          if (searchParams.has('book') || searchParams.has('doctorId')) {
            const next = new URLSearchParams(searchParams);
            next.delete('book');
            next.delete('doctorId');
            setSearchParams(next, { replace: true });
          }
        }}
      />

      {/* Doctor Reviews List Modal */}
      {viewingReviewsDoctor && (
        <DoctorReviewsListModal
          isOpen={!!viewingReviewsDoctor}
          onClose={() => setViewingReviewsDoctor(null)}
          doctorId={viewingReviewsDoctor.id}
          doctorName={viewingReviewsDoctor.fullName}
          doctorHospital={viewingReviewsDoctor.hospitalAffiliation || undefined}
          doctorSpecialty={viewingReviewsDoctor.specialties?.join(', ')}
          doctorRating={viewingReviewsDoctor.rating || undefined}
          reviewCount={viewingReviewsDoctor.reviewCount || undefined}
        />
      )}
    </div>
  );
};
