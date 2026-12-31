import React, { useState, useRef, useEffect, useMemo } from 'react';
import { Link, useLocation } from 'react-router-dom';
import {
  TriangleAlert,
  Phone,
  Sparkles,
  Send,
  ShieldCheck,
  Stethoscope,
  HelpCircle,
  Star,
  History,
  Plus,
  Check,
  CheckCircle2,
  ChevronDown,
  ChevronUp,
  Lock,
  User,
  CalendarDays,
  Clock,
  MapPin,
  Navigation,
  Loader2,
  FileText,
  X,
} from 'lucide-react';
import { api } from '../../services/api';
import { useAuthStore } from '../../store/useAuthStore';
import { BookingModal, type BookableDoctor } from '../../components/booking/BookingModal';
import { EMERGENCY_NUMBER } from '../../config/app';
import { formatRating, formatVnd } from '../../utils/display';
import { formatDoctorDisplayName } from '../../utils/doctorDisplay';
import { cn, useToast } from '../../components/ui';
import { initialsOf, type PatientProfileData } from '../../types/patient';
import { getDoctorAvailabilityDisplay, type DoctorMatchDto } from '../../types/doctor';

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;
const LOCKOUT_KEY = 'EMERGENCY_LOCKOUT';

type DoctorMatch = DoctorMatchDto;

type Urgency = 'ROUTINE' | 'URGENT' | 'EMERGENCY';

interface TriageResponseData {
  sessionId: string;
  emergency: boolean;
  emergencyAlert: string | null;
  medicalRelated?: boolean;
  urgencyLevel: Urgency;
  primarySpecialtySlug: string;
  primarySpecialtyName: string;
  sbarSummary: string;
  aiAdvice: string;
  clarifyingQuestions: string[];
  matchedDoctors: DoctorMatch[];
  modelUsed?: string;
  doctorRecommendationReason?: string;
  profileContextUsed?: boolean;
  profileContextItems?: string[];
  appliedLocation?: string | null;
}

interface ChatMessage {
  id: string;
  role: 'user' | 'ai';
  content: string;
  timestamp: Date;
  clarifyingQuestions?: string[];
  recommendedSpecialty?: string;
  recommendedSpecialtySlug?: string;
  specialtyReason?: string;
  isEmergency?: boolean;
  medicalRelated?: boolean;
  matchedDoctors?: DoctorMatch[];
  sbarSummary?: string;
  urgencyLevel?: Urgency;
  sessionId?: string;
  profileContextUsed?: boolean;
  profileContextItems?: string[];
  appliedLocation?: string | null;
}

interface LockoutState {
  locked: boolean;
  at?: number;
  alert?: string;
  symptom?: string;
  sessionId?: string;
}

interface LinkedOcrState {
  fromOcr?: boolean;
  medicalDocumentId?: string | null;
  fileName?: string;
  recommendedSpecialtyName?: string | null;
  recommendedSpecialtySlug?: string | null;
  abnormalSummary?: string;
  clinicalSummary?: string;
  ocrClinicalContext?: string;
}

/** Red-flag groups screened by backend RedFlagService before any LLM call. */
const RED_FLAG_GROUPS = [
  'Đau ngực nghi hội chứng vành cấp',
  'Dấu hiệu đột quỵ (méo miệng, yếu liệt, nói khó)',
  'Sốc phản vệ, phù nề khó thở',
  'Xuất huyết ồ ạt hoặc mất tri giác',
];

const URGENCY_STEPS: { level: Urgency; label: string }[] = [
  { level: 'ROUTINE', label: 'Theo dõi tại nhà' },
  { level: 'URGENT', label: 'Khám trong 1–3 ngày' },
  { level: 'EMERGENCY', label: 'Cấp cứu ngay' },
];

const WAITING_FOR_AMBULANCE = [
  'Ngừng mọi hoạt động, ngồi hoặc nằm nghỉ ở tư thế dễ thở nhất.',
  'Không tự lái xe đến bệnh viện.',
  'Mở khóa cửa và nhờ một người ở bên cạnh bạn.',
  'Chuẩn bị giấy tờ tùy thân, thẻ BHYT và danh sách thuốc đang dùng.',
];

const welcomeMessage = (ocr?: LinkedOcrState | null): ChatMessage => {
  if (ocr?.fromOcr) {
    const detail = ocr.abnormalSummary
      ? `Các chỉ số cần lưu ý trên phiếu "${ocr.fileName || 'xét nghiệm'}" gồm: ${ocr.abnormalSummary}.`
      : `Hệ thống đã nhận tóm tắt từ tệp "${ocr.fileName || 'tài liệu y tế'}".`;
    return {
      id: 'welcome',
      role: 'ai',
      content: `${detail} Bây giờ bạn hãy mô tả thêm triệu chứng thực tế đang cảm thấy trong người (đau ở đâu, mệt ra sao, từ khi nào...) để AI phân tích kết hợp và đề xuất đúng bác sĩ.`,
      timestamp: new Date(),
      clarifyingQuestions: [
        'Tôi hay bị mệt mỏi, khát nước nhiều và tiểu đêm gần đây',
        'Tôi bị chóng mặt, đau âm ỉ vùng chẩm khi huyết áp lên cao',
        'Tôi thấy tức nhẹ vùng ngực, khó thở khi gắng sức',
        'Tôi không có triệu chứng khó chịu rõ rệt, chỉ muốn khám theo chỉ số xét nghiệm',
      ],
    };
  }
  return {
    id: 'welcome',
    role: 'ai',
    content:
      'Chào bạn. Bạn đang gặp triệu chứng gì? Hãy kể bằng lời của bạn: đau ở đâu, từ khi nào, và điều gì làm nặng hơn.',
    timestamp: new Date(),
    clarifyingQuestions: [
      'Tôi hay bị hồi hộp, đánh trống ngực khi vận động mạnh',
      'Tôi thường xuyên bị đau đầu âm ỉ kèm chóng mặt và mất ngủ',
      'Tôi bị đau quặn vùng thượng vị, đầy bụng ợ chua sau ăn',
      'Da tôi nổi nhiều nốt mẩn đỏ ngứa ngáy sau khi ăn hải sản',
    ],
  };
};

const readLockout = (): LockoutState | null => {
  try {
    const saved = sessionStorage.getItem(LOCKOUT_KEY);
    if (!saved) return null;
    const parsed = JSON.parse(saved) as LockoutState;
    return parsed?.locked ? parsed : null;
  } catch {
    return null;
  }
};

