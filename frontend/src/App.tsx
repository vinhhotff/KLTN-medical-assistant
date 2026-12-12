import { lazy, Suspense } from 'react';
import { BrowserRouter, Routes, Route, Navigate, useLocation } from 'react-router-dom';
import { ErrorBoundary } from './components/common/ErrorBoundary';
import { ToastProvider } from './components/ui';
import { ProtectedRoute } from './components/common/ProtectedRoute';
import { AdminLayout } from './layouts/AdminLayout';
import { DoctorLayout } from './layouts/DoctorLayout';
import { PatientLayout } from './layouts/PatientLayout';

// Route-level code splitting: heavy pages (three.js landing, recharts admin, 3k-line doctor desk)
// are only downloaded when visited.
const LandingPage = lazy(() => import('./pages/LandingPage').then((m) => ({ default: m.LandingPage })));
const LoginPage = lazy(() => import('./pages/LoginPage').then((m) => ({ default: m.LoginPage })));
const ForgotPasswordPage = lazy(() => import('./pages/auth/ForgotPasswordPage').then((m) => ({ default: m.ForgotPasswordPage })));
const ResetPasswordPage = lazy(() => import('./pages/auth/ResetPasswordPage').then((m) => ({ default: m.ResetPasswordPage })));
const VerifyEmailPage = lazy(() => import('./pages/auth/VerifyEmailPage').then((m) => ({ default: m.VerifyEmailPage })));
const OAuth2CallbackPage = lazy(() => import('./pages/OAuth2CallbackPage').then((m) => ({ default: m.OAuth2CallbackPage })));
const AdminDashboard = lazy(() => import('./pages/admin/AdminDashboard').then((m) => ({ default: m.AdminDashboard })));
const DoctorManagementPage = lazy(() => import('./pages/admin/DoctorManagementPage').then((m) => ({ default: m.DoctorManagementPage })));
const UserManagementPage = lazy(() => import('./pages/admin/UserManagementPage').then((m) => ({ default: m.UserManagementPage })));
const SpecialtyManagementPage = lazy(() => import('./pages/admin/SpecialtyManagementPage').then((m) => ({ default: m.SpecialtyManagementPage })));
const AppointmentSupervisionPage = lazy(() => import('./pages/admin/AppointmentSupervisionPage').then((m) => ({ default: m.AppointmentSupervisionPage })));
const TriageSupervisionPage = lazy(() => import('./pages/admin/TriageSupervisionPage').then((m) => ({ default: m.TriageSupervisionPage })));
const AiCostPage = lazy(() => import('./pages/admin/AiCostPage').then((m) => ({ default: m.AiCostPage })));
const AuditLogPage = lazy(() => import('./pages/admin/AuditLogPage').then((m) => ({ default: m.AuditLogPage })));
const DoctorDashboard = lazy(() => import('./pages/doctor/DoctorDashboard').then((m) => ({ default: m.DoctorDashboard })));
const DoctorProfilePage = lazy(() => import('./pages/doctor/DoctorProfilePage').then((m) => ({ default: m.DoctorProfilePage })));
const DoctorPatientRecordsPage = lazy(() => import('./pages/doctor/DoctorPatientRecordsPage').then((m) => ({ default: m.DoctorPatientRecordsPage })));
const DoctorSchedulePage = lazy(() => import('./pages/doctor/DoctorSchedulePage').then((m) => ({ default: m.DoctorSchedulePage })));
const DoctorAppointmentDetailPage = lazy(() => import('./pages/doctor/DoctorAppointmentDetailPage').then((m) => ({ default: m.DoctorAppointmentDetailPage })));
const PatientDashboard = lazy(() => import('./pages/patient/PatientDashboard').then((m) => ({ default: m.PatientDashboard })));
const DoctorSearchPage = lazy(() => import('./pages/patient/DoctorSearchPage').then((m) => ({ default: m.DoctorSearchPage })));
const DoctorPublicProfilePage = lazy(() => import('./pages/patient/DoctorPublicProfilePage').then((m) => ({ default: m.DoctorPublicProfilePage })));
const DocumentSummarizerPage = lazy(() => import('./pages/patient/DocumentSummarizerPage').then((m) => ({ default: m.DocumentSummarizerPage })));
const SymptomTriagePage = lazy(() => import('./pages/patient/SymptomTriagePage').then((m) => ({ default: m.SymptomTriagePage })));
const PatientProfilePage = lazy(() => import('./pages/patient/PatientProfilePage').then((m) => ({ default: m.PatientProfilePage })));
const HealthHistoryPage = lazy(() => import('./pages/patient/HealthHistoryPage').then((m) => ({ default: m.HealthHistoryPage })));
const AppointmentDetailPage = lazy(() => import('./pages/patient/AppointmentDetailPage').then((m) => ({ default: m.AppointmentDetailPage })));
const PaymentSuccessPage = lazy(() => import('./pages/patient/PaymentSuccessPage').then((m) => ({ default: m.PaymentSuccessPage })));
const StripeCheckoutPage = lazy(() => import('./pages/patient/StripeCheckoutPage').then((m) => ({ default: m.StripeCheckoutPage })));
const ConsultationPage = lazy(() => import('./components/telehealth/ConsultationPage').then((m) => ({ default: m.ConsultationPage })));

