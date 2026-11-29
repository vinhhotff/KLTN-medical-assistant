import React, { useState, useEffect, useMemo } from 'react';
import {
  Calendar,
  Clock,
  CheckCircle2,
  User,
  Phone,
  Check,
  Ban,
  AlertCircle,
  Stethoscope,
  Activity,
  FileText,
  Plus,
  Trash2,
  X,
  Printer,
  RefreshCw,
  Search,
  DollarSign,
  PlayCircle,
  Settings,
  AlertTriangle,
  UserCheck,
  ShieldAlert,
  Sparkles,
  History,
  ExternalLink,
  Sun,
  Sunset,
  Copy,
  Eye,
  ChevronLeft,
  ChevronRight,
  List,
  Download,
  Loader2,
  Video,
  Building2,
  MessageSquare,
} from 'lucide-react';
import { useAuthStore } from '../../store/useAuthStore';
import { api, isPatientAccessDenied } from '../../services/api';
import { PatientAccessDeniedNotice } from '../../components/common/PatientAccessDeniedNotice';
import { Pagination } from '../../components/common/Pagination';
import { useDebounce } from '../../hooks/useDebounce';
import { DocumentAnalysisModal } from '../../components/common/DocumentAnalysisModal';
import { TelehealthRoomModal } from '../../components/telehealth/TelehealthRoomModal';
import { ConsultationChatModal } from '../../components/telehealth/ConsultationChatModal';
import { DocumentFileAccessError, getDocumentFileAccess, openDocumentFile, downloadDocumentFile } from '../../services/documentFileService';
import {
  evaluateBloodPressure,
  evaluateBmiAsia,
  evaluateSpO2,
  evaluateHeartRate,
  generateClinicalVitalsNote
} from '../../utils/clinicalStaging';
import { ConfirmDialog, Field, Input, Missing, useToast } from '../../components/ui';
import { VitalValue } from '../../components/clinical/VitalValue';
import {
  buildVitalSignsPayload,
  hasVital,
  parseStoredVitals,
  validateVitals,
  vitalsFromJson,
  type VitalInputs,
  type VitalKey
} from '../../utils/vitals';
import { ageFromBirthDate, datePart, todayLocal } from '../../utils/date';
import { getApiErrorMessage } from '../../utils/apiError';
import { devLog } from '../../utils/logger';

interface PatientProfileData {
  id: string;
  patientCode: string;
  fullName: string;
  email: string;
  phone: string;
  citizenId: string;
  healthInsuranceNumber: string;
  dateOfBirth: string;
  gender: string;
  bloodGroup: string;
  address: string;
  allergies: string;
  medicalHistory: string;
  emergencyContactName: string;
  emergencyContactPhone: string;
  emergencyContactRelationship: string;
}

interface TriageHistoryItem {
  id: string;
  symptomsText: string;
  isEmergency: boolean;
  urgencyLevel: 'EMERGENCY' | 'URGENT' | 'ROUTINE' | 'SELF_CARE';
  primarySpecialty?: string;
  sbarSummary?: string;
  aiAdvice?: string;
  createdAt: string;
}

interface PatientDocumentItem {
  id: string;
  fileName: string;
  fileSizeBytes: number;
  contentType: string;
  status: string;
  hasFile?: boolean;
  isValidMedical: boolean;
  extractedIndicators?: string;
  createdAt: string;
}

interface DoctorAppointment {
  id: string;
  appointmentCode: string;
  patientId: string;
  patientName: string;
  patientEmail: string;
  patientPhone?: string;
  doctorId: string;
  doctorName: string;
  scheduledStart: string;
  scheduledEnd: string;
  status: 'SCHEDULED' | 'CHECKED_IN' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED' | 'NO_SHOW';
  feeAmount: number;
  paymentStatus: 'UNPAID' | 'PAID' | 'REFUNDED';
  consultationNotes?: string;
  cancellationReason?: string;
  queueNumber?: string;
  clinicRoom?: string;
  chiefComplaint?: string;
  vitalSignsJson?: string;
  icd10Code?: string;
  icd10Name?: string;
  prescriptionJson?: string;
  treatmentPlan?: string;
  followUpDate?: string;
  medicalDocumentId?: string;
  medicalDocumentFileName?: string;
  triageSessionId?: string;
  triageSbarSummary?: string;
  triageUrgencyLevel?: string;
  checkedInAt?: string;
  consultationType?: 'IN_PERSON' | 'ONLINE';
  meetingRoomCode?: string | null;
  meetingUrl?: string | null;
}

interface PrescriptionItem {
  drugName: string;
  activeIngredient: string;
  dosage: string;
  quantity: number;
  unit: string;
  days: number;
}

interface DoctorStats {
  todayAppointmentsCount: number;
  todayWaitingCount: number;
  todayInProgressCount: number;
  todayCompletedCount: number;
  totalCompletedCount: number;
  totalAppointmentsCount: number;
  todayRevenue: number;
  lifetimeRevenue: number;
  doctorRating: number;
  reviewCount?: number;
  totalConsultations: number;
}

interface DoctorScheduleSlot {
  id: string;
  dayOfWeek: string;
  dayOfWeekLabel: string;
  startTime: string;
  endTime: string;
  slotDurationMinutes: number;
  active: boolean;
}

const ClinicalEmbeddedFileViewer: React.FC<{
  doc: PatientDocumentItem;
  onOpenOriginal: (id: string) => void;
  onOpenModal: (id: string, name?: string) => void;
}> = ({ doc, onOpenOriginal, onOpenModal }) => {
  const [blobUrl, setBlobUrl] = useState<string | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  const isPdf = doc.fileName.toLowerCase().endsWith('.pdf') || (doc.contentType?.toLowerCase().includes('pdf') ?? false);
  const isImage = doc.contentType?.toLowerCase().startsWith('image') || /\.(png|jpe?g|webp|gif|bmp)$/i.test(doc.fileName);

  useEffect(() => {
    let active = true;
    let url: string | null = null;
    setLoading(true);
    setError(null);

    const loadBlob = async () => {
      const access = await getDocumentFileAccess(doc.id, false);
      const mimeType = access.contentType || doc.contentType || (isPdf ? 'application/pdf' : 'application/octet-stream');

      let rawBlob: Blob;
      if (/^https?:\/\//i.test(access.url)) {
        // Supabase signed URL: fetch without app credentials/Authorization header to avoid CORS rejection
        const resp = await fetch(access.url, { credentials: 'omit' });
        if (!resp.ok) {
          throw new Error(`HTTP ${resp.status}`);
        }
        rawBlob = await resp.blob();
      } else {
        const apiPath = access.url.replace(/^\/api\/v1/, '');
        const res = await api.get(apiPath, { responseType: 'blob' });
        rawBlob = res.data;
      }

      if (!active) return;
      const blob = new Blob([rawBlob], { type: mimeType });
      url = URL.createObjectURL(blob);
      setBlobUrl(url);
    };

    loadBlob()
      .catch((err) => {
        if (!active) return;
        devLog.error('Failed to load clinical document blob:', err);
        setError('Không thể nhúng tệp trực tiếp trong khung làm việc. Vui lòng mở trong tab mới.');
      })
      .finally(() => {
        if (active) setLoading(false);
      });

    return () => {
      active = false;
      if (url) URL.revokeObjectURL(url);
    };
  }, [doc.id, doc.contentType, isPdf]);

  if (loading) {
    return (
      <div className="h-full flex flex-col items-center justify-center p-8 text-center bg-white rounded-2xl border border-slate-200 shadow-2xs">
        <Loader2 className="w-8 h-8 text-indigo-600 animate-spin mb-3" />
        <h4 className="font-bold text-slate-800 text-sm">Đang tải hồ sơ bệnh án...</h4>
        <p className="text-xs text-slate-400 mt-1">Đang xác thực bảo mật và truyền luồng tệp y tế ({doc.fileName})</p>
      </div>
    );
  }

  if (error || !blobUrl) {
    return (
      <div className="h-full flex flex-col items-center justify-center p-8 text-center bg-white rounded-2xl border border-slate-200 shadow-2xs">
        <div className="w-14 h-14 rounded-2xl bg-amber-50 text-amber-600 flex items-center justify-center mb-3">
          <FileText className="w-7 h-7" />
        </div>
        <h4 className="font-bold text-slate-800 text-sm">Xem hồ sơ bệnh án</h4>
        <p className="text-xs text-slate-500 max-w-sm mt-1 mb-4">
          {error || 'Tài liệu sẵn sàng để xem hoặc bóc tách dữ liệu.'}
        </p>
        <div className="flex gap-2">
          <button
            type="button"
            onClick={() => onOpenOriginal(doc.id)}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-bold rounded-xl shadow-xs transition cursor-pointer"
          >
            <ExternalLink className="w-3.5 h-3.5" /> Mở Trong Tab Mới
          </button>
          <button
            type="button"
            onClick={() => onOpenModal(doc.id, doc.fileName)}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold rounded-xl transition cursor-pointer"
          >
            <Eye className="w-3.5 h-3.5 text-indigo-600" /> Bóc Tách AI
          </button>
        </div>
      </div>
    );
  }

  if (isPdf) {
    return (
      <div className="h-full flex flex-col bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-2xs">
        <div className="px-3 py-1.5 bg-slate-100 border-b border-slate-200 flex items-center justify-between text-xs text-slate-600">
          <span className="font-semibold truncate max-w-sm">📄 {doc.fileName}</span>
          <div className="flex items-center gap-2">
            <span className="text-[11px] text-slate-400">PDF Viewer</span>
            <button
              type="button"
              onClick={() => onOpenOriginal(doc.id)}
              className="text-indigo-600 hover:text-indigo-800 text-[11px] font-bold flex items-center gap-0.5 cursor-pointer"
              title="Mở toàn màn hình trong tab mới"
            >
              <ExternalLink className="w-3 h-3" /> Mở tab mới
            </button>
          </div>
        </div>
        <iframe
          src={blobUrl}
          className="w-full flex-1 border-0"
          title={doc.fileName}
        />
      </div>
    );
  }

  if (isImage) {
    return (
      <div className="h-full flex flex-col bg-slate-900 rounded-2xl border border-slate-800 overflow-hidden shadow-2xs">
        <div className="px-3 py-1.5 bg-slate-800 border-b border-slate-700 flex items-center justify-between text-xs text-slate-300">
          <span className="font-semibold truncate max-w-sm">🖼️ {doc.fileName}</span>
          <div className="flex items-center gap-2">
            <span className="text-[11px] text-slate-400">Ảnh kết quả</span>
            <button
              type="button"
              onClick={() => onOpenOriginal(doc.id)}
              className="text-sky-400 hover:text-sky-300 text-[11px] font-bold flex items-center gap-0.5 cursor-pointer"
            >
              <ExternalLink className="w-3 h-3" /> Mở tab mới
            </button>
          </div>
        </div>
        <div className="flex-1 flex items-center justify-center p-4 overflow-auto">
          <img
            src={blobUrl}
            alt={doc.fileName}
            className="max-h-full max-w-full object-contain rounded-lg shadow-lg"
          />
        </div>
      </div>
    );
  }

  return (
    <div className="h-full flex flex-col items-center justify-center p-8 text-center bg-white rounded-2xl border border-slate-200 shadow-2xs">
      <div className="w-16 h-16 rounded-2xl bg-sky-50 text-sky-600 flex items-center justify-center mb-3">
        <FileText className="w-8 h-8" />
      </div>
      <h4 className="font-bold text-slate-900 text-sm">{doc.fileName}</h4>
      <p className="text-xs text-slate-400 mt-1">
        Định dạng tệp: {doc.contentType || 'Tài liệu'} ({(doc.fileSizeBytes / 1024).toFixed(1)} KB)
      </p>
      <div className="mt-4 flex gap-2">
        <button
          type="button"
          onClick={() => onOpenOriginal(doc.id)}
          className="inline-flex items-center gap-1.5 px-4 py-2 bg-sky-600 hover:bg-sky-700 text-white text-xs font-bold rounded-xl shadow-xs transition cursor-pointer"
        >
          <ExternalLink className="w-3.5 h-3.5" /> Mở Tệp Trực Tiếp
        </button>
        <button
          type="button"
          onClick={() => onOpenModal(doc.id, doc.fileName)}
          className="inline-flex items-center gap-1.5 px-4 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold rounded-xl transition cursor-pointer"
        >
          <Eye className="w-3.5 h-3.5 text-sky-600" /> Bóc Tách AI
        </button>
      </div>
    </div>
  );
};