const shortSessionCode = (id?: string | null) => (id ? `TRG-${id.replace(/-/g, '').slice(0, 8).toUpperCase()}` : null);
const timeOf = (d: Date) => d.toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' });
const hasResult = (m: ChatMessage) =>
  m.role === 'ai' && !m.isEmergency && (!!m.recommendedSpecialty || (m.matchedDoctors?.length ?? 0) > 0);

const PROFILE_PLACEHOLDERS = new Set([
  'chưa ghi nhận',
  'chua ghi nhan',
  'chưa xác định',
  'chua xac dinh',
  'không',
  'khong',
  'không có',
  'khong co',
  'chưa có',
  'chua co',
  'none',
  'n/a',
  'na',
  '-',
  '—',
]);

const normalizeViText = (value: string) =>
  value
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[đĐ]/g, 'd')
    .toLowerCase()
    .trim();

const isMeaningfulProfileValue = (value?: string | null): value is string => {
  if (!value) return false;
  const trimmed = value.trim();
  if (!trimmed) return false;
  return !PROFILE_PLACEHOLDERS.has(trimmed.toLowerCase()) && !PROFILE_PLACEHOLDERS.has(normalizeViText(trimmed));
};

const computeAgeFromDob = (dob?: string | null): number | null => {
  if (!dob) return null;
  const parsed = new Date(dob);
  if (Number.isNaN(parsed.getTime())) return null;
  const now = new Date();
  let age = now.getFullYear() - parsed.getFullYear();
  const monthDiff = now.getMonth() - parsed.getMonth();
  if (monthDiff < 0 || (monthDiff === 0 && now.getDate() < parsed.getDate())) {
    age -= 1;
  }
  return age >= 0 && age <= 130 ? age : null;
};

const formatGenderLabel = (gender?: string | null): string | null => {
  if (!isMeaningfulProfileValue(gender)) return null;
  const norm = normalizeViText(gender);
  if (norm === 'male' || norm === 'nam') return 'Nam';
  if (norm === 'female' || norm === 'nu') return 'Nữ';
  if (norm === 'other' || norm === 'khac') return 'Khác';
  return gender.trim();
};

const CITY_MATCH_RULES: { keywords: string[]; label: string }[] = [
  { keywords: ['quy nhon', 'binh dinh'], label: 'Quy Nhơn' },
  { keywords: ['ho chi minh', 'tphcm', 'tp hcm', 'hcm', 'sai gon'], label: 'TP. Hồ Chí Minh' },
  { keywords: ['ha noi', 'hanoi'], label: 'Hà Nội' },
  { keywords: ['da nang', 'danang'], label: 'Đà Nẵng' },
  { keywords: ['can tho'], label: 'Cần Thơ' },
  { keywords: ['hai phong'], label: 'Hải Phòng' },
  { keywords: ['nha trang', 'khanh hoa'], label: 'Nha Trang' },
  { keywords: ['hue', 'thua thien hue'], label: 'Huế' },
  { keywords: ['da lat', 'lam dong'], label: 'Đà Lạt' },
  { keywords: ['binh duong', 'thu dau mot'], label: 'Bình Dương' },
  { keywords: ['dong nai', 'bien hoa'], label: 'Đồng Nai' },
  { keywords: ['vung tau', 'ba ria'], label: 'Vũng Tàu' },
  { keywords: ['gia lai', 'pleiku'], label: 'Gia Lai' },
];

const extractCityLabel = (address?: string | null): string | null => {
  if (!isMeaningfulProfileValue(address)) return null;
  const norm = normalizeViText(address);
  for (const rule of CITY_MATCH_RULES) {
    if (rule.keywords.some((kw) => norm.includes(kw))) {
      return rule.label;
    }
  }
  const parts = address
    .split(',')
    .map((p) => p.trim())
    .filter(Boolean);
  return parts.length > 1 ? parts[parts.length - 1] : address.trim();
};