const RouteFallback = () => (
  <div className="min-h-[50vh] flex items-center justify-center" role="status" aria-label="Đang tải trang">
    <div className="w-8 h-8 rounded-full border-4 border-teal-200 border-t-teal-600 animate-spin" />
  </div>
);

const PaymentCancelRedirect = () => {
  const location = useLocation();
  const params = new URLSearchParams(location.search);
  params.set('cancelled', '1');
  return <Navigate to={`/payment/success?${params.toString()}`} replace />;
};

export function App() {
  return (
    <BrowserRouter>
      <ErrorBoundary>
        <ToastProvider>
        <Suspense fallback={<RouteFallback />}>
        <Routes>
          {/* Public Routes */}
          <Route path="/" element={<LandingPage />} />
          <Route path="/landing" element={<LandingPage />} />
          <Route path="/doctors/:doctorId" element={<DoctorPublicProfilePage />} />
          <Route path="/login" element={<LoginPage />} />
          <Route path="/forgot-password" element={<ForgotPasswordPage />} />
          <Route path="/reset-password" element={<ResetPasswordPage />} />
          <Route path="/verify-email" element={<VerifyEmailPage />} />

          {/* OAuth2 Callback — Backend redirect ve day sau khi Google xac thuc thanh cong */}
          <Route path="/oauth2/callback" element={<OAuth2CallbackPage />} />

          {/* Payment Callback & Receipt Verification */}
          <Route element={<ProtectedRoute allowedRoles={['PATIENT', 'ADMIN']} />}>
            <Route path="/payment/stripe-checkout" element={<StripeCheckoutPage />} />
            <Route path="/payment/success" element={<PaymentSuccessPage />} />
            <Route path="/payment/cancel" element={<PaymentCancelRedirect />} />
          </Route>

          {/* Admin Protected Routes */}
          <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
            <Route path="/admin" element={<AdminLayout />}>
              <Route index element={<AdminDashboard />} />
              <Route path="appointments" element={<AppointmentSupervisionPage />} />
              <Route path="triage" element={<TriageSupervisionPage />} />
              <Route path="doctors" element={<DoctorManagementPage />} />
              <Route path="users" element={<UserManagementPage />} />
              <Route path="specialties" element={<SpecialtyManagementPage />} />
              <Route path="audit-logs" element={<AuditLogPage />} />
              <Route path="ai-stats" element={<Navigate to="/admin/ai-cost" replace />} />
              <Route path="ai-cost" element={<AiCostPage />} />
            </Route>
          </Route>

          {/* Doctor Protected Routes */}
          <Route element={<ProtectedRoute allowedRoles={['DOCTOR']} />}>
            <Route path="/doctor" element={<DoctorLayout />}>
              <Route index element={<DoctorDashboard />} />
              <Route path="patients" element={<DoctorPatientRecordsPage />} />
              <Route path="profile" element={<DoctorProfilePage />} />
              <Route path="schedule" element={<DoctorSchedulePage />} />
              <Route path="appointments/:id" element={<DoctorAppointmentDetailPage />} />
            </Route>
          </Route>

          {/* Patient Protected Routes */}
          <Route element={<ProtectedRoute allowedRoles={['PATIENT', 'ADMIN']} />}>
            <Route path="/patient" element={<PatientLayout />}>
              <Route index element={<PatientDashboard />} />
              <Route path="triage" element={<SymptomTriagePage />} />
              <Route path="documents" element={<DocumentSummarizerPage />} />
              <Route path="doctors" element={<DoctorSearchPage />} />
              <Route path="doctors/:doctorId" element={<DoctorPublicProfilePage />} />
              <Route path="history" element={<HealthHistoryPage />} />
              <Route path="profile" element={<PatientProfilePage />} />
              <Route path="appointments/:id" element={<AppointmentDetailPage />} />
            </Route>
          </Route>

          {/* Hybrid Telehealth Video Consultation Room */}
          <Route element={<ProtectedRoute allowedRoles={['PATIENT', 'DOCTOR', 'ADMIN']} />}>
            <Route path="/consultation/:id" element={<ConsultationPage />} />
          </Route>

          {/* Fallback */}
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
        </Suspense>
        </ToastProvider>
      </ErrorBoundary>
    </BrowserRouter>
  );
}

export default App;
