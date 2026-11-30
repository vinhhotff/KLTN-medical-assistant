package com.mediassist;

import com.mediassist.common.AppException;
import com.mediassist.dto.DoctorDetailDto;
import com.mediassist.dto.DoctorSlotDto;
import com.mediassist.dto.UpdateDoctorProfileRequest;
import com.mediassist.model.entity.*;
import com.mediassist.repository.AppointmentRepository;
import com.mediassist.repository.DoctorProfileRepository;
import com.mediassist.repository.SpecialtyRepository;
import com.mediassist.repository.UserRepository;
import com.mediassist.service.DoctorSemanticSearchService;
import com.mediassist.service.DoctorService;
import com.mediassist.service.TwoLayerCacheService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DoctorServiceTest {

    @Mock
    private DoctorProfileRepository doctorProfileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SpecialtyRepository specialtyRepository;

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private TwoLayerCacheService cacheService;

    @Mock
    private DoctorSemanticSearchService doctorSemanticSearchService;

    @Mock
    private com.mediassist.repository.DoctorScheduleSlotRepository doctorScheduleSlotRepository;

    @Mock
    private com.mediassist.repository.PatientProfileRepository patientProfileRepository;

    @Mock
    private com.mediassist.service.StorageService storageService;

    @Mock
    private com.mediassist.repository.AuditLogRepository auditLogRepository;

    private DoctorService doctorService;

    private UUID doctorUserId;
    private UUID doctorProfileId;
    private User doctorUser;
    private DoctorProfile doctorProfile;
    private Specialty cardiologySpecialty;

    @BeforeEach
    void setUp() {
        doctorService = new DoctorService(
                doctorProfileRepository,
                userRepository,
                specialtyRepository,
                appointmentRepository,
                cacheService,
                doctorSemanticSearchService,
                doctorScheduleSlotRepository,
                patientProfileRepository,
                storageService,
                auditLogRepository
        );

        doctorUserId = UUID.randomUUID();
        doctorProfileId = UUID.randomUUID();

        doctorUser = User.builder()
                .id(doctorUserId)
                .email("dr.an@mediassist.local")
                .fullName("TS.BS Nguyễn Văn An")
                .phone("0912345678")
                .role(Role.DOCTOR)
                .status(UserStatus.ACTIVE)
                .build();

        cardiologySpecialty = new Specialty();
        cardiologySpecialty.setId(UUID.randomUUID());
        cardiologySpecialty.setName("Tim Mạch");
        cardiologySpecialty.setSlug("cardiology");

        doctorProfile = new DoctorProfile();
        doctorProfile.setId(doctorProfileId);
        doctorProfile.setUser(doctorUser);
        doctorProfile.setBio("Chuyên gia tim mạch hàng đầu");
        doctorProfile.setLicenseNumber("CCHN-001");
        doctorProfile.setConsultationFee(BigDecimal.valueOf(350000));
        doctorProfile.setYearsOfExperience(15);
        doctorProfile.setVerified(true);
        doctorProfile.setSpecialties(new HashSet<>(List.of(cardiologySpecialty)));
    }

    @Test
    @DisplayName("getVerifiedDoctors returns cached doctors on L1/L2 cache hit without querying DB")
    void testGetVerifiedDoctors_CacheHit() {
        DoctorDetailDto cachedDto = DoctorDetailDto.fromEntity(doctorProfile);
        when(cacheService.get(eq("doctors:verified"), eq(DoctorDetailDto[].class)))
                .thenReturn(new DoctorDetailDto[]{cachedDto});

        List<DoctorDetailDto> result = doctorService.getVerifiedDoctors();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("TS.BS Nguyễn Văn An", result.get(0).getFullName());
        verifyNoInteractions(doctorProfileRepository);
    }

    @Test
    @DisplayName("getVerifiedDoctors queries DB with JOIN FETCH and stores into Two-Layer Cache on cache miss")
    void testGetVerifiedDoctors_CacheMiss() {
        when(cacheService.get(eq("doctors:verified"), eq(DoctorDetailDto[].class))).thenReturn(null);
        when(doctorProfileRepository.findAllVerifiedWithUserAndSpecialties())
                .thenReturn(List.of(doctorProfile));

        List<DoctorDetailDto> result = doctorService.getVerifiedDoctors();

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("TS.BS Nguyễn Văn An", result.get(0).getFullName());

        verify(doctorProfileRepository, times(1)).findAllVerifiedWithUserAndSpecialties();
        verify(cacheService, times(1)).set(eq("doctors:verified"), any(DoctorDetailDto[].class), eq(600L));
    }

    @Test
    @DisplayName("getDoctorById returns doctor detail DTO when profile exists")
    void testGetDoctorById_Success() {
        when(doctorProfileRepository.findByUserIdWithDetails(doctorUserId))
                .thenReturn(Optional.of(doctorProfile));

        DoctorDetailDto dto = doctorService.getDoctorById(doctorUserId);

        assertNotNull(dto);
        assertEquals("TS.BS Nguyễn Văn An", dto.getFullName());
        assertEquals("Chuyên gia tim mạch hàng đầu", dto.getBio());
    }

    @Test
    @DisplayName("getDoctorById throws 404 when doctor does not exist")
    void testGetDoctorById_NotFound() {
        when(doctorProfileRepository.findByUserIdWithDetails(any())).thenReturn(Optional.empty());
        when(doctorProfileRepository.findByIdWithDetails(any())).thenReturn(Optional.empty());
        when(doctorProfileRepository.findByUserId(any())).thenReturn(Optional.empty());
        when(doctorProfileRepository.findById(any())).thenReturn(Optional.empty());

        AppException ex = assertThrows(AppException.class, () -> doctorService.getDoctorById(UUID.randomUUID()));
        assertEquals(HttpStatus.NOT_FOUND, ex.getStatus());
    }

    @Test
    @DisplayName("getAvailableSlots excludes booked appointment slots and marks available slots")
    void testGetAvailableSlots() {
        LocalDate testWorkDate = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        when(doctorProfileRepository.findByUserIdWithDetails(doctorUserId)).thenReturn(Optional.of(doctorProfile));

        Appointment bookedAppt = Appointment.builder()
                .patient(doctorUser)
                .doctor(doctorUser)
                .scheduledStart(testWorkDate.atTime(8, 0))
                .scheduledEnd(testWorkDate.atTime(8, 30))
                .status(AppointmentStatus.SCHEDULED)
                .build();

        when(appointmentRepository.findActiveAppointmentsByDoctorAndRange(eq(doctorUserId), any(), any()))
                .thenReturn(List.of(bookedAppt));

        List<DoctorSlotDto> slots = doctorService.getAvailableSlots(doctorUserId, testWorkDate);

        assertNotNull(slots);
        assertFalse(slots.isEmpty());

        DoctorSlotDto firstSlot = slots.stream()
                .filter(s -> s.getStartTime().equals(LocalTime.of(8, 0)))
                .findFirst()
                .orElse(null);
        assertNotNull(firstSlot);
        assertFalse(firstSlot.isAvailable());

        DoctorSlotDto secondSlot = slots.stream()
                .filter(s -> s.getStartTime().equals(LocalTime.of(8, 30)))
                .findFirst()
                .orElse(null);
        assertNotNull(secondSlot);
        assertTrue(secondSlot.isAvailable());
    }

    @Test
    @DisplayName("getAvailableSlots uses interval overlap to disable slots spanning an appointment")
    void testGetAvailableSlots_IntervalOverlap() {
        LocalDate testWorkDate = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        when(doctorProfileRepository.findByUserIdWithDetails(doctorUserId)).thenReturn(Optional.of(doctorProfile));

        // Cuộc hẹn kéo dài 45 phút từ 08:15 đến 09:00 -> giao thoa cả slot 08:00-08:30 và 08:30-09:00
        Appointment overlappingAppt = Appointment.builder()
                .patient(doctorUser)
                .doctor(doctorUser)
                .scheduledStart(testWorkDate.atTime(8, 15))
                .scheduledEnd(testWorkDate.atTime(9, 0))
                .status(AppointmentStatus.SCHEDULED)
                .build();

        when(appointmentRepository.findActiveAppointmentsByDoctorAndRange(eq(doctorUserId), any(), any()))
                .thenReturn(List.of(overlappingAppt));

        List<DoctorSlotDto> slots = doctorService.getAvailableSlots(doctorUserId, testWorkDate);

        assertNotNull(slots);
        DoctorSlotDto slot800 = slots.stream().filter(s -> s.getStartTime().equals(LocalTime.of(8, 0))).findFirst().orElse(null);
        DoctorSlotDto slot830 = slots.stream().filter(s -> s.getStartTime().equals(LocalTime.of(8, 30))).findFirst().orElse(null);
        DoctorSlotDto slot900 = slots.stream().filter(s -> s.getStartTime().equals(LocalTime.of(9, 0))).findFirst().orElse(null);

        assertNotNull(slot800);
        assertFalse(slot800.isAvailable(), "Slot 08:00-08:30 should be unavailable due to overlap with 08:15-09:00");
        assertNotNull(slot830);
        assertFalse(slot830.isAvailable(), "Slot 08:30-09:00 should be unavailable due to overlap with 08:15-09:00");
        assertNotNull(slot900);
        assertTrue(slot900.isAvailable(), "Slot 09:00-09:30 should be available");
    }

    @Test
    @DisplayName("updateDoctorProfile updates details, evicts verified cache, and syncs vector embedding")
    void testUpdateDoctorProfile_VerifiedDoctorSyncsVector() {
        when(doctorProfileRepository.findByUserIdWithDetails(doctorUserId)).thenReturn(Optional.of(doctorProfile));
        when(doctorProfileRepository.save(any(DoctorProfile.class))).thenAnswer(i -> i.getArgument(0));

        UpdateDoctorProfileRequest req = new UpdateDoctorProfileRequest();
        req.setBio("Chuyên gia tim mạch và can thiệp mạch vành 20 năm kinh nghiệm");
        req.setConsultationFee(BigDecimal.valueOf(400000));
        req.setYearsOfExperience(20);

        DoctorDetailDto updatedDto = doctorService.updateDoctorProfile(doctorUserId, req);

        assertNotNull(updatedDto);
        assertEquals(BigDecimal.valueOf(400000), updatedDto.getConsultationFee());
        assertEquals(20, updatedDto.getYearsOfExperience());

        verify(cacheService, times(1)).evict("doctors:verified");
        verify(doctorSemanticSearchService, times(1)).updateDoctorEmbedding(eq(doctorProfileId), anyString());
    }

    @Test
    @DisplayName("getDoctorStats calculates today and lifetime clinical metrics correctly")
    void testGetDoctorStats_ComputesRealTimeMetricsCorrectly() {
        when(doctorProfileRepository.findByUserIdWithDetails(doctorUserId)).thenReturn(Optional.of(doctorProfile));

        // Create appointments: 1 completed today (350k), 1 scheduled today, 1 in-progress today, 1 completed in past (300k)
        Appointment apt1 = Appointment.builder()
                .id(UUID.randomUUID())
                .doctor(doctorUser)
                .status(AppointmentStatus.COMPLETED)
                .feeAmount(BigDecimal.valueOf(350000))
                .scheduledStart(java.time.LocalDateTime.now())
                .scheduledEnd(java.time.LocalDateTime.now().plusMinutes(30))
                .build();

        Appointment apt2 = Appointment.builder()
                .id(UUID.randomUUID())
                .doctor(doctorUser)
                .status(AppointmentStatus.SCHEDULED)
                .feeAmount(BigDecimal.valueOf(350000))
                .scheduledStart(java.time.LocalDateTime.now().plusHours(1))
                .scheduledEnd(java.time.LocalDateTime.now().plusHours(1).plusMinutes(30))
                .build();

        Appointment apt3 = Appointment.builder()
                .id(UUID.randomUUID())
                .doctor(doctorUser)
                .status(AppointmentStatus.IN_PROGRESS)
                .feeAmount(BigDecimal.valueOf(350000))
                .scheduledStart(java.time.LocalDateTime.now())
                .scheduledEnd(java.time.LocalDateTime.now().plusMinutes(30))
                .build();

        Appointment apt4 = Appointment.builder()
                .id(UUID.randomUUID())
                .doctor(doctorUser)
                .status(AppointmentStatus.COMPLETED)
                .feeAmount(BigDecimal.valueOf(300000))
                .scheduledStart(java.time.LocalDateTime.now().minusDays(5))
                .scheduledEnd(java.time.LocalDateTime.now().minusDays(5).plusMinutes(30))
                .build();

        when(appointmentRepository.countActiveAppointmentsByDoctorAndDateRange(eq(doctorUserId), any(), any()))
                .thenReturn(3L);
        when(appointmentRepository.countByDoctorStatusAndRange(eq(doctorUserId), eq(AppointmentStatus.SCHEDULED), any(), any()))
                .thenReturn(1L);
        when(appointmentRepository.countByDoctorStatusAndRange(eq(doctorUserId), eq(AppointmentStatus.IN_PROGRESS), any(), any()))
                .thenReturn(1L);
        when(appointmentRepository.countByDoctorStatusAndRange(eq(doctorUserId), eq(AppointmentStatus.COMPLETED), any(), any()))
                .thenReturn(1L);
        when(appointmentRepository.countByDoctorIdAndStatus(eq(doctorUserId), eq(AppointmentStatus.COMPLETED)))
                .thenReturn(2L);
        when(appointmentRepository.countByDoctorId(eq(doctorUserId)))
                .thenReturn(4L);
        when(appointmentRepository.sumTodayRevenue(eq(doctorUserId), any(), any()))
                .thenReturn(BigDecimal.valueOf(350000));
        when(appointmentRepository.sumLifetimeRevenue(eq(doctorUserId)))
                .thenReturn(BigDecimal.valueOf(650000));

        com.mediassist.dto.DoctorStatsDto stats = doctorService.getDoctorStats(doctorUserId);

        assertNotNull(stats);
        assertEquals(3, stats.getTodayAppointmentsCount());
        assertEquals(1, stats.getTodayWaitingCount());
        assertEquals(1, stats.getTodayInProgressCount());
        assertEquals(1, stats.getTodayCompletedCount());
        assertEquals(2, stats.getTotalCompletedCount());
        assertEquals(4, stats.getTotalAppointmentsCount());
        assertEquals(BigDecimal.valueOf(350000), stats.getTodayRevenue());
        assertEquals(BigDecimal.valueOf(650000), stats.getLifetimeRevenue());
        assertEquals(4.9, stats.getDoctorRating());
    }

    @Test
    @DisplayName("getDoctorSchedules initializes default schedule slots when none exist")
    void testGetDoctorSchedules_InitializesDefaultsWhenEmpty() {
        when(doctorProfileRepository.findByUserIdWithDetails(doctorUserId)).thenReturn(Optional.of(doctorProfile));
        when(doctorScheduleSlotRepository.findByDoctorProfileIdAndIsActiveTrue(doctorProfileId)).thenReturn(Collections.emptyList());
        when(doctorScheduleSlotRepository.saveAll(anyList())).thenAnswer(i -> i.getArgument(0));

        List<com.mediassist.dto.DoctorScheduleConfigDto> schedules = doctorService.getDoctorSchedules(doctorUserId);

        assertNotNull(schedules);
        assertFalse(schedules.isEmpty());
        verify(doctorScheduleSlotRepository, times(1)).saveAll(anyList());
    }

    @Test
    @DisplayName("getDoctorPatients groups appointments by patient and attaches profile data")
    void testGetDoctorPatients() {
        UUID patientId = UUID.randomUUID();
        User patientUser = User.builder()
                .id(patientId)
                .fullName("Trần Thị Bình")
                .email("binh@gmail.com")
                .phone("0988776655")
                .role(Role.PATIENT)
                .build();

        Appointment apt = Appointment.builder()
                .id(UUID.randomUUID())
                .patient(patientUser)
                .doctor(doctorUser)
                .status(AppointmentStatus.COMPLETED)
                .scheduledStart(java.time.LocalDateTime.now().minusDays(1))
                .scheduledEnd(java.time.LocalDateTime.now().minusDays(1).plusMinutes(30))
                .build();
        apt.setIcd10Code("I10");
        apt.setIcd10Name("Tăng huyết áp");

        when(appointmentRepository.findByDoctorIdWithUsersOrderByScheduledStartDesc(doctorUserId))
                .thenReturn(List.of(apt));

        PatientProfile pp = new PatientProfile();
        pp.setPatientCode("BN-2026-0001");
        pp.setBloodGroup("A+");
        pp.setGender("FEMALE");
        pp.setAllergies("Dị ứng Penicillin");
        when(patientProfileRepository.findByUserId(patientId)).thenReturn(Optional.of(pp));

        List<com.mediassist.dto.DoctorPatientItemDto> result = doctorService.getDoctorPatients(doctorUserId);

        assertNotNull(result);
        assertEquals(1, result.size());
        assertEquals("Trần Thị Bình", result.get(0).getFullName());
        assertEquals("BN-2026-0001", result.get(0).getPatientCode());
        assertEquals("Dị ứng Penicillin", result.get(0).getAllergies());
        assertEquals("I10", result.get(0).getLastIcd10Code());
    }

    @Test
    @DisplayName("callNextPatient advances earliest SCHEDULED appointment to IN_PROGRESS when no CHECKED_IN")
    void testCallNextPatient_AdvancesScheduled() {
        UUID patientId = UUID.randomUUID();
        User patientUser = User.builder()
                .id(patientId)
                .fullName("Lê Văn Cường")
                .email("cuong@gmail.com")
                .role(Role.PATIENT)
                .build();

        Appointment apt = Appointment.builder()
                .id(UUID.randomUUID())
                .appointmentCode("AP-2026-01")
                .patient(patientUser)
                .doctor(doctorUser)
                .status(AppointmentStatus.SCHEDULED)
                .scheduledStart(java.time.LocalDateTime.now())
                .scheduledEnd(java.time.LocalDateTime.now().plusMinutes(30))
                .build();

        when(appointmentRepository.findTodayAppointmentsByDoctorWithUsers(eq(doctorUserId), any(), any()))
                .thenReturn(List.of(apt));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        com.mediassist.dto.AppointmentDto result = doctorService.callNextPatient(doctorUserId);

        assertNotNull(result);
        assertEquals(AppointmentStatus.IN_PROGRESS, result.getStatus());
        assertEquals("Lê Văn Cường", result.getPatientName());
        verify(appointmentRepository, times(1)).save(any(Appointment.class));
    }

    @Test
    @DisplayName("callNextPatient prioritizes CHECKED_IN appointment over SCHEDULED")
    void testCallNextPatient_PrioritizesCheckedInOverScheduled() {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();
        User patient1 = User.builder().id(p1).fullName("Bệnh Nhân Đến Trước (Chưa Check-in)").email("p1@gmail.com").role(Role.PATIENT).build();
        User patient2 = User.builder().id(p2).fullName("Bệnh Nhân Đã Check-in").email("p2@gmail.com").role(Role.PATIENT).build();

        Appointment scheduledAppt = Appointment.builder()
                .id(UUID.randomUUID())
                .appointmentCode("AP-SCHEDULED")
                .patient(patient1)
                .doctor(doctorUser)
                .status(AppointmentStatus.SCHEDULED)
                .scheduledStart(java.time.LocalDateTime.now().plusMinutes(10))
                .scheduledEnd(java.time.LocalDateTime.now().plusMinutes(40))
                .build();

        Appointment checkedInAppt = Appointment.builder()
                .id(UUID.randomUUID())
                .appointmentCode("AP-CHECKEDIN")
                .patient(patient2)
                .doctor(doctorUser)
                .status(AppointmentStatus.CHECKED_IN)
                .scheduledStart(java.time.LocalDateTime.now().plusMinutes(20))
                .scheduledEnd(java.time.LocalDateTime.now().plusMinutes(50))
                .build();

        when(appointmentRepository.findTodayAppointmentsByDoctorWithUsers(eq(doctorUserId), any(), any()))
                .thenReturn(List.of(scheduledAppt, checkedInAppt));
        when(appointmentRepository.findNextByStatusWithLock(eq(doctorUserId), eq(AppointmentStatus.CHECKED_IN), any(), any(), any()))
                .thenReturn(List.of(checkedInAppt));
        when(appointmentRepository.save(any(Appointment.class))).thenAnswer(i -> i.getArgument(0));

        com.mediassist.dto.AppointmentDto result = doctorService.callNextPatient(doctorUserId);

        assertNotNull(result);
        assertEquals(AppointmentStatus.IN_PROGRESS, result.getStatus());
        assertEquals("Bệnh Nhân Đã Check-in", result.getPatientName());
        assertEquals("AP-CHECKEDIN", result.getAppointmentCode());
    }

    @Test
    @DisplayName("uploadDoctorLicense uploads file to MinIO S3, updates profile and writes audit log")
    void testUploadDoctorLicense_Success() {
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile(
                "file", "cchn_scan.pdf", "application/pdf", "%PDF-1.4 test cchn bytes".getBytes()
        );

        when(doctorProfileRepository.findByUserIdWithDetails(doctorUserId)).thenReturn(Optional.of(doctorProfile));
        when(storageService.uploadDoctorLicense(any(), eq("cchn_scan.pdf"), eq("application/pdf"), eq(doctorProfileId)))
                .thenReturn("doctor-licenses/" + doctorProfileId + "/xyz_cchn_scan.pdf");
        when(storageService.getSignedUrlTtlSeconds()).thenReturn(900);
        when(storageService.createSignedUrl(anyString(), eq(false), isNull()))
                .thenReturn(new com.mediassist.service.StorageService.SignedUrl("http://localhost:9000/medical-documents/signed/cchn", java.time.Instant.now().plusSeconds(900), 900));
        when(doctorProfileRepository.save(any(DoctorProfile.class))).thenAnswer(i -> i.getArgument(0));

        com.mediassist.dto.DoctorLicenseUploadResponseDto res = doctorService.uploadDoctorLicense(doctorUserId, file);

        assertNotNull(res);
        assertEquals("doctor-licenses/" + doctorProfileId + "/xyz_cchn_scan.pdf", res.storagePath());
        assertEquals("http://localhost:9000/medical-documents/signed/cchn", res.viewUrl());
        assertEquals("cchn_scan.pdf", res.fileName());
        assertEquals("application/pdf", res.contentType());
        verify(storageService).uploadDoctorLicense(any(), eq("cchn_scan.pdf"), eq("application/pdf"), eq(doctorProfileId));
        verify(doctorProfileRepository).save(any(DoctorProfile.class));
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("uploadDoctorLicense rejects unsupported media types")
    void testUploadDoctorLicense_RejectsUnsupportedType() {
        org.springframework.mock.web.MockMultipartFile file = new org.springframework.mock.web.MockMultipartFile(
                "file", "malicious.exe", "application/x-msdownload", "fake content".getBytes()
        );

        AppException ex = assertThrows(AppException.class, () -> doctorService.uploadDoctorLicense(doctorUserId, file));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
        assertEquals("UNSUPPORTED_MEDIA_TYPE", ex.getCode());
        verifyNoInteractions(storageService);
    }

    @Test
    @DisplayName("getDoctorLicenseAccess returns signed URL for private MinIO S3 license scan")
    void testGetDoctorLicenseAccess_Minio() {
        doctorProfile.setLicenseDocumentStoragePath("doctor-licenses/" + doctorProfileId + "/cchn.pdf");
        when(doctorProfileRepository.findByUserIdWithDetails(doctorUserId)).thenReturn(Optional.of(doctorProfile));
        when(storageService.createSignedUrl(eq("doctor-licenses/" + doctorProfileId + "/cchn.pdf"), eq(false), isNull()))
                .thenReturn(new com.mediassist.service.StorageService.SignedUrl("http://localhost:9000/medical-documents/signed/cchn", java.time.Instant.now().plusSeconds(900), 900));

        com.mediassist.dto.DocumentFileAccessDto access = doctorService.getDoctorLicenseAccess(doctorUserId);

        assertNotNull(access);
        assertEquals("http://localhost:9000/medical-documents/signed/cchn", access.getUrl());
        assertEquals(900, access.getExpiresInSeconds());
        assertEquals("MINIO_SIGNED", access.getFileName());
    }
}