export const SymptomTriagePage: React.FC = () => {
  const { user } = useAuthStore();
  const toast = useToast();
  const location = useLocation();
  const [linkedOcr, setLinkedOcr] = useState<LinkedOcrState | null>(() => {
    const st = location.state as LinkedOcrState | null;
    return st?.fromOcr ? st : null;
  });
  const [messages, setMessages] = useState<ChatMessage[]>(() => {
    const st = location.state as LinkedOcrState | null;
    return [welcomeMessage(st?.fromOcr ? st : null)];
  });
  const [inputText, setInputText] = useState('');
  const [sessionId, setSessionId] = useState<string | null>(null);
  const [isTyping, setIsTyping] = useState(false);
  const [lockout, setLockout] = useState<LockoutState | null>(readLockout);
  const [expandedSbars, setExpandedSbars] = useState<Record<string, boolean>>({});
  const [shareSummary, setShareSummary] = useState(true);
  const [profile, setProfile] = useState<PatientProfileData | null>(null);
  const [profileLoaded, setProfileLoaded] = useState(false);
  const [locationMode, setLocationMode] = useState<'profile' | 'gps'>('profile');
  const [gpsCoords, setGpsCoords] = useState<{ lat: number; lng: number } | null>(null);
  const [locatingGps, setLocatingGps] = useState(false);

  const messagesEndRef = useRef<HTMLDivElement>(null);

  // Booking: the triage session id + an editable symptom summary are sent with the appointment
  const [bookingDoctor, setBookingDoctor] = useState<BookableDoctor | null>(null);
  const [bookingNotes, setBookingNotes] = useState('');
  const [bookingSessionId, setBookingSessionId] = useState<string | null>(null);

  const isEmergencyLocked = !!lockout?.locked;

  useEffect(() => {
    messagesEndRef.current?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
  }, [messages, isTyping]);

  // Fetch patient clinical profile once on mount when logged in (also supplies emergency contact phone)
  useEffect(() => {
    if (!user) {
      setProfile(null);
      setProfileLoaded(false);
      return;
    }
    let cancelled = false;
    api
      .get('/patient/profile')
      .then((res) => {
        if (cancelled) return;
        const p: PatientProfileData | undefined = res.data?.data;
        if (p) setProfile(p);
      })
      .catch(() => undefined)
      .finally(() => {
        if (!cancelled) setProfileLoaded(true);
      });
    return () => {
      cancelled = true;
    };
  }, [user?.id]);

  const emergencyContact = useMemo(
    () =>
      profile?.emergencyContactPhone
        ? { name: profile.emergencyContactName || 'người thân', phone: profile.emergencyContactPhone }
        : null,
    [profile]
  );

  const profileCityLabel = useMemo(() => extractCityLabel(profile?.address), [profile?.address]);

  const clinicalProfileTags = useMemo(() => {
    if (!profile) return [];
    const tags: { key: string; text: string }[] = [];
    const age = computeAgeFromDob(profile.dateOfBirth);
    if (age !== null) tags.push({ key: 'age', text: `${age} tuổi` });
    const gender = formatGenderLabel(profile.gender);
    if (gender) tags.push({ key: 'gender', text: gender });
    if (isMeaningfulProfileValue(profile.bloodGroup)) {
      tags.push({ key: 'blood', text: `Nhóm máu ${profile.bloodGroup.trim()}` });
    }
    if (isMeaningfulProfileValue(profile.allergies)) {
      tags.push({ key: 'allergies', text: `Dị ứng: ${profile.allergies.trim()}` });
    }
    if (isMeaningfulProfileValue(profile.medicalHistory)) {
      tags.push({ key: 'history', text: `Tiền sử: ${profile.medicalHistory.trim()}` });
    }
    if (profileCityLabel) {
      tags.push({ key: 'city', text: `Khu vực: ${profileCityLabel}` });
    }
    return tags;
  }, [profile, profileCityLabel]);

  const handleUseGps = () => {
    if (!navigator.geolocation) {
      toast.info('Trình duyệt không hỗ trợ định vị GPS.');
      return;
    }
    setLocatingGps(true);
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        setGpsCoords({ lat: pos.coords.latitude, lng: pos.coords.longitude });
        setLocationMode('gps');
        setLocatingGps(false);
        toast.success('Đã xác định vị trí GPS hiện tại để ưu tiên bác sĩ gần bạn.');
      },
      () => {
        setLocatingGps(false);
        toast.info('Không thể truy cập GPS. Hệ thống sẽ dùng khu vực từ hồ sơ sức khỏe.');
      },
      { timeout: 8000 }
    );
  };

  const userMessages = messages.filter((m) => m.role === 'user');
  const latestResult = useMemo(() => [...messages].reverse().find(hasResult), [messages]);

  const handleResetChat = () => {
    setLinkedOcr(null);
    setMessages([welcomeMessage(null)]);
    setInputText('');
    setSessionId(null);
    setLockout(null);
    sessionStorage.removeItem(LOCKOUT_KEY);
  };

  const handleSend = async (textToSend?: string) => {
    const text = (textToSend !== undefined ? textToSend : inputText).trim();
    if (!text || isTyping || isEmergencyLocked) return;

    setMessages((prev) => [...prev, { id: `user-${Date.now()}`, role: 'user', content: text, timestamp: new Date() }]);
    setInputText('');
    setIsTyping(true);

    try {
      // Build conversation history for multi-turn clinical context
      const historyStrings = messages
        .filter((m) => m.id !== 'welcome')
        .slice(-6)
        .map((m) => `${m.role === 'user' ? 'Bệnh nhân' : 'Bác sĩ AI'}: ${m.content}`);

      const res = await api.post('/triage/assess', {
        symptoms: text,
        conversationHistory: historyStrings.length > 0 ? historyStrings : undefined,
        ...(linkedOcr?.medicalDocumentId && UUID_RE.test(linkedOcr.medicalDocumentId)
          ? { medicalDocumentId: linkedOcr.medicalDocumentId }
          : {}),
        ...(linkedOcr?.ocrClinicalContext ? { ocrClinicalContext: linkedOcr.ocrClinicalContext } : {}),
        ...(gpsCoords && locationMode === 'gps'
          ? { latitude: gpsCoords.lat, longitude: gpsCoords.lng }
          : profile?.address
            ? { location: profile.address }
            : {}),
      });

      if (res.data?.data) {
        const data: TriageResponseData = res.data.data;
        if (!sessionId && data.sessionId) setSessionId(data.sessionId);

        if (data.emergency) {
          const next: LockoutState = {
            locked: true,
            at: Date.now(),
            alert: data.emergencyAlert || 'Triệu chứng bạn mô tả cần được nhân viên y tế đánh giá ngay.',
            symptom: text,
            sessionId: data.sessionId || sessionId || undefined,
          };
          setLockout(next);
          sessionStorage.setItem(LOCKOUT_KEY, JSON.stringify(next));
        }

        setMessages((prev) => [
          ...prev,
          {
            id: `ai-${Date.now()}`,
            role: 'ai',
            content: data.aiAdvice || data.sbarSummary || 'Hệ thống đã hoàn tất phân tích triệu chứng của bạn.',
            timestamp: new Date(),
            clarifyingQuestions: data.clarifyingQuestions || [],
            recommendedSpecialty: data.primarySpecialtyName,
            recommendedSpecialtySlug: data.primarySpecialtySlug,
            specialtyReason: data.doctorRecommendationReason,
            isEmergency: !!data.emergency,
            medicalRelated: data.medicalRelated,
            matchedDoctors: data.matchedDoctors || [],
            sbarSummary: data.sbarSummary,
            urgencyLevel: data.urgencyLevel,
            sessionId: data.sessionId,
            profileContextUsed: data.profileContextUsed,
            profileContextItems: data.profileContextItems,
            appliedLocation: data.appliedLocation,
          },
        ]);
      }
    } catch (err: unknown) {
      const axiosErr = err as { response?: { data?: { error?: { message?: string } } } };
      const errorMessage =
        axiosErr.response?.data?.error?.message ||
        'Không thể kết nối đến Trợ lý Triage AI. Vui lòng kiểm tra kết nối mạng và thử lại.';
      setMessages((prev) => [...prev, { id: `err-${Date.now()}`, role: 'ai', content: `⚠️ ${errorMessage}`, timestamp: new Date() }]);
    } finally {
      setIsTyping(false);
    }
  };

  // Notes carry only what the patient typed (+ suggested specialty). The full SBAR and urgency
  // reach the doctor through triageSessionId (AppointmentDto.triageSbarSummary/triageUrgencyLevel).
  const handleOpenBooking = (doc: DoctorMatch, msg: ChatMessage) => {
    if (shareSummary) {
      const symptoms = userMessages
        .map((m) => m.content.trim())
        .filter(Boolean)
        .slice(-3)
        .join('; ');
      const ocrLine = linkedOcr?.fileName
        ? `Phiếu xét nghiệm đính kèm: ${linkedOcr.fileName}${linkedOcr.abnormalSummary ? ` (${linkedOcr.abnormalSummary})` : ''}`
        : null;
      const parts = [
        symptoms && `Triệu chứng: ${symptoms}`,
        ocrLine,
        msg.recommendedSpecialty && `Chuyên khoa AI gợi ý: ${msg.recommendedSpecialty}`,
      ].filter(Boolean);
      setBookingNotes(parts.join('\n'));
      const triageSessionId = msg.sessionId || sessionId;
      setBookingSessionId(triageSessionId && UUID_RE.test(triageSessionId) ? triageSessionId : null);
    } else {
      setBookingNotes('');
      setBookingSessionId(null);
    }
    setBookingDoctor({
      id: doc.doctorId,
      fullName: doc.fullName,
      specialties: doc.specialties,
      consultationFee: doc.consultationFee,
      hospitalAffiliation: doc.hospitalAffiliation,
    });
  };

  const linkedDocIdForBooking =
    linkedOcr?.medicalDocumentId && UUID_RE.test(linkedOcr.medicalDocumentId)
      ? linkedOcr.medicalDocumentId
      : undefined;

  const bookingModal = (
    <BookingModal
      open={bookingDoctor !== null}
      doctor={bookingDoctor}
      onClose={() => setBookingDoctor(null)}
      initialNotes={bookingNotes}
      notesLabel="Ghi chú cho bác sĩ (triệu chứng bạn đã nhập — bạn có thể sửa)"
      extra={{ triageSessionId: bookingSessionId, medicalDocumentId: linkedDocIdForBooking }}
      context={
        linkedOcr?.fileName && shareSummary ? (
          <p className="text-xs p-3 rounded-xl bg-sky-50 border border-sky-200 text-sky-900">
            Hồ sơ <strong>{linkedOcr.fileName}</strong> cùng bản tóm tắt SBAR sẽ được đính kèm để bác sĩ xem trước buổi khám.
          </p>
        ) : linkedOcr?.fileName ? (
          <p className="text-xs p-3 rounded-xl bg-sky-50 border border-sky-200 text-sky-900">
            Hồ sơ xét nghiệm <strong>{linkedOcr.fileName}</strong> sẽ được đính kèm (không gửi kèm tóm tắt SBAR theo lựa chọn của bạn).
          </p>
        ) : undefined
      }
      fromTriage={shareSummary}
    />
  );

  /* ───────────────────────── 03 · Emergency screen ───────────────────────── */
  if (isEmergencyLocked) {
    const code = shortSessionCode(lockout?.sessionId || sessionId);
    return (
      <div className="max-w-[1120px] mx-auto space-y-5">
        <section className="bg-white rounded-2xl border-2 border-rose-700 overflow-hidden" role="alert">
          <div className="bg-rose-700 text-white px-6 sm:px-8 py-6 flex items-center gap-5">
            <span className="w-14 h-14 sm:w-16 sm:h-16 rounded-full bg-white flex items-center justify-center shrink-0">
              <TriangleAlert className="w-7 h-7 sm:w-8 sm:h-8 text-rose-700" aria-hidden />
            </span>
            <div>
              <h1 className="font-display text-2xl sm:text-3xl font-bold">Có dấu hiệu cần cấp cứu ngay</h1>
              <p className="mt-1 text-rose-50 text-sm sm:text-base">
                Những triệu chứng bạn vừa mô tả cần được nhân viên y tế đánh giá ngay lập tức. Đừng chờ đặt lịch khám.
              </p>
            </div>
          </div>

          <div className="p-6 sm:p-8 grid grid-cols-1 lg:grid-cols-[1fr_320px] gap-8">
            <div className="space-y-5">
              <a
                href={`tel:${EMERGENCY_NUMBER}`}
                className="flex items-center justify-center gap-3 w-full py-4 rounded-xl bg-rose-700 hover:bg-rose-800 text-white font-display text-xl sm:text-2xl font-bold transition"
              >
                <Phone className="w-6 h-6" aria-hidden />
                Gọi cấp cứu {EMERGENCY_NUMBER}
              </a>

              {emergencyContact && (
                <a
                  href={`tel:${emergencyContact.phone.replace(/\s/g, '')}`}
                  className="flex items-center justify-center gap-2 w-full py-3.5 rounded-xl bg-rose-50 hover:bg-rose-100 border border-rose-200 text-rose-800 font-semibold transition"
                >
                  <User className="w-4 h-4" aria-hidden />
                  Gọi người thân: {emergencyContact.name}
                </a>
              )}

              {lockout?.symptom && (
                <div className="rounded-xl border border-slate-200 bg-slate-50 p-5">
                  <p className="text-xs font-semibold uppercase tracking-wider text-slate-500">Bạn vừa mô tả</p>
                  <p className="mt-2 text-slate-900">“{lockout.symptom}”</p>
                  {lockout.alert && <p className="mt-3 text-sm text-rose-800">{lockout.alert}</p>}
                </div>
              )}

              <div>
                <h2 className="font-display text-lg font-bold text-slate-900">Trong lúc chờ xe cấp cứu</h2>
                <ol className="mt-3 space-y-3">
                  {WAITING_FOR_AMBULANCE.map((step, i) => (
                    <li key={step} className="flex items-center gap-3 text-slate-800">
                      <span className="w-7 h-7 rounded-full bg-slate-900 text-white text-sm font-semibold flex items-center justify-center shrink-0">
                        {i + 1}
                      </span>
                      {step}
                    </li>
                  ))}
                </ol>
              </div>
            </div>

            <aside className="space-y-4">
              <div className="rounded-xl border border-slate-200 bg-slate-50 p-5">
                <p className="flex items-center gap-2 font-semibold text-slate-900">
                  <Lock className="w-4 h-4" aria-hidden />
                  Cuộc trò chuyện đã tạm dừng
                </p>
                <p className="mt-2 text-sm text-slate-600 leading-relaxed">
                  Trợ lý AI không tư vấn thêm cho tình huống này.
                  {code && <> Phiên {code} đã được lưu để bác sĩ xem lại.</>}
                </p>
              </div>
              <button
                type="button"
                onClick={handleResetChat}
                className="px-1 text-sm font-medium text-slate-700 underline underline-offset-4 hover:text-slate-900 cursor-pointer"
              >
                Tôi đã mô tả nhầm triệu chứng
              </button>
            </aside>
          </div>
        </section>

        <div className="flex items-center gap-3 rounded-xl border border-dashed border-slate-300 bg-slate-100/70 px-5 py-4 text-sm text-slate-600">
          <Lock className="w-4 h-4 shrink-0" aria-hidden />
          Khung chat đã khóa vì phát hiện dấu hiệu cấp cứu.
        </div>
        {bookingModal}
      </div>
    );
  }

  /* ───────────────────────── 01 · Chat screen ───────────────────────── */
  const code = shortSessionCode(sessionId);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
        <div className="max-w-2xl">
          <h1 className="font-display text-2xl sm:text-3xl font-bold text-slate-900">Trợ lý triệu chứng AI</h1>
          <p className="mt-1.5 text-slate-600">
            Mô tả triệu chứng bằng lời của bạn. Trợ lý sẽ hỏi thêm vài câu, kiểm tra dấu hiệu nguy hiểm, rồi gợi ý chuyên khoa và bác sĩ phù hợp.
          </p>
        </div>
        <div className="flex items-center gap-2 shrink-0">
          <Link
            to="/patient/history"
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg border border-slate-200 bg-white text-sm font-medium text-slate-800 hover:bg-slate-50 transition"
          >
            <History className="w-4 h-4" aria-hidden />
            Lịch sử phiên
          </Link>
          <button
            type="button"
            onClick={handleResetChat}
            className="inline-flex items-center gap-2 px-4 py-2.5 rounded-lg bg-teal-600 hover:bg-teal-700 text-white text-sm font-semibold transition cursor-pointer"
          >
            <Plus className="w-4 h-4" aria-hidden />
            Phiên mới
          </button>
        </div>
      </div>

      {user && (
        <div className="rounded-2xl border border-teal-200/80 bg-teal-50/60 px-4 py-3 space-y-2.5">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2 text-xs font-semibold text-teal-900">
              <ShieldCheck className="w-4 h-4 text-teal-700 shrink-0" aria-hidden />
              <span>Ngữ cảnh Hồ sơ sức khỏe đang đồng bộ với AI</span>
            </div>
            <div className="flex flex-wrap items-center gap-1.5">
              {profileCityLabel && (
                <button
                  type="button"
                  onClick={() => setLocationMode('profile')}
                  className={cn(
                    'inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-medium transition cursor-pointer',
                    locationMode === 'profile'
                      ? 'bg-teal-700 text-white'
                      : 'bg-white border border-slate-200 text-slate-700 hover:bg-slate-50',
                  )}
                >
                  <MapPin className="w-3 h-3" aria-hidden />
                  Theo hồ sơ ({profileCityLabel})
                </button>
              )}
              <button
                type="button"
                onClick={handleUseGps}
                disabled={locatingGps}
                className={cn(
                  'inline-flex items-center gap-1 px-2.5 py-1 rounded-full text-xs font-medium transition cursor-pointer disabled:opacity-50',
                  locationMode === 'gps' && gpsCoords
                    ? 'bg-sky-700 text-white'
                    : 'bg-white border border-slate-200 text-slate-700 hover:bg-slate-50',
                )}
              >
                {locatingGps ? (
                  <Loader2 className="w-3 h-3 animate-spin" aria-hidden />
                ) : (
                  <Navigation className="w-3 h-3" aria-hidden />
                )}
                {locatingGps
                  ? 'Đang định vị...'
                  : locationMode === 'gps' && gpsCoords
                    ? 'Đang dùng GPS hiện tại'
                    : 'Dùng GPS hiện tại'}
              </button>
              <Link
                to="/patient/profile"
                className="px-2.5 py-1 rounded-full text-xs font-semibold text-teal-800 hover:text-teal-950 underline underline-offset-2"
              >
                Cập nhật hồ sơ
              </Link>
            </div>
          </div>

          {clinicalProfileTags.length > 0 ? (
            <div className="flex flex-wrap items-center gap-1.5">
              {clinicalProfileTags.map((tag) => (
                <span
                  key={tag.key}
                  title={tag.text}
                  className="inline-flex items-center px-2.5 py-0.5 rounded-full bg-white border border-teal-200/80 text-xs font-medium text-slate-700 max-w-[260px] truncate"
                >
                  {tag.text}
                </span>
              ))}
            </div>
          ) : (
            profileLoaded && (
              <p className="text-xs text-slate-600">
                Hồ sơ chưa có dữ liệu tuổi, dị ứng, tiền sử bệnh hoặc khu vực. Bổ sung để AI phân luồng và gợi ý bác sĩ gần bạn sát thực tế hơn.
              </p>
            )
          )}
        </div>
      )}

      {linkedOcr && (
        <div
          data-testid="linked-ocr-banner"
          className="rounded-2xl border border-sky-200 bg-sky-50/70 px-4 py-3 flex items-start justify-between gap-3"
        >
          <div className="flex items-start gap-2.5 min-w-0">
            <FileText className="w-4 h-4 text-sky-700 mt-0.5 shrink-0" aria-hidden />
            <div className="min-w-0 space-y-0.5 text-xs">
              <p className="font-semibold text-sky-950">
                Đang kết hợp ngữ cảnh phiếu OCR: <span className="underline underline-offset-2">{linkedOcr.fileName || 'Tài liệu xét nghiệm'}</span>
                {linkedOcr.recommendedSpecialtyName ? ` · Gợi ý cận lâm sàng: ${linkedOcr.recommendedSpecialtyName}` : ''}
              </p>
              {linkedOcr.abnormalSummary && (
                <p className="text-sky-900/90 break-words">Chỉ số chú ý: {linkedOcr.abnormalSummary}</p>
              )}
            </div>
          </div>
          <button
            type="button"
            onClick={() => setLinkedOcr(null)}
            className="p-1 rounded-lg text-sky-800 hover:bg-sky-100 transition cursor-pointer shrink-0"
            title="Gỡ liên kết phiếu xét nghiệm này"
            aria-label="Gỡ liên kết phiếu xét nghiệm"
          >
            <X className="w-4 h-4" />
          </button>
        </div>
      )}

      <div className="grid grid-cols-1 lg:grid-cols-[1fr_256px] xl:grid-cols-[1fr_280px] gap-5 items-start">
        {/* Chat card */}
        <section className="bg-white rounded-2xl border border-slate-200 flex flex-col min-h-[560px]">
          <header className="flex items-center justify-between gap-3 px-5 py-4 border-b border-slate-200">
            <div className="flex items-center gap-3">
              <span className="w-9 h-9 rounded-lg bg-teal-50 text-teal-600 flex items-center justify-center">
                <Sparkles className="w-4 h-4" aria-hidden />
              </span>
              <div className="leading-tight">
                <p className="font-semibold text-slate-900 text-sm">Trợ lý MediAssist</p>
                <p className={cn('text-xs', latestResult ? 'text-emerald-700' : 'text-slate-500')}>
                  {isTyping ? 'Đang phân tích…' : latestResult ? 'Đã hoàn tất phân luồng' : 'Sẵn sàng lắng nghe'}
                </p>
              </div>
            </div>
            {code && <span className="text-xs text-slate-500">Mã phiên {code}</span>}
          </header>

          <div className="flex-1 px-4 sm:px-5 py-5 space-y-5">
            <div className="flex items-center gap-3 text-xs text-slate-400" aria-hidden>
              <span className="flex-1 h-px bg-slate-200" />
              Hôm nay, {timeOf(messages[0].timestamp)}
              <span className="flex-1 h-px bg-slate-200" />
            </div>

            {messages.map((msg) => {
              if (msg.role === 'user') {
                return (
                  <div key={msg.id} className="flex justify-end">
                    <div className="max-w-[85%] sm:max-w-[75%] rounded-xl bg-teal-600 text-white px-4 py-3 text-sm leading-relaxed whitespace-pre-line">
                      {msg.content}
                    </div>
                  </div>
                );
              }

              const result = hasResult(msg);
              return (
                <div key={msg.id} className="flex items-start gap-3">
                  <span className="w-6 h-6 mt-1 rounded-md bg-teal-50 text-teal-600 flex items-center justify-center shrink-0" aria-hidden>
                    <Sparkles className="w-3.5 h-3.5" />
                  </span>

                  {result ? (
                    <ResultCard
                      msg={msg}
                      expanded={!!expandedSbars[msg.id]}
                      onToggleSbar={() => setExpandedSbars((p) => ({ ...p, [msg.id]: !p[msg.id] }))}
                      onBook={(doc) => handleOpenBooking(doc, msg)}
                      shareSummary={shareSummary}
                      onShareSummaryChange={setShareSummary}
                    />
                  ) : (
                    <div className="max-w-[90%] sm:max-w-[80%] space-y-2.5">
                      <div className="rounded-xl bg-slate-100 text-slate-900 px-4 py-3 text-sm leading-relaxed whitespace-pre-line">
                        {msg.content}
                        {msg.medicalRelated === false && (
                          <p className="mt-2 flex items-center gap-2 text-xs text-amber-800">
                            <HelpCircle className="w-4 h-4 shrink-0" aria-hidden />
                            Câu hỏi ngoài phạm vi y tế. Hệ thống chỉ tư vấn cho các vấn đề sức khỏe.
                          </p>
                        )}
                      </div>
                      {msg.clarifyingQuestions && msg.clarifyingQuestions.length > 0 && (
                        <div className="flex flex-wrap gap-2">
                          {msg.clarifyingQuestions.map((chip) => (
                            <button
                              key={chip}
                              type="button"
                              disabled={isTyping}
                              onClick={() => handleSend(chip)}
                              className="text-left px-3 py-1.5 rounded-full border border-teal-200 bg-white text-xs font-medium text-teal-800 hover:bg-teal-50 transition cursor-pointer disabled:opacity-50"
                            >
                              {chip}
                            </button>
                          ))}
                        </div>
                      )}
                    </div>
                  )}
                </div>
              );
            })}

            {isTyping && (
              <div className="flex items-start gap-3" role="status">
                <span className="w-6 h-6 mt-1 rounded-md bg-teal-50 text-teal-600 flex items-center justify-center shrink-0" aria-hidden>
                  <Sparkles className="w-3.5 h-3.5" />
                </span>
                <div className="rounded-xl bg-slate-100 px-4 py-3 flex items-center gap-1.5">
                  {[0, 150, 300].map((d) => (
                    <span key={d} className="w-2 h-2 rounded-full bg-teal-500 animate-bounce" style={{ animationDelay: `${d}ms` }} />
                  ))}
                  <span className="ml-1.5 text-xs text-slate-500">AI đang phân tích triệu chứng…</span>
                </div>
              </div>
            )}
            <div ref={messagesEndRef} />
          </div>

          <footer className="border-t border-slate-200 px-4 sm:px-5 py-4">
            <form
              onSubmit={(e) => {
                e.preventDefault();
                handleSend();
              }}
              className="flex items-end gap-2"
            >
              <textarea
                rows={1}
                value={inputText}
                onChange={(e) => setInputText(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' && !e.shiftKey) {
                    e.preventDefault();
                    handleSend();
                  }
                }}
                disabled={isTyping}
                aria-label="Mô tả triệu chứng"
                placeholder={
                  latestResult ? 'Hỏi thêm, ví dụ: tôi có nên nhịn ăn trước khi khám không?' : 'Mô tả triệu chứng, ví dụ: tôi đau bụng vùng trên rốn 3 ngày nay…'
                }
                className="flex-1 min-h-[44px] max-h-40 px-3.5 py-2.5 text-sm rounded-lg border border-slate-300 focus:outline-none focus:ring-2 focus:ring-teal-500 focus:border-transparent resize-y disabled:bg-slate-100"
              />
              <button
                type="submit"
                disabled={!inputText.trim() || isTyping}
                className="w-11 h-11 inline-flex items-center justify-center rounded-lg bg-teal-600 hover:bg-teal-700 disabled:bg-slate-300 text-white transition cursor-pointer disabled:cursor-not-allowed shrink-0"
                title="Gửi (Enter)"
                aria-label="Gửi"
              >
                <Send className="w-4 h-4" />
              </button>
            </form>
            <p className="mt-2 text-xs text-slate-500">Mọi tin nhắn đều được kiểm tra dấu hiệu cấp cứu trước khi gửi tới AI.</p>
          </footer>
        </section>

        {/* Right column */}
        <aside className="space-y-4">
          <div className="bg-white rounded-2xl border border-slate-200 p-5">
            <div className="flex items-center justify-between gap-2">
              <h2 className="font-semibold text-slate-900">Tóm tắt phiên</h2>
              <span
                className={cn(
                  'px-2 py-0.5 rounded-full text-[11px] font-semibold',
                  latestResult ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600',
                )}
              >
                {latestResult ? 'Đủ thông tin' : 'Đang thu thập'}
              </span>
            </div>
            <dl className="mt-4 space-y-3 text-sm">
              <SummaryRow label="Triệu chứng" value={userMessages[0]?.content} clamp />
              <SummaryRow label="Số lượt trao đổi" value={userMessages.length ? `${userMessages.length} tin nhắn` : undefined} />
              <SummaryRow
                label="Mức độ"
                value={latestResult?.urgencyLevel ? URGENCY_STEPS.find((s) => s.level === latestResult.urgencyLevel)?.label : undefined}
              />
              <SummaryRow label="Chuyên khoa" value={latestResult?.recommendedSpecialty} />
            </dl>
            <p className="mt-4 text-xs text-slate-500 leading-relaxed">
              Bảng này tự tổng hợp từ cuộc trò chuyện. Nếu chưa đúng, hãy nhắn thêm cho trợ lý.
            </p>
          </div>

          <div className="bg-white rounded-2xl border border-slate-200 p-5">
            <h2 className="flex items-center gap-2.5 font-semibold text-slate-900">
              <span className="w-7 h-7 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center">
                <ShieldCheck className="w-4 h-4" aria-hidden />
              </span>
              Kiểm tra dấu hiệu nguy hiểm
            </h2>
            <p className="mt-3 text-sm text-slate-700">
              {userMessages.length
                ? 'Chưa phát hiện dấu hiệu cần cấp cứu trong cuộc trò chuyện này.'
                : 'Mỗi tin nhắn sẽ được kiểm tra các nhóm dấu hiệu sau:'}
            </p>
            <ul className="mt-3 space-y-2">
              {RED_FLAG_GROUPS.map((g) => (
                <li key={g} className="flex items-start gap-2 text-sm text-slate-700">
                  <Check className={cn('w-4 h-4 mt-0.5 shrink-0', userMessages.length ? 'text-emerald-600' : 'text-slate-400')} aria-hidden />
                  {g}
                </li>
              ))}
            </ul>
            <p className="mt-4 pt-4 border-t border-slate-200 text-xs text-slate-500 leading-relaxed">
              Nếu phát hiện dấu hiệu nguy hiểm, cuộc trò chuyện sẽ dừng ngay và hướng dẫn bạn gọi cấp cứu {EMERGENCY_NUMBER}.
            </p>
          </div>
        </aside>
      </div>

      {bookingModal}
    </div>
  );
};