export const DoctorDashboard: React.FC = () => {
  const { user } = useAuthStore();
  const toast = useToast();
  const [appointments, setAppointments] = useState<DoctorAppointment[]>([]);
  const [stats, setStats] = useState<DoctorStats | null>(null);
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [lastUpdated, setLastUpdated] = useState<Date>(new Date());
  const [actionError, setActionError] = useState<string | null>(null);

  // Search and Filter States
  const [searchTerm, setSearchTerm] = useState('');
  const debouncedSearch = useDebounce(searchTerm, 250);
  const [statusFilter, setStatusFilter] = useState<'ALL' | 'WAITING' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED_NO_SHOW'>('ALL');
  const [dateFilter, setDateFilter] = useState<'TODAY' | 'ALL'>('TODAY');

  // Schedule Modal State
  const [scheduleModalOpen, setScheduleModalOpen] = useState(false);
  const [schedules, setSchedules] = useState<DoctorScheduleSlot[]>([]);
  const [savingSchedule, setSavingSchedule] = useState(false);
  const [loadingSchedule, setLoadingSchedule] = useState(false);
  const [selectedScheduleDay, setSelectedScheduleDay] = useState<string>('MONDAY');

  // Active Clinical Encounter Modal State
  const [activeEncounterAppointment, setActiveEncounterAppointment] = useState<DoctorAppointment | null>(null);
  const [submittingEncounter, setSubmittingEncounter] = useState(false);

  // Telehealth Video Call & Chat Drawer State
  const [videoRoomAppointment, setVideoRoomAppointment] = useState<DoctorAppointment | null>(null);
  const [chatAppointment, setChatAppointment] = useState<DoctorAppointment | null>(null);

  // Clinical Form Fields
  const [bpSystolic, setBpSystolic] = useState('');
  const [bpDiastolic, setBpDiastolic] = useState('');
  const [heartRate, setHeartRate] = useState('');
  const [temperature, setTemperature] = useState('');
  const [respiratoryRate, setRespiratoryRate] = useState('');
  const [height, setHeight] = useState('');
  const [weight, setWeight] = useState('');
  const [spO2, setSpO2] = useState('');

  const [chiefComplaint, setChiefComplaint] = useState('');
  const [icd10Code, setIcd10Code] = useState('');
  const [icd10Name, setIcd10Name] = useState('');
  // Live ICD-10 Clinical Ontology Autocomplete
  const [icd10Suggestions, setIcd10Suggestions] = useState<Array<{
    code: string;
    nameVi: string;
    nameEn: string;
    specialtyName: string;
  }>>([]);
  const [loadingIcd10, setLoadingIcd10] = useState(false);
  const [showIcd10Dropdown, setShowIcd10Dropdown] = useState(false);
  const [consultationNotes, setConsultationNotes] = useState('');
  const [treatmentPlan, setTreatmentPlan] = useState('');
  const [followUpDate, setFollowUpDate] = useState('');
  const [followUpTime, setFollowUpTime] = useState('09:00');
  const [clinicRoom, setClinicRoom] = useState('');

  // Multi-drug prescription items
  const [prescriptionItems, setPrescriptionItems] = useState<PrescriptionItem[]>([]);

  // DOC-04: Allergy Conflict Clinical Confirmation Modal State
  const [allergyConflictModal, setAllergyConflictModal] = useState<{
    open: boolean;
    conflicts: string[];
  }>({ open: false, conflicts: [] });

  // Cancel / No-show confirmation dialogs (replace window.prompt / window.confirm)
  const [cancelTarget, setCancelTarget] = useState<DoctorAppointment | null>(null);
  const [noShowTarget, setNoShowTarget] = useState<DoctorAppointment | null>(null);
  const [submitAttempted, setSubmitAttempted] = useState(false);

  // Selected EMR view modal for completed appointments
  const [selectedViewEmr, setSelectedViewEmr] = useState<DoctorAppointment | null>(null);

  // Real-time Clinical Staging according to VNHA/ESC & WHO Asia/WPRO
  const bpEvaluation = useMemo(
    () => evaluateBloodPressure(bpSystolic, bpDiastolic),
    [bpSystolic, bpDiastolic]
  );

  const calculatedBmi = useMemo(() => {
    const w = Number(weight);
    const h = Number(height);
    if (w > 0 && h > 0) {
      const hm = h > 3 ? h / 100 : h;
      return Number((w / (hm * hm)).toFixed(1));
    }
    return 0;
  }, [weight, height]);

  const bmiEvaluation = useMemo(
    () => evaluateBmiAsia(weight, height, calculatedBmi),
    [weight, height, calculatedBmi]
  );

  const spo2Evaluation = useMemo(() => evaluateSpO2(spO2), [spO2]);
  const hrEvaluation = useMemo(() => evaluateHeartRate(heartRate), [heartRate]);

  // 1-Click insert clinical vitals note to treatment plan
  const handleInsertVitalsNote = () => {
    const note = generateClinicalVitalsNote(bpSystolic, bpDiastolic, weight, height);
    if (!note) return;
    setTreatmentPlan((prev) => (prev ? `${prev}\n\n${note}` : note));
    toast.success('Đã nạp nhận xét phân độ Huyết Áp & BMI vào Lời dặn Bác sĩ!');
  };

  // Supercharged Clinical Encounter States (Patient 360 Integration)
  const [patientPassport, setPatientPassport] = useState<PatientProfileData | null>(null);
  const [patientTriageHistory, setPatientTriageHistory] = useState<TriageHistoryItem[]>([]);
  const [patientDocuments, setPatientDocuments] = useState<PatientDocumentItem[]>([]);
  const [patientPastAppointments, setPatientPastAppointments] = useState<DoctorAppointment[]>([]);
  const [encounterLoading, setEncounterLoading] = useState(false);
  const [patientAccessDenied, setPatientAccessDenied] = useState(false);
  const [callingNext, setCallingNext] = useState(false);
  const [bookingFollowUp, setBookingFollowUp] = useState(false);

  // Helper for weekly calendar
  const getMonday = (d: Date): Date => {
    const date = new Date(d);
    const day = date.getDay();
    const diff = date.getDate() - day + (day === 0 ? -6 : 1);
    date.setDate(diff);
    date.setHours(0, 0, 0, 0);
    return date;
  };

  // View Mode: 'list' or 'calendar'
  const [viewMode, setViewMode] = useState<'list' | 'calendar'>('list');
  const [calendarWeekStart, setCalendarWeekStart] = useState<Date>(() => getMonday(new Date()));

  // Split-Screen Clinical Workstation States
  const [selectedDocId, setSelectedDocId] = useState<string | null>(null);
  const [rightSubTab, setRightSubTab] = useState<'AI' | 'EMR' | 'HISTORY'>('EMR');
  const [checkingInId, setCheckingInId] = useState<string | null>(null);
  const [refreshingAi, setRefreshingAi] = useState(false);

  // Document & AI Analysis Modal States
  const [docModalOpen, setDocModalOpen] = useState(false);
  const [docModalId, setDocModalId] = useState<string | null>(null);
  const [docModalFileName, setDocModalFileName] = useState<string | undefined>(undefined);
  const [fileOpenError, setFileOpenError] = useState<string | null>(null);

  const handleOpenDocumentModal = (docId: string, fileName?: string) => {
    setDocModalId(docId);
    setDocModalFileName(fileName);
    setDocModalOpen(true);
  };

  // Mở tệp gốc qua signed URL ngắn hạn (backend kiểm tra quyền + ghi audit). Gọi trực tiếp trong click handler.
  const handleOpenOriginalFile = (docId: string) => {
    setFileOpenError(null);
    openDocumentFile(docId).catch((err: DocumentFileAccessError) => setFileOpenError(err.message));
  };

  const handleDownloadOriginalFile = (docId: string) => {
    setFileOpenError(null);
    downloadDocumentFile(docId).catch((err: DocumentFileAccessError) => setFileOpenError(err.message));
  };

  const handleInsertDocumentAnalysisToEncounter = (data: { clinicalSummary: string; abnormalIndicatorsText: string }) => {
    if (data.clinicalSummary) {
      setChiefComplaint((prev) =>
        prev
          ? `${prev}\n\n[Tóm tắt hồ sơ xét nghiệm đính kèm]: ${data.clinicalSummary}`
          : `[Tóm tắt hồ sơ xét nghiệm đính kèm]: ${data.clinicalSummary}`
      );
    }
    if (data.abnormalIndicatorsText && data.abnormalIndicatorsText !== 'Không có chỉ số vượt ngưỡng') {
      setTreatmentPlan((prev) =>
        prev
          ? `${prev}\n\n[Chỉ số cận lâm sàng bất thường]:\n• ${data.abnormalIndicatorsText}`
          : `[Chỉ số cận lâm sàng bất thường]:\n• ${data.abnormalIndicatorsText}`
      );
    }
  };

  // Pagination states
  const [scheduledPage, setScheduledPage] = useState(1);
  const [scheduledPageSize, setScheduledPageSize] = useState(5);

  const [pastPage, setPastPage] = useState(1);
  const [pastPageSize, setPastPageSize] = useState(5);

  const fetchData = async (silent = false) => {
    try {
      if (!silent) setLoading(true);
      else setRefreshing(true);

      const [resAppt, resStats] = await Promise.allSettled([
        api.get('/appointments/my'),
        api.get('/doctors/me/stats')
      ]);

      if (resAppt.status === 'fulfilled' && resAppt.value.data?.data) {
        const fresh: DoctorAppointment[] = resAppt.value.data.data;
        setAppointments((prev) => {
          if (silent && prev.length > 0) {
            const prevWaiting = prev.filter((a) => a.status === 'SCHEDULED').length;
            const newWaiting = fresh.filter((a) => a.status === 'SCHEDULED').length;
            if (newWaiting > prevWaiting) {
              toast.info(`Có ${newWaiting - prevWaiting} bệnh nhân mới vừa đăng ký vào hàng đợi khám!`);
            }
          }
          return fresh;
        });
      }

      if (resStats.status === 'fulfilled' && resStats.value.data?.data) {
        setStats(resStats.value.data.data);
      }

      setLastUpdated(new Date());
    } catch (err) {
      devLog.error('Failed to load doctor workstation data:', err);
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  };

  useEffect(() => {
    fetchData();
    // Silent background polling every 12 seconds for realtime clinical supervision
    const interval = setInterval(() => {
      fetchData(true);
    }, 12000);
    return () => clearInterval(interval);
  }, []);

  // DOC-06: Auto-save EMR draft into localStorage whenever encounter fields change
  useEffect(() => {
    if (!activeEncounterAppointment?.id) return;
    const draftKey = `emr_draft_${activeEncounterAppointment.id}`;
    const draftData = {
      bpSystolic,
      bpDiastolic,
      heartRate,
      temperature,
      respiratoryRate,
      height,
      weight,
      spO2,
      chiefComplaint,
      icd10Code,
      icd10Name,
      consultationNotes,
      treatmentPlan,
      followUpDate,
      followUpTime,
      clinicRoom,
      prescriptionItems,
      updatedAt: Date.now()
    };
    try {
      localStorage.setItem(draftKey, JSON.stringify(draftData));
    } catch {
      // ignore
    }
  }, [
    activeEncounterAppointment?.id,
    bpSystolic,
    bpDiastolic,
    heartRate,
    temperature,
    respiratoryRate,
    height,
    weight,
    spO2,
    chiefComplaint,
    icd10Code,
    icd10Name,
    consultationNotes,
    treatmentPlan,
    followUpDate,
    followUpTime,
    clinicRoom,
    prescriptionItems
  ]);

  // DOC-06: Prevent accidental tab closing/reloading while encounter is in progress
  useEffect(() => {
    const handleBeforeUnload = (e: BeforeUnloadEvent) => {
      if (activeEncounterAppointment) {
        e.preventDefault();
        e.returnValue = 'Bạn có ca khám chưa hoàn tất. Bạn có chắc muốn rời đi?';
        return e.returnValue;
      }
    };
    window.addEventListener('beforeunload', handleBeforeUnload);
    return () => window.removeEventListener('beforeunload', handleBeforeUnload);
  }, [activeEncounterAppointment]);

  // Open Examination Modal - Reset form or load existing clinical state
  const openEncounterModal = (apt: DoctorAppointment) => {
    setActiveEncounterAppointment(apt);
    setChiefComplaint(apt.chiefComplaint || apt.consultationNotes || '');
    setClinicRoom(apt.clinicRoom || '');
    setSubmitAttempted(false);
    setActionError(null);
    setConsultationNotes(apt.consultationNotes || '');
    setTreatmentPlan(apt.treatmentPlan || '');
    setFollowUpDate(apt.followUpDate ? apt.followUpDate.slice(0, 10) : '');
    setIcd10Code(apt.icd10Code || '');
    setIcd10Name(apt.icd10Name || '');

    // Load recorded vital signs; anything not measured stays empty (never pre-filled)
    const recorded = vitalsFromJson(apt.vitalSignsJson);
    setBpSystolic(recorded.bpSystolic);
    setBpDiastolic(recorded.bpDiastolic);
    setHeartRate(recorded.heartRate);
    setTemperature(recorded.temperature);
    setRespiratoryRate(recorded.respiratoryRate);
    setHeight(recorded.height);
    setWeight(recorded.weight);
    setSpO2(recorded.spO2);

    // Parse existing prescriptions if available
    if (apt.prescriptionJson) {
      try {
        const parsed = JSON.parse(apt.prescriptionJson);
        if (Array.isArray(parsed)) {
          setPrescriptionItems(parsed);
        }
      } catch {
        setPrescriptionItems([]);
      }
    } else {
      setPrescriptionItems([]);
    }

    // DOC-06: Check if an EMR draft exists in localStorage
    const savedDraftStr = localStorage.getItem(`emr_draft_${apt.id}`);
    if (savedDraftStr) {
      try {
        const draft = JSON.parse(savedDraftStr);
        if (draft) {
          if (draft.chiefComplaint !== undefined) setChiefComplaint(draft.chiefComplaint);
          if (draft.clinicRoom !== undefined) setClinicRoom(draft.clinicRoom);
          if (draft.consultationNotes !== undefined) setConsultationNotes(draft.consultationNotes);
          if (draft.treatmentPlan !== undefined) setTreatmentPlan(draft.treatmentPlan);
          if (draft.followUpDate !== undefined) setFollowUpDate(draft.followUpDate);
          if (draft.followUpTime !== undefined) setFollowUpTime(draft.followUpTime);
          if (draft.icd10Code !== undefined) setIcd10Code(draft.icd10Code);
          if (draft.icd10Name !== undefined) setIcd10Name(draft.icd10Name);
          if (draft.bpSystolic !== undefined) setBpSystolic(draft.bpSystolic);
          if (draft.bpDiastolic !== undefined) setBpDiastolic(draft.bpDiastolic);
          if (draft.heartRate !== undefined) setHeartRate(draft.heartRate);
          if (draft.temperature !== undefined) setTemperature(draft.temperature);
          if (draft.respiratoryRate !== undefined) setRespiratoryRate(draft.respiratoryRate);
          if (draft.height !== undefined) setHeight(draft.height);
          if (draft.weight !== undefined) setWeight(draft.weight);
          if (draft.spO2 !== undefined) setSpO2(draft.spO2);
          if (Array.isArray(draft.prescriptionItems)) setPrescriptionItems(draft.prescriptionItems);
          toast.info('Đã khôi phục bản nháp bệnh án tự lưu của ca khám này.');
        }
      } catch {
        // Ignored
      }
    }

    // 360-Degree Clinical Synergy: Fetch Patient Medical Passport, Triage & Lab Documents
    setRightSubTab('EMR');
    if (apt.medicalDocumentId) {
      setSelectedDocId(apt.medicalDocumentId);
    } else {
      setSelectedDocId(null);
    }
    setEncounterLoading(true);
    setPatientAccessDenied(false);
    Promise.allSettled([
      api.get(`/patient/profile/by-user/${apt.patientId}`),
      api.get(`/triage/patient/${apt.patientId}`),
      api.get(`/documents/patient/${apt.patientId}`),
      api.get(`/appointments/patient/${apt.patientId}`)
    ]).then(([resProfile, resTriage, resDocs, resPast]) => {
      setPatientAccessDenied(
        [resProfile, resTriage, resDocs, resPast].some((r) => r.status === 'rejected' && isPatientAccessDenied(r.reason))
      );
      if (resProfile.status === 'fulfilled' && resProfile.value.data?.data) {
        setPatientPassport(resProfile.value.data.data);
      } else {
        setPatientPassport(null);
      }
      if (resTriage.status === 'fulfilled' && Array.isArray(resTriage.value.data?.data)) {
        setPatientTriageHistory(resTriage.value.data.data);
      } else {
        setPatientTriageHistory([]);
      }
      if (resDocs.status === 'fulfilled' && Array.isArray(resDocs.value.data?.data)) {
        const docs: PatientDocumentItem[] = resDocs.value.data.data;
        setPatientDocuments(docs);
        if (apt.medicalDocumentId) {
          setSelectedDocId(apt.medicalDocumentId);
        } else if (docs.length > 0) {
          setSelectedDocId(docs[0].id);
        }
      } else {
        setPatientDocuments([]);
      }
      if (resPast.status === 'fulfilled' && Array.isArray(resPast.value.data?.data)) {
        setPatientPastAppointments(resPast.value.data.data.filter((a: DoctorAppointment) => a.id !== apt.id));
      } else {
        setPatientPastAppointments([]);
      }
    }).finally(() => {
      setEncounterLoading(false);
    });
  };

  // Helper to check drug-allergy conflict against patient's known allergies
  const checkDrugAllergyConflict = (drugName: string, allergies?: string): string | null => {
    if (!allergies || !drugName || allergies.toLowerCase().includes('chưa ghi nhận')) return null;
    const cleanDrug = drugName.toLowerCase();
    const allergyKeywords = allergies.toLowerCase().split(/[,;.\n]+/).map((s) => s.trim()).filter(Boolean);
    for (const kw of allergyKeywords) {
      if (kw.length >= 3 && (cleanDrug.includes(kw) || kw.includes(cleanDrug))) {
        return kw;
      }
    }
    return null;
  };

  // 1-Click Import AI Triage Symptoms & SBAR Assessment into EMR Encounter
  const handleImportTriage = (triage: TriageHistoryItem) => {
    if (triage.symptomsText) {
      setChiefComplaint(triage.symptomsText);
    }
    if (triage.sbarSummary) {
      setConsultationNotes((prev) => {
        const header = `[TÓM TẮT TRIAGE SBAR]:\n${triage.sbarSummary}\n\n[DIỄN TIẾN KHÁM LÂM SÀNG]:\n`;
        return prev ? `${header}${prev}` : header;
      });
    }
    setRightSubTab('EMR');
    toast.success('Đã nạp thành công dữ liệu phân luồng Triage AI vào phiếu khám!');
  };

  // Call next patient in queue (Automatic advancement)
  const handleCallNextPatient = async () => {
    try {
      setCallingNext(true);
      const res = await api.post('/doctors/me/call-next');
      if (res.data?.data) {
        const apt: DoctorAppointment = res.data.data;
        openEncounterModal(apt);
        toast.success(`Đã gọi bệnh nhân: ${apt.patientName} (Mã: ${apt.appointmentCode}) vào phòng khám!`);
        fetchData(true);
      }
    } catch (err: unknown) {
      toast.info(getApiErrorMessage(err, 'Không có bệnh nhân nào đang chờ hoặc hàng đợi hôm nay đã phục vụ hết.'));
    } finally {
      setCallingNext(false);
    }
  };

  // Follow-up appointment direct booking from clinical workstation
  const handleCreateFollowUp = async () => {
    if (!activeEncounterAppointment || followUpBlocker) return;
    try {
      setBookingFollowUp(true);
      const scheduledStart = `${followUpDate}T${followUpTime || '09:00'}:00`;
      const res = await api.post('/appointments/follow-up', {
        patientId: activeEncounterAppointment.patientId,
        scheduledStart,
        notes: `Tái khám theo hẹn: ${icd10Name.trim() || 'Theo dõi điều trị'}`,
        clinicRoom: clinicRoom.trim()
      });
      if (res.data?.data) {
        toast.success(`Đã đặt lịch tái khám cho bệnh nhân (Mã: ${res.data.data.appointmentCode}).`);
      }
    } catch (err: unknown) {
      toast.error(getApiErrorMessage(err, 'Không thể tạo lịch tái khám.'));
    } finally {
      setBookingFollowUp(false);
    }
  };

  // Check-in Patient Handler (PATCH /api/v1/appointments/{id}/check-in)
  const handleCheckIn = async (appointmentId: string) => {
    try {
      setCheckingInId(appointmentId);
      const res = await api.patch(`/appointments/${appointmentId}/check-in`);
      if (res.data?.data) {
        toast.success('Bệnh nhân đã check-in thành công tại phòng khám!');
        setAppointments((prev) =>
          prev.map((a) => (a.id === appointmentId ? { ...a, status: 'CHECKED_IN' as const, checkedInAt: new Date().toISOString() } : a))
        );
        if (activeEncounterAppointment?.id === appointmentId) {
          setActiveEncounterAppointment((prev) =>
            prev ? { ...prev, status: 'CHECKED_IN' as const, checkedInAt: new Date().toISOString() } : null
          );
        }
        fetchData(true);
      }
    } catch (err: unknown) {
      toast.error(getApiErrorMessage(err, 'Không thể check-in bệnh nhân.'));
    } finally {
      setCheckingInId(null);
    }
  };

  // Refresh AI Analysis & Triage Data
  const handleRefreshAi = async (patientId: string) => {
    try {
      setRefreshingAi(true);
      const [resTriage, resDocs] = await Promise.allSettled([
        api.get(`/triage/patient/${patientId}`),
        api.get(`/documents/patient/${patientId}`)
      ]);
      if (resTriage.status === 'fulfilled' && Array.isArray(resTriage.value.data?.data)) {
        setPatientTriageHistory(resTriage.value.data.data);
      }
      if (resDocs.status === 'fulfilled' && Array.isArray(resDocs.value.data?.data)) {
        setPatientDocuments(resDocs.value.data.data);
      }
      toast.success('Đã làm mới dữ liệu Triage AI & Hồ sơ xét nghiệm!');
    } catch (err) {
      devLog.error('Failed to refresh AI data:', err);
    } finally {
      setRefreshingAi(false);
    }
  };

  // State Machine: Transition appointment to IN_PROGRESS when doctor begins examination
  const [startingExamId, setStartingExamId] = useState<string | null>(null);
  const handleStartExam = async (apt: DoctorAppointment) => {
    if (startingExamId) return;
    try {
      setStartingExamId(apt.id);
      if (apt.status === 'SCHEDULED' || apt.status === 'CHECKED_IN') {
        await api.patch(`/appointments/${apt.id}/status`, {
          status: 'IN_PROGRESS'
        });
        setAppointments((prev) =>
          prev.map((a) => (a.id === apt.id ? { ...a, status: 'IN_PROGRESS' as const } : a))
        );
        // Open with the new status so the sign-off guard reflects reality
        openEncounterModal({ ...apt, status: 'IN_PROGRESS' });
      } else {
        openEncounterModal(apt);
      }
      fetchData(true);
    } catch (err) {
      // Still open the record; signing stays disabled until the status allows it
      toast.error(getApiErrorMessage(err, 'Không thể chuyển ca sang trạng thái "Đang khám".'));
      openEncounterModal(apt);
    } finally {
      setStartingExamId(null);
    }
  };

  // Quick select common ICD-10 templates
  const selectIcd10Template = (code: string, name: string) => {
    setIcd10Code(code);
    setIcd10Name(name);
    setShowIcd10Dropdown(false);
  };

  // Search standard WHO/MOH ICD-10 diagnoses from live clinical ontology API
  const handleSearchIcd10 = async (q: string) => {
    if (!q || q.trim().length < 1) {
      setIcd10Suggestions([]);
      setShowIcd10Dropdown(false);
      return;
    }
    setLoadingIcd10(true);
    try {
      const res = await api.get('/clinical/ontology/icd10', { params: { query: q.trim() } });
      if (res.data?.data) {
        setIcd10Suggestions(res.data.data.slice(0, 8));
        setShowIcd10Dropdown(true);
      }
    } catch {
      // Silently keep empty
    } finally {
      setLoadingIcd10(false);
    }
  };

  // Preset prescriptions
  const loadPrescriptionPreset = (preset: 'cardio' | 'gastro') => {
    if (preset === 'cardio') {
      setPrescriptionItems([
        {
          drugName: 'Lipitor 20mg',
          activeIngredient: 'Atorvastatin',
          dosage: 'Uống 1 viên vào buổi tối sau ăn',
          quantity: 30,
          unit: 'viên',
          days: 30
        },
        {
          drugName: 'Aspirin 81mg',
          activeIngredient: 'Aspirin',
          dosage: 'Uống 1 viên vào buổi sáng sau ăn no',
          quantity: 30,
          unit: 'viên',
          days: 30
        },
        {
          drugName: 'Betaloc ZOK 25mg',
          activeIngredient: 'Metoprolol succinate',
          dosage: 'Uống 1 viên vào buổi sáng',
          quantity: 30,
          unit: 'viên',
          days: 30
        }
      ]);
      setIcd10Code('I20.9');
      setIcd10Name('Cơn đau thắt ngực, không xác định (Angina pectoris)');
    } else {
      setPrescriptionItems([
        {
          drugName: 'Nexium 40mg',
          activeIngredient: 'Esomeprazole',
          dosage: 'Uống 1 viên trước bữa ăn sáng 30 phút',
          quantity: 28,
          unit: 'viên',
          days: 28
        },
        {
          drugName: 'Gaviscon Dual Action',
          activeIngredient: 'Sodium alginate',
          dosage: 'Uống 1 gói sau mỗi bữa ăn và trước khi ngủ',
          quantity: 20,
          unit: 'gói',
          days: 10
        }
      ]);
      setIcd10Code('K21.0');
      setIcd10Name('Trào ngược dạ dày - thực quản có viêm thực quản');
    }
  };

  const addPrescriptionRow = () => {
    setPrescriptionItems([
      ...prescriptionItems,
      {
        drugName: '',
        activeIngredient: '',
        dosage: '',
        quantity: 0,
        unit: 'viên',
        days: 0
      }
    ]);
  };

  const removePrescriptionRow = (index: number) => {
    setPrescriptionItems(prescriptionItems.filter((_, i) => i !== index));
  };

  const updatePrescriptionRow = (index: number, field: keyof PrescriptionItem, value: string | number) => {
    const updated = [...prescriptionItems];
    updated[index] = { ...updated[index], [field]: value };
    setPrescriptionItems(updated);
  };

  // ---- Sign-off validation (vitals ranges, required fields, prescription rows, status) ----
  const vitalInputs: VitalInputs = useMemo(
    () => ({ bpSystolic, bpDiastolic, heartRate, temperature, respiratoryRate, spO2, height, weight }),
    [bpSystolic, bpDiastolic, heartRate, temperature, respiratoryRate, spO2, height, weight]
  );
  const vitalErrors = useMemo(() => validateVitals(vitalInputs), [vitalInputs]);
  const vitalError = (key: VitalKey) => vitalErrors[key];

  const prescriptionRowErrors = useMemo(
    () =>
      prescriptionItems.map((item) => {
        if (!item.drugName.trim()) return 'Chưa nhập tên thuốc — điền hoặc xóa dòng này.';
        if (!(Number(item.quantity) > 0)) return 'Số lượng phải lớn hơn 0.';
        return null;
      }),
    [prescriptionItems]
  );

  const minFollowUpDate = todayLocal();

  const signBlockers = useMemo(() => {
    const reasons: string[] = [];
    if (!activeEncounterAppointment) return reasons;
    const st = activeEncounterAppointment.status;
    if (st !== 'CHECKED_IN' && st !== 'IN_PROGRESS') {
      reasons.push(
        st === 'SCHEDULED'
          ? 'Bệnh nhân chưa check-in. Hãy check-in trước khi ký hoàn tất ca khám.'
          : 'Ca khám không còn ở trạng thái có thể ký duyệt.'
      );
    }
    if (!chiefComplaint.trim()) reasons.push('Chưa nhập lý do vào khám.');
    if (!icd10Code.trim() && !icd10Name.trim()) reasons.push('Chưa có chẩn đoán (mã hoặc tên ICD-10).');
    if (Object.keys(vitalErrors).length > 0) reasons.push('Có chỉ số sinh hiệu ngoài khoảng hợp lệ.');
    const badRows = prescriptionRowErrors.filter(Boolean).length;
    if (badRows > 0) reasons.push(`Đơn thuốc có ${badRows} dòng chưa hợp lệ (thiếu tên thuốc hoặc số lượng).`);
    if (followUpDate && followUpDate < minFollowUpDate) reasons.push('Ngày tái khám không được ở quá khứ.');
    return reasons;
  }, [activeEncounterAppointment, chiefComplaint, icd10Code, icd10Name, vitalErrors, prescriptionRowErrors, followUpDate, minFollowUpDate]);

  const followUpBlocker = !followUpDate
    ? 'Chọn ngày tái khám trước.'
    : followUpDate < minFollowUpDate
    ? 'Ngày tái khám không được ở quá khứ.'
    : !followUpTime
    ? 'Chọn giờ tái khám.'
    : !clinicRoom.trim()
    ? 'Nhập phòng khám để xếp lịch tái khám.'
    : null;

  // Submit complete clinical encounter
  const handleSubmitEncounter = async (e?: React.FormEvent, skipAllergyCheck = false) => {
    if (e) e.preventDefault();
    if (!activeEncounterAppointment || submittingEncounter) return;
    setSubmitAttempted(true);
    if (signBlockers.length > 0) return;

    // DOC-04: Check if any prescription item has allergy conflicts
    if (!skipAllergyCheck) {
      const conflicts: string[] = [];
      prescriptionItems.forEach((item) => {
        const conflict = checkDrugAllergyConflict(item.drugName, patientPassport?.allergies) ||
                         checkDrugAllergyConflict(item.activeIngredient, patientPassport?.allergies);
        if (conflict) {
          conflicts.push(`${item.drugName || 'Thuốc'} (Cảnh báo dị ứng: "${conflict}")`);
        }
      });

      if (conflicts.length > 0) {
        setAllergyConflictModal({
          open: true,
          conflicts
        });
        return;
      }
    }

    try {
      setSubmittingEncounter(true);
      setActionError(null);

      // Only what the clinician actually measured is stored; empty fields are omitted
      const vitalSigns = buildVitalSignsPayload(vitalInputs);
      const prescriptions = prescriptionItems.map((item) => ({
        ...item,
        drugName: item.drugName.trim(),
        activeIngredient: item.activeIngredient.trim(),
        dosage: item.dosage.trim(),
        quantity: Number(item.quantity),
        days: Number(item.days) || 0
      }));

      await api.post(`/appointments/${activeEncounterAppointment.id}/complete-clinical`, {
        chiefComplaint: chiefComplaint.trim(),
        vitalSignsJson: vitalSigns ? JSON.stringify(vitalSigns) : null,
        icd10Code: icd10Code.trim() || null,
        icd10Name: icd10Name.trim() || null,
        prescriptionJson: prescriptions.length > 0 ? JSON.stringify(prescriptions) : null,
        treatmentPlan: treatmentPlan.trim() || null,
        consultationNotes: consultationNotes.trim() || null,
        followUpDate: followUpDate || null,
        clinicRoom: clinicRoom.trim() || null
      });

      // DOC-06: Remove EMR draft on successful submission
      try {
        localStorage.removeItem(`emr_draft_${activeEncounterAppointment.id}`);
      } catch {
        // ignore
      }

      setAllergyConflictModal({ open: false, conflicts: [] });
      setActiveEncounterAppointment(null);
      toast.success(`Đã ký duyệt và hoàn tất ca khám cho bệnh nhân ${activeEncounterAppointment.patientName}.`);
      fetchData();
    } catch (err: unknown) {
      setActionError(getApiErrorMessage(err, 'Không thể hoàn tất ca khám.'));
      setAllergyConflictModal({ open: false, conflicts: [] });
    } finally {
      setSubmittingEncounter(false);
    }
  };

  // Cancel appointment (reason required, validated in ConfirmDialog)
  const confirmCancelAppointment = async (reason: string) => {
    if (!cancelTarget) return;
    try {
      await api.patch(`/appointments/${cancelTarget.id}/status`, {
        status: 'CANCELLED',
        notes: reason
      });
      toast.success(`Đã hủy ca khám ${cancelTarget.appointmentCode}.`);
      if (activeEncounterAppointment?.id === cancelTarget.id) setActiveEncounterAppointment(null);
      setCancelTarget(null);
      fetchData(true);
    } catch (err: unknown) {
      toast.error(getApiErrorMessage(err, 'Không thể hủy ca khám.'));
    }
  };

  // Mark patient as No-Show (backend allows it only from SCHEDULED / CHECKED_IN)
  const confirmMarkNoShow = async (note: string) => {
    if (!noShowTarget) return;
    try {
      await api.patch(`/appointments/${noShowTarget.id}/status`, {
        status: 'NO_SHOW',
        notes: note
      });
      toast.success(`Đã ghi nhận bệnh nhân ${noShowTarget.patientName} vắng mặt.`);
      setNoShowTarget(null);
      fetchData(true);
    } catch (err: unknown) {
      toast.error(getApiErrorMessage(err, 'Không thể cập nhật trạng thái vắng mặt.'));
    }
  };

  // Schedule Modal Constants & Helpers
  const DAYS_OF_WEEK = useMemo(() => [
    { key: 'MONDAY', label: 'Thứ Hai', short: 'T2' },
    { key: 'TUESDAY', label: 'Thứ Ba', short: 'T3' },
    { key: 'WEDNESDAY', label: 'Thứ Tư', short: 'T4' },
    { key: 'THURSDAY', label: 'Thứ Năm', short: 'T5' },
    { key: 'FRIDAY', label: 'Thứ Sáu', short: 'T6' },
    { key: 'SATURDAY', label: 'Thứ Bảy', short: 'T7' },
    { key: 'SUNDAY', label: 'Chủ Nhật', short: 'CN' },
  ], []);

  const STANDARD_SLOT_TIMES = useMemo(() => [
    // Ca Sáng
    { startTime: '08:00:00', endTime: '08:30:00' },
    { startTime: '08:30:00', endTime: '09:00:00' },
    { startTime: '09:00:00', endTime: '09:30:00' },
    { startTime: '09:30:00', endTime: '10:00:00' },
    { startTime: '10:00:00', endTime: '10:30:00' },
    { startTime: '10:30:00', endTime: '11:00:00' },
    { startTime: '11:00:00', endTime: '11:30:00' },
    // Ca Chiều
    { startTime: '13:30:00', endTime: '14:00:00' },
    { startTime: '14:00:00', endTime: '14:30:00' },
    { startTime: '14:30:00', endTime: '15:00:00' },
    { startTime: '15:00:00', endTime: '15:30:00' },
    { startTime: '15:30:00', endTime: '16:00:00' },
    { startTime: '16:00:00', endTime: '16:30:00' },
    { startTime: '16:30:00', endTime: '17:00:00' },
  ], []);

  const formatTimeClean = (t: string) => {
    if (!t) return '';
    return t.split(':').slice(0, 2).join(':');
  };

  const normalizeSchedules = (rawSlots: DoctorScheduleSlot[]): DoctorScheduleSlot[] => {
    const result: DoctorScheduleSlot[] = [];
    DAYS_OF_WEEK.forEach((day) => {
      STANDARD_SLOT_TIMES.forEach((timeDef) => {
        const existing = rawSlots.find(
          (s) =>
            s.dayOfWeek === day.key &&
            formatTimeClean(s.startTime) === formatTimeClean(timeDef.startTime)
        );
        if (existing) {
          result.push({
            ...existing,
            dayOfWeek: day.key,
            dayOfWeekLabel: day.label,
            slotDurationMinutes: existing.slotDurationMinutes || 30,
            active: Boolean(existing.active),
          });
        } else {
          result.push({
            id: `${day.key}-${timeDef.startTime}`,
            dayOfWeek: day.key,
            dayOfWeekLabel: day.label,
            startTime: timeDef.startTime,
            endTime: timeDef.endTime,
            slotDurationMinutes: 30,
            active: false,
          });
        }
      });
    });
    return result;
  };

  // Doctor Schedule Management Modal
  const openScheduleModal = async () => {
    setScheduleModalOpen(true);
    setLoadingSchedule(true);
    try {
      const res = await api.get('/doctors/me/schedules');
      if (res.data?.data) {
        setSchedules(normalizeSchedules(res.data.data));
      } else {
        setSchedules(normalizeSchedules([]));
      }
    } catch (err) {
      devLog.error('Failed to load doctor schedules:', err);
      toast.error('Không tải được lịch làm việc hiện tại. Bạn đang xem bảng trống.');
      setSchedules(normalizeSchedules([]));
    } finally {
      setLoadingSchedule(false);
    }
  };

  const handleSaveSchedules = async () => {
    try {
      setSavingSchedule(true);
      const res = await api.put('/doctors/me/schedules', {
        slots: schedules.map((s) => ({
          dayOfWeek: s.dayOfWeek,
          startTime: s.startTime,
          endTime: s.endTime,
          slotDurationMinutes: s.slotDurationMinutes || 30,
          active: s.active,
        })),
      });
      if (res.data?.data) {
        setSchedules(normalizeSchedules(res.data.data));
      }
      setScheduleModalOpen(false);
      toast.success('Đã lưu lịch làm việc và khung giờ tiếp đón.');
    } catch (err) {
      toast.error(getApiErrorMessage(err, 'Không thể lưu lịch làm việc. Vui lòng thử lại.'));
    } finally {
      setSavingSchedule(false);
    }
  };

  const toggleSlotByKey = (dayOfWeek: string, startTime: string) => {
    setSchedules((prev) =>
      prev.map((slot) =>
        slot.dayOfWeek === dayOfWeek && formatTimeClean(slot.startTime) === formatTimeClean(startTime)
          ? { ...slot, active: !slot.active }
          : slot
      )
    );
  };

  const toggleDayAll = (dayOfWeek: string, active: boolean) => {
    setSchedules((prev) =>
      prev.map((slot) => (slot.dayOfWeek === dayOfWeek ? { ...slot, active } : slot))
    );
  };

  const toggleShiftAll = (dayOfWeek: string, isMorning: boolean, active: boolean) => {
    setSchedules((prev) =>
      prev.map((slot) => {
        if (slot.dayOfWeek === dayOfWeek) {
          const hour = parseInt(slot.startTime.split(':')[0], 10);
          if ((hour < 12) === isMorning) {
            return { ...slot, active };
          }
        }
        return slot;
      })
    );
  };

  const copyDayToWeekdays = (sourceDay: string) => {
    const dayLabel = DAYS_OF_WEEK.find((d) => d.key === sourceDay)?.label || sourceDay;
    setSchedules((prev) => {
      const sourceSlots = prev.filter((s) => s.dayOfWeek === sourceDay);
      const weekdays = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY'];
      return prev.map((slot) => {
        if (weekdays.includes(slot.dayOfWeek)) {
          const matching = sourceSlots.find(
            (s) => formatTimeClean(s.startTime) === formatTimeClean(slot.startTime)
          );
          if (matching) {
            return { ...slot, active: matching.active };
          }
        }
        return slot;
      });
    });
    toast.success(`Đã sao chép cấu hình lịch từ ${dayLabel} sang Thứ 2 - Thứ 6!`);
  };

  const applyStandardHours = () => {
    setSchedules((prev) =>
      prev.map((slot) => {
        const isWeekday = ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY'].includes(
          slot.dayOfWeek
        );
        return { ...slot, active: isWeekday };
      })
    );
    toast.success('Đã áp dụng khung giờ hành chính (Thứ 2 - Thứ 6)!');
  };

  const toggleAllWeek = (active: boolean) => {
    setSchedules((prev) => prev.map((s) => ({ ...s, active })));
    toast.success(active ? 'Đã kích hoạt toàn bộ khung giờ trong tuần!' : 'Đã tắt toàn bộ khung giờ trong tuần!');
  };

  const scheduleStats = useMemo(() => {
    const totalSlots = schedules.length;
    const activeSlots = schedules.filter((s) => s.active).length;
    const activeDaysCount = new Set(schedules.filter((s) => s.active).map((s) => s.dayOfWeek)).size;
    return { totalSlots, activeSlots, activeDaysCount };
  }, [schedules]);

  const selectedDayInfo = useMemo(() => {
    return DAYS_OF_WEEK.find((d) => d.key === selectedScheduleDay);
  }, [DAYS_OF_WEEK, selectedScheduleDay]);

  const selectedDaySlots = useMemo(() => {
    return schedules.filter((s) => s.dayOfWeek === selectedScheduleDay);
  }, [schedules, selectedScheduleDay]);

  const morningSlots = useMemo(() => {
    return selectedDaySlots
      .filter((s) => parseInt(s.startTime.split(':')[0], 10) < 12)
      .sort((a, b) => a.startTime.localeCompare(b.startTime));
  }, [selectedDaySlots]);

  const afternoonSlots = useMemo(() => {
    return selectedDaySlots
      .filter((s) => parseInt(s.startTime.split(':')[0], 10) >= 12)
      .sort((a, b) => a.startTime.localeCompare(b.startTime));
  }, [selectedDaySlots]);

  const getDaySummary = (dayKey: string) => {
    const daySlots = schedules.filter((s) => s.dayOfWeek === dayKey);
    const total = daySlots.length;
    const active = daySlots.filter((s) => s.active).length;
    let status: 'FULL' | 'PARTIAL' | 'OFF' = 'OFF';
    if (total > 0 && active === total) status = 'FULL';
    else if (active > 0) status = 'PARTIAL';
    return { total, active, status };
  };

  const parsePrescriptions = (jsonStr?: string): PrescriptionItem[] => {
    if (!jsonStr) return [];
    try {
      return JSON.parse(jsonStr);
    } catch {
      return [];
    }
  };

  // Active In-Progress Appointments (Prominent top callout)
  const inProgressAppointments = useMemo(() => {
    return appointments.filter((a) => a.status === 'IN_PROGRESS');
  }, [appointments]);

  // Tokenized Search & Filtered Lists
  const filteredAppointments = useMemo(() => {
    const todayStr = todayLocal();
    const tokens = debouncedSearch.trim().toLowerCase().split(/\s+/).filter(Boolean);

    return appointments.filter((app) => {
      // Date Filter
      if (dateFilter === 'TODAY') {
        const appDate = datePart(app.scheduledStart);
        if (appDate !== todayStr) return false;
      }

      // Status Filter
      if (statusFilter === 'WAITING' && app.status !== 'SCHEDULED' && app.status !== 'CHECKED_IN') return false;
      if (statusFilter === 'IN_PROGRESS' && app.status !== 'IN_PROGRESS') return false;
      if (statusFilter === 'COMPLETED' && app.status !== 'COMPLETED') return false;
      if (statusFilter === 'CANCELLED_NO_SHOW' && app.status !== 'CANCELLED' && app.status !== 'NO_SHOW') return false;

      // Tokenized Matching
      if (tokens.length === 0) return true;
      const searchable = `${app.appointmentCode || ''} ${app.patientName || ''} ${app.patientEmail || ''} ${app.patientPhone || ''} ${app.clinicRoom || ''} ${app.icd10Code || ''} ${app.icd10Name || ''} ${app.consultationNotes || ''} ${app.chiefComplaint || ''}`.toLowerCase();
      return tokens.every((token) => searchable.includes(token));
    });
  }, [appointments, debouncedSearch, statusFilter, dateFilter]);

  // Categorize for 2-column layout
  const scheduledAppointments = useMemo(() => {
    return filteredAppointments.filter((a) => a.status === 'SCHEDULED' || a.status === 'CHECKED_IN' || a.status === 'IN_PROGRESS');
  }, [filteredAppointments]);

  const pastAppointments = useMemo(() => {
    return filteredAppointments.filter((a) => a.status === 'COMPLETED' || a.status === 'CANCELLED' || a.status === 'NO_SHOW');
  }, [filteredAppointments]);

  // Format Date to YYYY-MM-DD
  const formatYmd = (d: Date) => {
    const year = d.getFullYear();
    const month = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${year}-${month}-${day}`;
  };

  const formatDateRange = (start: Date, end: Date) => {
    return `${start.getDate()}/${start.getMonth() + 1} - ${end.getDate()}/${end.getMonth() + 1}/${end.getFullYear()}`;
  };

  // Calendar 7 days of current week
  const weekDays = useMemo(() => {
    return Array.from({ length: 7 }, (_, i) => {
      const d = new Date(calendarWeekStart);
      d.setDate(calendarWeekStart.getDate() + i);
      return d;
    });
  }, [calendarWeekStart]);

  const calendarHours = useMemo(() => [7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17], []);

  const renderStatusBadge = (status: DoctorAppointment['status']) => {
    switch (status) {
      case 'SCHEDULED':
        return (
          <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-blue-50 text-blue-700 border border-blue-200">
            Chờ Khám
          </span>
        );
      case 'CHECKED_IN':
        return (
          <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-purple-100 text-purple-800 border border-purple-300 flex items-center gap-1">
            <span className="w-1.5 h-1.5 rounded-full bg-purple-600 animate-pulse"></span>
            Đã Check-in
          </span>
        );
      case 'IN_PROGRESS':
        return (
          <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-amber-100 text-amber-800 border border-amber-300 animate-pulse">
            Đang Khám
          </span>
        );
      case 'COMPLETED':
        return (
          <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
            Đã Khám
          </span>
        );
      case 'CANCELLED':
        return (
          <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-rose-50 text-rose-700 border border-rose-200">
            Đã Hủy
          </span>
        );
      case 'NO_SHOW':
        return (
          <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-slate-100 text-slate-700 border border-slate-200">
            Vắng Mặt
          </span>
        );
      default:
        return null;
    }
  };

  const paginatedScheduled = useMemo(() => {
    const start = (scheduledPage - 1) * scheduledPageSize;
    return scheduledAppointments.slice(start, start + scheduledPageSize);
  }, [scheduledAppointments, scheduledPage, scheduledPageSize]);

  const paginatedPast = useMemo(() => {
    const start = (pastPage - 1) * pastPageSize;
    return pastAppointments.slice(start, start + pastPageSize);
  }, [pastAppointments, pastPage, pastPageSize]);

  return (
    <div className="space-y-6 max-w-7xl mx-auto pb-12">
      {/* Header Banner — Light Clinical Workstation Atelier */}
      <div className="bg-white text-slate-900 p-6 sm:p-7 rounded-3xl border border-slate-200/90 shadow-[0_10px_35px_rgba(0,0,0,0.03)] flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="font-mono text-[11px] uppercase font-bold text-teal-800 tracking-widest flex items-center gap-2">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-teal-50 border border-teal-200 font-bold">
              DR-01 // Bàn Khám Bệnh Điện Tử &amp; Giám Sát Ca Lâm Sàng (HIS / EMR)
            </span>
            <span className="inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
              Live Realtime
            </span>
          </div>
          <h2 className="font-display text-2xl sm:text-3xl font-bold mt-2 tracking-tight text-slate-900">
            Chào Bác sĩ, <span className="font-bold text-teal-600">{user?.fullName || 'Đồng nghiệp'}</span>!
          </h2>
          <p className="text-slate-600 text-sm mt-1">
            Quản lý hàng đợi tiếp đón, chẩn đoán ICD-10, kê đơn thuốc điện tử và đồng bộ lịch trực khám bệnh viện.
          </p>
        </div>

        <div className="flex flex-wrap xl:flex-nowrap items-center gap-2.5 shrink-0">
          {/* Realtime Live Pulse Badge */}
          <div className="flex items-center gap-1.5 text-xs text-slate-700 bg-[#FCFBF8] px-3 py-2 rounded-xl border border-slate-200/90 shadow-2xs whitespace-nowrap">
            <span className="w-2 h-2 rounded-full bg-emerald-500 animate-ping shrink-0" />
            <span className="tabular-nums">Đồng bộ: {lastUpdated.toLocaleTimeString('vi-VN')}</span>
          </div>

          <button
            onClick={() => fetchData(true)}
            disabled={refreshing}
            className="inline-flex items-center gap-1.5 px-3 py-2 bg-[#FCFBF8] hover:bg-slate-100 text-slate-700 text-xs font-bold rounded-xl border border-slate-200/90 transition shadow-2xs cursor-pointer disabled:opacity-50 whitespace-nowrap"
            title="Làm mới dữ liệu tức thì"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${refreshing ? 'animate-spin text-teal-600' : ''}`} />
            <span>Làm mới</span>
          </button>

          <button
            onClick={handleCallNextPatient}
            disabled={callingNext}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-teal-600 hover:bg-teal-700 text-white text-xs font-bold rounded-xl shadow-md shadow-teal-600/20 transition cursor-pointer disabled:opacity-50 whitespace-nowrap"
            title="Tự động tiếp nhận và gọi ca chờ sớm nhất hôm nay vào bàn khám"
          >
            <UserCheck className={`w-3.5 h-3.5 ${callingNext ? 'animate-bounce' : ''}`} />
            <span>{callingNext ? 'Đang gọi...' : 'Gọi Số Tiếp Theo'}</span>
          </button>

          <button
            onClick={openScheduleModal}
            className="inline-flex items-center gap-1.5 px-3 py-2 bg-[#FCFBF8] hover:bg-teal-50 text-teal-800 hover:text-teal-900 text-xs font-bold rounded-xl border border-teal-200/80 transition cursor-pointer shadow-2xs whitespace-nowrap"
          >
            <Settings className="w-3.5 h-3.5 text-teal-600" />
            <span>Cấu Hình Lịch Trực</span>
          </button>
        </div>
      </div>

      {actionError && (
        <div className="p-4 bg-rose-50 border border-rose-200 rounded-2xl text-rose-700 text-sm flex items-center gap-2">
          <AlertCircle className="w-5 h-5 flex-shrink-0" />
          <span>{actionError}</span>
        </div>
      )}

      {/* 4 REAL-TIME KPI STATS CARDS */}
      <div className="grid grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="bg-white p-5 rounded-2xl border border-slate-200 shadow-xs hover:border-teal-300 transition flex flex-col justify-between">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold text-slate-500 uppercase">Hàng Đợi Chờ Khám</span>
            <div className="p-2 rounded-xl bg-amber-50 text-amber-600 border border-amber-200 shrink-0">
              <Clock className="w-4 h-4" />
            </div>
          </div>
          <div className="mt-3">
            <div className="flex items-baseline gap-2">
              <span className="text-3xl font-black text-slate-900 tabular-nums">{stats?.todayWaitingCount ?? 0}</span>
              <span className="text-xs text-slate-500">ca hôm nay</span>
            </div>
            <p className="text-[11px] text-amber-700 mt-1 font-medium">Bệnh nhân đang chờ gọi số</p>
          </div>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-slate-200 shadow-xs hover:border-teal-300 transition flex flex-col justify-between">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold text-slate-500 uppercase">Ca Đang Khám Tại Bàn</span>
            <div className="p-2 rounded-xl bg-teal-50 text-teal-600 border border-teal-200 shrink-0">
              <PlayCircle className="w-4 h-4 animate-pulse" />
            </div>
          </div>
          <div className="mt-3">
            <div className="flex items-baseline gap-2">
              <span className="text-3xl font-black text-teal-700 tabular-nums">{stats?.todayInProgressCount ?? inProgressAppointments.length}</span>
              <span className="text-xs text-slate-500">trong phòng</span>
            </div>
            <p className="text-[11px] text-teal-700 mt-1 font-medium">Đang thao tác lâm sàng</p>
          </div>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-slate-200 shadow-xs hover:border-teal-300 transition flex flex-col justify-between">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold text-slate-500 uppercase">Đã Khám Xong Hôm Nay</span>
            <div className="p-2 rounded-xl bg-emerald-50 text-emerald-600 border border-emerald-200 shrink-0">
              <CheckCircle2 className="w-4 h-4" />
            </div>
          </div>
          <div className="mt-3">
            <div className="flex items-baseline gap-2">
              <span className="text-3xl font-black text-emerald-700 tabular-nums">{stats?.todayCompletedCount ?? 0}</span>
              <span className="text-xs text-slate-500">ca hoàn tất</span>
            </div>
            <p className="text-[11px] text-slate-500 mt-1">Tổng tích lũy: {stats?.totalCompletedCount ?? 0} ca</p>
          </div>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-slate-200 shadow-xs hover:border-teal-300 transition flex flex-col justify-between">
          <div className="flex items-center justify-between gap-2">
            <span className="text-xs font-bold text-slate-500 uppercase">Doanh Thu Trong Ngày</span>
            <div className="p-2 rounded-xl bg-indigo-50 text-indigo-600 border border-indigo-200 shrink-0">
              <DollarSign className="w-4 h-4" />
            </div>
          </div>
          <div className="mt-3">
            <div className="flex items-baseline gap-1.5 flex-wrap">
              <span className="text-2xl xl:text-3xl font-black text-indigo-700 tabular-nums">
                {Number(stats?.todayRevenue ?? 0).toLocaleString('vi-VN')}
              </span>
              <span className="text-xs font-bold text-slate-500">VNĐ</span>
            </div>
            <p className="text-[11px] text-slate-500 mt-1 truncate">
              {stats?.doctorRating && (stats.reviewCount ?? 0) > 0
                ? `Đánh giá: ⭐ ${stats.doctorRating.toFixed(1)}/5.0 (${stats.reviewCount} nhận xét)`
                : 'Chưa có đánh giá từ bệnh nhân'}
            </p>
          </div>
        </div>
      </div>

      {/* PROMINENT ACTIVE IN-PROGRESS CALLOUT (CA ĐANG KHÁM TẠI PHÒNG) */}
      {inProgressAppointments.length > 0 && (
        <div className="p-5 bg-white rounded-3xl shadow-sm border-2 border-indigo-200 space-y-3.5 animate-fadeIn">
          <div className="flex flex-wrap items-center justify-between gap-2 pb-3 border-b border-slate-100">
            <div className="flex items-center gap-2.5">
              <span className="w-2.5 h-2.5 rounded-full bg-emerald-500 animate-ping shrink-0" />
              <h3 className="font-bold text-base text-slate-900 flex items-center gap-2">
                <Stethoscope className="w-5 h-5 text-indigo-600" />
                Ca Khám Đang Diễn Ra Trong Phòng ({inProgressAppointments.length})
              </h3>
            </div>
            <span className="text-xs text-emerald-700 bg-emerald-50 border border-emerald-200 px-2.5 py-1 rounded-full font-semibold">
              Bệnh nhân đang ở trong phòng khám
            </span>
          </div>

          <div className={`grid grid-cols-1 ${inProgressAppointments.length > 1 ? 'md:grid-cols-2' : ''} gap-4`}>
            {inProgressAppointments.map((apt) => (
              <div
                key={apt.id}
                className="bg-slate-50/80 p-4 rounded-2xl border border-slate-200 flex flex-col sm:flex-row sm:items-center justify-between gap-4"
              >
                <div className="min-w-0 flex-1 space-y-1.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="font-mono text-xs font-bold px-2.5 py-0.5 rounded-lg bg-indigo-50 text-indigo-700 border border-indigo-200 whitespace-nowrap">
                      {apt.appointmentCode}
                    </span>
                    {apt.queueNumber && (
                      <span className="font-mono text-xs font-bold px-2 py-0.5 rounded-lg bg-amber-50 text-amber-800 border border-amber-200 whitespace-nowrap">
                        {apt.queueNumber}
                      </span>
                    )}
                    <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-emerald-50 text-emerald-700 border border-emerald-200 whitespace-nowrap">
                      Đang Khám
                    </span>
                    {apt.consultationType === 'ONLINE' ? (
                      <span className="inline-flex items-center gap-1 text-xs px-2.5 py-0.5 rounded-full font-bold bg-indigo-100 text-indigo-700 border border-indigo-200 whitespace-nowrap">
                        <Video className="w-3 h-3" /> Online
                      </span>
                    ) : (
                      <span className="inline-flex items-center gap-1 text-xs px-2.5 py-0.5 rounded-full font-bold bg-slate-200 text-slate-700 whitespace-nowrap">
                        <Building2 className="w-3 h-3" /> Trực tiếp
                      </span>
                    )}
                  </div>
                  <div className="flex flex-wrap items-baseline gap-x-3 gap-y-0.5">
                    <h4 className="text-lg font-black text-slate-900">{apt.patientName}</h4>
                    <p className="text-xs text-slate-600">
                      {apt.consultationType === 'ONLINE' ? (
                        <>
                          Phòng Video: <strong className="text-indigo-700 font-mono">{apt.meetingRoomCode || 'Trực tuyến (Telehealth)'}</strong>
                        </>
                      ) : (
                        <>
                          Phòng khám: {apt.clinicRoom ? <strong>{apt.clinicRoom}</strong> : <em className="text-slate-400">Chưa xếp phòng</em>}
                        </>
                      )}
                    </p>
                  </div>
                  {apt.chiefComplaint && (
                    <p className="text-xs text-slate-600 line-clamp-1 italic">
                      "{apt.chiefComplaint}"
                    </p>
                  )}
                  {apt.medicalDocumentId && (
                    <div className="pt-1">
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          handleOpenDocumentModal(apt.medicalDocumentId!, apt.medicalDocumentFileName);
                        }}
                        className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-200 text-xs font-semibold transition cursor-pointer max-w-full"
                      >
                        <FileText className="w-3.5 h-3.5 text-sky-600 shrink-0" />
                        <span className="truncate max-w-[260px]">{apt.medicalDocumentFileName || 'Hồ sơ xét nghiệm'}</span>
                        <span className="text-sky-600 font-bold whitespace-nowrap">• Xem AI & Tệp</span>
                        <Eye className="w-3 h-3 text-sky-600 shrink-0" />
                      </button>
                    </div>
                  )}
                </div>

                <div className="flex flex-wrap sm:flex-col gap-2 w-full sm:w-auto shrink-0">
                  {apt.consultationType === 'ONLINE' && (
                    apt.paymentStatus === 'PAID' ? (
                      <button
                        type="button"
                        onClick={() => setVideoRoomAppointment(apt)}
                        className="flex-1 sm:flex-none inline-flex items-center justify-center gap-1.5 px-4 py-2 text-xs font-bold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl transition cursor-pointer shadow-xs whitespace-nowrap"
                      >
                        <Video className="w-3.5 h-3.5" /> Vào Video Call / Chat
                      </button>
                    ) : (
                      <button
                        type="button"
                        disabled
                        title="Bệnh nhân chưa thanh toán phí khám Online"
                        className="flex-1 sm:flex-none inline-flex items-center justify-center gap-1.5 px-4 py-2 text-xs font-bold text-amber-800 bg-amber-50 border border-amber-200 rounded-xl cursor-not-allowed whitespace-nowrap"
                      >
                        <Video className="w-3.5 h-3.5 text-amber-600" /> Chờ BN thanh toán
                      </button>
                    )
                  )}
                  <button
                    onClick={() => openEncounterModal(apt)}
                    className="flex-1 sm:flex-none inline-flex items-center justify-center gap-1.5 px-4 py-2 text-xs font-bold text-white bg-teal-600 hover:bg-teal-700 rounded-xl transition cursor-pointer shadow-xs whitespace-nowrap"
                  >
                    <FileText className="w-3.5 h-3.5" /> Tiếp Tục Nhập Bệnh Án
                  </button>
                  <button
                    type="button"
                    onClick={() => setCancelTarget(apt)}
                    className="inline-flex items-center justify-center gap-1 px-3 py-1.5 text-xs font-semibold text-rose-600 hover:text-rose-700 hover:bg-rose-50 rounded-xl transition cursor-pointer whitespace-nowrap"
                  >
                    <Ban className="w-3.5 h-3.5" /> Hủy Ca
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* FILTER AND SEARCH CONTROLS */}
      <div className="bg-white p-4 rounded-2xl border border-slate-200 shadow-xs flex flex-col md:flex-row items-center justify-between gap-4">
        {/* Tokenized Search input */}
        <div className="relative w-full md:w-80">
          <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            placeholder="Tìm theo tên, SĐT, mã ca, ICD-10..."
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className="w-full pl-9 pr-8 py-2 text-xs bg-slate-50 border border-slate-200 rounded-xl focus:bg-white focus:outline-none focus:ring-2 focus:ring-teal-500 font-medium"
          />
          {searchTerm && (
            <button
              onClick={() => setSearchTerm('')}
              className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600"
            >
              <X className="w-3.5 h-3.5" />
            </button>
          )}
        </div>

        {/* Filters */}
        <div className="flex flex-wrap items-center gap-2 w-full md:w-auto">
          {/* Date Filter */}
          <div className="flex rounded-xl bg-slate-100 p-1 border border-slate-200 text-xs font-bold">
            <button
              onClick={() => setDateFilter('TODAY')}
              className={`px-3 py-1 rounded-lg transition cursor-pointer ${
                dateFilter === 'TODAY' ? 'bg-white text-teal-700 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Hôm Nay
            </button>
            <button
              onClick={() => setDateFilter('ALL')}
              className={`px-3 py-1 rounded-lg transition cursor-pointer ${
                dateFilter === 'ALL' ? 'bg-white text-teal-700 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              Tất Cả Ngày
            </button>
          </div>

          {/* Status Filter */}
          <select
            value={statusFilter}
            onChange={(e) => setStatusFilter(e.target.value as any)}
            className="px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-xl focus:bg-white focus:outline-none focus:ring-2 focus:ring-teal-500 font-medium cursor-pointer"
          >
            <option value="ALL">Tất cả trạng thái</option>
            <option value="WAITING">Chờ tiếp đón & Đã check-in</option>
            <option value="IN_PROGRESS">Đang khám (IN_PROGRESS)</option>
            <option value="COMPLETED">Đã khám xong (COMPLETED)</option>
            <option value="CANCELLED_NO_SHOW">Đã hủy / Vắng mặt</option>
          </select>

          {/* View Mode Toggle: [📋 Danh sách] | [📅 Lịch tuần] */}
          <div className="flex rounded-xl bg-slate-100 p-1 border border-slate-200 text-xs font-bold">
            <button
              type="button"
              onClick={() => setViewMode('list')}
              className={`px-3 py-1 rounded-lg transition flex items-center gap-1.5 cursor-pointer ${
                viewMode === 'list' ? 'bg-white text-teal-700 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <List className="w-3.5 h-3.5" />
              <span>Danh Sách</span>
            </button>
            <button
              type="button"
              onClick={() => setViewMode('calendar')}
              className={`px-3 py-1 rounded-lg transition flex items-center gap-1.5 cursor-pointer ${
                viewMode === 'calendar' ? 'bg-white text-teal-700 shadow-xs' : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              <Calendar className="w-3.5 h-3.5" />
              <span>Lịch Tuần</span>
            </button>
          </div>

          <span className="text-xs text-slate-500 font-semibold ml-1">
            Tổng: <strong className="text-teal-700">{filteredAppointments.length}</strong> ca
          </span>
        </div>
      </div>

      {viewMode === 'calendar' ? (
        <div className="bg-white p-6 rounded-3xl border border-slate-200 shadow-xs space-y-4 animate-fadeIn">
          {/* Calendar Header with Navigation */}
          <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 pb-4 border-b border-slate-200">
            <div>
              <h3 className="font-bold text-lg text-slate-900 flex items-center gap-2">
                <Calendar className="w-5 h-5 text-teal-600" />
                Lịch Khám Tuần ({formatDateRange(weekDays[0], weekDays[6])})
              </h3>
              <p className="text-xs text-slate-500 mt-0.5">
                Xem toàn bộ lịch hẹn trực quan theo khung giờ và ngày trong tuần. Bấm vào ô lịch để mở bàn khám.
              </p>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={() => setCalendarWeekStart((prev) => new Date(prev.getTime() - 7 * 24 * 60 * 60 * 1000))}
                className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-xl text-xs font-bold transition flex items-center gap-1 cursor-pointer"
              >
                <ChevronLeft className="w-4 h-4" />
                <span>Tuần trước</span>
              </button>
              <button
                type="button"
                onClick={() => setCalendarWeekStart(getMonday(new Date()))}
                className="px-3.5 py-1.5 bg-teal-600 hover:bg-teal-700 text-white rounded-xl text-xs font-bold transition shadow-xs cursor-pointer"
              >
                Hôm nay
              </button>
              <button
                type="button"
                onClick={() => setCalendarWeekStart((prev) => new Date(prev.getTime() + 7 * 24 * 60 * 60 * 1000))}
                className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 rounded-xl text-xs font-bold transition flex items-center gap-1 cursor-pointer"
              >
                <span>Tuần sau</span>
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>

          {/* Status Legend */}
          <div className="flex flex-wrap items-center gap-3 text-xs text-slate-600 pt-1">
            <span className="font-bold text-slate-400 uppercase text-[10px] tracking-wider">Chú thích:</span>
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-lg bg-blue-50 text-blue-800 border border-blue-200 font-semibold text-[11px]">
              <span className="w-2 h-2 rounded-full bg-blue-500"></span> Chờ khám
            </span>
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-lg bg-purple-50 text-purple-800 border border-purple-200 font-semibold text-[11px]">
              <span className="w-2 h-2 rounded-full bg-purple-500 animate-pulse"></span> Đã Check-in
            </span>
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-lg bg-amber-50 text-amber-800 border border-amber-200 font-semibold text-[11px]">
              <span className="w-2 h-2 rounded-full bg-amber-500"></span> Đang khám
            </span>
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-lg bg-emerald-50 text-emerald-800 border border-emerald-200 font-semibold text-[11px]">
              <span className="w-2 h-2 rounded-full bg-emerald-500"></span> Đã khám
            </span>
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-lg bg-slate-100 text-slate-500 border border-slate-200 font-semibold text-[11px] line-through">
              <span className="w-2 h-2 rounded-full bg-slate-400"></span> Đã hủy / Vắng mặt
            </span>
          </div>

          {/* Weekly Grid */}
          <div className="overflow-x-auto border border-slate-200 rounded-2xl">
            <table className="w-full border-collapse min-w-[900px] text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-slate-200">
                  <th className="p-3 w-20 text-center font-bold text-slate-500 border-r border-slate-200 bg-slate-100">
                    Giờ
                  </th>
                  {weekDays.map((day, idx) => {
                    const isToday = formatYmd(day) === formatYmd(new Date());
                    const dayName = ['Thứ Hai', 'Thứ Ba', 'Thứ Tư', 'Thứ Năm', 'Thứ Sáu', 'Thứ Bảy', 'Chủ Nhật'][idx];
                    return (
                      <th
                        key={idx}
                        className={`p-3 text-center border-r border-slate-200 last:border-r-0 transition ${
                          isToday ? 'bg-teal-600 text-white font-black shadow-xs' : 'text-slate-700 font-bold'
                        }`}
                      >
                        <div className="text-xs uppercase">{dayName}</div>
                        <div className={`text-sm mt-0.5 ${isToday ? 'text-teal-100 font-black' : 'text-slate-500'}`}>
                          {day.getDate()}/{day.getMonth() + 1}
                        </div>
                      </th>
                    );
                  })}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-200">
                {calendarHours.map((hour) => {
                  const hourLabel = `${String(hour).padStart(2, '0')}:00`;
                  return (
                    <tr key={hour} className="hover:bg-slate-50/50 transition">
                      <td className="p-2 text-center font-mono font-bold text-slate-500 bg-slate-50 border-r border-slate-200 align-top">
                        {hourLabel}
                      </td>
                      {weekDays.map((day, dIdx) => {
                        const dayStr = formatYmd(day);
                        const isToday = dayStr === formatYmd(new Date());
                        const cellAppointments = filteredAppointments.filter((a) => {
                          if (!a.scheduledStart) return false;
                          const aDate = new Date(a.scheduledStart);
                          return formatYmd(aDate) === dayStr && aDate.getHours() === hour;
                        });

                        return (
                          <td
                            key={dIdx}
                            className={`p-1.5 border-r border-slate-200 last:border-r-0 align-top h-20 transition ${
                              isToday ? 'bg-teal-50/20' : ''
                            }`}
                          >
                            <div className="space-y-1.5 h-full">
                              {cellAppointments.map((apt) => {
                                const isCheckedIn = apt.status === 'CHECKED_IN';
                                const isInProgress = apt.status === 'IN_PROGRESS';
                                const isCompleted = apt.status === 'COMPLETED';
                                const isCancelled = apt.status === 'CANCELLED' || apt.status === 'NO_SHOW';

                                const cardBg = isCheckedIn
                                  ? 'bg-purple-100 border-purple-300 text-purple-900 hover:bg-purple-200'
                                  : isInProgress
                                  ? 'bg-amber-100 border-amber-300 text-amber-900 hover:bg-amber-200 animate-pulse'
                                  : isCompleted
                                  ? 'bg-emerald-100 border-emerald-300 text-emerald-900 hover:bg-emerald-200'
                                  : isCancelled
                                  ? 'bg-slate-100 border-slate-200 text-slate-400 line-through'
                                  : 'bg-blue-100 border-blue-300 text-blue-900 hover:bg-blue-200';

                                return (
                                  <button
                                    key={apt.id}
                                    type="button"
                                    onClick={() => openEncounterModal(apt)}
                                    className={`w-full text-left p-2 rounded-xl border text-[11px] shadow-2xs transition cursor-pointer flex flex-col gap-0.5 ${cardBg}`}
                                  >
                                    <div className="flex items-center justify-between font-bold">
                                      <span className="font-mono text-[10px]">
                                        {new Date(apt.scheduledStart).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' })}
                                      </span>
                                      {apt.queueNumber && (
                                        <span className="text-[9px] px-1 bg-white/60 rounded font-black">
                                          {apt.queueNumber}
                                        </span>
                                      )}
                                    </div>
                                    <div className="font-bold truncate text-xs">{apt.patientName}</div>
                                    <div className="text-[10px] opacity-80 flex items-center justify-between">
                                      <span>
                                        {apt.consultationType === 'ONLINE'
                                          ? 'Video Online'
                                          : apt.clinicRoom || 'Chưa xếp phòng'}
                                      </span>
                                      <span className="font-semibold text-[9px]">
                                        {apt.status === 'CHECKED_IN'
                                          ? 'Đã đến'
                                          : apt.status === 'IN_PROGRESS'
                                          ? 'Đang khám'
                                          : apt.status === 'COMPLETED'
                                          ? 'Xong'
                                          : apt.status === 'CANCELLED'
                                          ? 'Hủy'
                                          : 'Chờ'}
                                      </span>
                                    </div>
                                  </button>
                                );
                              })}
                            </div>
                          </td>
                        );
                      })}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      ) : (
        /* MAIN WORKSTATION GRID */
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Left Column: Scheduled Appointments (2 cols) */}
          <div className="lg:col-span-2 space-y-6">
            <div className="bg-white p-6 rounded-3xl border border-slate-200 shadow-xs">
              <div className="flex items-center justify-between mb-4">
                <h3 className="font-bold text-lg text-slate-900 flex items-center gap-2">
                  <Calendar className="w-5 h-5 text-teal-600" />
                  Hàng Đợi Ca Khám Tiếp Nhận ({scheduledAppointments.length})
                </h3>
                <span className="text-xs text-slate-500">
                  Sắp xếp theo giờ hẹn
                </span>
              </div>

            {loading ? (
              <div className="py-12 text-center text-slate-400 text-sm">Đang đồng bộ dữ liệu ca khám...</div>
            ) : scheduledAppointments.length === 0 ? (
              <div className="py-12 text-center text-slate-400 text-sm border border-dashed border-slate-200 rounded-2xl space-y-1">
                <p className="font-semibold text-slate-600">Không có ca khám nào phù hợp bộ lọc.</p>
                <p className="text-xs text-slate-400">Hàng đợi khám sẽ tự động cập nhật ngầm khi có bệnh nhân mới đặt lịch.</p>
              </div>
            ) : (
              <div className="space-y-4">
                {paginatedScheduled.map((apt) => (
                  <div
                    key={apt.id}
                    className={`p-5 rounded-2xl border transition shadow-xs flex flex-col sm:flex-row sm:items-start justify-between gap-4 ${
                      apt.status === 'IN_PROGRESS'
                        ? 'border-teal-500 bg-teal-50/40 ring-1 ring-teal-500'
                        : 'border-slate-200 bg-white hover:border-teal-400'
                    }`}
                  >
                    <div className="space-y-1 min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="font-mono text-xs font-bold text-teal-700 bg-teal-50 px-2.5 py-0.5 rounded-lg border border-teal-200">
                          {apt.appointmentCode}
                        </span>
                        {apt.queueNumber && (
                          <span className="font-mono text-xs font-black text-amber-700 bg-amber-50 px-2 py-0.5 rounded-lg border border-amber-200">
                            STT: {apt.queueNumber}
                          </span>
                        )}
                        {renderStatusBadge(apt.status)}
                        {apt.consultationType === 'ONLINE' ? (
                          <span className="inline-flex items-center gap-1 text-xs px-2.5 py-0.5 rounded-full font-bold bg-indigo-50 text-indigo-700 border border-indigo-200">
                            <Video className="w-3 h-3" /> Khám Online
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1 text-xs px-2.5 py-0.5 rounded-full font-bold bg-slate-100 text-slate-700 border border-slate-200">
                            <Building2 className="w-3 h-3" /> Trực tiếp
                          </span>
                        )}
                      </div>

                      <h4 className="font-bold text-base text-slate-900 pt-1 flex items-center gap-2">
                        <User className="w-4 h-4 text-slate-400 shrink-0" />
                        <span className="truncate">{apt.patientName}</span>
                      </h4>

                      <div className="flex flex-wrap items-center gap-3 text-xs text-slate-500">
                        <span className="flex items-center gap-1 font-medium">
                          <Clock className="w-3.5 h-3.5 text-slate-400" />
                          {new Date(apt.scheduledStart).toLocaleString('vi-VN', {
                            hour: '2-digit',
                            minute: '2-digit',
                            day: 'numeric',
                            month: 'numeric',
                            year: 'numeric'
                          })}
                        </span>
                        {apt.patientPhone && (
                          <span className="flex items-center gap-1">
                            <Phone className="w-3.5 h-3.5 text-slate-400" />
                            {apt.patientPhone}
                          </span>
                        )}
                        {apt.consultationType === 'ONLINE' ? (
                          <span className="font-semibold text-indigo-700">
                            Phòng Video: {apt.meetingRoomCode || 'Trực tuyến'}
                          </span>
                        ) : apt.clinicRoom ? (
                          <span className="font-medium text-slate-700">
                            Phòng: {apt.clinicRoom}
                          </span>
                        ) : null}
                      </div>

                      {apt.consultationNotes && (
                        <p className="text-xs text-slate-600 bg-slate-50 p-2.5 rounded-xl border border-slate-100 mt-2">
                          <strong className="text-slate-700">Lý do/Triệu chứng:</strong> {apt.consultationNotes}
                        </p>
                      )}

                      {apt.medicalDocumentId && (
                        <div className="pt-2">
                          <button
                            type="button"
                            onClick={(e) => {
                              e.stopPropagation();
                              handleOpenDocumentModal(apt.medicalDocumentId!, apt.medicalDocumentFileName);
                            }}
                            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-sky-50 hover:bg-sky-100 text-sky-800 border border-sky-200 text-xs font-bold transition cursor-pointer shadow-xs"
                          >
                            <FileText className="w-3.5 h-3.5 text-sky-600" />
                            <span>📎 {apt.medicalDocumentFileName || 'Hồ sơ xét nghiệm'}: Xem AI & Tệp</span>
                            <Eye className="w-3 h-3 text-sky-500 ml-0.5" />
                          </button>
                        </div>
                      )}
                    </div>

                    {/* Action buttons */}
                    <div className="flex flex-wrap sm:flex-nowrap sm:flex-col gap-2 sm:flex-shrink-0">
                      {apt.consultationType === 'ONLINE' && (
                        <>
                          {apt.paymentStatus === 'PAID' ? (
                            <button
                              type="button"
                              onClick={() => setVideoRoomAppointment(apt)}
                              className="inline-flex items-center justify-center gap-1.5 px-4 py-2 text-xs font-bold text-white bg-indigo-600 hover:bg-indigo-700 rounded-xl transition shadow-sm cursor-pointer"
                            >
                              <Video className="w-3.5 h-3.5" />
                              <span>Bắt đầu Video Call / Chat Online</span>
                            </button>
                          ) : (
                            <button
                              type="button"
                              disabled
                              title="Lịch khám Online cần bệnh nhân thanh toán trước khi bắt đầu"
                              className="inline-flex items-center justify-center gap-1.5 px-4 py-2 text-xs font-bold text-amber-800 bg-amber-50 border border-amber-200 rounded-xl cursor-not-allowed"
                            >
                              <Video className="w-3.5 h-3.5 text-amber-600" />
                              <span>Chờ bệnh nhân thanh toán</span>
                            </button>
                          )}
                          <button
                            type="button"
                            onClick={() => setChatAppointment(apt)}
                            className="inline-flex items-center justify-center gap-1.5 px-3 py-1.5 text-xs font-bold text-teal-700 bg-teal-50 hover:bg-teal-100 border border-teal-200 rounded-xl transition cursor-pointer"
                          >
                            <MessageSquare className="w-3.5 h-3.5" />
                            <span>Nhắn Tin Bệnh Nhân</span>
                          </button>
                        </>
                      )}
                      {apt.status === 'SCHEDULED' && (
                        <button
                          type="button"
                          onClick={() => handleCheckIn(apt.id)}
                          disabled={checkingInId === apt.id}
                          className="inline-flex items-center justify-center gap-1.5 px-3 py-1.5 text-xs font-bold text-purple-700 bg-purple-50 hover:bg-purple-100 border border-purple-200 rounded-xl transition cursor-pointer disabled:opacity-50"
                        >
                          <UserCheck className="w-3.5 h-3.5" />
                          <span>{checkingInId === apt.id ? 'Đang check-in...' : 'Check-in'}</span>
                        </button>
                      )}
                      <button
                        type="button"
                        onClick={() => handleStartExam(apt)}
                        disabled={startingExamId !== null}
                        aria-busy={startingExamId === apt.id || undefined}
                        className="inline-flex items-center justify-center gap-1.5 px-4 py-2.5 text-xs font-bold text-white bg-teal-600 hover:bg-teal-700 rounded-xl transition shadow-sm cursor-pointer disabled:opacity-50 disabled:cursor-not-allowed"
                      >
                        <Stethoscope className="w-3.5 h-3.5" />
                        {startingExamId === apt.id
                          ? 'Đang mở ca khám...'
                          : apt.status === 'IN_PROGRESS' ? 'Tiếp Tục Khám' : 'Bắt Đầu Khám Bệnh'}
                      </button>

                      {(apt.status === 'SCHEDULED' || apt.status === 'CHECKED_IN') && (
                        <button
                          type="button"
                          onClick={() => setNoShowTarget(apt)}
                          className="inline-flex items-center justify-center gap-1 px-3 py-1.5 text-xs font-semibold text-amber-700 bg-amber-50 hover:bg-amber-100 rounded-xl transition border border-amber-200 cursor-pointer"
                          title="Đánh dấu bệnh nhân vắng mặt khi gọi tên"
                        >
                          <AlertTriangle className="w-3.5 h-3.5 text-amber-600" />
                          Vắng Mặt
                        </button>
                      )}

                      <button
                        type="button"
                        onClick={() => setCancelTarget(apt)}
                        className="inline-flex items-center justify-center gap-1 px-3 py-1.5 text-xs font-semibold text-rose-600 bg-rose-50 hover:bg-rose-100 rounded-xl transition border border-rose-200 cursor-pointer"
                      >
                        <Ban className="w-3.5 h-3.5" /> Hủy Ca
                      </button>
                    </div>
                  </div>
                ))}

                <div className="bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-xs">
                  <Pagination
                    currentPage={scheduledPage}
                    totalItems={scheduledAppointments.length}
                    pageSize={scheduledPageSize}
                    onPageChange={setScheduledPage}
                    onPageSizeChange={setScheduledPageSize}
                    pageSizeOptions={[3, 5, 10]}
                    itemLabel="ca khám chờ"
                  />
                </div>
              </div>
            )}
          </div>
        </div>

        {/* Right Column: Completed and Past Appointments */}
        <div className="space-y-6">
          <div className="bg-white p-6 rounded-3xl border border-slate-200 shadow-xs">
            <h3 className="font-bold text-base text-slate-900 mb-4 flex items-center gap-2">
              <CheckCircle2 className="w-5 h-5 text-indigo-600" />
              Lịch Sử Khám & Hồ Sơ Bệnh Án ({pastAppointments.length})
            </h3>

            {pastAppointments.length === 0 ? (
              <div className="py-8 text-center text-slate-400 text-xs border border-dashed border-slate-200 rounded-2xl">
                Chưa có ca khám nào hoàn thành hoặc bị hủy.
              </div>
            ) : (
              <div className="space-y-3">
                {paginatedPast.map((apt) => (
                  <div
                    key={apt.id}
                    className="p-3.5 rounded-xl border border-slate-100 bg-slate-50 text-xs space-y-1.5 hover:border-slate-200 transition"
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-mono font-bold text-slate-700">{apt.appointmentCode}</span>
                      <span
                        className={`px-2 py-0.5 rounded-full font-bold ${
                          apt.status === 'COMPLETED'
                            ? 'bg-emerald-50 text-emerald-700 border border-emerald-200'
                            : apt.status === 'NO_SHOW'
                            ? 'bg-amber-50 text-amber-700 border border-amber-200'
                            : 'bg-rose-50 text-rose-700 border border-rose-200'
                        }`}
                      >
                        {apt.status === 'COMPLETED'
                          ? 'Đã Khám'
                          : apt.status === 'NO_SHOW'
                          ? 'Vắng Mặt'
                          : 'Đã Hủy'}
                      </span>
                    </div>

                    <div className="font-semibold text-slate-900">{apt.patientName}</div>

                    {apt.icd10Code && (
                      <div className="text-[11px] text-indigo-700 font-medium">
                        ICD-10: <strong>{apt.icd10Code}</strong> - {apt.icd10Name}
                      </div>
                    )}

                    {apt.cancellationReason && (
                      <div className="text-[11px] text-rose-600 font-medium italic">
                        Lý do: {apt.cancellationReason}
                      </div>
                    )}

                    {apt.status === 'COMPLETED' && (
                      <div className="flex flex-wrap items-center gap-3 pt-1">
                        <button
                          onClick={() => setSelectedViewEmr(apt)}
                          className="text-[11px] font-bold text-teal-700 hover:text-teal-800 underline cursor-pointer"
                        >
                          Xem chi tiết hồ sơ bệnh án & đơn thuốc →
                        </button>
                        {apt.consultationType === 'ONLINE' && (
                          <button
                            type="button"
                            onClick={() => setChatAppointment(apt)}
                            className="inline-flex items-center gap-1 text-[11px] font-bold text-indigo-700 hover:text-indigo-800 underline cursor-pointer"
                          >
                            <MessageSquare className="w-3 h-3" /> Nhắn tin theo dõi
                          </button>
                        )}
                      </div>
                    )}
                  </div>
                ))}

                <div className="bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-xs mt-3">
                  <Pagination
                    currentPage={pastPage}
                    totalItems={pastAppointments.length}
                    pageSize={pastPageSize}
                    onPageChange={setPastPage}
                    onPageSizeChange={setPastPageSize}
                    pageSizeOptions={[5, 10, 15]}
                    itemLabel="bệnh án"
                  />
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
      )}

      {/* MODAL: DOCTOR SCHEDULE CONFIGURATION WORKSTATION */}
      {scheduleModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 md:p-6 bg-slate-900/60 backdrop-blur-xs animate-fadeIn">
          <div className="bg-white w-full max-w-5xl rounded-3xl border border-slate-200 shadow-2xl overflow-hidden max-h-[92vh] flex flex-col animate-scaleUp">
            {/* Modal Header */}
            <div className="bg-gradient-to-r from-teal-900 via-slate-900 to-teal-950 text-white p-5 sm:p-6 flex items-center justify-between border-b border-teal-800/40 shrink-0">
              <div className="flex items-center gap-3">
                <div className="w-11 h-11 rounded-2xl bg-teal-500/20 border border-teal-400/30 flex items-center justify-center text-teal-300 shadow-inner">
                  <Calendar className="w-5 h-5" />
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-[10px] uppercase font-black tracking-wider px-2 py-0.5 rounded-full bg-teal-500/20 text-teal-300 border border-teal-400/30">
                      Lịch Trực Lâm Sàng
                    </span>
                    <span className="text-[11px] text-slate-300 font-medium">Khung Giờ Tiếp Đón Bệnh Nhân</span>
                  </div>
                  <h3 className="text-lg sm:text-xl font-black text-white flex items-center gap-2 mt-0.5">
                    Cấu Hình Lịch Làm Việc Tuần
                  </h3>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setScheduleModalOpen(false)}
                className="text-slate-400 hover:text-white p-2 rounded-xl hover:bg-white/10 transition cursor-pointer"
                title="Đóng cửa sổ"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            {/* Modal Body: Scrollable */}
            <div className="flex-1 overflow-y-auto p-5 sm:p-6 space-y-5 bg-slate-50/40">
              {loadingSchedule ? (
                <div className="py-20 text-center text-slate-500 flex flex-col items-center justify-center gap-3">
                  <RefreshCw className="w-8 h-8 animate-spin text-teal-600" />
                  <div className="font-semibold text-sm text-slate-700">Đang tải cấu hình thời gian biểu bác sĩ...</div>
                  <div className="text-xs text-slate-400">Vui lòng đợi trong giây lát</div>
                </div>
              ) : (
                <>
                  {/* Overview KPI & Quick Action Bar */}
                  <div className="grid grid-cols-1 lg:grid-cols-12 gap-3 p-4 bg-white rounded-2xl border border-slate-200 shadow-xs">
                    {/* Left: KPI Counters */}
                    <div className="lg:col-span-5 flex items-center gap-3">
                      <div className="flex-1 bg-teal-50/70 p-3 rounded-xl border border-teal-100">
                        <div className="text-[11px] text-teal-700 font-semibold">Khung giờ mở khám</div>
                        <div className="text-xl font-black text-teal-900 flex items-baseline gap-1 mt-0.5">
                          {scheduleStats.activeSlots}
                          <span className="text-xs font-medium text-teal-600">/ {scheduleStats.totalSlots} slot</span>
                        </div>
                      </div>
                      <div className="flex-1 bg-slate-50 p-3 rounded-xl border border-slate-200">
                        <div className="text-[11px] text-slate-500 font-semibold">Ngày nhận bệnh</div>
                        <div className="text-xl font-black text-slate-800 flex items-baseline gap-1 mt-0.5">
                          {scheduleStats.activeDaysCount}
                          <span className="text-xs font-medium text-slate-500">/ 7 ngày</span>
                        </div>
                      </div>
                    </div>

                    {/* Right: 1-Click Presets */}
                    <div className="lg:col-span-7 flex flex-wrap items-center justify-start lg:justify-end gap-2 pt-2 lg:pt-0 border-t lg:border-t-0 border-slate-100">
                      <span className="text-xs font-bold text-slate-400 uppercase tracking-wider mr-1">Thiết lập mẫu:</span>
                      <button
                        type="button"
                        onClick={applyStandardHours}
                        className="px-3 py-1.5 bg-white hover:bg-teal-50 text-teal-700 text-xs font-bold rounded-xl border border-teal-200 hover:border-teal-300 shadow-2xs transition flex items-center gap-1.5 cursor-pointer"
                        title="Bật toàn bộ ca sáng và chiều từ Thứ 2 đến Thứ 6, nghỉ Thứ 7 và Chủ Nhật"
                      >
                        <Clock className="w-3.5 h-3.5 text-teal-600" />
                        Giờ Hành Chính (T2-T6)
                      </button>
                      <button
                        type="button"
                        onClick={() => toggleAllWeek(true)}
                        className="px-3 py-1.5 bg-white hover:bg-emerald-50 text-emerald-700 text-xs font-bold rounded-xl border border-emerald-200 hover:border-emerald-300 shadow-2xs transition flex items-center gap-1.5 cursor-pointer"
                        title="Kích hoạt nhận bệnh nhân cho tất cả các ngày trong tuần"
                      >
                        <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600" />
                        Bật Cả Tuần
                      </button>
                      <button
                        type="button"
                        onClick={() => toggleAllWeek(false)}
                        className="px-3 py-1.5 bg-white hover:bg-rose-50 text-rose-700 text-xs font-bold rounded-xl border border-rose-200 hover:border-rose-300 shadow-2xs transition flex items-center gap-1.5 cursor-pointer"
                        title="Tắt toàn bộ các khung giờ (Dành cho kỳ nghỉ phép / công tác đột xuất)"
                      >
                        <Ban className="w-3.5 h-3.5 text-rose-500" />
                        Nghỉ Toàn Bộ
                      </button>
                    </div>
                  </div>

                  {/* Level 1: 7-Day Selector Strip */}
                  <div className="space-y-2">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <span className="w-5 h-5 rounded-full bg-teal-100 text-teal-700 font-black text-xs flex items-center justify-center">
                          1
                        </span>
                        <h4 className="text-xs font-black uppercase text-slate-800 tracking-wider">
                          Chọn Ngày Trong Tuần
                        </h4>
                      </div>
                      <span className="text-[11px] text-slate-400">
                        Chọn một ngày để điều chỉnh chi tiết theo từng ca trực và khung giờ
                      </span>
                    </div>

                    <div className="grid grid-cols-2 sm:grid-cols-4 md:grid-cols-7 gap-2">
                      {DAYS_OF_WEEK.map((day) => {
                        const summary = getDaySummary(day.key);
                        const isSelected = selectedScheduleDay === day.key;
                        return (
                          <button
                            key={day.key}
                            type="button"
                            onClick={() => setSelectedScheduleDay(day.key)}
                            className={`p-3 rounded-2xl border text-left transition-all relative cursor-pointer ${
                              isSelected
                                ? 'bg-teal-50/90 border-teal-500 shadow-md ring-2 ring-teal-500/30'
                                : 'bg-white border-slate-200 hover:border-slate-300 hover:bg-slate-50/70'
                            }`}
                          >
                            <div className="flex items-center justify-between mb-1.5">
                              <span className={`text-xs font-black ${isSelected ? 'text-teal-950' : 'text-slate-800'}`}>
                                {day.label}
                              </span>
                              <span
                                className={`text-[10px] font-black px-1.5 py-0.5 rounded-full ${
                                  summary.status === 'FULL'
                                    ? 'bg-emerald-100 text-emerald-700 border border-emerald-200'
                                    : summary.status === 'PARTIAL'
                                    ? 'bg-amber-100 text-amber-700 border border-amber-200'
                                    : 'bg-slate-100 text-slate-500 border border-slate-200'
                                }`}
                              >
                                {summary.status === 'FULL' ? 'Đủ ca' : summary.status === 'PARTIAL' ? '1 phần' : 'Nghỉ'}
                              </span>
                            </div>
                            <div className="text-[11px] text-slate-500 flex items-center justify-between">
                              <span className="text-slate-400">Khung giờ:</span>
                              <span className={`font-mono font-bold ${summary.active > 0 ? 'text-teal-700' : 'text-slate-400'}`}>
                                {summary.active}/{summary.total}
                              </span>
                            </div>
                            {isSelected && (
                              <div className="absolute -bottom-1 left-1/2 -translate-x-1/2 w-8 h-1 bg-teal-600 rounded-full" />
                            )}
                          </button>
                        );
                      })}
                    </div>
                  </div>

                  {/* Level 2: Selected Day Workspace */}
                  <div className="bg-white border border-slate-200 rounded-3xl p-5 sm:p-6 space-y-5 shadow-xs">
                    {/* Day Header & Fast Batch Actions */}
                    <div className="flex flex-wrap items-center justify-between gap-3 pb-4 border-b border-slate-100">
                      <div className="flex items-center gap-3">
                        <div className="w-10 h-10 rounded-2xl bg-teal-600 text-white flex items-center justify-center font-black text-sm shadow-xs">
                          {selectedDayInfo?.short}
                        </div>
                        <div>
                          <div className="flex items-center gap-2">
                            <span className="w-5 h-5 rounded-full bg-teal-100 text-teal-700 font-black text-xs flex items-center justify-center">
                              2
                            </span>
                            <h4 className="font-black text-slate-900 text-base">
                              Khung Giờ Nhận Lịch — {selectedDayInfo?.label}
                            </h4>
                          </div>
                          <p className="text-xs text-slate-500 mt-0.5">
                            Đang mở {selectedDaySlots.filter((s) => s.active).length} / {selectedDaySlots.length} slot tiếp nhận bệnh nhân. Nhấp vào khung giờ bất kỳ để Bật / Tắt.
                          </p>
                        </div>
                      </div>

                      <div className="flex flex-wrap items-center gap-2">
                        <button
                          type="button"
                          onClick={() => toggleDayAll(selectedScheduleDay, true)}
                          className="px-3 py-1.5 bg-white hover:bg-emerald-50 text-emerald-700 text-xs font-bold rounded-xl border border-slate-200 hover:border-emerald-300 shadow-2xs transition flex items-center gap-1.5 cursor-pointer"
                        >
                          <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600" />
                          Mở Cả Ngày
                        </button>
                        <button
                          type="button"
                          onClick={() => toggleDayAll(selectedScheduleDay, false)}
                          className="px-3 py-1.5 bg-white hover:bg-rose-50 text-rose-700 text-xs font-bold rounded-xl border border-slate-200 hover:border-rose-300 shadow-2xs transition flex items-center gap-1.5 cursor-pointer"
                        >
                          <Ban className="w-3.5 h-3.5 text-rose-500" />
                          Tắt Cả Ngày
                        </button>
                        <button
                          type="button"
                          onClick={() => copyDayToWeekdays(selectedScheduleDay)}
                          className="px-3.5 py-1.5 bg-teal-50 hover:bg-teal-100 text-teal-700 text-xs font-bold rounded-xl border border-teal-200 shadow-2xs transition flex items-center gap-1.5 cursor-pointer"
                          title="Sao chép toàn bộ thiết lập ngày này sang tất cả các ngày Thứ 2 đến Thứ 6"
                        >
                          <Copy className="w-3.5 h-3.5 text-teal-600" />
                          Sao Chép Sang T2 - T6
                        </button>
                      </div>
                    </div>

                    {/* Shift 1: Ca Sáng (08:00 - 12:00) */}
                    <div className="rounded-2xl border border-amber-200/80 bg-gradient-to-br from-amber-50/40 via-white to-white p-4 sm:p-5 space-y-3.5">
                      <div className="flex items-center justify-between pb-2.5 border-b border-amber-100">
                        <div className="flex items-center gap-2.5">
                          <div className="w-8 h-8 rounded-xl bg-amber-100 text-amber-700 flex items-center justify-center shadow-2xs">
                            <Sun className="w-4 h-4" />
                          </div>
                          <div>
                            <div className="flex items-center gap-2">
                              <span className="text-xs font-black text-slate-900 uppercase tracking-wide">
                                Ca Sáng (08:00 - 12:00)
                              </span>
                              <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-amber-100 text-amber-800 border border-amber-200">
                                7 khung giờ tiếp đón
                              </span>
                            </div>
                            <span className="text-[11px] text-slate-500">
                              Đang kích hoạt: <strong className="text-amber-700">{morningSlots.filter((s) => s.active).length}</strong> / {morningSlots.length} slot
                            </span>
                          </div>
                        </div>

                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => toggleShiftAll(selectedScheduleDay, true, true)}
                            className="px-2.5 py-1 bg-white hover:bg-teal-50 text-teal-700 text-xs font-bold rounded-lg border border-teal-200 shadow-2xs transition cursor-pointer"
                          >
                            Mở hết ca sáng
                          </button>
                          <button
                            type="button"
                            onClick={() => toggleShiftAll(selectedScheduleDay, true, false)}
                            className="px-2.5 py-1 bg-white hover:bg-slate-100 text-slate-600 text-xs font-bold rounded-lg border border-slate-200 shadow-2xs transition cursor-pointer"
                          >
                            Nghỉ ca sáng
                          </button>
                        </div>
                      </div>

                      {/* Morning Slots Grid */}
                      <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-4 gap-2.5">
                        {morningSlots.map((slot) => {
                          const isActive = slot.active;
                          return (
                            <button
                              key={slot.startTime}
                              type="button"
                              onClick={() => toggleSlotByKey(slot.dayOfWeek, slot.startTime)}
                              className={`p-3 rounded-2xl border text-left transition-all duration-150 flex items-center justify-between cursor-pointer ${
                                isActive
                                  ? 'bg-teal-600 text-white border-teal-600 shadow-sm ring-2 ring-teal-500/30 hover:bg-teal-700'
                                  : 'bg-slate-50 border-slate-200 text-slate-400 hover:border-slate-300 hover:text-slate-700 hover:bg-white'
                              }`}
                            >
                              <div className="space-y-0.5">
                                <div className="flex items-center gap-1.5">
                                  <Clock className={`w-3.5 h-3.5 ${isActive ? 'text-teal-200' : 'text-slate-400'}`} />
                                  <span className="font-mono text-xs font-black">
                                    {formatTimeClean(slot.startTime)} - {formatTimeClean(slot.endTime)}
                                  </span>
                                </div>
                                <div className={`text-[10px] ${isActive ? 'text-teal-100' : 'text-slate-400'}`}>
                                  Thời lượng: {slot.slotDurationMinutes || 30} phút
                                </div>
                              </div>
                              <span
                                className={`text-[10px] font-black uppercase px-2 py-0.5 rounded-full ${
                                  isActive ? 'bg-white/20 text-white border border-white/30' : 'bg-slate-200 text-slate-500'
                                }`}
                              >
                                {isActive ? 'Mở' : 'Tắt'}
                              </span>
                            </button>
                          );
                        })}
                      </div>
                    </div>

                    {/* Shift 2: Ca Chiều (13:30 - 17:00) */}
                    <div className="rounded-2xl border border-indigo-200/80 bg-gradient-to-br from-indigo-50/40 via-white to-white p-4 sm:p-5 space-y-3.5">
                      <div className="flex items-center justify-between pb-2.5 border-b border-indigo-100">
                        <div className="flex items-center gap-2.5">
                          <div className="w-8 h-8 rounded-xl bg-indigo-100 text-indigo-700 flex items-center justify-center shadow-2xs">
                            <Sunset className="w-4 h-4" />
                          </div>
                          <div>
                            <div className="flex items-center gap-2">
                              <span className="text-xs font-black text-slate-900 uppercase tracking-wide">
                                Ca Chiều (13:30 - 17:00)
                              </span>
                              <span className="text-[10px] font-bold px-2 py-0.5 rounded-full bg-indigo-100 text-indigo-800 border border-indigo-200">
                                7 khung giờ tiếp đón
                              </span>
                            </div>
                            <span className="text-[11px] text-slate-500">
                              Đang kích hoạt: <strong className="text-indigo-700">{afternoonSlots.filter((s) => s.active).length}</strong> / {afternoonSlots.length} slot
                            </span>
                          </div>
                        </div>

                        <div className="flex items-center gap-2">
                          <button
                            type="button"
                            onClick={() => toggleShiftAll(selectedScheduleDay, false, true)}
                            className="px-2.5 py-1 bg-white hover:bg-teal-50 text-teal-700 text-xs font-bold rounded-lg border border-teal-200 shadow-2xs transition cursor-pointer"
                          >
                            Mở hết ca chiều
                          </button>
                          <button
                            type="button"
                            onClick={() => toggleShiftAll(selectedScheduleDay, false, false)}
                            className="px-2.5 py-1 bg-white hover:bg-slate-100 text-slate-600 text-xs font-bold rounded-lg border border-slate-200 shadow-2xs transition cursor-pointer"
                          >
                            Nghỉ ca chiều
                          </button>
                        </div>
                      </div>

                      {/* Afternoon Slots Grid */}
                      <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-4 gap-2.5">
                        {afternoonSlots.map((slot) => {
                          const isActive = slot.active;
                          return (
                            <button
                              key={slot.startTime}
                              type="button"
                              onClick={() => toggleSlotByKey(slot.dayOfWeek, slot.startTime)}
                              className={`p-3 rounded-2xl border text-left transition-all duration-150 flex items-center justify-between cursor-pointer ${
                                isActive
                                  ? 'bg-teal-600 text-white border-teal-600 shadow-sm ring-2 ring-teal-500/30 hover:bg-teal-700'
                                  : 'bg-slate-50 border-slate-200 text-slate-400 hover:border-slate-300 hover:text-slate-700 hover:bg-white'
                              }`}
                            >
                              <div className="space-y-0.5">
                                <div className="flex items-center gap-1.5">
                                  <Clock className={`w-3.5 h-3.5 ${isActive ? 'text-teal-200' : 'text-slate-400'}`} />
                                  <span className="font-mono text-xs font-black">
                                    {formatTimeClean(slot.startTime)} - {formatTimeClean(slot.endTime)}
                                  </span>
                                </div>
                                <div className={`text-[10px] ${isActive ? 'text-teal-100' : 'text-slate-400'}`}>
                                  Thời lượng: {slot.slotDurationMinutes || 30} phút
                                </div>
                              </div>
                              <span
                                className={`text-[10px] font-black uppercase px-2 py-0.5 rounded-full ${
                                  isActive ? 'bg-white/20 text-white border border-white/30' : 'bg-slate-200 text-slate-500'
                                }`}
                              >
                                {isActive ? 'Mở' : 'Tắt'}
                              </span>
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  </div>
                </>
              )}
            </div>

            {/* Modal Footer */}
            <div className="p-4 sm:p-5 bg-white border-t border-slate-200 flex flex-wrap items-center justify-between gap-3 shrink-0">
              <div className="flex items-center gap-2 text-xs text-slate-500">
                <Sparkles className="w-4 h-4 text-teal-600 shrink-0" />
                <span>Cấu hình được đồng bộ tức thì với cổng đặt lịch khám trực tuyến của bệnh nhân.</span>
              </div>
              <div className="flex items-center gap-2.5">
                <button
                  type="button"
                  onClick={() => setScheduleModalOpen(false)}
                  className="px-4 py-2.5 border border-slate-200 text-xs font-bold text-slate-600 rounded-xl hover:bg-slate-50 cursor-pointer transition"
                >
                  Đóng
                </button>
                <button
                  type="button"
                  disabled={savingSchedule}
                  onClick={handleSaveSchedules}
                  className="px-6 py-2.5 bg-teal-600 hover:bg-teal-700 text-white text-xs font-bold rounded-xl shadow-md transition flex items-center gap-2 cursor-pointer disabled:opacity-50"
                >
                  {savingSchedule ? (
                    <>
                      <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                      <span>Đang Lưu Lịch Trực...</span>
                    </>
                  ) : (
                    <>
                      <Check className="w-3.5 h-3.5" />
                      <span>Lưu Lịch Trực ({scheduleStats.activeSlots} slot khả dụng)</span>
                    </>
                  )}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* MODAL: CLINICAL ENCOUNTER WORKSTATION (EMR FORM) */}
      {activeEncounterAppointment && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-2 sm:p-4 bg-slate-900/60 backdrop-blur-xs animate-fadeIn">
          <div className="bg-white w-full max-w-7xl rounded-3xl border border-slate-200 shadow-2xl overflow-hidden h-[92vh] flex flex-col animate-scaleUp">
            {/* Split-Screen Header */}
            <div className="bg-slate-900 text-white px-6 py-3.5 flex flex-wrap items-center justify-between gap-3 shrink-0 border-b border-slate-800">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-2xl bg-teal-500/20 text-teal-300 border border-teal-500/30 flex items-center justify-center shadow-2xs">
                  <Stethoscope className="w-5 h-5" />
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-[10px] uppercase font-black text-teal-400 tracking-wider">
                      TRẠM BÁC SĨ ĐA MÀN HÌNH (SPLIT-SCREEN CLINICAL WORKSTATION)
                    </span>
                    {renderStatusBadge(activeEncounterAppointment.status)}
                  </div>
                  <h3 className="text-lg font-black text-white flex items-center gap-2 mt-0.5">
                    Thăm Khám: {activeEncounterAppointment.patientName}
                    <span className="text-xs font-mono font-bold text-slate-400 font-normal">
                      ({activeEncounterAppointment.appointmentCode})
                    </span>
                  </h3>
                </div>
              </div>

              <div className="flex items-center gap-2.5">
                {activeEncounterAppointment.status === 'SCHEDULED' && (
                  <button
                    type="button"
                    onClick={() => handleCheckIn(activeEncounterAppointment.id)}
                    disabled={checkingInId === activeEncounterAppointment.id}
                    className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-purple-600 hover:bg-purple-700 text-white font-bold rounded-xl text-xs transition shadow-sm cursor-pointer disabled:opacity-50"
                  >
                    <UserCheck className="w-4 h-4" />
                    <span>{checkingInId === activeEncounterAppointment.id ? 'Đang Check-in...' : 'Check-in Bệnh Nhân'}</span>
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => setActiveEncounterAppointment(null)}
                  className="text-slate-400 hover:text-white p-2 rounded-xl bg-slate-800 hover:bg-slate-700 cursor-pointer transition"
                  title="Đóng bàn khám"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>
            </div>

            {/* ALLERGY RED-FLAG ALERT BANNER (IF PRESENT) */}
            {patientPassport?.allergies && !patientPassport.allergies.toLowerCase().includes('chưa ghi nhận') && (
              <div className="bg-rose-50 border-b border-rose-300 px-6 py-2.5 flex items-center justify-between gap-3 text-rose-900 shadow-xs shrink-0 animate-pulse">
                <div className="flex items-center gap-2">
                  <ShieldAlert className="w-4 h-4 text-rose-600 flex-shrink-0" />
                  <div>
                    <span className="font-black text-xs uppercase tracking-wider">CẢNH BÁO TIỀN SỬ DỊ ỨNG: </span>
                    <span className="font-bold text-xs text-rose-950">{patientPassport.allergies}</span>
                  </div>
                </div>
                <span className="px-2.5 py-0.5 bg-rose-200 text-rose-800 font-black text-[10px] rounded-lg uppercase tracking-wider">
                  Nguy Cơ Phản Vệ
                </span>
              </div>
            )}

            {/* MEDICAL PASSPORT QUICK BAR */}
            <div className="bg-slate-100/90 border-b border-slate-200 px-6 py-2 flex flex-wrap items-center justify-between gap-3 text-xs shrink-0">
              <div className="flex flex-wrap items-center gap-3 text-slate-700">
                <span>Mã BN: {patientPassport?.patientCode ? <strong className="font-mono text-teal-800">{patientPassport.patientCode}</strong> : <Missing label="Chưa cấp mã" />}</span>
                <span>•</span>
                <span>Giới tính: {patientPassport?.gender === 'MALE' ? <strong>Nam</strong> : patientPassport?.gender === 'FEMALE' ? <strong>Nữ</strong> : patientPassport?.gender === 'OTHER' ? <strong>Khác</strong> : <Missing />}</span>
                {ageFromBirthDate(patientPassport?.dateOfBirth) !== null && (
                  <>
                    <span>•</span>
                    <span>Tuổi: <strong>{ageFromBirthDate(patientPassport?.dateOfBirth)} tuổi</strong></span>
                  </>
                )}
                <span>•</span>
                <span>Nhóm máu: {patientPassport?.bloodGroup ? <strong className="text-rose-700 font-mono font-black">{patientPassport.bloodGroup}</strong> : <Missing label="Chưa xác định" />}</span>
                <span>•</span>
                <span>BHYT: {patientPassport?.healthInsuranceNumber ? <strong className="font-mono text-slate-900">{patientPassport.healthInsuranceNumber}</strong> : <Missing />}</span>
              </div>
              {encounterLoading && (
                <div className="flex items-center gap-1.5 text-xs text-teal-700 font-medium">
                  <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                  <span>Đang tải hồ sơ...</span>
                </div>
              )}
            </div>

            {patientAccessDenied && !encounterLoading && (
              <PatientAccessDeniedNotice className="mx-6 mt-4" />
            )}

            {/* SPLIT-SCREEN 50 / 50 MAIN BODY */}
            <div className="flex-1 grid grid-cols-1 lg:grid-cols-2 divide-y lg:divide-y-0 lg:divide-x divide-slate-200 overflow-hidden min-h-0">
              {/* ===================== CỘT TRÁI (50%): DOCUMENT VIEWER ===================== */}
              <div className="flex flex-col h-full overflow-hidden bg-slate-50/70">
                {/* Document Selector & Action Header */}
                <div className="p-3.5 bg-white border-b border-slate-200 flex flex-wrap items-center justify-between gap-3 shrink-0">
                  <div className="flex items-center gap-2">
                    <FileText className="w-4 h-4 text-sky-600" />
                    <span className="font-bold text-slate-800 text-xs uppercase tracking-wider">
                      Hồ Sơ & Tài Liệu Xét Nghiệm ({patientDocuments.length})
                    </span>
                  </div>

                  {patientDocuments.length > 0 && (
                    <div className="flex items-center gap-2">
                      <select
                        value={selectedDocId || (patientDocuments[0]?.id ?? '')}
                        onChange={(e) => setSelectedDocId(e.target.value)}
                        className="text-xs bg-slate-50 border border-slate-200 rounded-xl px-2.5 py-1.5 font-medium max-w-[210px] truncate focus:outline-none focus:ring-2 focus:ring-sky-500 cursor-pointer"
                      >
                        {patientDocuments.map((doc) => (
                          <option key={doc.id} value={doc.id}>
                            {doc.fileName} ({(doc.fileSizeBytes / 1024).toFixed(0)} KB)
                          </option>
                        ))}
                      </select>

                      {(() => {
                        const activeDoc = patientDocuments.find((d) => d.id === selectedDocId) || patientDocuments[0];
                        if (!activeDoc) return null;
                        return (
                          <div className="flex items-center gap-1">
                            <button
                              type="button"
                              onClick={() => handleOpenOriginalFile(activeDoc.id)}
                              className="p-1.5 text-slate-500 hover:text-sky-700 hover:bg-sky-50 rounded-lg transition cursor-pointer"
                              title="Mở tab mới (liên kết bảo mật)"
                            >
                              <ExternalLink className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => handleDownloadOriginalFile(activeDoc.id)}
                              className="p-1.5 text-slate-500 hover:text-sky-700 hover:bg-sky-50 rounded-lg transition cursor-pointer"
                              title="Tải về"
                            >
                              <Download className="w-4 h-4" />
                            </button>
                          </div>
                        );
                      })()}
                    </div>
                  )}
                </div>

                {/* Document Preview Rendering */}
                <div className="flex-1 p-3 overflow-hidden flex flex-col min-h-0">
                  {(() => {
                    const activeDoc = patientDocuments.find((d) => d.id === selectedDocId) || patientDocuments[0];
                    if (!activeDoc) {
                      return (
                        <div className="h-full flex flex-col items-center justify-center p-8 text-center bg-white rounded-2xl border border-dashed border-slate-200">
                          <div className="w-14 h-14 rounded-2xl bg-sky-50 text-sky-600 flex items-center justify-center mb-3">
                            <FileText className="w-7 h-7" />
                          </div>
                          <h4 className="font-bold text-slate-800 text-sm">Bệnh nhân chưa tải tài liệu nào</h4>
                          <p className="text-xs text-slate-400 max-w-xs mt-1">
                            Chưa có kết quả xét nghiệm, siêu âm hoặc đơn thuốc cũ được đính kèm vào hồ sơ này.
                          </p>
                        </div>
                      );
                    }

                    return (
                      <ClinicalEmbeddedFileViewer
                        doc={activeDoc}
                        onOpenOriginal={handleOpenOriginalFile}
                        onOpenModal={handleOpenDocumentModal}
                      />
                    );
                  })()}
                </div>
              </div>

              {/* ===================== CỘT PHẢI (50%): AI ANALYSIS + ENCOUNTER FORM ===================== */}
              <div className="flex flex-col h-full overflow-hidden bg-white">
                {/* Right Column Sub-tabs Header */}
                <div className="px-5 pt-2.5 border-b border-slate-200 bg-slate-50 flex items-center justify-between text-xs font-bold shrink-0">
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setRightSubTab('AI')}
                      className={`pb-2 px-3 border-b-2 transition flex items-center gap-1.5 cursor-pointer ${
                        rightSubTab === 'AI'
                          ? 'border-purple-600 text-purple-800'
                          : 'border-transparent text-slate-500 hover:text-slate-800'
                      }`}
                    >
                      <Sparkles className="w-4 h-4 text-purple-600" />
                      <span>🤖 Phân Tích AI {patientTriageHistory.length > 0 ? `(${patientTriageHistory.length})` : ''}</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setRightSubTab('EMR')}
                      className={`pb-2 px-3 border-b-2 transition flex items-center gap-1.5 cursor-pointer ${
                        rightSubTab === 'EMR'
                          ? 'border-teal-600 text-teal-800'
                          : 'border-transparent text-slate-500 hover:text-slate-800'
                      }`}
                    >
                      <Stethoscope className="w-4 h-4 text-teal-600" />
                      <span>✍️ Ghi Chú Khám (EMR)</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setRightSubTab('HISTORY')}
                      className={`pb-2 px-3 border-b-2 transition flex items-center gap-1.5 cursor-pointer ${
                        rightSubTab === 'HISTORY'
                          ? 'border-amber-600 text-amber-800'
                          : 'border-transparent text-slate-500 hover:text-slate-800'
                      }`}
                    >
                      <History className="w-4 h-4 text-amber-600" />
                      <span>📜 Bệnh Sử Cũ ({patientPastAppointments.length})</span>
                    </button>
                  </div>

                  <button
                    type="button"
                    onClick={() => handleRefreshAi(activeEncounterAppointment.patientId)}
                    disabled={refreshingAi}
                    className="inline-flex items-center gap-1 text-[11px] text-purple-700 hover:text-purple-900 pb-1.5 font-bold cursor-pointer disabled:opacity-50"
                    title="Cập nhật lại kết quả Triage và tài liệu từ AI"
                  >
                    <RefreshCw className={`w-3.5 h-3.5 ${refreshingAi ? 'animate-spin' : ''}`} />
                    <span>{refreshingAi ? 'Đang tải...' : 'Làm mới AI'}</span>
                  </button>
                </div>

                {/* SUB-TAB 1: AI ANALYSIS */}
                {rightSubTab === 'AI' && (
                  <div className="flex-1 overflow-y-auto p-5 space-y-4 text-xs">
                    {/* Urgency Level Banner */}
                    {(() => {
                      const latestTriage = patientTriageHistory[0];
                      const urgency = latestTriage?.urgencyLevel || activeEncounterAppointment.triageUrgencyLevel || null;

                      if (!urgency) {
                        return (
                          <div className="p-3 bg-slate-50 border border-slate-200 rounded-2xl flex items-center gap-3 text-slate-700">
                            <Activity className="w-5 h-5 text-slate-400 shrink-0" />
                            <div>
                              <div className="font-bold text-xs uppercase tracking-wider">Chưa có đánh giá mức độ nguy cơ</div>
                              <p className="text-[11px] text-slate-500 mt-0.5">
                                Bệnh nhân chưa qua phân luồng AI. Bác sĩ tự đánh giá mức độ khẩn khi khám.
                              </p>
                            </div>
                          </div>
                        );
                      }

                      if (urgency === 'EMERGENCY') {
                        return (
                          <div className="p-4 bg-rose-50 border-2 border-rose-400 rounded-2xl flex items-center gap-3 text-rose-900 shadow-xs animate-pulse">
                            <ShieldAlert className="w-6 h-6 text-rose-600 shrink-0" />
                            <div>
                              <div className="font-black text-sm uppercase tracking-wider flex items-center gap-2">
                                <span>🚨 MỨC ĐỘ NGUY CƠ: KHẨN CẤP (EMERGENCY)</span>
                                <span className="px-2 py-0.5 rounded-full bg-rose-600 text-white text-[10px] font-mono">RED FLAG</span>
                              </div>
                              <p className="text-xs text-rose-800 mt-0.5">
                                Phát hiện dấu hiệu cấp cứu y khoa nghiêm trọng. Cần ưu tiên xử trí và thăm khám lập tức.
                              </p>
                            </div>
                          </div>
                        );
                      }
                      if (urgency === 'URGENT') {
                        return (
                          <div className="p-3.5 bg-amber-50 border border-amber-300 rounded-2xl flex items-center gap-3 text-amber-900">
                            <AlertCircle className="w-5 h-5 text-amber-600 shrink-0" />
                            <div>
                              <div className="font-bold text-xs uppercase tracking-wider">
                                🔴 MỨC ĐỘ NGUY CƠ: CAO (URGENT)
                              </div>
                              <p className="text-[11px] text-amber-800 mt-0.5">
                                Triệu chứng tiến triển cần ưu tiên khám sớm trong ca trực.
                              </p>
                            </div>
                          </div>
                        );
                      }
                      if (urgency === 'ROUTINE') {
                        return (
                          <div className="p-3 bg-blue-50 border border-blue-200 rounded-2xl flex items-center gap-3 text-blue-900">
                            <Activity className="w-5 h-5 text-blue-600 shrink-0" />
                            <div>
                              <div className="font-bold text-xs uppercase tracking-wider">
                                🟡 MỨC ĐỘ NGUY CƠ: TRUNG BÌNH (ROUTINE)
                              </div>
                              <p className="text-[11px] text-blue-800 mt-0.5">
                                Khám bệnh theo lịch tiêu chuẩn, dấu hiệu sinh tồn và triệu chứng ổn định.
                              </p>
                            </div>
                          </div>
                        );
                      }
                      return (
                        <div className="p-3 bg-emerald-50 border border-emerald-200 rounded-2xl flex items-center gap-3 text-emerald-900">
                          <CheckCircle2 className="w-5 h-5 text-emerald-600 shrink-0" />
                          <div>
                            <div className="font-bold text-xs uppercase tracking-wider">
                              🟢 MỨC ĐỘ NGUY CƠ: THẤP (SELF-CARE)
                            </div>
                            <p className="text-[11px] text-emerald-800 mt-0.5">
                              Triệu chứng nhẹ, bệnh nhân có thể tư vấn dùng thuốc thông thường hoặc theo dõi tại nhà.
                            </p>
                          </div>
                        </div>
                      );
                    })()}

                    {/* Triage SBAR Assessment */}
                    <div className="p-4 bg-purple-50/60 border border-purple-200 rounded-2xl space-y-3">
                      <div className="flex items-center justify-between pb-2 border-b border-purple-200">
                        <div className="font-bold text-purple-900 text-sm flex items-center gap-1.5">
                          <Sparkles className="w-4 h-4 text-purple-600" />
                          <span>📋 Kết Quả Phân Luồng Triage AI</span>
                        </div>
                        {patientTriageHistory.length > 0 && (
                          <button
                            type="button"
                            onClick={() => {
                              handleImportTriage(patientTriageHistory[0]);
                              setRightSubTab('EMR');
                            }}
                            className="inline-flex items-center gap-1 px-3 py-1 bg-purple-600 hover:bg-purple-700 text-white rounded-lg font-bold text-[11px] shadow-2xs transition cursor-pointer"
                          >
                            <Copy className="w-3 h-3" />
                            <span>Nạp Vào Phiếu Khám</span>
                          </button>
                        )}
                      </div>

                      {patientTriageHistory.length === 0 ? (
                        <div className="text-center py-6 text-slate-400 italic">
                          Bệnh nhân chưa thực hiện phân luồng Triage AI hoặc phiên đã kết thúc.
                        </div>
                      ) : (
                        patientTriageHistory.map((tr) => (
                          <div key={tr.id} className="space-y-2 bg-white p-3.5 rounded-xl border border-purple-100">
                            <div className="flex items-center justify-between text-[11px] text-slate-500">
                              <span>Thời gian: {new Date(tr.createdAt).toLocaleString('vi-VN')}</span>
                              {tr.primarySpecialty && (
                                <span className="font-bold text-purple-800 bg-purple-100 px-2 py-0.5 rounded-md">
                                  Chuyên khoa: {tr.primarySpecialty}
                                </span>
                              )}
                            </div>
                            <div>
                              <strong className="text-slate-800">Triệu chứng khai báo:</strong> {tr.symptomsText}
                            </div>
                            {tr.sbarSummary && (
                              <div className="p-3 bg-slate-50 rounded-lg border border-slate-200 font-mono text-[11px] whitespace-pre-wrap text-slate-700">
                                {tr.sbarSummary}
                              </div>
                            )}
                            {tr.aiAdvice && (
                              <div className="text-[11px] text-purple-900 bg-purple-50 p-2.5 rounded-lg border border-purple-100">
                                <strong>💡 Khuyến cáo AI:</strong> {tr.aiAdvice}
                              </div>
                            )}
                          </div>
                        ))
                      )}
                    </div>

                    {/* OCR / Lab Indicators Summary from Linked Documents */}
                    {(() => {
                      const activeDoc = patientDocuments.find((d) => d.id === selectedDocId) || patientDocuments[0];
                      if (!activeDoc) return null;
                      return (
                        <div className="p-4 bg-sky-50/60 border border-sky-200 rounded-2xl space-y-3">
                          <div className="flex items-center justify-between pb-2 border-b border-sky-200">
                            <div className="font-bold text-sky-900 text-sm flex items-center gap-1.5">
                              <Activity className="w-4 h-4 text-sky-600" />
                              <span>🔬 Chỉ Số Bóc Tách Cận Lâm Sàng ({activeDoc.fileName})</span>
                            </div>
                            <button
                              type="button"
                              onClick={() => handleOpenDocumentModal(activeDoc.id, activeDoc.fileName)}
                              className="inline-flex items-center gap-1 px-3 py-1 bg-sky-600 hover:bg-sky-700 text-white rounded-lg font-bold text-[11px] shadow-2xs transition cursor-pointer"
                            >
                              <Eye className="w-3 h-3" />
                              <span>Xem Chi Tiết</span>
                            </button>
                          </div>
                          {activeDoc.extractedIndicators ? (
                            <div className="p-3 bg-white rounded-xl border border-sky-100 font-mono text-[11px] whitespace-pre-wrap text-slate-800">
                              {activeDoc.extractedIndicators}
                            </div>
                          ) : (
                            <p className="text-[11px] text-slate-500 italic">
                              Chưa có dữ liệu chỉ số bóc tách tự động cho tài liệu này. Bác sĩ có thể bấm "Xem Chi Tiết" để phân tích lại bằng AI OCR.
                            </p>
                          )}
                        </div>
                      );
                    })()}
                  </div>
                )}

                {/* SUB-TAB 2: EMR FORM */}
                {rightSubTab === 'EMR' && (
                  <form onSubmit={handleSubmitEncounter} className="p-5 overflow-y-auto space-y-5 flex-1 text-xs">
                {/* Banner: Linked Medical Document from Booking */}
                {activeEncounterAppointment?.medicalDocumentId && (
                  <div className="p-4 bg-gradient-to-r from-sky-50 to-indigo-50/40 border border-sky-200 rounded-2xl flex flex-wrap items-center justify-between gap-3 text-xs shadow-2xs">
                    <div className="flex items-center gap-3">
                      <div className="p-2.5 bg-sky-100 text-sky-700 rounded-xl border border-sky-200">
                        <FileText className="w-5 h-5" />
                      </div>
                      <div>
                        <div className="font-bold text-slate-900 flex items-center gap-2">
                          <span>Hồ sơ xét nghiệm đính kèm ca khám:</span>
                          <span className="font-mono text-sky-800 bg-white px-2 py-0.5 rounded-lg border border-sky-200">
                            {activeEncounterAppointment.medicalDocumentFileName || 'Phiếu kết quả xét nghiệm'}
                          </span>
                        </div>
                        <p className="text-[11px] text-slate-500 mt-0.5">
                          Được người bệnh tải lên và bóc tách AI khi đặt lịch khám này.
                        </p>
                      </div>
                    </div>

                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => handleOpenDocumentModal(activeEncounterAppointment.medicalDocumentId!, activeEncounterAppointment.medicalDocumentFileName)}
                        className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-sky-600 hover:bg-sky-700 text-white font-bold rounded-xl shadow-xs transition cursor-pointer"
                      >
                        <Eye className="w-3.5 h-3.5" />
                        <span>Xem Bóc Tách AI & Tệp Gốc</span>
                      </button>
                      <button
                        type="button"
                        onClick={() => {
                          if (patientDocuments.length > 0) setSelectedDocId(patientDocuments[0].id);
                          setRightSubTab('AI');
                        }}
                        className="px-3 py-2 bg-white hover:bg-slate-100 text-slate-700 font-semibold rounded-xl border border-slate-200 transition cursor-pointer"
                      >
                        Tất Cả ({patientDocuments.length})
                      </button>
                    </div>
                  </div>
                )}

                {/* Banner: Linked AI Triage Session from Booking */}
                {(activeEncounterAppointment?.triageSessionId || activeEncounterAppointment?.triageSbarSummary) && (
                  <div className="p-4 bg-gradient-to-r from-amber-50 to-orange-50/40 border border-amber-200 rounded-2xl flex flex-wrap items-center justify-between gap-3 text-xs shadow-2xs">
                    <div className="flex items-center gap-3">
                      <div className="p-2.5 bg-amber-100 text-amber-700 rounded-xl border border-amber-200">
                        <Sparkles className="w-5 h-5" />
                      </div>
                      <div>
                        <div className="font-bold text-slate-900 flex items-center gap-2">
                          <span>Phiên Phân Luồng AI Triage:</span>
                          {activeEncounterAppointment.triageUrgencyLevel && (
                            <span className={`px-2 py-0.5 rounded-lg border font-mono font-bold text-[11px] ${
                              activeEncounterAppointment.triageUrgencyLevel === 'EMERGENCY'
                                ? 'bg-rose-100 text-rose-800 border-rose-300'
                                : activeEncounterAppointment.triageUrgencyLevel === 'URGENT'
                                ? 'bg-amber-100 text-amber-800 border-amber-300'
                                : 'bg-emerald-100 text-emerald-800 border-emerald-300'
                            }`}>
                              {activeEncounterAppointment.triageUrgencyLevel}
                            </span>
                          )}
                        </div>
                        {activeEncounterAppointment.triageSbarSummary && (
                          <p className="text-[11px] text-slate-700 mt-1 line-clamp-2 max-w-xl">
                            {activeEncounterAppointment.triageSbarSummary}
                          </p>
                        )}
                      </div>
                    </div>

                    <div className="flex items-center gap-2">
                      <button
                        type="button"
                        onClick={() => setRightSubTab('AI')}
                        className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-amber-600 hover:bg-amber-700 text-white font-bold rounded-xl shadow-xs transition cursor-pointer"
                      >
                        <Eye className="w-3.5 h-3.5" />
                        <span>Xem SBAR & Nạp Hồ Sơ</span>
                      </button>
                    </div>
                  </div>
                )}

                {/* Section 1: Vital Signs Triage */}
                <div className="p-4 bg-slate-50 border border-slate-200 rounded-2xl space-y-3">
                  <div className="font-bold text-slate-800 text-sm flex items-center justify-between">
                    <span className="flex items-center gap-1.5">
                      <Activity className="w-4 h-4 text-rose-600" /> Dấu Hiệu Sinh Tồn Tiếp Đón (Vital Signs)
                    </span>
                    <button
                      type="button"
                      onClick={handleInsertVitalsNote}
                      className="px-2.5 py-1 bg-white hover:bg-teal-50 text-teal-700 text-[11px] font-bold rounded-lg border border-teal-200 hover:border-teal-300 shadow-2xs transition flex items-center gap-1 cursor-pointer"
                      title="Tự động tạo câu nhận xét lâm sàng và đưa vào Hướng xử trí / Lời dặn dò"
                    >
                      <Sparkles className="w-3 h-3 text-teal-600" />
                      <span>Nạp Nhận Xét Vào Lời Dặn</span>
                    </button>
                  </div>
                  <p className="text-[11px] text-slate-500">
                    Chỉ nhập chỉ số đã đo thực tế. Ô để trống sẽ được lưu là <strong>"Chưa đo"</strong>, hệ thống không tự điền giá trị.
                  </p>
                  <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 items-start">
                    <div className="col-span-2 sm:col-span-1">
                      <label htmlFor="vs-bp-sys" className="text-slate-600 font-semibold min-h-[2.25rem] flex items-end mb-1 leading-tight">HA tâm thu / tâm trương (mmHg)</label>
                      <div className="flex items-center gap-1">
                        <input
                          id="vs-bp-sys"
                          inputMode="numeric"
                          value={bpSystolic}
                          onChange={(e) => setBpSystolic(e.target.value)}
                          aria-invalid={Boolean(vitalError('bpSystolic')) || undefined}
                          className={`w-full min-w-0 px-2 py-1.5 border rounded-lg text-center font-mono font-bold ${vitalError('bpSystolic') ? 'border-rose-400 bg-rose-50' : 'border-slate-300'}`}
                          placeholder="Tâm thu"
                        />
                        <span aria-hidden>/</span>
                        <input
                          id="vs-bp-dia"
                          aria-label="HA tâm trương"
                          inputMode="numeric"
                          value={bpDiastolic}
                          onChange={(e) => setBpDiastolic(e.target.value)}
                          aria-invalid={Boolean(vitalError('bpDiastolic')) || undefined}
                          className={`w-full min-w-0 px-2 py-1.5 border rounded-lg text-center font-mono font-bold ${vitalError('bpDiastolic') ? 'border-rose-400 bg-rose-50' : 'border-slate-300'}`}
                          placeholder="Tâm trương"
                        />
                      </div>
                      {(vitalError('bpSystolic') || vitalError('bpDiastolic')) && (
                        <p role="alert" className="text-[11px] text-rose-600 font-medium mt-1">
                          {vitalError('bpSystolic') || vitalError('bpDiastolic')}
                        </p>
                      )}
                    </div>
                    {([
                      { key: 'heartRate', id: 'vs-hr', label: 'Mạch (lần/phút)', value: heartRate, set: setHeartRate, mode: 'numeric' },
                      { key: 'temperature', id: 'vs-temp', label: 'Nhiệt độ (°C)', value: temperature, set: setTemperature, mode: 'decimal' },
                      { key: 'spO2', id: 'vs-spo2', label: 'SpO2 (%)', value: spO2, set: setSpO2, mode: 'numeric' },
                      { key: 'height', id: 'vs-height', label: 'Chiều cao (cm)', value: height, set: setHeight, mode: 'decimal' },
                      { key: 'weight', id: 'vs-weight', label: 'Cân nặng (kg)', value: weight, set: setWeight, mode: 'decimal' },
                      { key: 'respiratoryRate', id: 'vs-rr', label: 'Nhịp thở (lần/phút)', value: respiratoryRate, set: setRespiratoryRate, mode: 'numeric' }
                    ] as const).map((f) => (
                      <div key={f.key}>
                        <label htmlFor={f.id} className="text-slate-600 font-semibold min-h-[2.25rem] flex items-end mb-1 leading-tight">{f.label}</label>
                        <input
                          id={f.id}
                          inputMode={f.mode}
                          value={f.value}
                          onChange={(e) => f.set(e.target.value)}
                          aria-invalid={Boolean(vitalError(f.key)) || undefined}
                          aria-describedby={vitalError(f.key) ? `${f.id}-error` : undefined}
                          className={`w-full px-2.5 py-1.5 border rounded-lg font-mono font-bold ${vitalError(f.key) ? 'border-rose-400 bg-rose-50' : 'border-slate-300'}`}
                          placeholder="Chưa đo"
                        />
                        {vitalError(f.key) && (
                          <p id={`${f.id}-error`} role="alert" className="text-[11px] text-rose-600 font-medium mt-1">
                            {vitalError(f.key)}
                          </p>
                        )}
                      </div>
                    ))}
                    <div>
                      <span className="text-slate-600 font-semibold min-h-[2.25rem] flex items-end mb-1 leading-tight">BMI (tự tính)</span>
                      <div className="py-1.5 px-2 bg-slate-100 border border-slate-200 rounded-lg font-mono font-bold text-slate-800 text-center">
                        {calculatedBmi > 0 && !vitalError('height') && !vitalError('weight') ? `${calculatedBmi} kg/m²` : <Missing label="Cần cao + nặng" />}
                      </div>
                    </div>
                  </div>

                  {/* VISUAL REAL-TIME CLINICAL STAGING HUB */}
                  <div className="pt-3 border-t border-slate-200/80 grid grid-cols-1 md:grid-cols-2 gap-3">
                    {/* Blood Pressure Card according to VNHA/ESC */}
                    <div className={`p-3.5 rounded-2xl border flex flex-col justify-between transition-all ${bpEvaluation.bgClass} ${bpEvaluation.borderClass}`}>
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <div className="text-[10px] font-bold uppercase tracking-wider text-slate-500 flex items-center gap-1">
                            <span>Phân Độ Huyết Áp</span>
                            <span className="text-[9px] font-normal text-slate-400">(Khuyến Cáo VNHA / ESC)</span>
                          </div>
                          <div className="text-xs font-black mt-1 flex flex-wrap items-center gap-1.5">
                            <span className="font-mono text-sm">{bpSystolic || '--'}/{bpDiastolic || '--'} mmHg</span>
                            <span className={`text-[10px] font-black px-2.5 py-0.5 rounded-full shadow-2xs ${bpEvaluation.badgeBgClass} ${bpEvaluation.badgeTextClass}`}>
                              {bpEvaluation.badgeText}
                            </span>
                          </div>
                        </div>
                        {bpEvaluation.isCrisis && (
                          <span className="flex h-3 w-3 relative">
                            <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-rose-400 opacity-75"></span>
                            <span className="relative inline-flex rounded-full h-3 w-3 bg-rose-600"></span>
                          </span>
                        )}
                      </div>
                      <p className={`text-[11px] mt-2 leading-relaxed font-medium ${bpEvaluation.textClass}`}>
                        {bpEvaluation.advice}
                      </p>
                    </div>

                    {/* BMI Card according to WHO Asia / WPRO */}
                    <div className={`p-3.5 rounded-2xl border flex flex-col justify-between transition-all ${bmiEvaluation.bgClass} ${bmiEvaluation.borderClass}`}>
                      <div className="flex items-start justify-between gap-2">
                        <div>
                          <div className="text-[10px] font-bold uppercase tracking-wider text-slate-500 flex items-center gap-1">
                            <span>Phân Loại Thể Trạng BMI</span>
                            <span className="text-[9px] font-normal text-slate-400">(Chuẩn WHO Châu Á / WPRO)</span>
                          </div>
                          <div className="text-xs font-black mt-1 flex flex-wrap items-center gap-1.5">
                            <span className="font-mono text-sm">BMI {bmiEvaluation.bmi || '--'} kg/m²</span>
                            <span className={`text-[10px] font-black px-2.5 py-0.5 rounded-full shadow-2xs ${bmiEvaluation.badgeBgClass} ${bmiEvaluation.badgeTextClass}`}>
                              {bmiEvaluation.badgeText}
                            </span>
                          </div>
                        </div>
                      </div>
                      <p className={`text-[11px] mt-2 leading-relaxed font-medium ${bmiEvaluation.textClass}`}>
                        {bmiEvaluation.advice}
                      </p>
                    </div>
                  </div>

                  {/* Auxiliary Status Badges (SpO2 & Heart Rate) */}
                  <div className="flex flex-wrap items-center gap-2 pt-1 text-[11px]">
                    <span className="text-[10px] font-bold text-slate-400 uppercase tracking-wider mr-1">Chỉ số khác:</span>
                    <span className={`px-2.5 py-0.5 rounded-lg border font-semibold ${spo2Evaluation.badgeClass}`}>
                      SpO2 {spO2 ? `${spO2}%` : '--'}: {spo2Evaluation.label}
                    </span>
                    <span className={`px-2.5 py-0.5 rounded-lg border font-semibold ${hrEvaluation.badgeClass}`}>
                      Nhịp Tim {heartRate ? `${heartRate} bpm` : '--'}: {hrEvaluation.label}
                    </span>
                  </div>
                </div>

                {/* Section 2: Chief Complaint & Exam Notes */}
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                  <div>
                    <label htmlFor="emr-chief" className="font-bold text-slate-700 block mb-1">
                      Lý Do Vào Khám <span className="text-rose-600">*</span>
                    </label>
                    <textarea
                      id="emr-chief"
                      rows={2}
                      value={chiefComplaint}
                      onChange={(e) => setChiefComplaint(e.target.value)}
                      aria-invalid={(submitAttempted && !chiefComplaint.trim()) || undefined}
                      className={`w-full px-3 py-2 border rounded-xl text-xs focus:ring-2 focus:ring-teal-500 ${submitAttempted && !chiefComplaint.trim() ? 'border-rose-400' : 'border-slate-300'}`}
                      placeholder="Triệu chứng chính người bệnh khai báo..."
                    />
                    {submitAttempted && !chiefComplaint.trim() && (
                      <p role="alert" className="text-[11px] text-rose-600 font-medium mt-1">Bắt buộc nhập lý do vào khám.</p>
                    )}
                  </div>
                  <div>
                    <label className="font-bold text-slate-700 block mb-1">Khám Thực Thể & Kết Luận Lâm Sàng</label>
                    <textarea
                      rows={2}
                      value={consultationNotes}
                      onChange={(e) => setConsultationNotes(e.target.value)}
                      className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs focus:ring-2 focus:ring-teal-500"
                      placeholder="Tình trạng tri giác, tim phổi, bụng..."
                    />
                  </div>
                </div>

                {/* Section 3: ICD-10 Coding */}
                <div className="p-4 bg-indigo-50/50 border border-indigo-200 rounded-2xl space-y-3 relative">
                  <div className="font-bold text-indigo-900 text-sm flex items-center justify-between">
                    <span>Chẩn Đoán ICD-10 Chuẩn Y Tế <span className="text-rose-600">*</span></span>
                    <div className="flex flex-wrap gap-1.5">
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('I10', 'Tăng huyết áp vô căn (nguyên phát)')}
                        className="px-2 py-0.5 rounded bg-white text-[11px] font-bold text-indigo-700 border border-indigo-200 hover:bg-indigo-50 cursor-pointer"
                      >
                        I10 (THA)
                      </button>
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('I20.9', 'Cơn đau thắt ngực, không xác định')}
                        className="px-2 py-0.5 rounded bg-white text-[11px] font-bold text-indigo-700 border border-indigo-200 hover:bg-indigo-50 cursor-pointer"
                      >
                        I20.9 (Đau ngực)
                      </button>
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('K21.0', 'Trào ngược dạ dày thực quản')}
                        className="px-2 py-0.5 rounded bg-white text-[11px] font-bold text-indigo-700 border border-indigo-200 hover:bg-indigo-50 cursor-pointer"
                      >
                        K21.0 (GERD)
                      </button>
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('E11.9', 'Đái tháo đường týp 2, không biến chứng')}
                        className="px-2 py-0.5 rounded bg-white text-[11px] font-bold text-indigo-700 border border-indigo-200 hover:bg-indigo-50 cursor-pointer"
                      >
                        E11.9 (ĐTĐ)
                      </button>
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('J45.9', 'Hen phế quản, không xác định')}
                        className="px-2 py-0.5 rounded bg-white text-[11px] font-bold text-indigo-700 border border-indigo-200 hover:bg-indigo-50 cursor-pointer"
                      >
                        J45.9 (Hen)
                      </button>
                    </div>
                  </div>
                  <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 relative">
                    <div>
                      <label className="text-slate-500 font-semibold block mb-1">Mã Bệnh (ICD-10)</label>
                      <input
                        type="text"
                        value={icd10Code}
                        onChange={(e) => {
                          const val = e.target.value.toUpperCase();
                          setIcd10Code(val);
                          handleSearchIcd10(val);
                        }}
                        onFocus={() => {
                          if (icd10Code.trim()) handleSearchIcd10(icd10Code);
                        }}
                        className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs font-mono font-bold uppercase bg-white"
                        placeholder="I10"
                      />
                    </div>
                    <div className="sm:col-span-3">
                      <label className="text-slate-500 font-semibold block mb-1">Tên Chẩn Đoán (Tra cứu bản thể luận WHO/BYT)</label>
                      <input
                        type="text"
                        value={icd10Name}
                        onChange={(e) => {
                          const val = e.target.value;
                          setIcd10Name(val);
                          handleSearchIcd10(val);
                        }}
                        onFocus={() => {
                          if (icd10Name.trim()) handleSearchIcd10(icd10Name);
                        }}
                        className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs bg-white font-semibold"
                        placeholder="Nhập tên bệnh hoặc triệu chứng..."
                      />
                    </div>
                  </div>

                  {/* Autocomplete Suggestions Dropdown from live Ontology API */}
                  {showIcd10Dropdown && icd10Suggestions.length > 0 && (
                    <div className="bg-white border border-indigo-200 rounded-xl shadow-xl max-h-56 overflow-y-auto p-1.5 divide-y divide-slate-100 mt-1">
                      <div className="text-[10px] font-bold text-indigo-600 px-2 py-1 uppercase tracking-wider bg-indigo-50/70 rounded-lg flex items-center justify-between">
                        <span>Gợi ý chẩn đoán chuẩn WHO & Bộ Y Tế {loadingIcd10 ? '(Đang tra cứu...)' : ''}:</span>
                        <button
                          type="button"
                          onClick={() => setShowIcd10Dropdown(false)}
                          className="text-slate-400 hover:text-slate-700 font-bold"
                        >
                          ✕
                        </button>
                      </div>
                      {icd10Suggestions.map((item) => (
                        <div
                          key={item.code}
                          onClick={() => selectIcd10Template(item.code, item.nameVi)}
                          className="px-3 py-2 hover:bg-indigo-50 rounded-lg cursor-pointer flex items-center justify-between transition-colors"
                        >
                          <div className="flex items-center gap-2">
                            <span className="font-mono font-black text-xs px-2 py-0.5 bg-indigo-100 text-indigo-800 rounded">
                              {item.code}
                            </span>
                            <span className="text-xs font-semibold text-slate-800">
                              {item.nameVi}
                            </span>
                          </div>
                          <span className="text-[10px] text-slate-500 font-medium">
                            {item.specialtyName}
                          </span>
                        </div>
                      ))}
                    </div>
                  )}

                  {submitAttempted && !icd10Code.trim() && !icd10Name.trim() && (
                    <p role="alert" className="text-[11px] text-rose-600 font-medium">Cần nhập mã hoặc tên chẩn đoán ICD-10.</p>
                  )}
                </div>

                {/* Section 4: Multi-item Prescription Writer with Allergy Conflict Guard */}
                <div className="space-y-3">
                  <div className="flex items-center justify-between">
                    <div className="font-bold text-slate-800 text-sm flex items-center gap-2">
                      <FileText className="w-4 h-4 text-teal-600" /> Kê Đơn Thuốc Ngoại Trú Điện Tử
                    </div>
                    <div className="flex gap-2">
                      <button
                        type="button"
                        onClick={() => loadPrescriptionPreset('cardio')}
                        className="px-2 py-1 rounded-lg bg-teal-50 text-teal-700 font-bold text-[11px] hover:bg-teal-100 cursor-pointer border border-teal-200"
                      >
                        + Nạp Mẫu Tim Mạch & Mỡ Máu
                      </button>
                      <button
                        type="button"
                        onClick={() => loadPrescriptionPreset('gastro')}
                        className="px-2 py-1 rounded-lg bg-indigo-50 text-indigo-700 font-bold text-[11px] hover:bg-indigo-100 cursor-pointer border border-indigo-200"
                      >
                        + Nạp Mẫu Dạ Dày
                      </button>
                      <button
                        type="button"
                        onClick={addPrescriptionRow}
                        className="px-2.5 py-1 rounded-lg bg-slate-800 text-white font-bold text-[11px] hover:bg-slate-700 cursor-pointer flex items-center gap-1"
                      >
                        <Plus className="w-3 h-3" /> Thêm Thuốc
                      </button>
                    </div>
                  </div>

                  <div className="border border-slate-200 rounded-2xl overflow-x-auto">
                    <table className="w-full text-left">
                      <thead className="bg-slate-100 text-slate-700 font-bold border-b border-slate-200">
                        <tr>
                          <th className="p-2 w-8">#</th>
                          <th className="p-2 min-w-[160px]">Tên Thuốc (Biệt Dược)</th>
                          <th className="p-2 min-w-[140px]">Hoạt Chất</th>
                          <th className="p-2 min-w-[200px]">Liều Dùng & Hướng Dẫn</th>
                          <th className="p-2 w-20 text-center">SL</th>
                          <th className="p-2 w-20 text-center">Đơn Vị</th>
                          <th className="p-2 w-20 text-center">Ngày</th>
                          <th className="p-2 w-10 text-center">Xóa</th>
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {prescriptionItems.map((item, index) => {
                          const conflict = checkDrugAllergyConflict(item.drugName, patientPassport?.allergies) ||
                                           checkDrugAllergyConflict(item.activeIngredient, patientPassport?.allergies);
                          return (
                            <tr key={index} className={conflict ? "bg-rose-50/80 border-l-4 border-rose-500 align-top" : "hover:bg-slate-50 align-top"}>
                              <td className="p-2 pt-3 text-slate-400 font-mono align-top">{index + 1}</td>
                              <td className="p-2 align-top">
                                <input
                                  type="text"
                                  value={item.drugName}
                                  onChange={(e) => updatePrescriptionRow(index, 'drugName', e.target.value)}
                                  className={`w-full px-2 py-1 border rounded text-xs font-bold ${
                                    conflict ? 'border-rose-400 bg-white text-rose-950 focus:ring-rose-500' : 'border-slate-200'
                                  }`}
                                  placeholder="Lipitor 20mg"
                                />
                                {conflict && (
                                  <div className="text-[10px] text-rose-700 font-bold flex items-center gap-1 mt-0.5">
                                    <ShieldAlert className="w-3 h-3 text-rose-600 flex-shrink-0" />
                                    <span>Trùng dị ứng: "{conflict}"</span>
                                  </div>
                                )}
                                {prescriptionRowErrors[index] && (
                                  <div role="alert" className="text-[10px] text-rose-600 font-semibold mt-0.5">
                                    {prescriptionRowErrors[index]}
                                  </div>
                                )}
                              </td>
                              <td className="p-2">
                                <input
                                  type="text"
                                  value={item.activeIngredient}
                                  onChange={(e) => updatePrescriptionRow(index, 'activeIngredient', e.target.value)}
                                  className="w-full px-2 py-1 border border-slate-200 rounded text-xs"
                                  placeholder="Atorvastatin"
                                />
                              </td>
                              <td className="p-2">
                                <input
                                  type="text"
                                  value={item.dosage}
                                  onChange={(e) => updatePrescriptionRow(index, 'dosage', e.target.value)}
                                  className="w-full px-2 py-1 border border-slate-200 rounded text-xs"
                                  placeholder="Uống 1 viên vào buổi tối sau ăn"
                                />
                              </td>
                              <td className="p-2 text-center">
                                <input
                                  type="number"
                                  min={1}
                                  aria-label={`Số lượng thuốc dòng ${index + 1}`}
                                  value={item.quantity || ''}
                                  onChange={(e) => updatePrescriptionRow(index, 'quantity', Number(e.target.value))}
                                  className={`w-16 px-1.5 py-1 border rounded text-xs text-center font-bold ${!(Number(item.quantity) > 0) ? 'border-rose-400' : 'border-slate-200'}`}
                                />
                              </td>
                              <td className="p-2 text-center">
                                <input
                                  type="text"
                                  value={item.unit}
                                  onChange={(e) => updatePrescriptionRow(index, 'unit', e.target.value)}
                                  className="w-16 px-1.5 py-1 border border-slate-200 rounded text-xs text-center"
                                />
                              </td>
                              <td className="p-2 text-center">
                                <input
                                  type="number"
                                  min={0}
                                  aria-label={`Số ngày dùng thuốc dòng ${index + 1}`}
                                  value={item.days || ''}
                                  onChange={(e) => updatePrescriptionRow(index, 'days', Number(e.target.value))}
                                  className="w-16 px-1.5 py-1 border border-slate-200 rounded text-xs text-center"
                                />
                              </td>
                              <td className="p-2 text-center">
                                <button
                                  type="button"
                                  onClick={() => removePrescriptionRow(index)}
                                  aria-label={`Xóa dòng thuốc ${index + 1}`}
                                  className="text-rose-500 hover:text-rose-700 p-1 cursor-pointer"
                                >
                                  <Trash2 className="w-4 h-4" />
                                </button>
                              </td>
                            </tr>
                          );
                        })}
                      </tbody>
                    </table>
                    {prescriptionItems.length === 0 && (
                      <p className="p-3 text-center text-[11px] text-slate-500 italic">
                        Chưa kê thuốc. Bấm "Thêm Thuốc" nếu cần kê đơn, hoặc để trống nếu không cần.
                      </p>
                    )}
                  </div>
                </div>

                {/* Section 5: Treatment Plan & Follow Up */}
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                  <div className="sm:col-span-2">
                    <label className="font-bold text-slate-700 block mb-1">Hướng Xử Trí & Lời Dặn Của Bác Sĩ</label>
                    <textarea
                      rows={2}
                      value={treatmentPlan}
                      onChange={(e) => setTreatmentPlan(e.target.value)}
                      className="w-full px-3 py-2 border border-slate-200 rounded-xl text-xs focus:ring-2 focus:ring-teal-500"
                      placeholder="Chế độ ăn, nghỉ ngơi, theo dõi huyết áp..."
                    />
                  </div>
                  <div>
                    <label htmlFor="emr-followup-date" className="font-bold text-slate-700 block mb-1">Hẹn Tái Khám (Ngày & Giờ)</label>
                    <div className="space-y-1.5">
                      <div className="grid grid-cols-2 gap-1.5">
                        <input
                          id="emr-followup-date"
                          type="date"
                          min={minFollowUpDate}
                          value={followUpDate}
                          onChange={(e) => setFollowUpDate(e.target.value)}
                          className={`w-full px-2.5 py-2 border rounded-xl text-xs focus:ring-2 focus:ring-teal-500 ${followUpDate && followUpDate < minFollowUpDate ? 'border-rose-400' : 'border-slate-300'}`}
                        />
                        <input
                          type="time"
                          aria-label="Giờ tái khám"
                          value={followUpTime}
                          onChange={(e) => setFollowUpTime(e.target.value)}
                          className="w-full px-2.5 py-2 border border-slate-300 rounded-xl text-xs focus:ring-2 focus:ring-teal-500"
                        />
                      </div>
                      {followUpDate && followUpDate < minFollowUpDate && (
                        <p role="alert" className="text-[11px] text-rose-600 font-medium">Ngày tái khám không được ở quá khứ.</p>
                      )}
                      <Field label="Phòng khám" htmlFor="emr-room" hint={!clinicRoom.trim() ? 'Chưa xếp phòng' : undefined}>
                        <Input
                          id="emr-room"
                          value={clinicRoom}
                          onChange={(e) => setClinicRoom(e.target.value)}
                          placeholder="VD: P.204 - Tầng 2"
                          className="text-xs py-1.5"
                        />
                      </Field>
                      {followUpDate && (
                        <>
                          <button
                            type="button"
                            onClick={handleCreateFollowUp}
                            disabled={bookingFollowUp || Boolean(followUpBlocker)}
                            title={followUpBlocker || undefined}
                            className="w-full py-1.5 bg-indigo-50 hover:bg-indigo-100 text-indigo-700 border border-indigo-200 rounded-lg text-[11px] font-bold flex items-center justify-center gap-1 cursor-pointer transition disabled:opacity-50 disabled:cursor-not-allowed"
                          >
                            <Calendar className="w-3.5 h-3.5" />
                            <span>{bookingFollowUp ? 'Đang tạo...' : 'Tạo Lịch Tái Khám Trực Tiếp'}</span>
                          </button>
                          {followUpBlocker && <p className="text-[11px] text-slate-500">{followUpBlocker}</p>}
                        </>
                      )}
                    </div>
                  </div>
                </div>

                {/* Sign-off blockers: explain why the sign button is disabled */}
                {(signBlockers.length > 0 || actionError) && (
                  <div role="status" className="p-3 rounded-xl border border-amber-200 bg-amber-50 text-amber-900 space-y-1" data-testid="sign-blockers">
                    {actionError && (
                      <p className="text-rose-700 font-semibold flex items-center gap-1.5">
                        <AlertCircle className="w-4 h-4 shrink-0" /> {actionError}
                      </p>
                    )}
                    {signBlockers.length > 0 && (
                      <>
                        <p className="font-bold">Chưa thể ký hoàn tất ca khám:</p>
                        <ul className="list-disc list-inside space-y-0.5">
                          {signBlockers.map((r) => (
                            <li key={r}>{r}</li>
                          ))}
                        </ul>
                      </>
                    )}
                  </div>
                )}

                {/* Footer Actions */}
                <div className="flex flex-wrap items-center justify-between gap-3 pt-3 border-t border-slate-200">
                  <div>
                    {activeEncounterAppointment.status === 'SCHEDULED' && (
                      <button
                        type="button"
                        onClick={() => handleCheckIn(activeEncounterAppointment.id)}
                        disabled={checkingInId === activeEncounterAppointment.id}
                        className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-purple-600 hover:bg-purple-700 text-white font-bold rounded-xl text-xs transition shadow-2xs cursor-pointer disabled:opacity-50"
                      >
                        <UserCheck className="w-3.5 h-3.5" />
                        <span>{checkingInId === activeEncounterAppointment.id ? 'Đang Check-in...' : 'Check-in Bệnh Nhân'}</span>
                      </button>
                    )}
                  </div>

                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setActiveEncounterAppointment(null)}
                      className="px-4 py-2 border border-slate-200 rounded-xl text-xs font-semibold text-slate-600 hover:bg-slate-50 cursor-pointer"
                    >
                      Hủy Bỏ
                    </button>
                    <button
                      type="submit"
                      disabled={submittingEncounter || signBlockers.length > 0}
                      title={signBlockers[0]}
                      aria-busy={submittingEncounter || undefined}
                      className="px-5 py-2 bg-teal-600 hover:bg-teal-700 text-white rounded-xl text-xs font-bold shadow-md transition cursor-pointer flex items-center gap-1.5 disabled:opacity-50 disabled:cursor-not-allowed"
                    >
                      <Check className="w-4 h-4" />
                      <span>{submittingEncounter ? 'Đang Ký Duyệt...' : 'Ký Duyệt & Hoàn Tất Ca Khám'}</span>
                    </button>
                  </div>
                </div>
              </form>
            )}

            {/* SUB-TAB 3: PAST ENCOUNTERS HISTORY */}
            {rightSubTab === 'HISTORY' && (
              <div className="p-5 overflow-y-auto space-y-3 flex-1 text-xs">
                <div className="flex items-center justify-between pb-2 border-b border-slate-200">
                  <div>
                    <h4 className="font-bold text-sm text-amber-900 flex items-center gap-1.5">
                      <History className="w-4 h-4 text-amber-600" />
                      <span>Lịch Sử Ca Khám Lâm Sàng Trước Đây ({patientPastAppointments.length})</span>
                    </h4>
                    <p className="text-slate-500 text-[11px]">Hồ sơ bệnh án các lần khám trước đây của bệnh nhân.</p>
                  </div>
                </div>
                {patientPastAppointments.length === 0 ? (
                  <p className="text-slate-400 italic text-center py-12">Chưa có lịch sử các ca khám trước đây.</p>
                ) : (
                  patientPastAppointments.map((past) => (
                    <div key={past.id} className="p-3.5 rounded-2xl bg-amber-50/30 border border-amber-200 space-y-2">
                      <div className="flex flex-wrap items-center justify-between gap-2 border-b border-amber-200 pb-1.5">
                        <div>
                          <span className="font-mono font-bold text-amber-900">{past.appointmentCode}</span>
                          <span className="text-slate-400 mx-1">•</span>
                          <span className="text-slate-600">{new Date(past.scheduledStart).toLocaleString('vi-VN')}</span>
                        </div>
                        {renderStatusBadge(past.status)}
                      </div>
                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2 text-slate-700">
                        <div><strong>Bác sĩ:</strong> {past.doctorName}</div>
                        <div><strong>Lý do khám:</strong> {past.chiefComplaint || 'Không có'}</div>
                        {past.icd10Code && (
                          <div className="sm:col-span-2 text-indigo-900 font-semibold">
                            <strong>Chẩn đoán ICD-10:</strong> [{past.icd10Code}] {past.icd10Name}
                          </div>
                        )}
                        {past.prescriptionJson && (
                          <div className="sm:col-span-2 font-mono text-[11px] bg-white p-2.5 rounded-xl border border-amber-100">
                            <strong>Đơn thuốc:</strong> {past.prescriptionJson}
                          </div>
                        )}
                      </div>
                    </div>
                  ))
                )}
              </div>
            )}
              </div>
            </div>
          </div>
        </div>
      )}

      {/* MODAL: DOCTOR VIEW COMPLETED EMR RECORD */}
      {selectedViewEmr && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 md:p-6 bg-slate-900/60 backdrop-blur-xs animate-fadeIn">
          <div className="bg-white w-full max-w-3xl rounded-3xl border border-slate-200 shadow-2xl overflow-hidden max-h-[92vh] flex flex-col animate-scaleUp">
            <div className="bg-gradient-to-r from-teal-900 via-slate-900 to-teal-950 text-white p-5 sm:p-6 flex items-center justify-between border-b border-teal-800/40 shrink-0">
              <div>
                <div className="text-[10px] uppercase font-bold text-teal-300 tracking-widest">
                  HỒ SƠ LÂM SÀNG BỆNH NHÂN (HIS / EMR)
                </div>
                <h3 className="text-lg sm:text-xl font-black mt-0.5 flex items-center gap-2">
                  <FileText className="w-5 h-5 text-teal-300" />
                  Phiếu Khám Bệnh & Toa Thuốc Ngoại Trú
                </h3>
                <div className="flex flex-wrap items-center gap-3 text-xs text-slate-300 mt-1">
                  <span>Mã Ca Khám: <strong className="font-mono text-emerald-300">{selectedViewEmr.appointmentCode}</strong></span>
                  {selectedViewEmr.clinicRoom && <span>Phòng: <strong className="text-white">{selectedViewEmr.clinicRoom}</strong></span>}
                  <span>Thời gian: <strong className="text-white">{new Date(selectedViewEmr.scheduledStart).toLocaleString('vi-VN')}</strong></span>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSelectedViewEmr(null)}
                className="text-slate-400 hover:text-white p-2 rounded-xl hover:bg-white/10 transition cursor-pointer"
                title="Đóng cửa sổ"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="p-5 sm:p-6 overflow-y-auto space-y-5 flex-1 text-slate-800 text-xs">
              {/* Administrative Information */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 bg-slate-50 p-4 rounded-2xl border border-slate-200">
                <div className="space-y-1">
                  <div className="text-[10px] font-bold text-slate-400 uppercase tracking-wider">Thông Tin Bệnh Nhân</div>
                  <div className="font-black text-sm text-slate-900">{selectedViewEmr.patientName}</div>
                  <div className="text-slate-600">Email: <span className="font-medium text-slate-800">{selectedViewEmr.patientEmail}</span></div>
                  {selectedViewEmr.patientPhone && <div className="text-slate-600">SĐT: <span>{selectedViewEmr.patientPhone}</span></div>}
                </div>
                <div className="space-y-1">
                  <div className="text-[10px] font-bold text-slate-400 uppercase tracking-wider">Bác Sĩ Điều Trị</div>
                  <div className="font-black text-sm text-teal-900">{selectedViewEmr.doctorName}</div>
                  <div className="text-emerald-700 font-bold flex items-center gap-1 pt-1">
                    <CheckCircle2 className="w-3.5 h-3.5" />
                    <span>Hồ sơ đã ký duyệt điện tử</span>
                  </div>
                </div>
              </div>

              {/* Vital Signs Cards with VNHA & WHO Asia Badges */}
              {(() => {
                const vs = parseStoredVitals(selectedViewEmr.vitalSignsJson);
                if (!vs) {
                  return (
                    <p className="p-3 rounded-xl bg-slate-50 border border-slate-200 text-slate-500 italic">
                      Ca khám này không ghi nhận dấu hiệu sinh tồn.
                    </p>
                  );
                }
                const bpParts = (vs.bloodPressure || '').split('/');
                const bpEval = evaluateBloodPressure(bpParts[0], bpParts[1]);
                const bmiEval = evaluateBmiAsia(vs.weight, vs.height, hasVital(vs.bmi) ? Number(vs.bmi) : undefined);
                const spo2Eval = evaluateSpO2(vs.spO2);
                const hrEval = evaluateHeartRate(vs.heartRate);

                return (
                  <div className="space-y-2">
                    <h4 className="text-xs font-black uppercase tracking-wider text-slate-700 flex items-center gap-1.5">
                      <Activity className="w-4 h-4 text-rose-500" /> Dấu Hiệu Sinh Tồn & Thể Trạng (VNHA & WHO Châu Á)
                    </h4>
                    <div className="grid grid-cols-2 sm:grid-cols-4 gap-2.5">
                      <div className="p-3 bg-rose-50/50 border border-rose-100 rounded-xl text-center flex flex-col justify-between">
                        <div>
                          <div className="text-[11px] text-slate-500 font-semibold">Huyết Áp</div>
                          <div className="text-sm font-black text-rose-700 font-mono mt-0.5">
                            <VitalValue value={vs.bloodPressure} unit="mmHg" />
                          </div>
                        </div>
                        <div className="mt-1.5">
                          <span className={`text-[9px] font-black px-2 py-0.5 rounded-full inline-block ${bpEval.badgeBgClass} ${bpEval.badgeTextClass}`}>
                            {bpEval.badgeText}
                          </span>
                        </div>
                      </div>
                      <div className="p-3 bg-sky-50/50 border border-sky-100 rounded-xl text-center flex flex-col justify-between">
                        <div>
                          <div className="text-[11px] text-slate-500 font-semibold">Tần Số Mạch</div>
                          <div className="text-sm font-black text-sky-700 font-mono mt-0.5">
                            <VitalValue value={vs.heartRate} unit="bpm" />
                          </div>
                        </div>
                        <div className="mt-1.5">
                          <span className={`text-[9px] font-black px-2 py-0.5 rounded-full inline-block ${hrEval.badgeClass}`}>
                            {hrEval.badgeText}
                          </span>
                        </div>
                      </div>
                      <div className="p-3 bg-amber-50/50 border border-amber-100 rounded-xl text-center flex flex-col justify-between">
                        <div>
                          <div className="text-[11px] text-slate-500 font-semibold">Thân Nhiệt</div>
                          <div className="text-sm font-black text-amber-700 font-mono mt-0.5">
                            <VitalValue value={vs.temperature} unit="°C" />
                          </div>
                        </div>
                        {hasVital(vs.temperature) && (
                          <div className="mt-1.5">
                            <span className="text-[9px] font-bold px-2 py-0.5 rounded-full bg-amber-100 text-amber-800 border border-amber-200 inline-block">
                              {Number(vs.temperature) >= 38.5 ? 'Sốt Cao' : Number(vs.temperature) >= 37.5 ? 'Sốt Nhẹ' : 'Bình Thường'}
                            </span>
                          </div>
                        )}
                      </div>
                      <div className="p-3 bg-emerald-50/50 border border-emerald-100 rounded-xl text-center flex flex-col justify-between">
                        <div>
                          <div className="text-[11px] text-slate-500 font-semibold">SpO2 / BMI</div>
                          <div className="text-sm font-black text-emerald-700 font-mono mt-0.5">
                            <VitalValue value={vs.spO2} unit="%" />
                            <span className="block text-[10px] font-normal text-slate-500">
                              BMI: {hasVital(vs.bmi) ? vs.bmi : 'chưa tính'}
                            </span>
                          </div>
                        </div>
                        <div className="mt-1.5 flex items-center justify-center gap-1">
                          <span className={`text-[9px] font-black px-1.5 py-0.5 rounded-full ${spo2Eval.badgeClass}`}>
                            {spo2Eval.badgeText}
                          </span>
                          <span className={`text-[9px] font-black px-1.5 py-0.5 rounded-full ${bmiEval.badgeBgClass} ${bmiEval.badgeTextClass}`}>
                            {bmiEval.badgeText}
                          </span>
                        </div>
                      </div>
                    </div>
                  </div>
                );
              })()}

              {/* Chief Complaint */}
              {selectedViewEmr.chiefComplaint && (
                <div className="space-y-1">
                  <div className="text-[10px] font-bold uppercase tracking-wider text-slate-400">Lý Do Khám & Triệu Chứng Cơ Năng</div>
                  <div className="p-3 bg-slate-50 rounded-xl border border-slate-200 text-slate-800">
                    {selectedViewEmr.chiefComplaint}
                  </div>
                </div>
              )}

              {/* ICD-10 Diagnosis */}
              <div className="p-4 bg-indigo-50/60 border border-indigo-200 rounded-2xl space-y-1.5">
                <div className="text-[10px] font-bold text-indigo-900 uppercase tracking-wider">Chẩn Đoán Lâm Sàng Chuẩn Quốc Tế (ICD-10)</div>
                <div className="text-sm font-black text-indigo-950 flex items-center gap-2">
                  {selectedViewEmr.icd10Code ? (
                    <span className="font-mono bg-indigo-700 text-white px-2 py-0.5 rounded text-xs">{selectedViewEmr.icd10Code}</span>
                  ) : (
                    <Missing label="Chưa có mã" />
                  )}
                  {selectedViewEmr.icd10Name ? <span>{selectedViewEmr.icd10Name}</span> : <Missing label="Chưa có tên chẩn đoán" />}
                </div>
                {selectedViewEmr.consultationNotes && (
                  <div className="pt-1 text-slate-700 leading-relaxed border-t border-indigo-100/60 mt-2">
                    <span className="font-bold text-slate-800 block text-[11px] mb-0.5">Ghi chú & Đánh giá lâm sàng của Bác sĩ:</span>
                    <p className="italic bg-white p-2.5 rounded-xl border border-indigo-100">
                      "{selectedViewEmr.consultationNotes}"
                    </p>
                  </div>
                )}
              </div>

              {/* E-Prescription Table */}
              {(() => {
                const drugs = parsePrescriptions(selectedViewEmr.prescriptionJson);
                if (drugs.length === 0) return null;
                return (
                  <div className="space-y-2">
                    <h4 className="text-xs font-black uppercase tracking-wider text-slate-700 flex items-center gap-1.5">
                      Toa Thuốc Điều Trị Ngoại Trú ({drugs.length} Loại Thuốc)
                    </h4>
                    <div className="overflow-x-auto border border-slate-200 rounded-2xl">
                      <table className="w-full text-xs text-left">
                        <thead className="bg-slate-100 text-slate-700 font-bold border-b border-slate-200">
                          <tr>
                            <th className="p-2.5">STT</th>
                            <th className="p-2.5">Tên Biệt Dược & Hoạt Chất</th>
                            <th className="p-2.5">Liều Lượng & Cách Dùng</th>
                            <th className="p-2.5 text-center">Số Lượng</th>
                            <th className="p-2.5 text-center">Ngày Dùng</th>
                          </tr>
                        </thead>
                        <tbody className="divide-y divide-slate-100">
                          {drugs.map((d, i) => (
                            <tr key={i} className="hover:bg-slate-50">
                              <td className="p-2.5 font-mono text-slate-400">{i + 1}</td>
                              <td className="p-2.5 font-bold text-slate-900">
                                {d.drugName}
                                {d.activeIngredient && (
                                  <div className="text-[10px] font-normal text-slate-500">({d.activeIngredient})</div>
                                )}
                              </td>
                              <td className="p-2.5 text-slate-700 font-medium">{d.dosage}</td>
                              <td className="p-2.5 text-center font-bold text-teal-700">{d.quantity} {d.unit}</td>
                              <td className="p-2.5 text-center font-mono text-slate-600">{d.days} ngày</td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  </div>
                );
              })()}

              {/* Treatment Plan & Follow-up */}
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
                {selectedViewEmr.treatmentPlan && (
                  <div className="p-3.5 bg-slate-50 border border-slate-200 rounded-2xl space-y-1">
                    <div className="font-bold text-slate-800 uppercase tracking-wider text-[10px]">Hướng Xử Trí & Lời Dặn Bác Sĩ</div>
                    <p className="text-slate-700 leading-relaxed">{selectedViewEmr.treatmentPlan}</p>
                  </div>
                )}
                {selectedViewEmr.followUpDate && (
                  <div className="p-3.5 bg-amber-50/70 border border-amber-200 rounded-2xl space-y-1">
                    <div className="font-bold text-amber-900 uppercase tracking-wider text-[10px]">Lịch Hẹn Tái Khám</div>
                    <div className="text-sm font-black text-amber-900">
                      📅 {new Date(selectedViewEmr.followUpDate).toLocaleDateString('vi-VN')}
                    </div>
                    <p className="text-[11px] text-amber-700">Người bệnh cần mang theo đơn thuốc và kết quả cận lâm sàng khi tái khám.</p>
                  </div>
                )}
              </div>
            </div>

            <div className="p-4 sm:p-5 bg-slate-50 border-t border-slate-200 flex items-center justify-between gap-3 shrink-0">
              <span className="text-[11px] text-slate-500 italic">
                Bản ghi bệnh án điện tử có giá trị lưu trữ pháp lý và đối soát bảo hiểm.
              </span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  onClick={() => window.print()}
                  className="px-4 py-2 bg-slate-800 hover:bg-slate-900 text-white rounded-xl text-xs font-bold transition flex items-center gap-1.5 shadow-xs cursor-pointer"
                >
                  <Printer className="w-3.5 h-3.5" />
                  <span>In Bệnh Án</span>
                </button>
                <button
                  type="button"
                  onClick={() => setSelectedViewEmr(null)}
                  className="px-4 py-2 border border-slate-200 text-xs font-semibold text-slate-700 rounded-xl hover:bg-white cursor-pointer transition"
                >
                  Đóng
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {/* DOC-04: ALLERGY CONFLICT CLINICAL CONFIRMATION MODAL */}
      {allergyConflictModal.open && (
        <div className="fixed inset-0 z-[70] flex items-center justify-center p-4 bg-slate-900/70 backdrop-blur-xs animate-fadeIn">
          <div className="bg-white w-full max-w-lg rounded-3xl border border-rose-300 shadow-2xl overflow-hidden p-6 space-y-4 animate-scaleUp">
            <div className="flex items-center gap-3 text-rose-600">
              <div className="p-2.5 bg-rose-100 rounded-2xl">
                <ShieldAlert className="w-6 h-6 text-rose-600" />
              </div>
              <div>
                <h3 className="font-bold text-base text-slate-900">Cảnh Báo Lâm Sàng: Dị Ứng Thuốc</h3>
                <p className="text-xs text-rose-600 font-medium">Phát hiện thuốc trùng với tiền sử dị ứng đã ghi nhận của bệnh nhân</p>
              </div>
            </div>

            <div className="p-3.5 bg-rose-50 border border-rose-200 rounded-2xl space-y-2 text-xs">
              <p className="font-bold text-rose-900">Các hoạt chất/thuốc sau đây có nguy cơ phản vệ hoặc dị ứng:</p>
              <ul className="list-disc list-inside space-y-1 text-rose-800 font-medium pl-1">
                {allergyConflictModal.conflicts.map((c, i) => (
                  <li key={i}>{c}</li>
                ))}
              </ul>
            </div>

            <p className="text-xs text-slate-600 leading-relaxed">
              Bác sĩ vui lòng cân nhắc và xác nhận trước khi tiếp tục ký duyệt đơn thuốc này. Bạn có muốn tiếp tục lưu bệnh án hay quay lại chỉnh sửa đơn thuốc?
            </p>

            <div className="flex justify-end gap-2 pt-2">
              <button
                type="button"
                onClick={() => setAllergyConflictModal({ open: false, conflicts: [] })}
                className="px-4 py-2 border border-slate-200 rounded-xl text-xs font-semibold text-slate-700 hover:bg-slate-50 cursor-pointer"
              >
                Quay Lại Sửa Đơn Thuốc
              </button>
              <button
                type="button"
                disabled={submittingEncounter}
                onClick={() => handleSubmitEncounter(undefined, true)}
                className="px-4 py-2 bg-rose-600 hover:bg-rose-700 disabled:opacity-50 text-white rounded-xl text-xs font-bold shadow-md transition cursor-pointer flex items-center gap-1.5"
              >
                {submittingEncounter ? (
                  <span>Đang xử lý...</span>
                ) : (
                  <span>Xác Nhận Kê Đơn (Đã Cân Nhắc Nguy Cơ)</span>
                )}
              </button>
            </div>
          </div>
        </div>
      )}

      <ConfirmDialog
        open={cancelTarget !== null}
        title="Hủy ca khám"
        tone="danger"
        confirmLabel="Hủy ca khám"
        message={
          cancelTarget && (
            <>
              Hủy ca <strong>{cancelTarget.appointmentCode}</strong> của bệnh nhân <strong>{cancelTarget.patientName}</strong>.
              Bệnh nhân sẽ nhận được thông báo kèm lý do.
            </>
          )
        }
        reason={{ label: 'Lý do hủy', minLength: 10, placeholder: 'VD: Bác sĩ có ca cấp cứu đột xuất, hẹn bệnh nhân sang ngày khác' }}
        onConfirm={confirmCancelAppointment}
        onCancel={() => setCancelTarget(null)}
      />

      <ConfirmDialog
        open={noShowTarget !== null}
        title="Đánh dấu vắng mặt"
        tone="warning"
        confirmLabel="Xác nhận vắng mặt"
        message={
          noShowTarget && (
            <>
              Ghi nhận bệnh nhân <strong>{noShowTarget.patientName}</strong> ({noShowTarget.appointmentCode}) không có mặt khi gọi số.
              Ca khám sẽ chuyển sang trạng thái <strong>Vắng mặt</strong>.
            </>
          )
        }
        reason={{ label: 'Ghi chú', minLength: 10, placeholder: 'VD: Đã gọi số 3 lần và gọi điện không liên lạc được' }}
        onConfirm={confirmMarkNoShow}
        onCancel={() => setNoShowTarget(null)}
      />

      {/* Document & AI Analysis Viewer Modal */}
      <DocumentAnalysisModal
        isOpen={docModalOpen}
        onClose={() => {
          setDocModalOpen(false);
          setDocModalId(null);
          setDocModalFileName(undefined);
        }}
        documentId={docModalId}
        initialFileName={docModalFileName}
        onInsertToEncounter={activeEncounterAppointment ? handleInsertDocumentAnalysisToEncounter : undefined}
      />

      {fileOpenError && (
        <div
          role="alert"
          className="fixed bottom-6 right-6 z-[60] max-w-sm p-4 rounded-2xl bg-rose-50 border border-rose-200 shadow-lg text-xs text-rose-800 flex items-start gap-2"
        >
          <span className="flex-1">{fileOpenError}</span>
          <button
            type="button"
            onClick={() => setFileOpenError(null)}
            className="font-bold text-rose-500 hover:text-rose-700 cursor-pointer"
            title="Đóng thông báo"
          >
            ✕
          </button>
        </div>
      )}

      {/* Telehealth Video Call & Live Chat Room Modal */}
      {videoRoomAppointment && (
        <TelehealthRoomModal
          open={!!videoRoomAppointment}
          appointmentId={videoRoomAppointment.id}
          initialAppointment={videoRoomAppointment}
          currentUserId={user?.id}
          currentUserRole={user?.role}
          onClose={() => setVideoRoomAppointment(null)}
          onStatusUpdated={(apptId, newStatus) => {
            setAppointments((prev) =>
              prev.map((a) => (a.id === apptId ? { ...a, status: newStatus as DoctorAppointment['status'] } : a))
            );
          }}
          onOpenEmr={(apptId) => {
            const target = appointments.find((a) => a.id === apptId) || videoRoomAppointment;
            if (target) openEncounterModal(target);
          }}
        />
      )}

      {/* Standalone Consultation Chat Drawer/Modal */}
      <ConsultationChatModal
        open={!!chatAppointment}
        appointment={chatAppointment}
        currentUserId={user?.id}
        currentUserRole={user?.role}
        onClose={() => setChatAppointment(null)}
        onOpenVideoRoom={(apt) => {
          const target = appointments.find((a) => a.id === apt.id);
          if (target) setVideoRoomAppointment(target);
        }}
      />
    </div>
  );
};
