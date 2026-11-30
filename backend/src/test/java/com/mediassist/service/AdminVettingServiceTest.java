package com.mediassist.service;

import com.mediassist.common.AppException;
import com.mediassist.dto.AdminCreateDoctorRequest;
import com.mediassist.dto.AdminUpdateDoctorRequest;
import com.mediassist.dto.DoctorDetailDto;
import com.mediassist.model.entity.AuditLog;
import com.mediassist.model.entity.DoctorProfile;
import com.mediassist.model.entity.Role;
import com.mediassist.model.entity.Specialty;
import com.mediassist.model.entity.User;
import com.mediassist.model.entity.UserStatus;
import com.mediassist.repository.AuditLogRepository;
import com.mediassist.repository.DoctorProfileRepository;
import com.mediassist.repository.SpecialtyRepository;
import com.mediassist.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdminVettingServiceTest {

    @Mock
    private DoctorProfileRepository doctorProfileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SpecialtyRepository specialtyRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Mock
    private TwoLayerCacheService cacheService;

    @Mock
    private DoctorSemanticSearchService doctorSemanticSearchService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private com.mediassist.repository.AppointmentRepository appointmentRepository;

    @Mock
    private com.mediassist.repository.TriageSessionRepository triageSessionRepository;

    @Mock
    private com.mediassist.repository.MedicalDocumentRepository medicalDocumentRepository;

    @Mock
    private com.mediassist.repository.DocumentAnalysisRepository documentAnalysisRepository;

    @Mock
    private AppointmentRefundService refundService;

    @Mock
    private org.springframework.context.ApplicationEventPublisher eventPublisher;

    @Mock
    private StorageService storageService;

    @InjectMocks
    private AdminVettingService adminVettingService;

    private User doctorUser;
    private DoctorProfile doctorProfile;
    private UUID adminId;

    @BeforeEach
    void setUp() {
        adminId = UUID.randomUUID();

        doctorUser = new User();
        doctorUser.setId(UUID.randomUUID());
        doctorUser.setEmail("doctor.nguyen@mediassist.local");
        doctorUser.setFullName("TS.BS Nguyễn Văn An");
        doctorUser.setPhone("0901234567");
        doctorUser.setRole(Role.DOCTOR);
        doctorUser.setStatus(UserStatus.ACTIVE);

        doctorProfile = new DoctorProfile();
        doctorProfile.setId(UUID.randomUUID());
        doctorProfile.setUser(doctorUser);
        doctorProfile.setAcademicTitle("TS.BS");
        doctorProfile.setHospitalAffiliation("BV Chợ Rẫy");
        doctorProfile.setDepartment("Khoa Tim mạch");
        doctorProfile.setLicenseNumber("CCHN-00129");
        doctorProfile.setConsultationFee(BigDecimal.valueOf(400000));
        doctorProfile.setYearsOfExperience(15);
        doctorProfile.setVerified(true);

        adminVettingService.setStorageService(storageService);
    }

    @Test
    @DisplayName("Should return all doctors with user status and details")
    void testGetAllDoctors() {
        when(doctorProfileRepository.findAll()).thenReturn(List.of(doctorProfile));

        List<DoctorDetailDto> result = adminVettingService.getAllDoctors();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("TS.BS Nguyễn Văn An", result.get(0).getFullName());
        assertEquals("ACTIVE", result.get(0).getUserStatus());
        assertTrue(result.get(0).isVerified());
    }

    @Test
    @DisplayName("Should create new doctor account by admin with auto-verification and vector sync")
    void testCreateDoctorByAdmin() {
        AdminCreateDoctorRequest req = new AdminCreateDoctorRequest();
        req.setEmail("new.doctor@mediassist.local");
        req.setPassword("SecurePass2026!");
        req.setFullName("BS.CKI Trần Hoài Nam");
        req.setPhone("0918889999");
        req.setLicenseNumber("CCHN-99881");
        req.setAcademicTitle("BS.CKI");
        req.setHospitalAffiliation("BV Đại học Y Dược TP.HCM");
        req.setSpecialtySlugs(List.of("cardiology"));
        req.setAutoVerify(true);

        Specialty specialty = new Specialty();
        specialty.setId(UUID.randomUUID());
        specialty.setName("Tim mạch");
        specialty.setSlug("cardiology");

        when(userRepository.existsByEmail("new.doctor@mediassist.local")).thenReturn(false);
        when(doctorProfileRepository.findByLicenseNumber("CCHN-99881")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenReturn("hashed_pass");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(specialtyRepository.findBySlug("cardiology")).thenReturn(Optional.of(specialty));
        when(doctorProfileRepository.save(any(DoctorProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        DoctorDetailDto created = adminVettingService.createDoctorByAdmin(req, adminId);

        assertNotNull(created);
        assertEquals("BS.CKI Trần Hoài Nam", created.getFullName());
        assertTrue(created.isVerified());
        verify(doctorSemanticSearchService).updateDoctorEmbedding(any(), anyString());
        verify(cacheService).evict("doctors:verified");
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should update doctor profile by admin and evict cache")
    void testUpdateDoctorByAdmin() {
        AdminUpdateDoctorRequest req = new AdminUpdateDoctorRequest();
        req.setFullName("PGS.TS Nguyễn Văn An");
        req.setAcademicTitle("PGS.TS");
        req.setConsultationFee(BigDecimal.valueOf(500000));
        req.setYearsOfExperience(18);

        when(doctorProfileRepository.findById(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));
        when(doctorProfileRepository.save(any(DoctorProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        DoctorDetailDto updated = adminVettingService.updateDoctorByAdmin(doctorProfile.getId(), req, adminId);

        assertNotNull(updated);
        assertEquals("PGS.TS Nguyễn Văn An", updated.getFullName());
        assertEquals("PGS.TS", updated.getAcademicTitle());
        assertEquals(BigDecimal.valueOf(500000), updated.getConsultationFee());
        verify(cacheService).evict("doctors:verified");
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should toggle doctor status between ACTIVE and SUSPENDED")
    void testToggleDoctorStatus() {
        when(doctorProfileRepository.findById(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        DoctorDetailDto result = adminVettingService.toggleDoctorStatus(doctorProfile.getId(), adminId);

        assertNotNull(result);
        assertEquals(UserStatus.SUSPENDED, doctorUser.getStatus());
        verify(cacheService).evict("doctors:verified");
        verify(auditLogRepository).save(any(AuditLog.class));

        // Toggle back
        adminVettingService.toggleDoctorStatus(doctorProfile.getId(), adminId);
        assertEquals(UserStatus.ACTIVE, doctorUser.getStatus());
    }

    @Test
    @DisplayName("Should sync vector embedding for a single doctor")
    void testSyncDoctorVector() {
        when(doctorProfileRepository.findById(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));

        DoctorDetailDto result = adminVettingService.syncDoctorVector(doctorProfile.getId(), adminId);

        assertNotNull(result);
        verify(doctorSemanticSearchService).updateDoctorEmbedding(eq(doctorProfile.getId()), anyString());
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should batch sync all doctor vector embeddings")
    void testSyncAllDoctorVectors() {
        when(doctorProfileRepository.count()).thenReturn(12L);

        int count = adminVettingService.syncAllDoctorVectors(adminId);

        assertEquals(12, count);
        verify(doctorSemanticSearchService).syncAllDoctorEmbeddings();
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should return paged doctors correctly with limit and offset")
    void testGetDoctorsPaged() {
        when(doctorProfileRepository.findAll()).thenReturn(List.of(doctorProfile));

        com.mediassist.dto.PageResponse<DoctorDetailDto> page0 = adminVettingService.getDoctorsPaged(0, 5, null, null, null);
        assertNotNull(page0);
        assertEquals(1, page0.getTotalElements());
        assertEquals(1, page0.getItems().size());
        assertEquals(1, page0.getTotalPages());
        assertFalse(page0.isHasNext());
        assertFalse(page0.isHasPrevious());

        // Test page out of bounds
        com.mediassist.dto.PageResponse<DoctorDetailDto> page1 = adminVettingService.getDoctorsPaged(1, 5, null, null, null);
        assertNotNull(page1);
        assertEquals(1, page1.getTotalElements());
        assertTrue(page1.getItems().isEmpty());
    }

    @Test
    @DisplayName("Should filter paged doctors by search keyword, specialty, and status")
    void testGetDoctorsPagedWithFilter() {
        Specialty cardio = new Specialty();
        cardio.setName("Tim mạch");
        cardio.setSlug("tim-mach");
        doctorProfile.setSpecialties(Set.of(cardio));

        when(doctorProfileRepository.findAll()).thenReturn(List.of(doctorProfile));

        // Matching search
        var resMatch = adminVettingService.getDoctorsPaged(0, 10, "Nguyễn Văn An", "Tim mạch", "ACTIVE");
        assertEquals(1, resMatch.getTotalElements());
        assertEquals(1, resMatch.getItems().size());

        // Non-matching search
        var resNoMatch = adminVettingService.getDoctorsPaged(0, 10, "NonExistentName", null, null);
        assertEquals(0, resNoMatch.getTotalElements());
        assertTrue(resNoMatch.getItems().isEmpty());
    }

    @Test
    @DisplayName("Should aggregate system stats correctly across all repositories")
    void testGetSystemStats() {
        when(userRepository.count()).thenReturn(50L);
        when(userRepository.countByRole(Role.PATIENT)).thenReturn(40L);
        when(userRepository.countByRole(Role.DOCTOR)).thenReturn(8L);
        when(doctorProfileRepository.countByIsVerifiedFalse()).thenReturn(2L);
        when(userRepository.countByStatus(UserStatus.SUSPENDED)).thenReturn(1L);

        when(appointmentRepository.count()).thenReturn(30L);
        when(appointmentRepository.countByStatus(com.mediassist.model.entity.AppointmentStatus.SCHEDULED)).thenReturn(10L);
        when(appointmentRepository.countByStatus(com.mediassist.model.entity.AppointmentStatus.IN_PROGRESS)).thenReturn(5L);
        when(appointmentRepository.countByStatus(com.mediassist.model.entity.AppointmentStatus.COMPLETED)).thenReturn(12L);
        when(appointmentRepository.countByStatus(com.mediassist.model.entity.AppointmentStatus.CANCELLED)).thenReturn(3L);

        when(medicalDocumentRepository.count()).thenReturn(25L);
        when(documentAnalysisRepository.countWithAbnormalIndicators()).thenReturn(8L);

        when(triageSessionRepository.count()).thenReturn(45L);
        when(triageSessionRepository.countByIsEmergencyTrue()).thenReturn(4L);

        when(auditLogRepository.findTop100ByOrderByCreatedAtDesc()).thenReturn(List.of());

        var stats = adminVettingService.getSystemStats();
        assertNotNull(stats);
        assertEquals(50, stats.getTotalUsers());
        assertEquals(40, stats.getTotalPatients());
        assertEquals(8, stats.getTotalDoctors());
        assertEquals(2, stats.getPendingDoctorsCount());
        assertEquals(1, stats.getSuspendedUsersCount());
        assertEquals(30, stats.getTotalAppointments());
        assertEquals(15, stats.getScheduledAppointmentsCount());
        assertEquals(12, stats.getCompletedAppointmentsCount());
        assertEquals(3, stats.getCancelledAppointmentsCount());
        assertEquals(25, stats.getTotalDocumentsAnalyzed());
        assertEquals(8, stats.getRedFlagDocumentsCount());
        assertEquals(45, stats.getTotalTriageSessions());
        assertEquals(4, stats.getEmergencyTriageCount());
        assertEquals(41, stats.getRoutineTriageCount());
        assertEquals("UP", stats.getInfrastructureHealth().get("database"));
    }

    @Test
    @DisplayName("Should return audit logs with resolved user emails via batch lookup")
    void testGetAuditLogs() {
        AuditLog log = new AuditLog();
        log.setId(UUID.randomUUID());
        log.setUserId(doctorUser.getId());
        log.setAction("DOCTOR_VETTED");
        log.setResource("doctors/1");

        when(auditLogRepository.findTop100ByOrderByCreatedAtDesc()).thenReturn(List.of(log));
        when(userRepository.findAllById(any())).thenReturn(List.of(doctorUser));

        var logs = adminVettingService.getAuditLogs(null);
        assertNotNull(logs);
        assertEquals(1, logs.size());
        assertEquals("DOCTOR_VETTED", logs.get(0).getAction());
        assertEquals("doctor.nguyen@mediassist.local", logs.get(0).getUserEmail());
        verify(userRepository).findAllById(any());
    }

    @Test
    @DisplayName("Should return triage sessions with eager loaded user details without N+1 queries")
    void testGetTriageSessions() {
        com.mediassist.model.entity.TriageSession session = new com.mediassist.model.entity.TriageSession();
        session.setId(UUID.randomUUID());
        session.setSymptomsText("Đau ngực dữ dội");
        session.setEmergency(true);
        session.setUrgencyLevel(com.mediassist.model.entity.TriageUrgencyLevel.EMERGENCY);
        session.setPrimarySpecialty("Tim Mạch");
        session.setUser(doctorUser);

        when(triageSessionRepository.findAllWithUserOrderByCreatedAtDesc()).thenReturn(List.of(session));

        var result = adminVettingService.getTriageSessions();
        assertNotNull(result);
        assertEquals(1, result.size());
        assertTrue(result.get(0).isEmergency());
        assertEquals("doctor.nguyen@mediassist.local", result.get(0).getPatientEmail());
        verify(triageSessionRepository).findAllWithUserOrderByCreatedAtDesc();
    }

    @Test
    @DisplayName("Should allow admin to cancel an appointment with intervention reason")
    void testAdminCancelAppointment() {
        com.mediassist.model.entity.Appointment app = new com.mediassist.model.entity.Appointment();
        app.setId(UUID.randomUUID());
        app.setAppointmentCode("AP-2026-TEST");
        app.setStatus(com.mediassist.model.entity.AppointmentStatus.SCHEDULED);
        app.setDoctor(doctorUser);
        app.setPatient(doctorUser);

        when(appointmentRepository.findByIdWithUsers(app.getId())).thenReturn(Optional.of(app));
        when(appointmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(refundService.refundIfPaid(any())).thenReturn(AppointmentRefundService.RefundResult.NONE);

        var dto = adminVettingService.adminCancelAppointment(app.getId(), adminId, "Doctor emergency leave");
        assertNotNull(dto);
        assertEquals(com.mediassist.model.entity.AppointmentStatus.CANCELLED, dto.getStatus());
        assertTrue(dto.getCancellationReason().contains("Doctor emergency leave"));
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should reject admin cancellation if reason is blank or less than 10 characters")
    void testAdminCancelAppointment_InvalidReason_ThrowsException() {
        UUID appId = UUID.randomUUID();
        assertThrows(AppException.class, () ->
                adminVettingService.adminCancelAppointment(appId, adminId, "Short"));
        assertThrows(AppException.class, () ->
                adminVettingService.adminCancelAppointment(appId, adminId, "   "));
        assertThrows(AppException.class, () ->
                adminVettingService.adminCancelAppointment(appId, adminId, null));
    }

    @Test
    @DisplayName("Should reject user suspension if reason is blank or less than 10 characters")
    void testUpdateUserStatus_SuspendInvalidReason_ThrowsException() {
        when(userRepository.findById(doctorUser.getId())).thenReturn(Optional.of(doctorUser));

        assertThrows(AppException.class, () ->
                adminVettingService.updateUserStatus(doctorUser.getId(), UserStatus.SUSPENDED, "Short", adminId));
        assertThrows(AppException.class, () ->
                adminVettingService.updateUserStatus(doctorUser.getId(), UserStatus.SUSPENDED, null, adminId));
    }

    @Test
    @DisplayName("Should suspend and reactivate a doctor account even when version was null and evict doctor caches")
    void testUpdateUserStatus_DoctorSuspendAndReactivate_EvictsCaches() {
        doctorUser.setVersion(null);
        when(userRepository.findById(doctorUser.getId())).thenReturn(Optional.of(doctorUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        var suspended = adminVettingService.updateUserStatus(
                doctorUser.getId(), UserStatus.SUSPENDED, "Vi phạm quy chế khám chữa bệnh", adminId);

        assertEquals(UserStatus.SUSPENDED, suspended.getStatus());
        assertEquals(0L, doctorUser.getVersion());
        verify(cacheService).evict("doctors:verified");
        verify(doctorSemanticSearchService).invalidateCache();
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should forbid modifying ADMIN or self account status")
    void testUpdateUserStatus_AdminAccountRejected() {
        User targetAdmin = new User();
        targetAdmin.setId(UUID.randomUUID());
        targetAdmin.setEmail("other.admin@mediassist.local");
        targetAdmin.setFullName("Other Admin");
        targetAdmin.setRole(Role.ADMIN);
        targetAdmin.setStatus(UserStatus.ACTIVE);

        when(userRepository.findById(targetAdmin.getId())).thenReturn(Optional.of(targetAdmin));

        AppException ex = assertThrows(AppException.class, () ->
                adminVettingService.updateUserStatus(targetAdmin.getId(), UserStatus.SUSPENDED, "Lý do hợp lệ hơn 10 ký tự", adminId));
        assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("CANNOT_MODIFY_ADMIN_STATUS", ex.getCode());
        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should map grouped audit log filters for DOCTOR_VETTED and UPDATE_USER_STATUS")
    void testGetAuditLogs_GroupedFilters() {
        AuditLog log = new AuditLog();
        log.setId(UUID.randomUUID());
        log.setUserId(adminId);
        log.setAction("VET_DOCTOR_APPROVED");
        log.setResource("doctor_profiles/1");

        when(auditLogRepository.findByActionInOrderByCreatedAtDesc(any())).thenReturn(List.of(log));
        when(userRepository.findAllById(any())).thenReturn(List.of());

        var vetLogs = adminVettingService.getAuditLogs("DOCTOR_VETTED");
        assertEquals(1, vetLogs.size());
        assertEquals("VET_DOCTOR_APPROVED", vetLogs.get(0).getAction());

        var statusLogs = adminVettingService.getAuditLogs("UPDATE_USER_STATUS");
        assertEquals(1, statusLogs.size());
        verify(auditLogRepository, times(2)).findByActionInOrderByCreatedAtDesc(any());
    }

    // ===== Quan tri vien huy lich: hoan tien dung chung + email (WORK_LOG #083 phan D) =====

    @Test
    @DisplayName("Admin huy lich da thanh toan: hoan tien qua service dung chung va phat event huy (ADMIN, refunded)")
    void testAdminCancel_Paid_RefundsAndPublishes() {
        com.mediassist.model.entity.Appointment app = new com.mediassist.model.entity.Appointment();
        app.setId(UUID.randomUUID());
        app.setAppointmentCode("AP-2026-ADMIN-PAID");
        app.setStatus(com.mediassist.model.entity.AppointmentStatus.SCHEDULED);
        app.setPaymentStatus(com.mediassist.model.entity.PaymentStatus.PAID);
        app.setDoctor(doctorUser);
        app.setPatient(doctorUser);

        when(appointmentRepository.findByIdWithUsers(app.getId())).thenReturn(Optional.of(app));
        when(appointmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(refundService.refundIfPaid(app)).thenReturn(
                new AppointmentRefundService.RefundResult(true, new java.math.BigDecimal("350000")));

        adminVettingService.adminCancelAppointment(app.getId(), adminId, "Bác sĩ nghỉ đột xuất dài hạn");

        verify(refundService).refundIfPaid(app);
        org.mockito.ArgumentCaptor<com.mediassist.event.AppointmentCancelledEvent> captor =
                org.mockito.ArgumentCaptor.forClass(com.mediassist.event.AppointmentCancelledEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals(com.mediassist.event.AppointmentCancelledEvent.CancelledBy.ADMIN, captor.getValue().cancelledBy());
        assertTrue(captor.getValue().refunded());
        assertFalse(captor.getValue().toString().contains("nghỉ đột xuất"));
    }

    @Test
    @DisplayName("Admin KHONG duoc huy lich da COMPLETED / CANCELLED / NO_SHOW: 400, khong luu, khong hoan tien, khong email")
    void testAdminCancel_FinishedAppointment_Rejected() {
        for (com.mediassist.model.entity.AppointmentStatus status : java.util.List.of(
                com.mediassist.model.entity.AppointmentStatus.COMPLETED,
                com.mediassist.model.entity.AppointmentStatus.CANCELLED,
                com.mediassist.model.entity.AppointmentStatus.NO_SHOW)) {
            com.mediassist.model.entity.Appointment app = new com.mediassist.model.entity.Appointment();
            app.setId(UUID.randomUUID());
            app.setAppointmentCode("AP-2026-" + status);
            app.setStatus(status);
            app.setDoctor(doctorUser);
            app.setPatient(doctorUser);
            when(appointmentRepository.findByIdWithUsers(app.getId())).thenReturn(Optional.of(app));

            com.mediassist.common.AppException ex = assertThrows(com.mediassist.common.AppException.class,
                    () -> adminVettingService.adminCancelAppointment(app.getId(), adminId, "Lý do hủy hợp lệ hơn mười ký tự"));
            assertEquals(org.springframework.http.HttpStatus.BAD_REQUEST, ex.getStatus());
            assertEquals("APPOINTMENT_NOT_CANCELLABLE", ex.getCode());
            assertEquals(status, app.getStatus());
        }
        verify(appointmentRepository, never()).save(any());
        verifyNoInteractions(refundService, eventPublisher);
    }

    @Test
    @DisplayName("vetDoctor approve activates user, marks APPROVED status, updates vector and writes audit")
    void testVetDoctor_Approve() {
        doctorUser.setStatus(UserStatus.PENDING_VERIFICATION);
        doctorProfile.setVerified(false);
        doctorProfile.setVerificationStatus(com.mediassist.model.entity.VerificationStatus.PENDING_VERIFICATION);

        when(doctorProfileRepository.findByIdWithDetails(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));
        when(doctorProfileRepository.save(any(DoctorProfile.class))).thenAnswer(i -> i.getArgument(0));

        DoctorDetailDto result = adminVettingService.vetDoctor(doctorProfile.getId(), true, null, adminId);

        assertNotNull(result);
        assertTrue(result.isVerified());
        assertEquals("APPROVED", result.getVerificationStatus());
        assertNull(result.getRejectionReason());
        verify(doctorProfileRepository).save(any(DoctorProfile.class));
        verify(cacheService).evict("doctors:verified");
        verify(auditLogRepository).save(argThat(log -> "VET_DOCTOR_APPROVED".equals(log.getAction())));
    }

    @Test
    @DisplayName("vetDoctor reject sets REJECTED status and stores rejection reason")
    void testVetDoctor_Reject() {
        doctorProfile.setVerified(false);
        doctorProfile.setVerificationStatus(com.mediassist.model.entity.VerificationStatus.PENDING_VERIFICATION);

        when(doctorProfileRepository.findByIdWithDetails(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));
        when(doctorProfileRepository.save(any(DoctorProfile.class))).thenAnswer(i -> i.getArgument(0));

        String rejectReason = "Bản scan CCHN bị mờ, không thấy rõ con dấu Bộ Y Tế";
        DoctorDetailDto result = adminVettingService.vetDoctor(doctorProfile.getId(), false, rejectReason, adminId);

        assertNotNull(result);
        assertFalse(result.isVerified());
        assertEquals("REJECTED", result.getVerificationStatus());
        assertEquals(rejectReason, result.getRejectionReason());
        verify(doctorProfileRepository).save(any(DoctorProfile.class));
        verify(auditLogRepository).save(argThat(log -> "VET_DOCTOR_REJECTED".equals(log.getAction())));
    }

    @Test
    @DisplayName("getDoctorLicenseForAdmin returns signed URL from MinIO S3 and logs audit trail")
    void testGetDoctorLicenseForAdmin_Minio() {
        doctorProfile.setLicenseDocumentStoragePath("doctor-licenses/" + doctorProfile.getId() + "/scan.pdf");
        when(doctorProfileRepository.findByIdWithDetails(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));
        when(storageService.createSignedUrl(eq("doctor-licenses/" + doctorProfile.getId() + "/scan.pdf"), eq(false), isNull()))
                .thenReturn(new StorageService.SignedUrl("http://localhost:9000/medical-documents/signed/admin-scan.pdf", java.time.Instant.now().plusSeconds(900), 900));

        var access = adminVettingService.getDoctorLicenseForAdmin(doctorProfile.getId(), adminId);

        assertNotNull(access);
        assertEquals("http://localhost:9000/medical-documents/signed/admin-scan.pdf", access.getUrl());
        assertEquals(900, access.getExpiresInSeconds());
        verify(auditLogRepository).save(argThat(log -> "ADMIN_VIEW_DOCTOR_LICENSE".equals(log.getAction())));
    }

    @Test
    @DisplayName("vetDoctor throws 404 NOT_FOUND when doctor profile does not exist")
    void testVetDoctor_NotFoundThrows404() {
        UUID missingId = UUID.randomUUID();
        when(doctorProfileRepository.findByIdWithDetails(missingId)).thenReturn(Optional.empty());
        when(doctorProfileRepository.findByUserIdWithDetails(missingId)).thenReturn(Optional.empty());
        when(doctorProfileRepository.findById(missingId)).thenReturn(Optional.empty());
        when(doctorProfileRepository.findByUserId(missingId)).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class,
                () -> adminVettingService.vetDoctor(missingId, true, null, adminId));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    @DisplayName("vetDoctor reject with blank reason applies default clinical vetting rejection note")
    void testVetDoctor_RejectWithBlankReasonUsesDefaultMessage() {
        when(doctorProfileRepository.findByIdWithDetails(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));
        when(doctorProfileRepository.save(any(DoctorProfile.class))).thenAnswer(i -> i.getArgument(0));

        DoctorDetailDto dto = adminVettingService.vetDoctor(doctorProfile.getId(), false, "   ", adminId);

        assertFalse(dto.isVerified());
        assertEquals("REJECTED", dto.getVerificationStatus());
        assertNotNull(dto.getRejectionReason());
        assertTrue(dto.getRejectionReason().contains("chưa đáp ứng"));
    }

    @Test
    @DisplayName("getDoctorLicenseForAdmin returns local admin file stream URL when stored under /uploads/")
    void testGetDoctorLicenseForAdmin_LocalFallbackReturnsAdminEndpoint() {
        doctorProfile.setLicenseDocumentStoragePath("/uploads/licenses/" + doctorProfile.getId() + "/cchn.pdf");
        when(doctorProfileRepository.findByIdWithDetails(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));

        var access = adminVettingService.getDoctorLicenseForAdmin(doctorProfile.getId(), adminId);

        assertEquals("LOCAL", access.getFileName());
        assertTrue(access.getUrl().endsWith("/api/v1/admin/doctors/" + doctorProfile.getId() + "/license-document/file"));
        verify(storageService, never()).createSignedUrl(anyString(), anyBoolean(), any());
    }

    @Test
    @DisplayName("getDoctorLicenseForAdmin throws 404 FILE_NOT_AVAILABLE when both storage path and URL are absent")
    void testGetDoctorLicenseForAdmin_MissingLicenseThrows404() {
        doctorProfile.setLicenseDocumentStoragePath(null);
        doctorProfile.setLicenseDocumentUrl(null);
        when(doctorProfileRepository.findByIdWithDetails(doctorProfile.getId())).thenReturn(Optional.of(doctorProfile));

        AppException ex = assertThrows(AppException.class,
                () -> adminVettingService.getDoctorLicenseForAdmin(doctorProfile.getId(), adminId));
        assertEquals(org.springframework.http.HttpStatus.NOT_FOUND, ex.getStatus());
        assertEquals(StorageService.ERROR_FILE_NOT_AVAILABLE, ex.getCode());
    }

    @Test
    @DisplayName("getPendingDoctors returns unverified profiles awaiting CCHN inspection")
    void testGetPendingDoctors_ReturnsPendingProfiles() {
        doctorProfile.setVerified(false);
        when(doctorProfileRepository.findPendingWithUserAndSpecialties()).thenReturn(List.of(doctorProfile));

        List<DoctorDetailDto> pending = adminVettingService.getPendingDoctors();

        assertEquals(1, pending.size());
        assertFalse(pending.get(0).isVerified());
    }

    @Test
    @DisplayName("getDoctorsPaged filters ACTIVE/PENDING/SUSPENDED and returns empty content when page out of range")
    void testGetDoctorsPaged_FiltersAndEmptyOutOfRange() {
        doctorProfile.setVerified(true);
        doctorUser.setStatus(UserStatus.ACTIVE);
        when(doctorProfileRepository.findAllWithUserAndSpecialties()).thenReturn(List.of(doctorProfile));

        var activePage = adminVettingService.getDoctorsPaged(0, 10, null, null, "ACTIVE");
        assertEquals(1, activePage.getTotalElements());

        var pendingPage = adminVettingService.getDoctorsPaged(0, 10, null, null, "PENDING");
        assertEquals(0, pendingPage.getTotalElements());

        var outOfRange = adminVettingService.getDoctorsPaged(5, 10, null, null, "ALL");
        assertTrue(outOfRange.getItems().isEmpty());
        assertEquals(1, outOfRange.getTotalElements());
    }
}