const SummaryRow: React.FC<{ label: string; value?: string | null; clamp?: boolean }> = ({ label, value, clamp }) => (
  <div className="grid grid-cols-[96px_1fr] gap-3">
    <dt className="text-slate-500">{label}</dt>
    <dd className={cn('font-medium', value ? 'text-slate-900' : 'text-slate-400', clamp && 'line-clamp-3')}>{value || '—'}</dd>
  </div>
);

interface ResultCardProps {
  msg: ChatMessage;
  expanded: boolean;
  onToggleSbar: () => void;
  onBook: (doc: DoctorMatch) => void;
  shareSummary: boolean;
  onShareSummaryChange: (v: boolean) => void;
}

const ResultCard: React.FC<ResultCardProps> = ({ msg, expanded, onToggleSbar, onBook, shareSummary, onShareSummaryChange }) => {
  const doctors = (msg.matchedDoctors || []).slice(0, 3);
  const specialtyQuery = encodeURIComponent(msg.recommendedSpecialtySlug || msg.recommendedSpecialty || '');
  const contextConfirmationParts: string[] = [];
  if (msg.profileContextUsed) {
    contextConfirmationParts.push(
      msg.profileContextItems && msg.profileContextItems.length > 0
        ? `Đã đối soát: ${msg.profileContextItems.join(', ')}`
        : 'Đã đối soát hồ sơ sức khỏe',
    );
  }
  if (msg.appliedLocation) {
    contextConfirmationParts.push(`Khu vực: ${msg.appliedLocation}`);
  }
  const contextConfirmation = contextConfirmationParts.join(' · ');

  return (
    <div className="flex-1 min-w-0 rounded-xl border border-teal-200 overflow-hidden">
      <div className="flex flex-wrap items-center justify-between gap-2 px-4 py-3 bg-teal-50 border-b border-teal-100">
        <h3 className="font-semibold text-teal-900">Kết quả phân luồng</h3>
        <span className="text-xs text-teal-800">Thông tin tham khảo, không phải chẩn đoán</span>
      </div>

      <div className="p-4 space-y-5 bg-white">
        {contextConfirmation && (
          <div className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-50 border border-emerald-200 text-xs font-medium text-emerald-800">
            <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600 shrink-0" aria-hidden />
            <span>{contextConfirmation}</span>
          </div>
        )}
        {msg.urgencyLevel && (
          <div>
            <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Mức độ khẩn cấp</p>
            <div className="mt-2 grid grid-cols-3 gap-1.5">
              {URGENCY_STEPS.map((s) => {
                const active = s.level === msg.urgencyLevel;
                return (
                  <div
                    key={s.level}
                    className={cn(
                      'flex items-center gap-1.5 px-3 py-2 rounded-lg text-xs border',
                      active
                        ? s.level === 'URGENT'
                          ? 'bg-orange-50 border-orange-400 text-orange-800 font-semibold'
                          : s.level === 'EMERGENCY'
                            ? 'bg-rose-50 border-rose-400 text-rose-800 font-semibold'
                            : 'bg-emerald-50 border-emerald-400 text-emerald-800 font-semibold'
                        : 'bg-slate-100 border-transparent text-slate-500',
                    )}
                  >
                    {active && <Check className="w-3.5 h-3.5 shrink-0" aria-hidden />}
                    {s.label}
                  </div>
                );
              })}
            </div>
          </div>
        )}

        <p className="text-sm text-slate-800 leading-relaxed whitespace-pre-line">{msg.content}</p>

        {msg.recommendedSpecialty && (
          <div className="flex items-start gap-3 rounded-xl border border-slate-200 bg-slate-50 p-4">
            <span className="w-9 h-9 rounded-lg bg-teal-100 text-teal-700 flex items-center justify-center shrink-0">
              <Stethoscope className="w-4 h-4" aria-hidden />
            </span>
            <div className="min-w-0">
              <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Chuyên khoa phù hợp</p>
              <p className="font-display text-lg font-bold text-slate-900">{msg.recommendedSpecialty}</p>
              {msg.specialtyReason && <p className="mt-1 text-sm text-slate-700 leading-relaxed">{msg.specialtyReason}</p>}
            </div>
          </div>
        )}

        {msg.sbarSummary && (
          <div>
            <button
              type="button"
              onClick={onToggleSbar}
              aria-expanded={expanded}
              className="inline-flex items-center gap-1.5 text-sm font-medium text-teal-700 hover:text-teal-900 cursor-pointer"
            >
              Tóm tắt cho bác sĩ (SBAR)
              {expanded ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
            </button>
            {expanded && (
              <div className="mt-2 p-3 rounded-lg bg-slate-50 border border-slate-200 text-xs text-slate-700 whitespace-pre-line leading-relaxed">
                {msg.sbarSummary}
              </div>
            )}
          </div>
        )}

        {doctors.length > 0 && (
          <div>
            <div className="flex items-center justify-between gap-2">
              <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Bác sĩ phù hợp nhất</p>
              {specialtyQuery && (
                <Link to={`/patient/doctors?specialty=${specialtyQuery}`} className="text-xs font-medium text-teal-700 underline underline-offset-2">
                  Xem tất cả bác sĩ {msg.recommendedSpecialty}
                </Link>
              )}
            </div>
            <ul className="mt-2 space-y-2">
              {doctors.map((doc) => {
                const rating = formatRating(doc.rating, doc.reviewCount);
                const availability = getDoctorAvailabilityDisplay(doc);
                const meta = [
                  doc.specialties?.length ? doc.specialties.join(' – ') : null,
                  doc.yearsOfExperience ? `${doc.yearsOfExperience} năm kinh nghiệm` : null,
                  formatVnd(doc.consultationFee) ?? 'Phí: liên hệ',
                ].filter(Boolean);
                return (
                  <li key={doc.doctorId} className="flex flex-col sm:flex-row sm:items-center gap-3 rounded-xl border border-slate-200 p-3.5">
                    <span className="w-10 h-10 rounded-full bg-teal-50 text-teal-800 text-sm font-bold flex items-center justify-center shrink-0">
                      {initialsOf(doc.fullName)}
                    </span>
                    <div className="flex-1 min-w-0">
                      <p className="font-semibold text-slate-900 truncate">
                        {formatDoctorDisplayName(doc.fullName, doc.academicTitle)}
                      </p>
                      {meta.length > 0 && <p className="text-xs text-slate-500 truncate">{meta.join(' · ')}</p>}
                      <p className="mt-1 flex flex-wrap items-center gap-2 text-xs">
                        <span className="px-1.5 py-0.5 rounded bg-emerald-50 text-emerald-700 font-semibold">
                          Phù hợp {Math.round(doc.similarityScore * 100)}%
                        </span>
                        {doc.city && (
                          <span className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded bg-slate-100 text-slate-700 font-medium">
                            <MapPin className="w-3 h-3 text-teal-600" aria-hidden />
                            {doc.city}
                          </span>
                        )}
                        {doc.distanceKm != null && (
                          <span className="inline-flex items-center gap-1 px-1.5 py-0.5 rounded bg-sky-50 text-sky-700 border border-sky-200 font-semibold tabular-nums">
                            ~{doc.distanceKm.toFixed(1)} km
                          </span>
                        )}
                        {rating ? (
                          <span className="inline-flex items-center gap-1 text-slate-600">
                            <Star className="w-3 h-3 fill-amber-400 text-amber-400" aria-hidden />
                            {rating} ({doc.reviewCount})
                          </span>
                        ) : (
                          <span className="text-slate-400">Chưa có đánh giá</span>
                        )}
                      </p>
                      {availability && (
                        <div className="mt-1.5 flex flex-wrap items-center gap-1.5 text-xs">
                          {availability.warningBadgeText && (
                            <span
                              title={availability.detailWarning ?? undefined}
                              className={cn(
                                'inline-flex items-center gap-1 px-2 py-0.5 rounded-md border font-semibold',
                                availability.warningTone === 'rose'
                                  ? 'bg-rose-50 text-rose-800 border-rose-200'
                                  : 'bg-amber-50 text-amber-800 border-amber-200',
                              )}
                            >
                              <TriangleAlert className="w-3 h-3 shrink-0" aria-hidden />
                              {availability.warningBadgeText}
                            </span>
                          )}
                          {availability.nextSlotText && (
                            <span
                              className={cn(
                                'inline-flex items-center gap-1 px-2 py-0.5 rounded-md border font-semibold',
                                availability.slotTone === 'emerald'
                                  ? 'bg-emerald-50 text-emerald-800 border-emerald-200'
                                  : 'bg-sky-50 text-sky-800 border-sky-200',
                              )}
                            >
                              <Clock className="w-3 h-3 shrink-0" aria-hidden />
                              Slot trống kế tiếp: {availability.nextSlotText}
                            </span>
                          )}
                          {availability.slotsTodayText && (
                            <span className="inline-flex items-center px-2 py-0.5 rounded-md bg-teal-50 text-teal-800 border border-teal-200 font-medium">
                              {availability.slotsTodayText}
                            </span>
                          )}
                          {!availability.nextSlotText &&
                            availability.detailWarning &&
                            availability.detailWarning !== availability.warningBadgeText && (
                              <span className="text-[11px] text-slate-600">{availability.detailWarning}</span>
                            )}
                        </div>
                      )}
                    </div>
                    <div className="flex items-center gap-2 shrink-0">
                      <Link
                        to={`/patient/doctors/${encodeURIComponent(doc.doctorId)}`}
                        className="px-3 py-2 rounded-lg border border-slate-200 text-sm font-medium text-slate-800 hover:bg-slate-50 transition"
                      >
                        Hồ sơ
                      </Link>
                      <button
                        type="button"
                        onClick={() => onBook(doc)}
                        className="inline-flex items-center gap-1.5 px-3 py-2 rounded-lg bg-teal-600 hover:bg-teal-700 text-white text-sm font-semibold transition cursor-pointer"
                      >
                        <CalendarDays className="w-4 h-4" aria-hidden />
                        Đặt lịch
                      </button>
                    </div>
                  </li>
                );
              })}
            </ul>
            <label className="mt-3 flex items-center gap-2.5 text-sm text-slate-700 cursor-pointer">
              <input
                type="checkbox"
                checked={shareSummary}
                onChange={(e) => onShareSummaryChange(e.target.checked)}
                className="w-4 h-4 rounded border-slate-300 text-teal-600 focus:ring-teal-500"
              />
              Gửi kèm bản tóm tắt triệu chứng cho bác sĩ khi đặt lịch
            </label>
          </div>
        )}
      </div>
    </div>
  );
};
