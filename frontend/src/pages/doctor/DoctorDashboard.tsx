import { Link, useSearchParams } from 'react-router-dom';
import React, { useState, useEffect, useMemo, useRef } from 'react';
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
  Copy,
  Eye,
  ChevronLeft,
  ChevronRight,
  List,
  Download,
  Loader2,
  Video,
  MessageSquare,
  Maximize2,
  Minimize2,
  PanelLeftClose,
  PanelLeftOpen
} from 'lucide-react';
import { useAuthStore } from '../../store/useAuthStore';
import { api, isPatientAccessDenied } from '../../services/api';
import { PatientAccessDeniedNotice } from '../../components/common/PatientAccessDeniedNotice';
import { Pagination } from '../../components/common/Pagination';
import { useDebounce } from '../../hooks/useDebounce';
import { DocumentAnalysisModal } from '../../components/common/DocumentAnalysisModal';
import { TelehealthRoomModal } from '../../components/telehealth/TelehealthRoomModal';
import { ConsultationChatModal } from '../../components/telehealth/ConsultationChatModal';
import { DocumentFileAccessError, openDocumentFile, downloadDocumentFile } from '../../services/documentFileService';
import { ConfirmDialog, Field, Input, Missing, SkeletonList, useToast } from '../../components/ui';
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
  icd10Code?: string;
  icd10Name?: string;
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

    api.get(`/documents/${doc.id}/file`, { responseType: 'blob' })
      .then((res) => {
        if (!active) return;
        const mimeType = doc.contentType || (isPdf ? 'application/pdf' : 'application/octet-stream');
        const blob = new Blob([res.data], { type: mimeType });
        url = URL.createObjectURL(blob);
        setBlobUrl(url);
      })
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
        <Loader2 className="w-8 h-8 text-teal-600 animate-spin mb-3" />
        <h4 className="font-bold text-slate-800 text-sm">Đang tải hồ sơ bệnh án...</h4>
        <p className="text-xs text-slate-400 mt-1">Đang xác thực bảo mật và truyền luồng tệp y tế ({doc.fileName})</p>
      </div>
    );
  }

  if (error || !blobUrl) {
    return (
      <div className="h-full flex flex-col items-center justify-center p-8 text-center bg-white rounded-2xl border border-slate-200 shadow-clinical-sm">
        <div className="w-14 h-14 rounded-2xl bg-amber-50 text-amber-600 flex items-center justify-center mb-3">
          <FileText className="w-7 h-7" />
        </div>
        <h4 className="font-bold text-slate-800 text-sm">Xem hồ sơ bệnh án</h4>
        <p className="text-xs text-slate-600 max-w-sm mt-1 mb-4">
          {error || 'Tài liệu sẵn sàng để xem hoặc bóc tách dữ liệu.'}
        </p>
        <div className="flex gap-2">
          <button
            type="button"
            onClick={() => onOpenOriginal(doc.id)}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-teal-600 hover:bg-teal-700 text-white text-xs font-semibold rounded-xl shadow-clinical-sm transition cursor-pointer"
          >
            <ExternalLink className="w-3.5 h-3.5" /> Mở Trong Tab Mới
          </button>
          <button
            type="button"
            onClick={() => onOpenModal(doc.id, doc.fileName)}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-semibold rounded-xl transition cursor-pointer"
          >
            <Eye className="w-3.5 h-3.5 text-teal-600" /> Bóc Tách AI
          </button>
        </div>
      </div>
    );
  }

  if (isPdf) {
    return (
      <div className="h-full flex flex-col bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-clinical-sm">
        <div className="px-3 py-1.5 bg-slate-100 border-b border-slate-200 flex items-center justify-between text-xs text-slate-600">
          <span className="font-semibold truncate max-w-sm">📄 {doc.fileName}</span>
          <div className="flex items-center gap-2">
            <span className="text-[11px] text-slate-500">PDF Viewer</span>
            <button
              type="button"
              onClick={() => onOpenOriginal(doc.id)}
              className="text-teal-700 hover:text-teal-900 text-[11px] font-semibold flex items-center gap-0.5 cursor-pointer"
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

  // Active Clinical Encounter Modal State
  const [activeEncounterAppointment, setActiveEncounterAppointment] = useState<DoctorAppointment | null>(null);
  const [submittingEncounter, setSubmittingEncounter] = useState(false);

  // Telehealth Video Call & Chat Drawer State
  const [videoRoomAppointment, setVideoRoomAppointment] = useState<DoctorAppointment | null>(null);
  const [chatAppointment, setChatAppointment] = useState<DoctorAppointment | null>(null);

  // Clinical Form Fields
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

  // Cancel / No-show confirmation dialogs (replace window.prompt / window.confirm)
  const [cancelTarget, setCancelTarget] = useState<DoctorAppointment | null>(null);
  const [noShowTarget, setNoShowTarget] = useState<DoctorAppointment | null>(null);
  const [submitAttempted, setSubmitAttempted] = useState(false);

  // Selected EMR view modal for completed appointments
  const [selectedViewEmr, setSelectedViewEmr] = useState<DoctorAppointment | null>(null);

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
  const [isEncounterFullScreen, setIsEncounterFullScreen] = useState(true);
  const [showDocPanel, setShowDocPanel] = useState(true);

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

  // Deep link from the case detail page (/doctor/appointments/:id → "Bắt đầu khám"): /doctor?encounter=<appointmentId>
  const [searchParams, setSearchParams] = useSearchParams();
  const encounterParam = searchParams.get('encounter');
  const encounterOpenedRef = useRef<string | null>(null);
  useEffect(() => {
    if (!encounterParam || encounterOpenedRef.current === encounterParam) return;
    const apt = appointments.find((a) => a.id === encounterParam);
    if (!apt) return;
    encounterOpenedRef.current = encounterParam;
    setSearchParams({}, { replace: true });
    void handleStartExam(apt);
  }, [encounterParam, appointments]);

  // DOC-06: Auto-save EMR draft into localStorage whenever encounter fields change
  useEffect(() => {
    if (!activeEncounterAppointment?.id) return;
    const draftKey = `emr_draft_${activeEncounterAppointment.id}`;
    const draftData = {
      chiefComplaint,
      icd10Code,
      icd10Name,
      consultationNotes,
      treatmentPlan,
      followUpDate,
      followUpTime,
      clinicRoom,
      updatedAt: Date.now()
    };
    try {
      localStorage.setItem(draftKey, JSON.stringify(draftData));
    } catch {
      // ignore
    }
  }, [
    activeEncounterAppointment?.id,
    chiefComplaint,
    icd10Code,
    icd10Name,
    consultationNotes,
    treatmentPlan,
    followUpDate,
    followUpTime,
    clinicRoom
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

  // ---- Sign-off validation (required fields, follow-up date, status) ----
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
    if (followUpDate && followUpDate < minFollowUpDate) reasons.push('Ngày tái khám không được ở quá khứ.');
    return reasons;
  }, [activeEncounterAppointment, chiefComplaint, icd10Code, icd10Name, followUpDate, minFollowUpDate]);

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
  const handleSubmitEncounter = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    if (!activeEncounterAppointment || submittingEncounter) return;
    setSubmitAttempted(true);
    if (signBlockers.length > 0) return;

    try {
      setSubmittingEncounter(true);
      setActionError(null);

      await api.post(`/appointments/${activeEncounterAppointment.id}/complete-clinical`, {
        chiefComplaint: chiefComplaint.trim(),
        icd10Code: icd10Code.trim() || null,
        icd10Name: icd10Name.trim() || null,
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

      setActiveEncounterAppointment(null);
      toast.success(`Đã ký duyệt và hoàn tất ca khám cho bệnh nhân ${activeEncounterAppointment.patientName}.`);
      fetchData();
    } catch (err: unknown) {
      setActionError(getApiErrorMessage(err, 'Không thể hoàn tất ca khám.'));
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
          <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-cyan-100 text-cyan-800 border border-cyan-300 flex items-center gap-1">
            <span className="w-1.5 h-1.5 rounded-full bg-cyan-600 animate-pulse"></span>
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
      {/* Header Banner — Clinical Workstation */}
      <div className="bg-white text-slate-900 p-6 sm:p-7 rounded-2xl border border-slate-200/80 shadow-clinical-sm flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <div className="text-xs font-semibold text-teal-800 flex flex-wrap items-center gap-2">
            <span className="inline-flex items-center gap-1.5 px-3 py-1 rounded-full bg-teal-50 border border-teal-200 font-semibold">
              Bàn Khám Bệnh Điện Tử (HIS / EMR)
            </span>
            <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
              Live Realtime
            </span>
          </div>
          <h2 className="font-display text-h1 font-bold mt-2 tracking-tight text-slate-900">
            Chào Bác sĩ, <span className="font-bold text-teal-600">{user?.fullName || 'Đồng nghiệp'}</span>!
          </h2>
          <p className="text-slate-600 text-sm mt-1">
            Quản lý hàng đợi tiếp đón, chẩn đoán ICD-10, lập kế hoạch điều trị và đồng bộ lịch trực khám bệnh viện.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-3">
          {/* Realtime Live Pulse Badge */}
          <div className="flex items-center gap-1.5 text-xs text-slate-700 bg-slate-50 px-3.5 py-2 rounded-xl border border-slate-200">
            <span className="w-2 h-2 rounded-full bg-emerald-500 animate-ping" />
            <span>Đồng bộ: {lastUpdated.toLocaleTimeString('vi-VN')}</span>
          </div>

          <button
            onClick={() => fetchData(true)}
            disabled={refreshing}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold rounded-xl border border-slate-200 hover:border-teal-300 transition shadow-clinical-sm cursor-pointer disabled:bg-slate-100 disabled:text-slate-400 disabled:shadow-none disabled:cursor-not-allowed"
            title="Làm mới dữ liệu tức thì"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${refreshing ? 'animate-spin text-teal-600' : ''}`} />
            <span>Làm mới</span>
          </button>

          <button
            onClick={handleCallNextPatient}
            disabled={callingNext}
            className="inline-flex items-center gap-1.5 px-4 py-2 bg-teal-600 hover:bg-teal-700 text-white text-xs font-semibold rounded-xl shadow-clinical-sm hover:shadow-clinical-md transition cursor-pointer disabled:bg-slate-100 disabled:text-slate-400 disabled:shadow-none disabled:cursor-not-allowed active:scale-[0.98]"
            title="Tự động tiếp nhận và gọi ca chờ sớm nhất hôm nay vào bàn khám"
          >
            <UserCheck className={`w-3.5 h-3.5 ${callingNext ? 'animate-bounce' : ''}`} />
            <span>{callingNext ? 'Đang gọi...' : 'Gọi Số Tiếp Theo'}</span>
          </button>

          <Link
            to="/doctor/schedule"
            className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-white hover:bg-teal-50 text-teal-800 hover:text-teal-900 text-xs font-semibold rounded-xl border border-slate-200 hover:border-teal-300 transition cursor-pointer shadow-clinical-sm"
          >
            <Settings className="w-3.5 h-3.5 text-teal-600" />
            <span>Lịch làm việc</span>
          </Link>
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
        <div className="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-clinical-sm hover:shadow-clinical-md hover:border-teal-300/80 transition-all">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wide">Hàng Đợi Chờ Khám</span>
            <div className="p-2 rounded-xl bg-amber-50 text-amber-600 border border-amber-200">
              <Clock className="w-4 h-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-3xl font-black text-slate-900 tabular-nums">{stats?.todayWaitingCount ?? 0}</span>
            <span className="text-xs text-slate-500">ca hôm nay</span>
          </div>
          <p className="text-[11px] text-amber-700 mt-1 font-medium">Bệnh nhân đang chờ gọi số</p>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-clinical-sm hover:shadow-clinical-md hover:border-teal-300/80 transition-all">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wide">Ca Đang Khám Tại Bàn</span>
            <div className="p-2 rounded-xl bg-teal-50 text-teal-600 border border-teal-200">
              <PlayCircle className="w-4 h-4 animate-pulse" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-3xl font-black text-teal-700 tabular-nums">{stats?.todayInProgressCount ?? inProgressAppointments.length}</span>
            <span className="text-xs text-slate-500">trong phòng</span>
          </div>
          <p className="text-[11px] text-teal-700 mt-1 font-medium">Đang thao tác lâm sàng</p>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-clinical-sm hover:shadow-clinical-md hover:border-teal-300/80 transition-all">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wide">Đã Khám Xong Hôm Nay</span>
            <div className="p-2 rounded-xl bg-emerald-50 text-emerald-600 border border-emerald-200">
              <CheckCircle2 className="w-4 h-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-2">
            <span className="text-3xl font-black text-emerald-700 tabular-nums">{stats?.todayCompletedCount ?? 0}</span>
            <span className="text-xs text-slate-500">ca hoàn tất</span>
          </div>
          <p className="text-[11px] text-slate-500 mt-1">Tổng tích lũy: {stats?.totalCompletedCount ?? 0} ca</p>
        </div>

        <div className="bg-white p-5 rounded-2xl border border-slate-200/80 shadow-clinical-sm hover:shadow-clinical-md hover:border-teal-300/80 transition-all">
          <div className="flex items-center justify-between">
            <span className="text-xs font-semibold text-slate-500 uppercase tracking-wide">Doanh Thu Trong Ngày</span>
            <div className="p-2 rounded-xl bg-teal-50 text-teal-700 border border-teal-200">
              <DollarSign className="w-4 h-4" />
            </div>
          </div>
          <div className="mt-3 flex items-baseline gap-1">
            <span className="text-2xl font-black text-slate-900 tabular-nums">
              {Number(stats?.todayRevenue ?? 0).toLocaleString('vi-VN')}
            </span>
            <span className="text-xs font-bold text-slate-500">VNĐ</span>
          </div>
          <p className="text-[11px] text-slate-500 mt-1">
            {stats?.doctorRating && (stats.reviewCount ?? 0) > 0
              ? `Đánh giá: ⭐ ${stats.doctorRating.toFixed(1)}/5.0 (${stats.reviewCount} nhận xét)`
              : 'Chưa có đánh giá từ bệnh nhân'}
          </p>
        </div>
      </div>

      {/* PROMINENT ACTIVE IN-PROGRESS CALLOUT (CA ĐANG KHÁM TẠI PHÒNG) */}
      {inProgressAppointments.length > 0 && (
        <div className="p-5 bg-gradient-to-r from-teal-900 to-slate-900 text-white rounded-3xl shadow-md border border-teal-700/50 space-y-3 animate-fadeIn">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <span className="w-3 h-3 rounded-full bg-emerald-400 animate-ping" />
              <h3 className="font-bold text-base text-teal-200 flex items-center gap-2">
                <Stethoscope className="w-5 h-5 text-teal-400" />
                Ca Khám Đang Diễn Ra Trong Phòng ({inProgressAppointments.length})
              </h3>
            </div>
            <span className="text-xs text-teal-300 font-medium">Bệnh nhân đang ở trong phòng khám</span>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            {inProgressAppointments.map((apt) => (
              <div
                key={apt.id}
                className="bg-white/10 p-4 rounded-2xl border border-white/15 flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 backdrop-blur-xs"
              >
                <div>
                  <div className="flex items-center gap-2">
                    <span className="font-mono text-xs font-bold px-2.5 py-0.5 rounded-lg bg-teal-400/20 text-teal-200 border border-teal-400/30">
                      {apt.appointmentCode}
                    </span>
                    {apt.queueNumber && (
                      <span className="font-mono text-xs font-bold px-2 py-0.5 rounded-lg bg-amber-400/20 text-amber-200">
                        {apt.queueNumber}
                      </span>
                    )}
                    <span className="text-xs px-2.5 py-0.5 rounded-full font-bold bg-emerald-400/20 text-emerald-300">
                      Đang Khám
                    </span>
                  </div>
                  <h4 className="text-lg font-black text-white mt-1">{apt.patientName}</h4>
                  <p className="text-xs text-teal-200 mt-0.5">
                    Phòng khám: {apt.clinicRoom ? <strong>{apt.clinicRoom}</strong> : <em className="text-teal-300/80">Chưa xếp phòng</em>}
                  </p>
                  {apt.chiefComplaint && (
                    <p className="text-xs text-slate-300 mt-1 line-clamp-1 italic">
                      "{apt.chiefComplaint}"
                    </p>
                  )}
                  {apt.medicalDocumentId && (
                    <div className="pt-1.5">
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          handleOpenDocumentModal(apt.medicalDocumentId!, apt.medicalDocumentFileName);
                        }}
                        className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl bg-sky-400/20 hover:bg-sky-400/30 text-sky-200 border border-sky-300/30 text-xs font-semibold transition cursor-pointer"
                      >
                        <FileText className="w-3.5 h-3.5 text-sky-300" />
                        <span>📎 {apt.medicalDocumentFileName || 'Hồ sơ xét nghiệm'}: Xem AI & Tệp</span>
                        <Eye className="w-3 h-3 text-sky-300 ml-0.5" />
                      </button>
                    </div>
                  )}
                </div>

                <div className="flex sm:flex-col gap-2 w-full sm:w-auto">
                  <button
                    onClick={() => openEncounterModal(apt)}
                    className="flex-1 sm:flex-none inline-flex items-center justify-center gap-1.5 px-4 py-2 text-xs font-bold text-slate-900 bg-teal-400 hover:bg-teal-300 rounded-xl transition cursor-pointer shadow-sm"
                  >
                    <FileText className="w-3.5 h-3.5" /> Tiếp Tục Nhập Bệnh Án
                  </button>
                  <button
                    type="button"
                    onClick={() => setCancelTarget(apt)}
                    className="inline-flex items-center justify-center gap-1 px-3 py-1.5 text-xs text-rose-300 hover:text-rose-100 hover:bg-white/10 rounded-xl transition cursor-pointer"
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
        <div className="bg-white p-6 rounded-2xl border border-slate-200/80 shadow-clinical-sm space-y-4 animate-fadeIn">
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
            <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-lg bg-cyan-50 text-cyan-800 border border-cyan-200 font-semibold text-[11px]">
              <span className="w-2 h-2 rounded-full bg-cyan-500 animate-pulse"></span> Đã Check-in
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
                                  ? 'bg-cyan-100 border-cyan-300 text-cyan-900 hover:bg-cyan-200'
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
                                      <span>{apt.clinicRoom || 'Chưa xếp phòng'}</span>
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
            <div className="bg-white p-6 rounded-2xl border border-slate-200/80 shadow-clinical-sm">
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
              <SkeletonList rows={3} />
            ) : scheduledAppointments.length === 0 ? (
              <div className="py-12 text-center text-slate-500 text-sm border border-dashed border-slate-200 rounded-2xl space-y-1">
                <p className="font-semibold text-slate-700">Không có ca khám nào phù hợp bộ lọc.</p>
                <p className="text-xs text-slate-500">Hàng đợi khám sẽ tự động cập nhật ngầm khi có bệnh nhân mới đặt lịch.</p>
              </div>
            ) : (
              <div className="space-y-4">
                {paginatedScheduled.map((apt) => (
                  <div
                    key={apt.id}
                    className={`p-5 rounded-2xl border transition-all shadow-clinical-sm hover:shadow-clinical-md flex flex-col sm:flex-row sm:items-center justify-between gap-4 ${
                      apt.status === 'IN_PROGRESS'
                        ? 'border-teal-500 bg-teal-50/40 ring-1 ring-teal-500'
                        : 'border-slate-200/90 bg-white hover:border-teal-300/80'
                    }`}
                  >
                    <div className="space-y-1">
                      <div className="flex items-center gap-2">
                        <Link
                          to={`/doctor/appointments/${apt.id}`}
                          className="font-mono text-xs font-bold text-teal-700 bg-teal-50 px-2.5 py-0.5 rounded-lg border border-teal-200 hover:bg-teal-100 underline-offset-2 hover:underline"
                          title="Xem chi tiết ca khám"
                        >
                          {apt.appointmentCode}
                        </Link>
                        {apt.queueNumber && (
                          <span className="font-mono text-xs font-black text-amber-800 bg-amber-50 px-2 py-0.5 rounded-lg border border-amber-200">
                            STT: {apt.queueNumber}
                          </span>
                        )}
                        {renderStatusBadge(apt.status)}
                      </div>

                      <h4 className="font-bold text-base text-slate-900 pt-1 flex items-center gap-2">
                        <User className="w-4 h-4 text-slate-500" />
                        {apt.patientName}
                      </h4>

                      <div className="flex flex-wrap items-center gap-3 text-xs text-slate-600">
                        <span className="flex items-center gap-1 font-medium">
                          <Clock className="w-3.5 h-3.5 text-slate-500" />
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
                            <Phone className="w-3.5 h-3.5 text-slate-500" />
                            {apt.patientPhone}
                          </span>
                        )}
                        {apt.clinicRoom && (
                          <span className="font-medium text-slate-700">
                            Phòng: {apt.clinicRoom}
                          </span>
                        )}
                      </div>

                      {apt.consultationNotes && (
                        <p className="text-xs text-slate-600 bg-slate-50 p-2.5 rounded-xl border border-slate-200/70 mt-2">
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
                            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-xl bg-teal-50 hover:bg-teal-100 text-teal-800 border border-teal-200 text-xs font-semibold transition cursor-pointer shadow-2xs"
                          >
                            <FileText className="w-3.5 h-3.5 text-teal-600" />
                            <span>📎 {apt.medicalDocumentFileName || 'Hồ sơ xét nghiệm'}: Xem AI & Tệp</span>
                            <Eye className="w-3 h-3 text-teal-600 ml-0.5" />
                          </button>
                        </div>
                      )}
                    </div>

                    {/* Action buttons */}
                    <div className="flex flex-wrap sm:flex-nowrap sm:flex-col gap-2 sm:flex-shrink-0">
                      {apt.consultationType === 'ONLINE' && (
                        <>
                          <button
                            type="button"
                            onClick={() => setVideoRoomAppointment(apt)}
                            className="inline-flex items-center justify-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-white bg-teal-600 hover:bg-teal-700 rounded-xl transition cursor-pointer shadow-2xs"
                          >
                            <Video className="w-3.5 h-3.5" />
                            <span>Vào Video Call</span>
                          </button>
                          <button
                            type="button"
                            onClick={() => setChatAppointment(apt)}
                            className="inline-flex items-center justify-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-teal-700 bg-teal-50 hover:bg-teal-100 border border-teal-200 rounded-xl transition cursor-pointer"
                          >
                            <MessageSquare className="w-3.5 h-3.5 text-teal-600" />
                            <span>Chat Tư Vấn</span>
                          </button>
                        </>
                      )}
                      {apt.status === 'SCHEDULED' && (
                        <button
                          type="button"
                          onClick={() => handleCheckIn(apt.id)}
                          disabled={checkingInId === apt.id}
                          className="inline-flex items-center justify-center gap-1.5 px-3 py-1.5 text-xs font-semibold text-teal-800 bg-teal-50 hover:bg-teal-100 border border-teal-200 rounded-xl transition cursor-pointer disabled:bg-slate-100 disabled:text-slate-400 disabled:cursor-not-allowed"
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
                        className="inline-flex items-center justify-center gap-1.5 px-4 py-2.5 text-xs font-semibold text-white bg-teal-600 hover:bg-teal-700 rounded-xl transition shadow-clinical-sm cursor-pointer disabled:bg-slate-100 disabled:text-slate-400 disabled:shadow-none disabled:cursor-not-allowed active:scale-[0.98]"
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
                          className="inline-flex items-center justify-center gap-1 px-3 py-1.5 text-xs font-semibold text-amber-800 bg-amber-50 hover:bg-amber-100 rounded-xl transition border border-amber-200 cursor-pointer"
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

                <div className="bg-white rounded-2xl border border-slate-200 overflow-hidden shadow-clinical-sm">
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
          <div className="bg-white p-6 rounded-2xl border border-slate-200/80 shadow-clinical-sm">
            <h3 className="font-bold text-base text-slate-900 mb-4 flex items-center gap-2">
              <CheckCircle2 className="w-5 h-5 text-teal-600" />
              Lịch Sử Khám & Hồ Sơ Bệnh Án ({pastAppointments.length})
            </h3>

            {pastAppointments.length === 0 ? (
              <div className="py-8 text-center text-slate-500 text-xs border border-dashed border-slate-200 rounded-2xl">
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
                      <div className="text-[11px] text-teal-700 font-medium">
                        ICD-10: <strong>{apt.icd10Code}</strong> - {apt.icd10Name}
                      </div>
                    )}

                    {apt.cancellationReason && (
                      <div className="text-[11px] text-rose-600 font-medium italic">
                        Lý do: {apt.cancellationReason}
                      </div>
                    )}

                    {apt.status === 'COMPLETED' && (
                      <button
                        onClick={() => setSelectedViewEmr(apt)}
                        className="text-[11px] font-bold text-teal-700 hover:text-teal-800 underline block pt-1 cursor-pointer"
                      >
                        Xem chi tiết hồ sơ bệnh án →
                      </button>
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

      {/* MODAL: CLINICAL ENCOUNTER WORKSTATION (EMR FORM) */}
      {activeEncounterAppointment && (
        <div
          className={`fixed inset-0 z-50 flex ${
            isEncounterFullScreen
              ? 'items-stretch justify-stretch p-0 bg-white'
              : 'items-center justify-center p-2 sm:p-4 bg-slate-900/50 backdrop-blur-xs'
          } animate-fadeIn`}
        >
          <div
            data-testid="encounter-workstation"
            className={`bg-white overflow-hidden flex flex-col ${
              isEncounterFullScreen
                ? 'w-screen h-screen rounded-none border-0 shadow-none'
                : 'w-full max-w-7xl rounded-3xl border border-slate-200 shadow-clinical-lg h-[92vh] animate-scaleUp'
            }`}
          >
            {/* Split-Screen Header */}
            <div className="bg-slate-900 text-white px-6 py-3.5 flex flex-wrap items-center justify-between gap-3 shrink-0 border-b border-slate-800">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-teal-500/20 text-teal-300 border border-teal-500/30 flex items-center justify-center shadow-2xs">
                  <Stethoscope className="w-5 h-5" />
                </div>
                <div>
                  <div className="flex items-center gap-2">
                    <span className="text-[11px] uppercase font-bold text-teal-300 tracking-wide">
                      Trạm Khám Lâm Sàng Đa Màn Hình
                    </span>
                    {renderStatusBadge(activeEncounterAppointment.status)}
                  </div>
                  <h3 className="text-lg font-black text-white flex items-center gap-2 mt-0.5">
                    Thăm Khám: {activeEncounterAppointment.patientName}
                    <span className="text-xs font-mono text-slate-300 font-normal">
                      ({activeEncounterAppointment.appointmentCode})
                    </span>
                  </h3>
                </div>
              </div>

              <div className="flex flex-wrap items-center gap-2">
                <button
                  type="button"
                  data-testid="toggle-doc-panel"
                  onClick={() => setShowDocPanel((prev) => !prev)}
                  className="inline-flex items-center gap-1.5 px-3 py-2 bg-slate-800 hover:bg-slate-700 text-slate-200 font-semibold rounded-xl text-xs transition border border-slate-700 cursor-pointer"
                  title={showDocPanel ? 'Ẩn cột tài liệu để mở rộng vùng ghi bệnh án' : 'Hiện lại cột tài liệu bệnh nhân'}
                >
                  {showDocPanel ? (
                    <>
                      <PanelLeftClose className="w-4 h-4 text-teal-300" />
                      <span>Ẩn tài liệu</span>
                    </>
                  ) : (
                    <>
                      <PanelLeftOpen className="w-4 h-4 text-teal-300" />
                      <span>Hiện tài liệu ({patientDocuments.length})</span>
                    </>
                  )}
                </button>
                <button
                  type="button"
                  data-testid="toggle-fullscreen-workstation"
                  onClick={() => setIsEncounterFullScreen((prev) => !prev)}
                  className="inline-flex items-center gap-1.5 px-3 py-2 bg-slate-800 hover:bg-slate-700 text-slate-200 font-semibold rounded-xl text-xs transition border border-slate-700 cursor-pointer"
                  title={isEncounterFullScreen ? 'Thu gọn thành cửa sổ' : 'Mở rộng toàn màn hình'}
                >
                  {isEncounterFullScreen ? (
                    <>
                      <Minimize2 className="w-4 h-4 text-teal-300" />
                      <span>Thu gọn</span>
                    </>
                  ) : (
                    <>
                      <Maximize2 className="w-4 h-4 text-teal-300" />
                      <span>Toàn màn hình</span>
                    </>
                  )}
                </button>
                {activeEncounterAppointment.status === 'SCHEDULED' && (
                  <button
                    type="button"
                    onClick={() => handleCheckIn(activeEncounterAppointment.id)}
                    disabled={checkingInId === activeEncounterAppointment.id}
                    className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-teal-600 hover:bg-teal-700 text-white font-semibold rounded-xl text-xs transition shadow-clinical-sm cursor-pointer disabled:bg-slate-700 disabled:text-slate-400 disabled:cursor-not-allowed"
                  >
                    <UserCheck className="w-4 h-4" />
                    <span>{checkingInId === activeEncounterAppointment.id ? 'Đang Check-in...' : 'Check-in Bệnh Nhân'}</span>
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => setActiveEncounterAppointment(null)}
                  className="text-slate-400 hover:text-white p-2 rounded-lg bg-slate-800 hover:bg-slate-700 cursor-pointer transition"
                  title="Đóng bàn khám"
                >
                  <X className="w-5 h-5" />
                </button>
              </div>
            </div>

            {/* ALLERGY RED-FLAG ALERT BANNER (IF PRESENT) */}
            {patientPassport?.allergies && !patientPassport.allergies.toLowerCase().includes('chưa ghi nhận') && (
              <div className="bg-rose-50 border-b border-rose-200 border-l-4 border-l-rose-600 px-6 py-2.5 flex items-center justify-between gap-3 text-rose-900 shrink-0">
                <div className="flex items-center gap-2">
                  <ShieldAlert className="w-4 h-4 text-rose-600 flex-shrink-0" />
                  <div>
                    <span className="font-black text-xs uppercase tracking-wider">CẢNH BÁO TIỀN SỬ DỊ ỨNG: </span>
                    <span className="font-bold text-xs text-rose-950">{patientPassport.allergies}</span>
                  </div>
                </div>
                <span className="px-2.5 py-0.5 bg-rose-100 text-rose-800 border border-rose-300 font-bold text-[10px] rounded-lg uppercase tracking-wider">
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

            {/* SPLIT-SCREEN MAIN BODY */}
            <div className={`flex-1 grid grid-cols-1 ${showDocPanel ? 'lg:grid-cols-12' : ''} divide-y lg:divide-y-0 lg:divide-x divide-slate-200 overflow-hidden min-h-0`}>
              {/* ===================== CỘT TRÁI: DOCUMENT VIEWER ===================== */}
              {showDocPanel && (
                <div className="lg:col-span-5 xl:col-span-4 flex flex-col h-full overflow-hidden bg-slate-100/70">
                {/* Document Selector & Action Header */}
                <div className="p-3.5 bg-white border-b border-slate-200 flex flex-wrap items-center justify-between gap-3 shrink-0">
                  <div className="flex items-center gap-2">
                    <FileText className="w-4 h-4 text-teal-600" />
                    <span className="font-bold text-slate-800 text-xs uppercase tracking-wider">
                      Hồ Sơ & Tài Liệu Xét Nghiệm ({patientDocuments.length})
                    </span>
                  </div>

                  {patientDocuments.length > 0 && (
                    <div className="flex items-center gap-2">
                      <select
                        value={selectedDocId || (patientDocuments[0]?.id ?? '')}
                        onChange={(e) => setSelectedDocId(e.target.value)}
                        className="text-xs bg-slate-50 border border-slate-300 rounded-lg px-2.5 py-1.5 font-medium max-w-[210px] truncate focus:outline-none focus:border-teal-600 focus:ring-2 focus:ring-teal-500/20 cursor-pointer"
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
                              className="p-1.5 text-slate-500 hover:text-teal-700 hover:bg-teal-50 rounded-lg transition cursor-pointer"
                              title="Mở tab mới (liên kết bảo mật)"
                            >
                              <ExternalLink className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              onClick={() => handleDownloadOriginalFile(activeDoc.id)}
                              className="p-1.5 text-slate-500 hover:text-teal-700 hover:bg-teal-50 rounded-lg transition cursor-pointer"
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
                          <div className="w-14 h-14 rounded-2xl bg-teal-50 text-teal-600 flex items-center justify-center mb-3">
                            <FileText className="w-7 h-7" />
                          </div>
                          <h4 className="font-bold text-slate-800 text-sm">Bệnh nhân chưa tải tài liệu nào</h4>
                          <p className="text-xs text-slate-500 max-w-xs mt-1">
                            Chưa có kết quả xét nghiệm, siêu âm hoặc tài liệu y tế được đính kèm vào hồ sơ này.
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
              )}

              {/* ===================== CỘT PHẢI: AI ANALYSIS + ENCOUNTER FORM ===================== */}
              <div className={`${showDocPanel ? 'lg:col-span-7 xl:col-span-8' : 'w-full'} flex flex-col h-full overflow-hidden bg-white`}>
                {/* Right Column Sub-tabs Header */}
                <div className="px-5 pt-2.5 border-b border-slate-200 bg-slate-50 flex items-center justify-between text-xs font-bold shrink-0">
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setRightSubTab('AI')}
                      className={`pb-2 px-3 border-b-2 transition flex items-center gap-1.5 cursor-pointer ${
                        rightSubTab === 'AI'
                          ? 'border-teal-600 text-teal-800'
                          : 'border-transparent text-slate-600 hover:text-slate-900'
                      }`}
                    >
                      <Sparkles className="w-4 h-4 text-teal-600" />
                      <span>Phân Tích AI {patientTriageHistory.length > 0 ? `(${patientTriageHistory.length})` : ''}</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setRightSubTab('EMR')}
                      className={`pb-2 px-3 border-b-2 transition flex items-center gap-1.5 cursor-pointer ${
                        rightSubTab === 'EMR'
                          ? 'border-teal-600 text-teal-800'
                          : 'border-transparent text-slate-600 hover:text-slate-900'
                      }`}
                    >
                      <Stethoscope className="w-4 h-4 text-teal-600" />
                      <span>Ghi Chú Khám (EMR)</span>
                    </button>

                    <button
                      type="button"
                      onClick={() => setRightSubTab('HISTORY')}
                      className={`pb-2 px-3 border-b-2 transition flex items-center gap-1.5 cursor-pointer ${
                        rightSubTab === 'HISTORY'
                          ? 'border-amber-600 text-amber-800'
                          : 'border-transparent text-slate-600 hover:text-slate-900'
                      }`}
                    >
                      <History className="w-4 h-4 text-amber-600" />
                      <span>Bệnh Sử Cũ ({patientPastAppointments.length})</span>
                    </button>
                  </div>

                  <button
                    type="button"
                    onClick={() => handleRefreshAi(activeEncounterAppointment.patientId)}
                    disabled={refreshingAi}
                    className="inline-flex items-center gap-1 text-[11px] text-teal-700 hover:text-teal-900 pb-1.5 font-semibold cursor-pointer disabled:opacity-50"
                    title="Cập nhật lại kết quả Triage và tài liệu từ AI"
                  >
                    <RefreshCw className={`w-3.5 h-3.5 ${refreshingAi ? 'animate-spin' : ''}`} />
                    <span>{refreshingAi ? 'Đang tải...' : 'Làm mới AI'}</span>
                  </button>
                </div>

                {/* SUB-TAB 1: AI ANALYSIS */}
                {rightSubTab === 'AI' && (
                  <div className="flex-1 overflow-y-auto p-5 space-y-4 text-xs scrollbar-clinical">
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
                                Khám bệnh theo lịch tiêu chuẩn, tình trạng và triệu chứng ổn định.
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
                              Triệu chứng nhẹ, bệnh nhân có thể được tư vấn chăm sóc và theo dõi tại nhà.
                            </p>
                          </div>
                        </div>
                      );
                    })()}

                    {/* Triage SBAR Assessment */}
                    <div className="p-4 bg-teal-50/60 border border-teal-200 rounded-2xl space-y-3">
                      <div className="flex items-center justify-between pb-2 border-b border-teal-200">
                        <div className="font-bold text-teal-900 text-sm flex items-center gap-1.5">
                          <Sparkles className="w-4 h-4 text-teal-600" />
                          <span>📋 Kết Quả Phân Luồng Triage AI</span>
                        </div>
                        {patientTriageHistory.length > 0 && (
                          <button
                            type="button"
                            onClick={() => {
                              handleImportTriage(patientTriageHistory[0]);
                              setRightSubTab('EMR');
                            }}
                            className="inline-flex items-center gap-1 px-3 py-1 bg-teal-600 hover:bg-teal-700 text-white rounded-lg font-bold text-[11px] shadow-2xs transition cursor-pointer"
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
                          <div key={tr.id} className="space-y-2 bg-white p-3.5 rounded-xl border border-teal-100">
                            <div className="flex items-center justify-between text-[11px] text-slate-500">
                              <span>Thời gian: {new Date(tr.createdAt).toLocaleString('vi-VN')}</span>
                              {tr.primarySpecialty && (
                                <span className="font-bold text-teal-800 bg-teal-100 px-2 py-0.5 rounded-md">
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
                              <div className="text-[11px] text-teal-900 bg-teal-50 p-2.5 rounded-lg border border-teal-100">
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
                  <form onSubmit={handleSubmitEncounter} className="p-5 overflow-y-auto space-y-5 flex-1 text-xs scrollbar-clinical">
                {/* Banner: Linked Medical Document from Booking */}
                {activeEncounterAppointment?.medicalDocumentId && (
                  <div className="p-4 bg-gradient-to-r from-sky-50 to-teal-50/40 border border-sky-200 rounded-2xl flex flex-wrap items-center justify-between gap-3 text-xs shadow-2xs">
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

                {/* Section 1: Chief Complaint & Exam Notes */}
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
                      className={`w-full px-3 py-2 border rounded-lg text-xs focus:outline-none focus:ring-2 focus:border-teal-600 focus:ring-teal-500/20 ${submitAttempted && !chiefComplaint.trim() ? 'border-rose-400' : 'border-slate-300'}`}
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
                      className="w-full px-3 py-2 border border-slate-300 rounded-lg text-xs focus:outline-none focus:ring-2 focus:border-teal-600 focus:ring-teal-500/20"
                      placeholder="Tình trạng tri giác, tim phổi, bụng..."
                    />
                  </div>
                </div>

                {/* Section 3: ICD-10 Coding */}
                <div className="p-4 bg-teal-50/40 border border-teal-200/80 rounded-2xl space-y-3 relative">
                  <div className="font-bold text-slate-900 text-sm flex flex-wrap items-center justify-between gap-2">
                    <span>Chẩn Đoán ICD-10 Chuẩn Y Tế <span className="text-rose-600">*</span></span>
                    <div className="flex flex-wrap gap-1.5">
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('I10', 'Tăng huyết áp vô căn (nguyên phát)')}
                        className="px-2 py-0.5 rounded-md bg-white text-[11px] font-semibold text-teal-800 border border-teal-200 hover:bg-teal-50 cursor-pointer"
                      >
                        I10 (THA)
                      </button>
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('I20.9', 'Cơn đau thắt ngực, không xác định')}
                        className="px-2 py-0.5 rounded-md bg-white text-[11px] font-semibold text-teal-800 border border-teal-200 hover:bg-teal-50 cursor-pointer"
                      >
                        I20.9 (Đau ngực)
                      </button>
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('K21.0', 'Trào ngược dạ dày thực quản')}
                        className="px-2 py-0.5 rounded-md bg-white text-[11px] font-semibold text-teal-800 border border-teal-200 hover:bg-teal-50 cursor-pointer"
                      >
                        K21.0 (GERD)
                      </button>
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('E11.9', 'Đái tháo đường týp 2, không biến chứng')}
                        className="px-2 py-0.5 rounded-md bg-white text-[11px] font-semibold text-teal-800 border border-teal-200 hover:bg-teal-50 cursor-pointer"
                      >
                        E11.9 (ĐTĐ)
                      </button>
                      <button
                        type="button"
                        onClick={() => selectIcd10Template('J45.9', 'Hen phế quản, không xác định')}
                        className="px-2 py-0.5 rounded-md bg-white text-[11px] font-semibold text-teal-800 border border-teal-200 hover:bg-teal-50 cursor-pointer"
                      >
                        J45.9 (Hen)
                      </button>
                    </div>
                  </div>
                  <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 relative">
                    <div>
                      <label className="text-slate-600 font-semibold block mb-1">Mã Bệnh (ICD-10)</label>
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
                        className="w-full px-3 py-2 border border-slate-300 rounded-lg text-xs font-mono font-bold uppercase bg-white focus:outline-none focus:ring-2 focus:border-teal-600 focus:ring-teal-500/20"
                        placeholder="I10"
                      />
                    </div>
                    <div className="sm:col-span-3">
                      <label className="text-slate-600 font-semibold block mb-1">Tên Chẩn Đoán (Tra cứu bản thể luận WHO/BYT)</label>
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
                        className="w-full px-3 py-2 border border-slate-300 rounded-lg text-xs bg-white font-semibold focus:outline-none focus:ring-2 focus:border-teal-600 focus:ring-teal-500/20"
                        placeholder="Nhập tên bệnh hoặc triệu chứng..."
                      />
                    </div>
                  </div>

                  {/* Autocomplete Suggestions Dropdown from live Ontology API */}
                  {showIcd10Dropdown && icd10Suggestions.length > 0 && (
                    <div className="bg-white border border-teal-200 rounded-xl shadow-clinical-md max-h-56 overflow-y-auto p-1.5 divide-y divide-slate-100 mt-1 scrollbar-clinical">
                      <div className="text-[10px] font-bold text-teal-700 px-2 py-1 uppercase tracking-wider bg-teal-50/70 rounded-lg flex items-center justify-between">
                        <span>Gợi ý chẩn đoán chuẩn WHO & Bộ Y Tế {loadingIcd10 ? '(Đang tra cứu...)' : ''}:</span>
                        <button
                          type="button"
                          onClick={() => setShowIcd10Dropdown(false)}
                          className="text-slate-500 hover:text-slate-800 font-bold cursor-pointer"
                        >
                          ✕
                        </button>
                      </div>
                      {icd10Suggestions.map((item) => (
                        <div
                          key={item.code}
                          onClick={() => selectIcd10Template(item.code, item.nameVi)}
                          className="px-3 py-2 hover:bg-teal-50 rounded-lg cursor-pointer flex items-center justify-between transition-colors"
                        >
                          <div className="flex items-center gap-2">
                            <span className="font-mono font-black text-xs px-2 py-0.5 bg-teal-100 text-teal-900 rounded">
                              {item.code}
                            </span>
                            <span className="text-xs font-semibold text-slate-800">
                              {item.nameVi}
                            </span>
                          </div>
                          <span className="text-[11px] text-slate-500 font-medium">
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

                {/* Section 3: Treatment Plan & Follow Up */}
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
                  <div className="sm:col-span-2">
                    <label className="font-bold text-slate-700 block mb-1">Hướng Xử Trí & Lời Dặn Của Bác Sĩ</label>
                    <textarea
                      rows={2}
                      value={treatmentPlan}
                      onChange={(e) => setTreatmentPlan(e.target.value)}
                      className="w-full px-3 py-2 border border-slate-300 rounded-lg text-xs focus:outline-none focus:ring-2 focus:border-teal-600 focus:ring-teal-500/20"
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
                          className={`w-full px-2.5 py-2 border rounded-lg text-xs focus:outline-none focus:ring-2 focus:border-teal-600 focus:ring-teal-500/20 ${followUpDate && followUpDate < minFollowUpDate ? 'border-rose-400' : 'border-slate-300'}`}
                        />
                        <input
                          type="time"
                          aria-label="Giờ tái khám"
                          value={followUpTime}
                          onChange={(e) => setFollowUpTime(e.target.value)}
                          className="w-full px-2.5 py-2 border border-slate-300 rounded-lg text-xs focus:outline-none focus:ring-2 focus:border-teal-600 focus:ring-teal-500/20"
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
                            className="w-full py-1.5 bg-teal-50 hover:bg-teal-100 text-teal-800 border border-teal-200 rounded-lg text-[11px] font-semibold flex items-center justify-center gap-1 cursor-pointer transition disabled:bg-slate-100 disabled:text-slate-400 disabled:border-slate-200 disabled:cursor-not-allowed"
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
                        className="inline-flex items-center gap-1.5 px-3.5 py-2 bg-teal-600 hover:bg-teal-700 text-white font-semibold rounded-xl text-xs transition shadow-clinical-sm cursor-pointer disabled:bg-slate-100 disabled:text-slate-400 disabled:shadow-none disabled:cursor-not-allowed"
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
                      className="px-5 py-2.5 bg-teal-600 hover:bg-teal-700 text-white rounded-xl text-xs font-semibold shadow-clinical-sm hover:shadow-clinical-md transition cursor-pointer flex items-center gap-1.5 disabled:bg-slate-100 disabled:text-slate-400 disabled:shadow-none disabled:cursor-not-allowed active:scale-[0.98]"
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
              <div className="p-5 overflow-y-auto space-y-3 flex-1 text-xs scrollbar-clinical">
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
                          <div className="sm:col-span-2 text-teal-900 font-semibold">
                            <strong>Chẩn đoán ICD-10:</strong> [{past.icd10Code}] {past.icd10Name}
                          </div>
                        )}
                        {past.treatmentPlan && (
                          <div className="sm:col-span-2 text-[11px] bg-white p-2.5 rounded-xl border border-amber-100">
                            <strong>Kế hoạch điều trị:</strong> {past.treatmentPlan}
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
                  Phiếu Khám Bệnh &amp; Hồ Sơ Ngoại Trú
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
              <div className="p-4 bg-teal-50/60 border border-teal-200 rounded-2xl space-y-1.5">
                <div className="text-[10px] font-bold text-teal-900 uppercase tracking-wider">Chẩn Đoán Lâm Sàng Chuẩn Quốc Tế (ICD-10)</div>
                <div className="text-sm font-black text-teal-950 flex items-center gap-2">
                  {selectedViewEmr.icd10Code ? (
                    <span className="font-mono bg-teal-700 text-white px-2 py-0.5 rounded text-xs">{selectedViewEmr.icd10Code}</span>
                  ) : (
                    <Missing label="Chưa có mã" />
                  )}
                  {selectedViewEmr.icd10Name ? <span>{selectedViewEmr.icd10Name}</span> : <Missing label="Chưa có tên chẩn đoán" />}
                </div>
                {selectedViewEmr.consultationNotes && (
                  <div className="pt-1 text-slate-700 leading-relaxed border-t border-teal-100/60 mt-2">
                    <span className="font-bold text-slate-800 block text-[11px] mb-0.5">Ghi chú & Đánh giá lâm sàng của Bác sĩ:</span>
                    <p className="italic bg-white p-2.5 rounded-xl border border-teal-100">
                      "{selectedViewEmr.consultationNotes}"
                    </p>
                  </div>
                )}
              </div>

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
                    <p className="text-[11px] text-amber-700">Người bệnh cần mang theo hồ sơ khám bệnh và kết quả cận lâm sàng khi tái khám.</p>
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

      {/* Telehealth Video Call & EMR Room Modal */}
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
          const matched = appointments.find((a) => a.id === apt.id);
          if (matched) setVideoRoomAppointment(matched);
        }}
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
    </div>
  );
};
