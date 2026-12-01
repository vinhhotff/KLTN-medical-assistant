import React, { useCallback, useEffect, useMemo, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import {
  ArrowLeft,
  Award,
  BadgeCheck,
  Briefcase,
  Building2,
  Calendar,
  CalendarPlus,
  CheckCircle2,
  Clock,
  ExternalLink,
  FileBadge,
  GraduationCap,
  HeartPulse,
  MapPin,
  MessageSquareHeart,
  Pin,
  ShieldCheck,
  Sparkles,
  Star,
  Stethoscope,
  ThumbsUp,
  Users,
  Video,
} from 'lucide-react';
import { api, type DoctorReviewDto } from '../../services/api';
import { useAuthStore } from '../../store/useAuthStore';
import { BookingModal, type BookableDoctor, type ConsultationType } from '../../components/booking/BookingModal';
import { SlotPicker, type DoctorSlot } from '../../components/booking/SlotPicker';
import { MedicalDisclaimerBanner } from '../../components/common/MedicalDisclaimerBanner';
import { ErrorState, Skeleton, cn } from '../../components/ui';
import { getApiErrorMessage } from '../../utils/apiError';
import { localDateOffset } from '../../utils/date';
import { formatRating, formatVnd } from '../../utils/display';
import {
  formatDoctorDisplayName,
  getDoctorAvatar,
  handleDoctorAvatarError,
  parseDoctorClinicalBio,
  stripDuplicateAcademicTitle,
} from '../../utils/doctorDisplay';

interface PublicDoctorProfile extends BookableDoctor {
  profileId?: string;
  email?: string;
  phone?: string;
  bio?: string | null;
  licenseNumber?: string | null;
  hasLicenseDocument?: boolean;
  licenseIssuedDate?: string | null;
  licenseIssuedBy?: string | null;
  scopeOfPractice?: string | null;
  yearsOfExperience?: number | null;
  isVerified?: boolean;
  verified?: boolean;
  verificationStatus?: string | null;
  department?: string | null;
  city?: string | null;
  district?: string | null;
  latitude?: number | null;
  longitude?: number | null;
  rating?: number | null;
  totalConsultations?: number | null;
  reviewCount?: number | null;
  slotDurationMinutes?: number | null;
  bufferTimeMinutes?: number | null;
  createdAt?: string | null;
}

type ProfileTab = 'feed' | 'about' | 'schedule' | 'reviews';

const RATING_LEVELS = [5, 4, 3, 2, 1] as const;

export const DoctorPublicProfilePage: React.FC = () => {
  const { doctorId } = useParams<{ doctorId: string }>();
  const navigate = useNavigate();
  const location = useLocation();
  const { isAuthenticated, user } = useAuthStore();
  const isInsidePatientShell = location.pathname.startsWith('/patient');

  const [doctor, setDoctor] = useState<PublicDoctorProfile | null>(null);
  const [reviews, setReviews] = useState<DoctorReviewDto[]>([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState<string | null>(null);
  const [activeTab, setActiveTab] = useState<ProfileTab>('feed');
  const [filterRating, setFilterRating] = useState<number | null>(null);

  // Schedule preview tab state (never auto-opens BookingModal on page load)
  const [previewDate, setPreviewDate] = useState(() => localDateOffset(1));
  const [previewSlot, setPreviewSlot] = useState<DoctorSlot | null>(null);

  // Manual booking modal state (ONLY opened when user explicitly clicks a CTA)
  const [bookingOpen, setBookingOpen] = useState(false);
  const [bookingMode, setBookingMode] = useState<ConsultationType>('IN_PERSON');

  const fetchDoctorProfile = useCallback(async () => {
    if (!doctorId) {
      setLoadError('Thiếu mã định danh bác sĩ.');
      setLoading(false);
      return;
    }
    try {
      setLoading(true);
      setLoadError(null);
      const [docRes, reviewsRes] = await Promise.allSettled([
        api.get(`/doctors/${encodeURIComponent(doctorId)}`),
        api.get(`/doctors/${encodeURIComponent(doctorId)}/reviews`),
      ]);
      if (docRes.status === 'fulfilled' && docRes.value.data?.data) {
        const fetched = docRes.value.data.data as PublicDoctorProfile;
        setDoctor({ ...fetched, id: fetched.id || doctorId });
      } else {
        const reason = docRes.status === 'rejected' ? docRes.reason : null;
        setLoadError(getApiErrorMessage(reason, 'Không tìm thấy hồ sơ bác sĩ này.'));
      }
      if (reviewsRes.status === 'fulfilled' && Array.isArray(reviewsRes.value.data?.data)) {
        setReviews(reviewsRes.value.data.data);
      } else {
        setReviews([]);
      }
    } finally {
      setLoading(false);
    }
  }, [doctorId]);

  useEffect(() => {
    void fetchDoctorProfile();
  }, [fetchDoctorProfile]);

  const parsedBio = useMemo(() => parseDoctorClinicalBio(doctor?.bio), [doctor?.bio]);

  const ratingCounts = useMemo(() => {
    const counts: Record<number, number> = { 5: 0, 4: 0, 3: 0, 2: 0, 1: 0 };
    for (const r of reviews) {
      if (r.rating >= 1 && r.rating <= 5) {
        counts[r.rating] = (counts[r.rating] || 0) + 1;
      }
    }
    return counts;
  }, [reviews]);

  const filteredReviews = useMemo(
    () => (filterRating ? reviews.filter((r) => r.rating === filterRating) : reviews),
    [reviews, filterRating],
  );

  const handleOpenBooking = (mode: ConsultationType = 'IN_PERSON') => {
    if (!isAuthenticated || (user?.role !== 'PATIENT' && user?.role !== 'ADMIN')) {
      navigate('/login');
      return;
    }
    setBookingMode(mode);
    setBookingOpen(true);
  };

  const handleBack = () => {
    if (window.history.length > 1) {
      navigate(-1);
    } else {
      navigate(isInsidePatientShell ? '/patient/doctors' : '/');
    }
  };

  const renderContent = () => {
    if (loading) {
      return (
        <div className="space-y-5">
          <div className="bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-xs">
            <Skeleton className="h-44 sm:h-56 w-full rounded-none" />
            <div className="p-6 flex flex-col sm:flex-row gap-4 items-start">
              <Skeleton className="w-28 h-28 sm:w-36 sm:h-36 rounded-3xl -mt-16 border-4 border-white shrink-0" />
              <div className="flex-1 space-y-2.5 w-full">
                <Skeleton className="h-7 w-72 max-w-full" />
                <Skeleton className="h-4 w-96 max-w-full" />
                <Skeleton className="h-4 w-56" />
              </div>
            </div>
          </div>
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5">
            <Skeleton className="h-80 rounded-2xl lg:col-span-5" />
            <Skeleton className="h-80 rounded-2xl lg:col-span-7" />
          </div>
        </div>
      );
    }

    if (loadError || !doctor) {
      return (
        <div className="space-y-4">
          <button
            type="button"
            onClick={handleBack}
            className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900 cursor-pointer"
          >
            <ArrowLeft className="w-4 h-4" /> Quay lại
          </button>
          <ErrorState message={loadError || 'Không tìm thấy hồ sơ bác sĩ.'} onRetry={fetchDoctorProfile} />
        </div>
      );
    }

    const displayName = formatDoctorDisplayName(doctor.fullName, doctor.academicTitle);
    const cleanNameOnly = stripDuplicateAcademicTitle(doctor.fullName, doctor.academicTitle);
    const verified = Boolean(doctor.verified ?? doctor.isVerified);
    const feeText = formatVnd(doctor.consultationFee);
    const ratingText = formatRating(doctor.rating, doctor.reviewCount);
    const totalReviewsDisplay = doctor.reviewCount ?? reviews.length;
    const fullAddress = [doctor.clinicAddress, doctor.district, doctor.city]
      .filter((p) => p && p.trim().length > 0)
      .filter((v, idx, arr) => arr.indexOf(v) === idx)
      .join(', ');
    const workplaceLabel = parsedBio.workplace || [doctor.hospitalAffiliation, doctor.department].filter(Boolean).join(' — ');
    const mapsHref =
      doctor.latitude != null && doctor.longitude != null
        ? `https://maps.google.com/?q=${doctor.latitude},${doctor.longitude}`
        : fullAddress
          ? `https://maps.google.com/?q=${encodeURIComponent(fullAddress)}`
          : null;

    const tabs: Array<{ id: ProfileTab; label: string; badge?: number }> = [
      { id: 'feed', label: 'Hồ sơ & Kinh nghiệm' },
      { id: 'about', label: 'Chứng chỉ & Chuyên môn' },
      { id: 'schedule', label: 'Lịch khám còn trống' },
      { id: 'reviews', label: 'Đánh giá người bệnh', badge: totalReviewsDisplay || undefined },
    ];

    return (
      <div className="space-y-5">
        {/* ================= FACEBOOK-STYLE PROFILE HEADER CARD ================= */}
        <section className="bg-white rounded-2xl border border-slate-200/90 shadow-clinical-sm overflow-hidden">
          {/* Cover Photo Banner */}
          <div className="relative h-44 sm:h-56 bg-gradient-to-br from-slate-900 via-teal-900 to-emerald-800 overflow-hidden">
            {/* Subtle medical grid & ECG accent */}
            <svg
              className="absolute inset-0 w-full h-full opacity-15 pointer-events-none"
              viewBox="0 0 1200 300"
              preserveAspectRatio="none"
              aria-hidden
            >
              <path
                d="M0 170 H260 L295 170 L318 95 L345 235 L370 140 L395 170 H720 L755 170 L778 85 L805 245 L830 135 L855 170 H1200"
                fill="none"
                stroke="#5EEAD4"
                strokeWidth="3"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            </svg>
            <div className="absolute -right-16 -top-16 w-72 h-72 rounded-full bg-teal-400/20 blur-3xl pointer-events-none" />
            <div className="absolute left-1/3 -bottom-20 w-80 h-60 rounded-full bg-cyan-400/15 blur-3xl pointer-events-none" />

            <div className="relative z-10 h-full p-4 sm:p-6 flex flex-col justify-between">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <button
                  type="button"
                  onClick={handleBack}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-white/15 hover:bg-white/25 backdrop-blur-md text-white text-xs font-semibold border border-white/20 transition cursor-pointer"
                >
                  <ArrowLeft className="w-3.5 h-3.5" /> Quay lại
                </button>
                {verified && (
                  <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-emerald-500/20 backdrop-blur-md text-emerald-100 border border-emerald-300/35 text-xs font-semibold">
                    <ShieldCheck className="w-3.5 h-3.5 text-emerald-300" />
                    Chứng chỉ hành nghề đã thẩm định
                  </span>
                )}
              </div>

              {doctor.hospitalAffiliation && (
                <div className="hidden sm:flex items-center justify-end text-right">
                  <div className="px-3.5 py-2 rounded-xl bg-slate-950/35 backdrop-blur-md border border-white/15 text-white/95">
                    <p className="text-[11px] uppercase tracking-wider text-teal-200 font-semibold">Đơn vị công tác</p>
                    <p className="text-xs font-bold">{doctor.hospitalAffiliation}</p>
                  </div>
                </div>
              )}
            </div>
          </div>

          {/* Overlapping Avatar + Identity + Social Stats + CTAs */}
          <div className="px-5 sm:px-8 pb-5 pt-4">
            <div className="flex flex-col lg:flex-row lg:items-center justify-between gap-4 relative z-20">
              <div className="flex flex-col sm:flex-row sm:items-start gap-4 sm:gap-5 min-w-0">
                <div className="relative w-28 h-28 sm:w-36 sm:h-36 -mt-16 sm:-mt-20 shrink-0">
                  <img
                    src={getDoctorAvatar(doctor, 0)}
                    alt={displayName}
                    onError={(e) => handleDoctorAvatarError(e, doctor.fullName, 0)}
                    className="w-full h-full rounded-3xl object-cover border-4 border-white bg-white shadow-clinical-md"
                  />
                  {verified && (
                    <span
                      title="Bác sĩ đã được hội đồng thẩm định chứng chỉ hành nghề"
                      className="absolute -bottom-1 -right-1 w-8 h-8 rounded-full bg-teal-600 text-white border-2 border-white flex items-center justify-center shadow-sm"
                    >
                      <BadgeCheck className="w-4 h-4" />
                    </span>
                  )}
                </div>

                <div className="min-w-0 space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    {doctor.academicTitle && (
                      <span className="px-2.5 py-0.5 rounded-lg bg-teal-50 text-teal-800 border border-teal-200 text-xs font-bold">
                        {doctor.academicTitle}
                      </span>
                    )}
                    {doctor.specialties?.map((spec) => (
                      <span
                        key={spec}
                        className="px-2.5 py-0.5 rounded-full bg-slate-100 text-slate-700 border border-slate-200 text-xs font-semibold"
                      >
                        {spec}
                      </span>
                    ))}
                  </div>

                  <h1 className="font-display text-2xl sm:text-3xl font-bold text-slate-900 truncate">
                    {cleanNameOnly}
                  </h1>

                  <p className="text-sm text-slate-600 flex flex-wrap items-center gap-x-2 gap-y-1">
                    {doctor.hospitalAffiliation && (
                      <span className="inline-flex items-center gap-1 font-medium text-slate-800">
                        <Building2 className="w-4 h-4 text-teal-600 shrink-0" />
                        {doctor.hospitalAffiliation}
                      </span>
                    )}
                    {doctor.department && (
                      <>
                        <span className="text-slate-300">·</span>
                        <span>{doctor.department}</span>
                      </>
                    )}
                  </p>

                  {/* Social-style KPI summary line */}
                  <div className="flex flex-wrap items-center gap-x-4 gap-y-1.5 pt-1 text-xs sm:text-sm text-slate-600">
                    {doctor.yearsOfExperience ? (
                      <span className="inline-flex items-center gap-1 font-semibold text-teal-800">
                        <Award className="w-4 h-4 text-teal-600" />
                        {doctor.yearsOfExperience} năm kinh nghiệm
                      </span>
                    ) : null}
                    {doctor.totalConsultations ? (
                      <span className="inline-flex items-center gap-1">
                        <Users className="w-4 h-4 text-slate-400" />
                        <strong className="text-slate-900 tabular-nums">
                          {doctor.totalConsultations.toLocaleString('vi-VN')}
                        </strong>{' '}
                        lượt khám hoàn tất
                      </span>
                    ) : null}
                    {ratingText ? (
                      <button
                        type="button"
                        onClick={() => setActiveTab('reviews')}
                        className="inline-flex items-center gap-1 text-amber-700 font-bold hover:underline cursor-pointer"
                      >
                        <Star className="w-4 h-4 fill-amber-400 text-amber-400" />
                        <span>{ratingText}</span>
                        <span className="text-slate-500 font-normal">({totalReviewsDisplay} đánh giá)</span>
                      </button>
                    ) : (
                      <span className="text-slate-500 italic">Chưa có đánh giá</span>
                    )}
                    {feeText && (
                      <span className="font-mono font-bold text-teal-700">
                        {feeText} / lượt
                      </span>
                    )}
                  </div>
                </div>
              </div>

              {/* Action buttons (Booking ONLY triggered on explicit click) */}
              <div className="flex flex-wrap items-center gap-2.5 shrink-0 pt-2 lg:pb-1">
                <button
                  type="button"
                  onClick={() => handleOpenBooking('IN_PERSON')}
                  className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-teal-600 hover:bg-teal-700 text-white text-sm font-semibold shadow-clinical-sm transition cursor-pointer"
                >
                  <CalendarPlus className="w-4 h-4" />
                  Đặt lịch khám
                </button>
                <button
                  type="button"
                  onClick={() => handleOpenBooking('ONLINE')}
                  className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-teal-50 hover:bg-teal-100 text-teal-800 border border-teal-200 text-sm font-semibold transition cursor-pointer"
                >
                  <Video className="w-4 h-4" />
                  Tư vấn Online
                </button>
                <Link
                  to={isInsidePatientShell ? '/patient/doctors' : '/'}
                  className="inline-flex items-center gap-1.5 px-3.5 py-2.5 rounded-xl border border-slate-200 bg-white hover:bg-slate-50 text-slate-700 text-sm font-medium transition"
                >
                  <Stethoscope className="w-4 h-4 text-slate-500" />
                  Bác sĩ khác
                </Link>
              </div>
            </div>
          </div>

          {/* Sticky Facebook-Style Tabs Bar */}
          <div className="px-4 sm:px-8 border-t border-slate-200 bg-white flex items-center gap-1 overflow-x-auto [scrollbar-width:none] [&::-webkit-scrollbar]:hidden">
            {tabs.map((t) => {
              const active = activeTab === t.id;
              return (
                <button
                  key={t.id}
                  type="button"
                  onClick={() => setActiveTab(t.id)}
                  className={cn(
                    'relative px-4 py-3.5 text-sm font-semibold whitespace-nowrap transition-colors cursor-pointer flex items-center gap-2',
                    active ? 'text-teal-700' : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900 rounded-lg my-1 py-2.5',
                  )}
                >
                  <span>{t.label}</span>
                  {t.badge != null && (
                    <span className={cn('px-2 py-0.5 rounded-full text-xs font-bold', active ? 'bg-teal-100 text-teal-800' : 'bg-slate-100 text-slate-600')}>
                      {t.badge}
                    </span>
                  )}
                  {active && <span className="absolute bottom-0 left-2 right-2 h-[3px] rounded-t-full bg-teal-600" />}
                </button>
              );
            })}
          </div>
        </section>

        {/* ================= TAB 1: FACEBOOK 2-COLUMN PROFILE & EXPERIENCE FEED ================= */}
        {activeTab === 'feed' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-5 items-start">
            {/* LEFT SIDEBAR: FACEBOOK "GIỚI THIỆU" INTRO CARD + MINI REVIEWS */}
            <aside className="lg:col-span-5 space-y-5 lg:sticky lg:top-24">
              <div className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-xs space-y-4">
                <div className="flex items-center justify-between">
                  <h2 className="font-display text-lg font-bold text-slate-900">Giới thiệu</h2>
                  {verified && (
                    <span className="text-[11px] font-semibold px-2 py-0.5 rounded-md bg-emerald-50 text-emerald-700 border border-emerald-200">
                      Hồ sơ xác thực
                    </span>
                  )}
                </div>

                {parsedBio.summary && (
                  <p className="text-sm text-slate-700 leading-relaxed text-center bg-slate-50/90 border border-slate-200/70 rounded-xl p-3.5">
                    {parsedBio.summary}
                  </p>
                )}

                <ul className="space-y-3 text-sm text-slate-700">
                  {workplaceLabel && (
                    <li className="flex items-start gap-3">
                      <Briefcase className="w-4 h-4 text-slate-500 mt-0.5 shrink-0" />
                      <span>
                        Công tác tại <strong className="text-slate-900">{workplaceLabel}</strong>
                      </span>
                    </li>
                  )}
                  {(doctor.academicTitle || doctor.yearsOfExperience) && (
                    <li className="flex items-start gap-3">
                      <GraduationCap className="w-4 h-4 text-slate-500 mt-0.5 shrink-0" />
                      <span>
                        {[
                          doctor.academicTitle ? `Học vị ${doctor.academicTitle}` : null,
                          doctor.yearsOfExperience ? `${doctor.yearsOfExperience} năm kinh nghiệm lâm sàng` : null,
                        ]
                          .filter(Boolean)
                          .join(' · ')}
                      </span>
                    </li>
                  )}
                  {doctor.specialties && doctor.specialties.length > 0 && (
                    <li className="flex items-start gap-3">
                      <Stethoscope className="w-4 h-4 text-teal-600 mt-0.5 shrink-0" />
                      <span>
                        Chuyên khoa <strong className="text-slate-900">{doctor.specialties.join(', ')}</strong>
                      </span>
                    </li>
                  )}
                  {doctor.licenseNumber && (
                    <li className="flex items-start gap-3">
                      <FileBadge className="w-4 h-4 text-emerald-600 mt-0.5 shrink-0" />
                      <span>
                        Số CCHN: <strong className="font-mono text-slate-900">{doctor.licenseNumber}</strong>
                        {doctor.licenseIssuedBy ? ` (${doctor.licenseIssuedBy})` : ''}
                      </span>
                    </li>
                  )}
                  {(fullAddress || doctor.city) && (
                    <li className="flex items-start gap-3">
                      <MapPin className="w-4 h-4 text-rose-500 mt-0.5 shrink-0" />
                      <div className="min-w-0">
                        <span>{fullAddress || doctor.city}</span>
                        {mapsHref && (
                          <a
                            href={mapsHref}
                            target="_blank"
                            rel="noreferrer"
                            className="ml-2 inline-flex items-center gap-1 text-xs font-semibold text-teal-700 hover:underline"
                          >
                            Chỉ đường <ExternalLink className="w-3 h-3" />
                          </a>
                        )}
                      </div>
                    </li>
                  )}
                  <li className="flex items-start gap-3">
                    <Clock className="w-4 h-4 text-slate-500 mt-0.5 shrink-0" />
                    <span>
                      Thời lượng khám{' '}
                      <strong className="text-slate-900">{doctor.slotDurationMinutes || 30} phút/ca</strong>
                      {feeText ? ` · Phí ${feeText}` : ''}
                    </span>
                  </li>
                </ul>

                <button
                  type="button"
                  onClick={() => setActiveTab('about')}
                  className="w-full py-2 rounded-xl bg-slate-100 hover:bg-slate-200/80 text-slate-800 text-xs font-semibold transition cursor-pointer"
                >
                  Xem đầy đủ thông tin chứng chỉ &amp; chuyên môn
                </button>
              </div>

              {/* Left Sidebar Card 2: Recent Verified Patient Reviews Preview */}
              <div className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-xs space-y-3.5">
                <div className="flex items-center justify-between">
                  <h3 className="font-display text-base font-bold text-slate-900">Đánh giá từ người bệnh</h3>
                  <button
                    type="button"
                    onClick={() => setActiveTab('reviews')}
                    className="text-xs font-semibold text-teal-700 hover:underline cursor-pointer"
                  >
                    Xem tất cả
                  </button>
                </div>

                {reviews.length === 0 ? (
                  <p className="text-xs text-slate-500 leading-relaxed">
                    {totalReviewsDisplay > 0
                      ? `Bác sĩ có ${totalReviewsDisplay} đánh giá với điểm trung bình ${ratingText || '—'}. Chuyển sang thẻ Đánh giá để xem chi tiết.`
                      : 'Chưa có nhận xét chi tiết nào được ghi nhận cho bác sĩ này.'}
                  </p>
                ) : (
                  <div className="space-y-3">
                    {reviews.slice(0, 2).map((rev) => (
                      <div key={rev.id} className="p-3 rounded-xl bg-slate-50 border border-slate-200/70 space-y-1.5">
                        <div className="flex items-center justify-between gap-2">
                          <span className="text-xs font-bold text-slate-900">{rev.patientName || 'Người bệnh'}</span>
                          <span className="inline-flex items-center gap-0.5 text-amber-600 text-xs font-bold">
                            <Star className="w-3.5 h-3.5 fill-amber-400 text-amber-400" /> {rev.rating}.0
                          </span>
                        </div>
                        {rev.comment && <p className="text-xs text-slate-700 leading-relaxed line-clamp-3">"{rev.comment}"</p>}
                      </div>
                    ))}
                  </div>
                )}
              </div>
            </aside>

            {/* RIGHT FEED: FACEBOOK-STYLE CLINICAL EXPERIENCE TIMELINE POSTS */}
            <div className="lg:col-span-7 space-y-5">
              {/* Feed Post 1: Pinned Clinical Bio & Highlights */}
              <article className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-xs space-y-3.5">
                <div className="flex items-center justify-between gap-2">
                  <div className="flex items-center gap-3 min-w-0">
                    <img
                      src={getDoctorAvatar(doctor, 0)}
                      alt={displayName}
                      onError={(e) => handleDoctorAvatarError(e, doctor.fullName, 0)}
                      className="w-10 h-10 rounded-full object-cover border border-slate-200 shrink-0"
                    />
                    <div className="min-w-0">
                      <p className="font-semibold text-sm text-slate-900 truncate">{displayName}</p>
                      <p className="text-xs text-slate-500 flex items-center gap-1">
                        <Pin className="w-3 h-3 text-teal-600" />
                        <span>Bài ghim · Tiểu sử &amp; định hướng lâm sàng</span>
                      </p>
                    </div>
                  </div>
                  <span className="px-2.5 py-1 rounded-full bg-teal-50 text-teal-800 border border-teal-200 text-[11px] font-semibold shrink-0">
                    Giới thiệu chuyên môn
                  </span>
                </div>

                <p className="text-sm text-slate-700 leading-relaxed">
                  {parsedBio.summary ||
                    doctor.scopeOfPractice ||
                    `Bác sĩ chuyên khoa ${doctor.specialties?.join(', ') || 'lâm sàng'} công tác tại ${doctor.hospitalAffiliation || 'bệnh viện tuyến chuyên khoa'}.`}
                </p>

                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5 pt-1">
                  <div className="rounded-xl bg-slate-50 border border-slate-200/80 p-3">
                    <span className="text-[11px] text-slate-500 block">Thâm niên</span>
                    <span className="font-display font-bold text-base text-slate-900">
                      {doctor.yearsOfExperience ? `${doctor.yearsOfExperience} năm` : 'Đang cập nhật'}
                    </span>
                  </div>
                  <div className="rounded-xl bg-slate-50 border border-slate-200/80 p-3">
                    <span className="text-[11px] text-slate-500 block">Ca hội chẩn</span>
                    <span className="font-display font-bold text-base text-slate-900 tabular-nums">
                      {doctor.totalConsultations ? doctor.totalConsultations.toLocaleString('vi-VN') : '0'}
                    </span>
                  </div>
                  <div className="rounded-xl bg-slate-50 border border-slate-200/80 p-3 col-span-2 sm:col-span-1">
                    <span className="text-[11px] text-slate-500 block">Phí tư vấn</span>
                    <span className="font-display font-bold text-base text-teal-700">{feeText || 'Liên hệ'}</span>
                  </div>
                </div>
              </article>

              {/* Feed Post 2: Work Experience & Accreditation Timeline */}
              <article className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-xs space-y-4">
                <div className="flex items-center gap-3">
                  <img
                    src={getDoctorAvatar(doctor, 0)}
                    alt={displayName}
                    onError={(e) => handleDoctorAvatarError(e, doctor.fullName, 0)}
                    className="w-10 h-10 rounded-full object-cover border border-slate-200 shrink-0"
                  />
                  <div>
                    <p className="font-semibold text-sm text-slate-900">{displayName}</p>
                    <p className="text-xs text-slate-500">Quá trình công tác &amp; kinh nghiệm lâm sàng</p>
                  </div>
                </div>

                <ol className="relative border-l-2 border-teal-200 ml-3 pl-5 space-y-4">
                  <li>
                    <span className="absolute -left-[9px] mt-1 w-4 h-4 rounded-full bg-teal-600 border-2 border-white shadow-xs" />
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <h3 className="font-semibold text-sm text-slate-900">
                        {doctor.hospitalAffiliation || 'Đơn vị công tác chuyên khoa'}
                      </h3>
                      <span className="px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700 border border-emerald-200 text-[11px] font-semibold">
                        Đang công tác
                      </span>
                    </div>
                    {doctor.department && <p className="text-xs text-teal-800 font-medium mt-0.5">{doctor.department}</p>}
                    {(parsedBio.clinicalExperience || doctor.yearsOfExperience) && (
                      <p className="text-xs text-slate-600 mt-1.5 leading-relaxed">
                        {parsedBio.clinicalExperience || `${doctor.yearsOfExperience} năm trực tiếp thăm khám và điều trị bệnh nhân.`}
                      </p>
                    )}
                  </li>

                  {(doctor.scopeOfPractice || parsedBio.pathologyScope) && (
                    <li>
                      <span className="absolute -left-[9px] mt-1 w-4 h-4 rounded-full bg-sky-500 border-2 border-white shadow-xs" />
                      <h3 className="font-semibold text-sm text-slate-900">Phạm vi chuyên môn &amp; Điều trị</h3>
                      <p className="text-xs text-slate-600 mt-1 leading-relaxed">
                        {doctor.scopeOfPractice || parsedBio.pathologyScope}
                      </p>
                    </li>
                  )}

                  {doctor.licenseNumber && (
                    <li>
                      <span className="absolute -left-[9px] mt-1 w-4 h-4 rounded-full bg-amber-500 border-2 border-white shadow-xs" />
                      <h3 className="font-semibold text-sm text-slate-900">Chứng chỉ hành nghề khám bệnh, chữa bệnh</h3>
                      <p className="text-xs text-slate-600 mt-1">
                        Mã CCHN: <strong className="font-mono text-slate-800">{doctor.licenseNumber}</strong>
                        {doctor.licenseIssuedBy ? ` · Cơ quan cấp: ${doctor.licenseIssuedBy}` : ''}
                        {doctor.licenseIssuedDate ? ` · Ngày cấp: ${doctor.licenseIssuedDate}` : ''}
                      </p>
                    </li>
                  )}
                </ol>
              </article>

              {/* Feed Post 3: Clinical Conditions, ICD-10 & Symptoms Handled */}
              {(parsedBio.icdCodes.length > 0 || parsedBio.symptoms.length > 0 || parsedBio.patientComplaints.length > 0) && (
                <article className="bg-white rounded-2xl border border-slate-200/90 p-5 shadow-xs space-y-4">
                  <div className="flex items-center gap-3">
                    <img
                      src={getDoctorAvatar(doctor, 0)}
                      alt={displayName}
                      onError={(e) => handleDoctorAvatarError(e, doctor.fullName, 0)}
                      className="w-10 h-10 rounded-full object-cover border border-slate-200 shrink-0"
                    />
                    <div>
                      <p className="font-semibold text-sm text-slate-900">{displayName}</p>
                      <p className="text-xs text-slate-500">Nhóm bệnh lý, mã ICD-10 &amp; triệu chứng tiếp nhận</p>
                    </div>
                  </div>

                  {parsedBio.icdCodes.length > 0 && (
                    <div className="space-y-1.5">
                      <p className="text-xs font-bold uppercase tracking-wider text-slate-500">Mã ICD-10 thường tiếp nhận</p>
                      <div className="flex flex-wrap gap-1.5">
                        {parsedBio.icdCodes.map((code) => (
                          <span key={code} className="px-2.5 py-1 rounded-lg bg-slate-100 text-slate-800 font-mono text-xs font-bold border border-slate-200">
                            {code}
                          </span>
                        ))}
                      </div>
                    </div>
                  )}

                  {parsedBio.symptoms.length > 0 && (
                    <div className="space-y-1.5">
                      <p className="text-xs font-bold uppercase tracking-wider text-slate-500">Triệu chứng lâm sàng xử trí</p>
                      <div className="flex flex-wrap gap-1.5">
                        {parsedBio.symptoms.slice(0, 12).map((sym) => (
                          <span key={sym} className="px-2.5 py-1 rounded-full bg-teal-50 text-teal-800 border border-teal-200/80 text-xs font-medium">
                            {sym}
                          </span>
                        ))}
                      </div>
                    </div>
                  )}

                  {parsedBio.patientComplaints.length > 0 && (
                    <div className="space-y-2">
                      <p className="text-xs font-bold uppercase tracking-wider text-slate-500">Tình huống người bệnh thường hỏi khám</p>
                      <ul className="space-y-1.5">
                        {parsedBio.patientComplaints.slice(0, 4).map((q, i) => (
                          <li key={i} className="text-xs text-slate-700 bg-slate-50 border border-slate-200/80 rounded-xl px-3 py-2 italic">
                            “{q}”
                          </li>
                        ))}
                      </ul>
                    </div>
                  )}
                </article>
              )}

              {/* Feed Post 4: Quick CTA Bar for Preview Schedule / Book */}
              <article className="bg-gradient-to-r from-teal-700 to-emerald-700 rounded-2xl p-5 text-white shadow-clinical-sm flex flex-col sm:flex-row sm:items-center justify-between gap-4">
                <div className="space-y-1">
                  <div className="inline-flex items-center gap-1.5 text-xs font-semibold text-teal-100">
                    <Sparkles className="w-4 h-4" />
                    Sẵn sàng tiếp nhận lịch hẹn trực tiếp &amp; Telehealth
                  </div>
                  <h3 className="font-display text-lg font-bold">Bạn muốn xem khung giờ trống của {cleanNameOnly}?</h3>
                  <p className="text-xs text-teal-100/90">
                    Chọn thẻ <strong>Lịch khám còn trống</strong> để xem giờ rảnh theo ngày trước khi quyết định đặt khám.
                  </p>
                </div>
                <div className="flex flex-wrap gap-2 shrink-0">
                  <button
                    type="button"
                    onClick={() => setActiveTab('schedule')}
                    className="px-4 py-2.5 rounded-xl bg-white/15 hover:bg-white/25 text-white text-xs font-semibold border border-white/25 transition cursor-pointer"
                  >
                    Xem giờ trống
                  </button>
                  <button
                    type="button"
                    onClick={() => handleOpenBooking('IN_PERSON')}
                    className="px-4 py-2.5 rounded-xl bg-white text-teal-800 hover:bg-teal-50 text-xs font-bold transition shadow-xs cursor-pointer"
                  >
                    Đặt lịch ngay
                  </button>
                </div>
              </article>
            </div>
          </div>
        )}

        {/* ================= TAB 2: CHỨNG CHỈ & CHUYÊN MÔN ================= */}
        {activeTab === 'about' && (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
            <div className="bg-white rounded-2xl border border-slate-200/90 p-6 shadow-xs space-y-4">
              <h2 className="font-display text-lg font-bold text-slate-900 flex items-center gap-2">
                <ShieldCheck className="w-5 h-5 text-teal-600" />
                Thông tin hành nghề &amp; Bằng cấp
              </h2>
              <dl className="space-y-3 text-sm">
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Học hàm / Học vị</dt>
                  <dd className="font-semibold text-slate-900 text-right">{doctor.academicTitle || 'Bác sĩ'}</dd>
                </div>
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Chuyên khoa phụ trách</dt>
                  <dd className="font-semibold text-slate-900 text-right">{doctor.specialties?.join(', ') || 'Đa khoa'}</dd>
                </div>
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Số chứng chỉ hành nghề</dt>
                  <dd className="font-mono font-bold text-slate-900 text-right">{doctor.licenseNumber || 'Đang cập nhật'}</dd>
                </div>
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Cơ quan cấp</dt>
                  <dd className="font-medium text-slate-900 text-right">{doctor.licenseIssuedBy || 'Bộ Y Tế / Sở Y Tế'}</dd>
                </div>
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Ngày cấp CCHN</dt>
                  <dd className="font-medium text-slate-900 text-right">{doctor.licenseIssuedDate || 'Chưa công bố'}</dd>
                </div>
                <div className="flex justify-between gap-4 py-2">
                  <dt className="text-slate-500">Trạng thái thẩm định</dt>
                  <dd className="text-right">
                    {verified ? (
                      <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full bg-emerald-50 text-emerald-700 border border-emerald-200 text-xs font-semibold">
                        <CheckCircle2 className="w-3.5 h-3.5" /> Đã phê duyệt
                      </span>
                    ) : (
                      <span className="text-amber-700 font-semibold text-xs">Đang chờ xác minh</span>
                    )}
                  </dd>
                </div>
              </dl>
            </div>

            <div className="bg-white rounded-2xl border border-slate-200/90 p-6 shadow-xs space-y-4">
              <h2 className="font-display text-lg font-bold text-slate-900 flex items-center gap-2">
                <Building2 className="w-5 h-5 text-teal-600" />
                Nơi công tác &amp; Hình thức tiếp nhận
              </h2>
              <dl className="space-y-3 text-sm">
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Bệnh viện / Cơ sở</dt>
                  <dd className="font-semibold text-slate-900 text-right">{doctor.hospitalAffiliation || 'Đang cập nhật'}</dd>
                </div>
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Khoa / Phòng ban</dt>
                  <dd className="font-medium text-slate-900 text-right">{doctor.department || 'Khoa chuyên môn'}</dd>
                </div>
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Địa chỉ phòng khám</dt>
                  <dd className="font-medium text-slate-900 text-right max-w-[60%]">{fullAddress || 'Đang cập nhật'}</dd>
                </div>
                <div className="flex justify-between gap-4 py-2 border-b border-slate-100">
                  <dt className="text-slate-500">Thời lượng / Nghỉ chuyển ca</dt>
                  <dd className="font-medium text-slate-900 text-right">
                    {doctor.slotDurationMinutes || 30} phút · đệm {doctor.bufferTimeMinutes ?? 0} phút
                  </dd>
                </div>
                <div className="flex justify-between gap-4 py-2">
                  <dt className="text-slate-500">Phí khám tham khảo</dt>
                  <dd className="font-bold text-teal-700 text-right">{feeText || 'Liên hệ'}</dd>
                </div>
              </dl>
              {(doctor.scopeOfPractice || parsedBio.pathologyScope) && (
                <div className="p-3.5 rounded-xl bg-teal-50/60 border border-teal-200/70 text-xs text-slate-700 leading-relaxed">
                  <strong className="text-teal-900 block mb-1">Phạm vi chuyên môn đăng ký:</strong>
                  {doctor.scopeOfPractice || parsedBio.pathologyScope}
                </div>
              )}
            </div>
          </div>
        )}

        {/* ================= TAB 3: LỊCH KHÁM CÒN TRỐNG ================= */}
        {activeTab === 'schedule' && (
          <div className="bg-white rounded-2xl border border-slate-200/90 p-6 shadow-xs space-y-5">
            <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 border-b border-slate-100 pb-4">
              <div>
                <h2 className="font-display text-lg font-bold text-slate-900 flex items-center gap-2">
                  <Calendar className="w-5 h-5 text-teal-600" />
                  Tra cứu giờ khám trống của {displayName}
                </h2>
                <p className="text-xs text-slate-500 mt-0.5">
                  Dữ liệu cập nhật trực tiếp từ lịch biểu bác sĩ. Chọn ngày để xem trước các khung giờ khả dụng.
                </p>
              </div>
              <button
                type="button"
                onClick={() => handleOpenBooking('IN_PERSON')}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-xl bg-teal-600 hover:bg-teal-700 text-white text-xs font-semibold transition shadow-xs cursor-pointer shrink-0"
              >
                <CalendarPlus className="w-4 h-4" />
                Đặt lịch với bác sĩ này
              </button>
            </div>

            <SlotPicker
              doctorId={doctor.id}
              date={previewDate}
              onDateChange={(d) => {
                setPreviewDate(d);
                setPreviewSlot(null);
              }}
              selected={previewSlot}
              onSelect={setPreviewSlot}
            />

            {previewSlot && (
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-4 rounded-xl bg-teal-50/70 border border-teal-200">
                <p className="text-sm text-teal-900">
                  Khung giờ bạn vừa chọn thử: <strong>{previewDate}</strong> lúc{' '}
                  <strong>{previewSlot.startTime.slice(0, 5)}</strong>. Nhấn nút bên cạnh nếu bạn muốn tiến hành đặt lịch.
                </p>
                <button
                  type="button"
                  onClick={() => handleOpenBooking('IN_PERSON')}
                  className="px-4 py-2 rounded-xl bg-teal-700 hover:bg-teal-800 text-white text-xs font-bold transition cursor-pointer shrink-0"
                >
                  Tiến hành đặt lịch
                </button>
              </div>
            )}
          </div>
        )}

        {/* ================= TAB 4: ĐÁNH GIÁ NGƯỜI BỆNH ================= */}
        {activeTab === 'reviews' && (
          <div className="bg-white rounded-2xl border border-slate-200/90 p-6 shadow-xs space-y-5">
            <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 border-b border-slate-100 pb-4">
              <div>
                <h2 className="font-display text-lg font-bold text-slate-900 flex items-center gap-2">
                  <MessageSquareHeart className="w-5 h-5 text-amber-500" />
                  Đánh giá xác thực sau ca khám ({reviews.length})
                </h2>
                <p className="text-xs text-slate-500 mt-0.5">
                  Chỉ những bệnh nhân đã hoàn tất ca khám thực tế với bác sĩ mới được gửi phản hồi.
                </p>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  onClick={() => setFilterRating(null)}
                  className={cn(
                    'px-3 py-1.5 rounded-full text-xs font-semibold transition cursor-pointer border',
                    filterRating === null
                      ? 'bg-teal-600 text-white border-teal-600'
                      : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-slate-100',
                  )}
                >
                  Tất cả ({reviews.length})
                </button>
                {RATING_LEVELS.map((star) => (
                  <button
                    key={star}
                    type="button"
                    onClick={() => setFilterRating(star)}
                    className={cn(
                      'px-3 py-1.5 rounded-full text-xs font-semibold transition cursor-pointer border inline-flex items-center gap-1',
                      filterRating === star
                        ? 'bg-amber-400 text-slate-900 border-amber-400'
                        : 'bg-white text-slate-700 border-slate-200 hover:bg-slate-50',
                    )}
                  >
                    <span>{star}</span>
                    <Star className="w-3 h-3 fill-amber-400 text-amber-400" />
                    <span>({ratingCounts[star] || 0})</span>
                  </button>
                ))}
              </div>
            </div>

            {filteredReviews.length === 0 ? (
              <div className="py-10 text-center text-sm text-slate-500">
                {reviews.length === 0
                  ? 'Hiện chưa có bài đánh giá công khai nào cho bác sĩ này.'
                  : 'Không có đánh giá nào khớp bộ lọc số sao đã chọn.'}
              </div>
            ) : (
              <div className="space-y-3">
                {filteredReviews.map((rev) => (
                  <div key={rev.id} className="rounded-xl border border-slate-200/90 bg-slate-50/50 p-4 space-y-2">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <div className="flex items-center gap-2 flex-wrap">
                          <span className="font-bold text-sm text-slate-900">{rev.patientName || 'Người bệnh'}</span>
                          <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full bg-emerald-50 text-emerald-700 border border-emerald-200 text-[11px] font-semibold">
                            <ThumbsUp className="w-3 h-3" /> Đã khám thực tế
                          </span>
                        </div>
                        <p className="text-[11px] text-slate-500 mt-0.5">
                          {new Date(rev.createdAt).toLocaleDateString('vi-VN', {
                            day: '2-digit',
                            month: '2-digit',
                            year: 'numeric',
                          })}
                        </p>
                      </div>
                      <div className="inline-flex items-center gap-0.5 text-amber-400">
                        {Array.from({ length: 5 }).map((_, idx) => (
                          <Star
                            key={idx}
                            className={cn('w-4 h-4', idx < rev.rating ? 'fill-amber-400 text-amber-400' : 'text-slate-200')}
                          />
                        ))}
                      </div>
                    </div>
                    {rev.tags && (
                      <div className="flex flex-wrap gap-1.5">
                        {rev.tags
                          .split(',')
                          .map((t) => t.trim())
                          .filter(Boolean)
                          .map((tag) => (
                            <span key={tag} className="px-2 py-0.5 rounded-md bg-white border border-slate-200 text-teal-800 text-[11px] font-medium">
                              #{tag}
                            </span>
                          ))}
                      </div>
                    )}
                    {rev.comment && <p className="text-sm text-slate-700 leading-relaxed">{rev.comment}</p>}
                  </div>
                ))}
              </div>
            )}
          </div>
        )}

        <BookingModal
          open={bookingOpen}
          doctor={doctor}
          initialConsultationType={bookingMode}
          onClose={() => setBookingOpen(false)}
        />
      </div>
    );
  };

  if (isInsidePatientShell) {
    return renderContent();
  }

  // Standalone shell when opened from public landing / shared URL
  return (
    <div className="min-h-screen flex flex-col bg-slate-50 text-slate-900 font-sans">
      <MedicalDisclaimerBanner dismissible={false} />
      <header className="bg-white/95 backdrop-blur-md border-b border-slate-200/90 sticky top-0 z-30">
        <div className="max-w-[1200px] mx-auto px-4 sm:px-6 h-16 flex items-center justify-between gap-3">
          <Link to="/" className="flex items-center gap-2">
            <span className="w-9 h-9 rounded-xl bg-teal-600 text-white flex items-center justify-center shadow-xs">
              <HeartPulse className="w-5 h-5" aria-hidden />
            </span>
            <span className="font-display font-bold text-base sm:text-lg text-slate-900">MediAssist-AI</span>
          </Link>
          <div className="flex items-center gap-2">
            {isAuthenticated ? (
              <Link
                to={user?.role === 'DOCTOR' ? '/doctor' : user?.role === 'ADMIN' ? '/admin' : '/patient'}
                className="px-4 py-2 rounded-xl bg-teal-600 hover:bg-teal-700 text-white text-sm font-semibold transition"
              >
                Bảng điều khiển
              </Link>
            ) : (
              <Link
                to="/login"
                className="px-4 py-2 rounded-xl bg-teal-600 hover:bg-teal-700 text-white text-sm font-semibold transition"
              >
                Đăng nhập
              </Link>
            )}
          </div>
        </div>
      </header>
      <main className="flex-1 max-w-[1200px] w-full mx-auto px-4 sm:px-6 py-6 sm:py-8">
        {renderContent()}
      </main>
    </div>
  );
};
