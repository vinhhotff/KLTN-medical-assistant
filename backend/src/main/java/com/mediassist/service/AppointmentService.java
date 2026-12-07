package com.mediassist.service;

import com.mediassist.common.AppException;
import com.mediassist.dto.AppointmentDto;
import com.mediassist.dto.ClinicalEncounterRequest;
import com.mediassist.dto.CreateAppointmentRequest;
import com.mediassist.dto.RescheduleAppointmentRequest;
import com.mediassist.event.AppointmentBookedEvent;
import com.mediassist.event.AppointmentCancelledEvent;
import com.mediassist.event.AppointmentMailInfo;
import com.mediassist.model.entity.*;
import com.mediassist.repository.AppointmentRepository;
import com.mediassist.repository.AuditLogRepository;
import com.mediassist.repository.DoctorProfileRepository;
import com.mediassist.repository.MedicalDocumentRepository;
import com.mediassist.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import com.fasterxml.jackson.databind.ObjectMapper;

@Service
public class AppointmentService {

    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);

    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;
    private final DoctorProfileRepository doctorProfileRepository;
    private final AuditLogRepository auditLogRepository;
    private final TwoLayerCacheService cacheService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private MedicalDocumentRepository medicalDocumentRepository;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private com.mediassist.repository.TriageSessionRepository triageSessionRepository;

    private final AppointmentRefundService refundService;
    private final ApplicationEventPublisher eventPublisher;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private ObjectMapper objectMapper;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    @org.springframework.context.annotation.Lazy
    private PaymentService paymentService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private NotificationService notificationService;

    @org.springframework.beans.factory.annotation.Autowired(required = false)
    @org.springframework.context.annotation.Lazy
    private DoctorService doctorService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              UserRepository userRepository,
                              DoctorProfileRepository doctorProfileRepository,
                              AuditLogRepository auditLogRepository,
                              TwoLayerCacheService cacheService,
                              AppointmentRefundService refundService,
                              ApplicationEventPublisher eventPublisher) {
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
        this.doctorProfileRepository = doctorProfileRepository;
        this.auditLogRepository = auditLogRepository;
        this.cacheService = cacheService;
        this.refundService = refundService;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Đặt lịch hẹn khám mới cho bệnh nhân với cơ chế bảo mật BOLA/IDOR và chống trùng lịch 2 lớp:
     * <ul>
     *   <li><b>Bảo mật (Anti-Tampering / BOLA):</b> Tuyệt đối không tin cậy {@code doctorId} từ Frontend;
     *       Backend bắt buộc xác minh Role=DOCTOR, Status=ACTIVE và isVerified=true trước khi tạo lịch.</li>
     *   <li><b>Chống trùng lịch Lớp 1:</b> {@code Isolation.REPEATABLE_READ} kết hợp kiểm tra slot trống &amp; {@code existsConflict()}.</li>
     *   <li><b>Chống trùng lịch Lớp 2 (Race Condition Guard):</b> Partial Unique Index {@code idx_appointment_unique_active_slot}
     *       trên PostgreSQL chặn INSERT đồng thời và ném {@code DataIntegrityViolationException} -&gt; HTTP 409 {@code SLOT_CONFLICT}.</li>
     * </ul>
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public AppointmentDto bookAppointment(UUID patientId, CreateAppointmentRequest request) {
        User patient = userRepository.findById(patientId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Bệnh nhân không tồn tại"));
        EmailVerificationGuard.requireVerifiedPatient(patient);

        // BOLA / Payload-Tampering Guard: luôn xác minh lại danh tính, vai trò & CCHN của bác sĩ tại Backend
        User doctor = userRepository.findById(request.getDoctorId())
                .or(() -> doctorProfileRepository.findById(request.getDoctorId()).map(DoctorProfile::getUser))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Bác sĩ không tồn tại"));

        if (doctor.getRole() != Role.DOCTOR) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_ROLE", "Người dùng được chỉ định không phải bác sĩ");
        }

        if (doctor.getStatus() != UserStatus.ACTIVE) {
            throw new AppException(HttpStatus.BAD_REQUEST, "DOCTOR_NOT_ACTIVE", "Bác sĩ này hiện đang tạm ngưng hoạt động trên hệ thống");
        }

        DoctorProfile doctorProfile = doctorProfileRepository.findByUserId(doctor.getId())
                .or(() -> doctorProfileRepository.findById(request.getDoctorId()))
                .orElseThrow(() -> new AppException(HttpStatus.BAD_REQUEST, "NO_DOCTOR_PROFILE", "Bác sĩ chưa có hồ sơ chuyên môn"));

        if (!doctorProfile.isVerified()) {
            throw new AppException(HttpStatus.BAD_REQUEST, "DOCTOR_NOT_VERIFIED", "Bác sĩ này chưa được xác minh chứng chỉ hành nghề. Vui lòng chọn bác sĩ đã được phê duyệt.");
        }

        LocalDateTime scheduledStart = request.getScheduledStart();
        if (scheduledStart.isBefore(LocalDateTime.now().plusMinutes(5))) {
            throw new AppException(HttpStatus.BAD_REQUEST, "PAST_DATE", "Thời gian hẹn khám phải lớn hơn thời điểm hiện tại");
        }

        int slotDuration = doctorProfile.getSlotDurationMinutes();
        if (doctorService != null) {
            List<com.mediassist.dto.DoctorSlotDto> slots = doctorService.getAvailableSlots(doctor.getId(), scheduledStart.toLocalDate());
            com.mediassist.dto.DoctorSlotDto matchedSlot = slots.stream()
                    .filter(s -> s.getStartTime() != null && s.getStartTime().equals(scheduledStart.toLocalTime()))
                    .findFirst()
                    .orElse(null);
            if (matchedSlot == null) {
                throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_TIME",
                        "Khung giờ này không nằm trong lịch làm việc hoặc bác sĩ nghỉ trong ngày đã chọn.");
            }
            if (!matchedSlot.isAvailable()) {
                throw new AppException(HttpStatus.CONFLICT, "SLOT_CONFLICT",
                        "Khung giờ này đã có bệnh nhân khác nhanh tay đặt trước hoặc chưa đủ thời gian nghỉ giữa ca.");
            }
        } else {
            // Fallback when DoctorService is absent in isolated unit tests
            if (scheduledStart.getDayOfWeek() == java.time.DayOfWeek.SUNDAY) {
                throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_DAY", "Bệnh viện không tiếp nhận lịch hẹn vào Chủ Nhật.");
            }
            java.time.LocalTime slotTime = scheduledStart.toLocalTime();
            boolean isMorning = !slotTime.isBefore(java.time.LocalTime.of(8, 0)) && slotTime.isBefore(java.time.LocalTime.of(12, 0));
            boolean isAfternoon = !slotTime.isBefore(java.time.LocalTime.of(13, 30)) && slotTime.isBefore(java.time.LocalTime.of(17, 0));
            if (!isMorning && !isAfternoon) {
                throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_TIME", "Khung giờ khám hợp lệ là 08:00-12:00 và 13:30-17:00.");
            }
        }

        // Concurrency Guard: Check if slot is already booked
        if (appointmentRepository.existsConflict(doctor.getId(), scheduledStart)) {
            log.warn("🚨 Conflict detected: Doctor {} already booked at {}", doctor.getId(), scheduledStart);
            throw new AppException(HttpStatus.CONFLICT, "SLOT_CONFLICT", "Khung giờ này đã có bệnh nhân khác nhanh tay đặt trước. Vui lòng chọn khung giờ khác.");
        }

        LocalDateTime scheduledEnd = scheduledStart.plusMinutes(slotDuration);

        // Fetch doctor consultation fee
        BigDecimal fee = doctorProfile.getConsultationFee() != null
                ? doctorProfile.getConsultationFee()
                : BigDecimal.valueOf(300000.00);

        // Generate Appointment Code: AP-YYYYMMDD-XXXXXX
        String datePrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String appointmentCode = "AP-" + datePrefix + "-" + randomSuffix;

        ConsultationType consultationType = request.getConsultationType() != null
                ? request.getConsultationType()
                : ConsultationType.IN_PERSON;

        String meetingRoomCode = null;
        if (consultationType == ConsultationType.ONLINE) {
            String roomSuffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
            meetingRoomCode = "ROOM-" + datePrefix + "-" + roomSuffix;
        }

        Appointment appointment = Appointment.builder()
                .appointmentCode(appointmentCode)
                .patient(patient)
                .doctor(doctor)
                .scheduledStart(scheduledStart)
                .scheduledEnd(scheduledEnd)
                .status(AppointmentStatus.SCHEDULED)
                .consultationType(consultationType)
                .meetingRoomCode(meetingRoomCode)
                .feeAmount(fee)
                .paymentStatus(PaymentStatus.UNPAID)
                .consultationNotes(request.getNotes())
                .build();
        if (request.getMedicalDocumentId() != null) {
            appointment.setMedicalDocumentId(request.getMedicalDocumentId());
        }
        if (request.getTriageSessionId() != null) {
            appointment.setTriageSessionId(request.getTriageSessionId());
        }

        // Sequential Queue Number per Doctor per Day
        LocalDate apptDate = scheduledStart.toLocalDate();
        long activeCountToday = appointmentRepository.countActiveAppointmentsByDoctorAndDateRange(
                doctor.getId(), apptDate.atStartOfDay(), apptDate.atTime(23, 59, 59));
        appointment.setQueueNumber("STT " + String.format("%02d", activeCountToday + 1));

        String room;
        if (consultationType == ConsultationType.ONLINE) {
            room = "Phòng Khám Trực Tuyến (Online) - " + meetingRoomCode;
        } else {
            room = (doctorProfile.getDepartment() != null && !doctorProfile.getDepartment().isBlank())
                    ? "Phòng Khám - " + doctorProfile.getDepartment().trim()
                    : "Phòng Khám 204 - Khoa Chuyên Môn";
        }
        appointment.setClinicRoom(room);
        appointment.setChiefComplaint(request.getNotes() != null && !request.getNotes().isBlank() ? request.getNotes() : "Đăng ký khám tư vấn chuyên khoa");

        Appointment saved;
        try {
            saved = appointmentRepository.saveAndFlush(appointment);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            log.warn("🚨 [CONCURRENCY RACE DETECTED] Doctor {} slot at {} was concurrently claimed: {}", doctor.getId(), scheduledStart, ex.getMessage());
            throw new AppException(HttpStatus.CONFLICT, "SLOT_CONFLICT", "Khung giờ này đã có bệnh nhân khác nhanh tay đặt trước. Vui lòng chọn khung giờ khác.");
        }

        if (consultationType == ConsultationType.ONLINE && saved.getId() != null) {
            saved.setMeetingUrl("/consultation/" + saved.getId());
        }

        // Record Audit Log
        AuditLog audit = new AuditLog();
        audit.setUserId(patientId);
        audit.setAction("APPOINTMENT_BOOKED");
        audit.setResource("appointments/" + saved.getId());
        audit.setMetadata("Code: " + appointmentCode + ", Type: " + consultationType + ", Doctor: " + doctor.getFullName()
                + (meetingRoomCode != null ? ", Room: " + meetingRoomCode : ""));
        auditLogRepository.save(audit);

        // Email xac nhan (benh nhan) + bao lich moi (bac si) - gui sau khi transaction commit
        eventPublisher.publishEvent(new AppointmentBookedEvent(AppointmentMailInfo.from(saved, doctorProfile), false));

        // In-app Notification: Notify Doctor & Patient immediately
        if (notificationService != null) {
            String apptTime = scheduledStart.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"));
            String meta = buildAppointmentNotificationMeta(saved);
            String modeLabel = consultationType == ConsultationType.ONLINE
                    ? "Khám Online (Video Call) - " + saved.getClinicRoom()
                    : saved.getClinicRoom();
            notificationService.sendNotification(
                    doctor.getId(),
                    "APPOINTMENT_NEW",
                    "Lịch Hẹn Mới: " + appointmentCode,
                    "Bệnh nhân " + patient.getFullName() + " vừa đặt lịch khám với bạn vào lúc " + apptTime + " (" + modeLabel + ").",
                    meta
            );
            notificationService.sendNotification(
                    patient.getId(),
                    "APPOINTMENT_CONFIRMED",
                    "Đặt Khám Thành Công: " + appointmentCode,
                    "Lịch khám với BS. " + doctor.getFullName() + " vào lúc " + apptTime + " (" + modeLabel + ") đã được xác nhận.",
                    meta
            );
        }

        log.info("✅ Appointment booked: {} for patient {} with doctor {}", appointmentCode, patient.getEmail(), doctor.getEmail());
        return toDto(saved);
    }

    public org.springframework.data.domain.Page<AppointmentDto> getMyAppointments(UUID userId, Role role, org.springframework.data.domain.Pageable pageable) {
        org.springframework.data.domain.Page<Appointment> page;
        if (role == Role.DOCTOR) {
            page = appointmentRepository.findByDoctorIdWithUsersOrderByScheduledStartDesc(userId, pageable);
        } else {
            page = appointmentRepository.findByPatientIdWithUsersOrderByScheduledStartDesc(userId, pageable);
        }
        return page.map(this::toDto);
    }

    public List<AppointmentDto> getMyAppointments(UUID userId, Role role) {
        List<Appointment> list;
        if (role == Role.DOCTOR) {
            list = appointmentRepository.findByDoctorIdWithUsersOrderByScheduledStartDesc(userId);
        } else {
            list = appointmentRepository.findByPatientIdWithUsersOrderByScheduledStartDesc(userId);
        }
        return toDtos(list);
    }

    @Transactional
    public AppointmentDto updateAppointmentStatus(UUID appointmentId, UUID userId, Role role, AppointmentStatus newStatus, String notes) {
        Appointment appointment = appointmentRepository.findByIdWithUsers(appointmentId)
                .or(() -> appointmentRepository.findById(appointmentId))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy thông tin cuộc hẹn"));

        // Authorization check
        boolean isDoctor = appointment.getDoctor().getId().equals(userId);
        boolean isPatient = appointment.getPatient().getId().equals(userId);
        boolean isAdmin = role == Role.ADMIN;

        if (!isDoctor && !isPatient && !isAdmin) {
            throw new AppException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Bạn không có quyền cập nhật cuộc hẹn này");
        }

        // State Machine validation
        AppointmentStatus currentStatus = appointment.getStatus();
        java.util.Map<AppointmentStatus, java.util.Set<AppointmentStatus>> validTransitions = java.util.Map.of(
                AppointmentStatus.SCHEDULED, java.util.Set.of(AppointmentStatus.CHECKED_IN, AppointmentStatus.IN_PROGRESS, AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW),
                AppointmentStatus.CHECKED_IN, java.util.Set.of(AppointmentStatus.IN_PROGRESS, AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED, AppointmentStatus.NO_SHOW),
                AppointmentStatus.IN_PROGRESS, java.util.Set.of(AppointmentStatus.COMPLETED, AppointmentStatus.CANCELLED),
                AppointmentStatus.COMPLETED, java.util.Set.of(),
                AppointmentStatus.CANCELLED, java.util.Set.of(),
                AppointmentStatus.NO_SHOW, java.util.Set.of()
        );
        java.util.Set<AppointmentStatus> allowed = validTransitions.getOrDefault(currentStatus, java.util.Set.of());
        if (!allowed.contains(newStatus)) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_STATUS_TRANSITION",
                    String.format("Không thể chuyển trạng thái từ %s sang %s.", currentStatus, newStatus));
        }

        // Patient can only cancel
        if (isPatient && !isDoctor && !isAdmin) {
            if (newStatus != AppointmentStatus.CANCELLED) {
                throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_STATUS", "Bệnh nhân chỉ có thể hủy lịch hẹn");
            }
            if (currentStatus == AppointmentStatus.CHECKED_IN || currentStatus == AppointmentStatus.IN_PROGRESS || currentStatus == AppointmentStatus.COMPLETED) {
                throw new AppException(HttpStatus.BAD_REQUEST, "CANNOT_CANCEL",
                        "Không thể hủy cuộc hẹn khi trạng thái là " + currentStatus + ". Vui lòng liên hệ quầy tiếp đón hoặc bác sĩ.");
            }
            appointment.setCancellationReason(notes);
        }

        if (isDoctor || isAdmin) {
            if (newStatus == AppointmentStatus.CANCELLED) {
                appointment.setCancellationReason(notes);
            } else if (newStatus == AppointmentStatus.COMPLETED) {
                appointment.setConsultationNotes(notes);
            }
        }

        // Auto-refund theo chinh sach khi huy lich da thanh toan
        AppointmentRefundService.RefundResult refund = AppointmentRefundService.RefundResult.NONE;
        if (newStatus == AppointmentStatus.CANCELLED && appointment.getPaymentStatus() == PaymentStatus.PAID) {
            Role cancelledByRole = isAdmin ? Role.ADMIN : (isDoctor ? Role.DOCTOR : Role.PATIENT);
            AppointmentRefundService.RefundPolicy policy = refundService.evaluatePolicy(appointment, cancelledByRole);
            if (policy.percentage() > 0 && paymentService != null) {
                try {
                    paymentService.refundPayment(appointment.getId());
                } catch (Exception e) {
                    log.warn("Stripe refund trigger warning for appointment {}: {}", appointment.getAppointmentCode(), e.getMessage());
                }
            }
            refund = refundService.refundIfPaid(appointment, cancelledByRole);
        }

        if (newStatus == AppointmentStatus.CHECKED_IN && appointment.getCheckedInAt() == null) {
            appointment.setCheckedInAt(LocalDateTime.now());
        }

        appointment.setStatus(newStatus);
        Appointment updated = appointmentRepository.save(appointment);

        if (newStatus == AppointmentStatus.CANCELLED) {
            AppointmentCancelledEvent.CancelledBy cancelledBy = isAdmin
                    ? AppointmentCancelledEvent.CancelledBy.ADMIN
                    : isDoctor ? AppointmentCancelledEvent.CancelledBy.DOCTOR : AppointmentCancelledEvent.CancelledBy.PATIENT;
            DoctorProfile profile = doctorProfileRepository.findByUserId(updated.getDoctor().getId()).orElse(null);
            eventPublisher.publishEvent(new AppointmentCancelledEvent(
                    AppointmentMailInfo.from(updated, profile), cancelledBy, refund.refunded(), refund.amount()));
        }

        // In-app Notifications for Status Transitions
        if (notificationService != null) {
            String meta = "{\"appointmentId\":\"" + updated.getId() + "\",\"appointmentCode\":\"" + updated.getAppointmentCode() + "\"}";
            DateTimeFormatter dtf = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");
            String timeStr = updated.getScheduledStart().format(dtf);

            if (newStatus == AppointmentStatus.CANCELLED) {
                String refundSummary = "";
                if (refund.refunded() && refund.amount() != null) {
                    refundSummary = " Hệ thống đã hoàn " + refund.amount().toPlainString() + " VND ("
                            + (updated.getRefundPercentage() != null ? updated.getRefundPercentage() : 100) + "%).";
                } else if (updated.getRefundPolicyNote() != null && !updated.getRefundPolicyNote().isBlank()) {
                    refundSummary = " (" + updated.getRefundPolicyNote() + ").";
                }
                if (isPatient) {
                    notificationService.sendNotification(
                            updated.getDoctor().getId(),
                            "APPOINTMENT_CANCELLED",
                            "Hủy Lịch Khám: " + updated.getAppointmentCode(),
                            "Bệnh nhân " + updated.getPatient().getFullName() + " đã hủy lịch khám lúc " + timeStr + ". Lý do: " + (notes != null ? notes : "Không nêu"),
                            meta
                    );
                    if (!refundSummary.isEmpty()) {
                        notificationService.sendNotification(
                                updated.getPatient().getId(),
                                "APPOINTMENT_REFUNDED",
                                "Thông Tin Hoàn Tiền: " + updated.getAppointmentCode(),
                                "Lịch khám " + updated.getAppointmentCode() + " đã hủy." + refundSummary,
                                meta
                        );
                    }
                } else {
                    notificationService.sendNotification(
                            updated.getPatient().getId(),
                            "APPOINTMENT_CANCELLED",
                            "Lịch Khám Đã Bị Hủy: " + updated.getAppointmentCode(),
                            "Bác sĩ " + updated.getDoctor().getFullName() + " đã hủy lịch khám lúc " + timeStr + ". Lý do: " + (notes != null ? notes : "Bận lịch đột xuất") + refundSummary,
                            meta
                    );
                }
            } else if (newStatus == AppointmentStatus.CHECKED_IN) {
                notificationService.sendNotification(
                        updated.getDoctor().getId(),
                        "PATIENT_CHECKED_IN",
                        "Bệnh Nhân Đã Có Mặt: " + updated.getQueueNumber(),
                        "Bệnh nhân " + updated.getPatient().getFullName() + " (" + updated.getQueueNumber() + ") đã check-in tại " + updated.getClinicRoom() + ".",
                        meta
                );
            } else if (newStatus == AppointmentStatus.COMPLETED) {
                notificationService.sendNotification(
                        updated.getPatient().getId(),
                        "APPOINTMENT_COMPLETED",
                        "Hoàn Tất Thăm Khám: " + updated.getAppointmentCode(),
                        "Buổi khám với BS. " + updated.getDoctor().getFullName() + " đã hoàn tất. Bạn có thể xem kết luận khám và phác đồ điều trị trong hồ sơ.",
                        meta
                );
            }
        }

        log.info("ℹ️ Appointment {} status updated to {} by user {}", appointment.getAppointmentCode(), newStatus, userId);
        return toDto(updated);
    }

    @Transactional
    public AppointmentDto checkInPatient(UUID appointmentId, UUID doctorUserId) {
        Appointment appt = appointmentRepository.findByIdWithUsers(appointmentId)
                .or(() -> appointmentRepository.findById(appointmentId))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy thông tin cuộc hẹn"));

        if (!appt.getDoctor().getId().equals(doctorUserId)) {
            User user = userRepository.findById(doctorUserId).orElse(null);
            if (user == null || user.getRole() != Role.ADMIN) {
                throw new AppException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Chỉ bác sĩ phụ trách hoặc quản trị viên mới có quyền check-in ca khám này");
            }
        }

        if (appt.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_CHECKIN", "Không thể check-in cuộc hẹn có trạng thái " + appt.getStatus() + ". Chỉ các cuộc hẹn ở trạng thái SCHEDULED mới được phép check-in.");
        }

        boolean isFirstCheckIn = appt.getStatus() != AppointmentStatus.CHECKED_IN;
        appt.setStatus(AppointmentStatus.CHECKED_IN);
        if (appt.getCheckedInAt() == null) {
            appt.setCheckedInAt(LocalDateTime.now());
        }
        Appointment saved = appointmentRepository.save(appt);

        if (isFirstCheckIn && auditLogRepository != null) {
            try {
                AuditLog audit = new AuditLog();
                audit.setUserId(doctorUserId);
                audit.setAction("PATIENT_CHECKED_IN");
                audit.setResource("appointments/" + saved.getId());
                audit.setMetadata("Checked-in appointment: " + saved.getAppointmentCode());
                auditLogRepository.save(audit);
            } catch (Exception ex) {
                log.warn("⚠️ Failed to record check-in audit log: {}", ex.getMessage());
            }
        }

        log.info("🏥 Patient checked in for appointment {} by user {}", appt.getAppointmentCode(), doctorUserId);
        return toDto(saved);
    }

    @Transactional
    public AppointmentDto completeClinicalEncounter(UUID appointmentId, UUID doctorUserId, ClinicalEncounterRequest req) {
        Appointment appointment = appointmentRepository.findByIdWithUsers(appointmentId)
                .or(() -> appointmentRepository.findById(appointmentId))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy thông tin cuộc hẹn"));

        if (!appointment.getDoctor().getId().equals(doctorUserId)) {
            throw new AppException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Chỉ bác sĩ phụ trách mới có quyền hoàn thành ca khám lâm sàng này");
        }

        if (appointment.getStatus() != AppointmentStatus.CHECKED_IN && appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_STATUS_TRANSITION",
                    "Không thể hoàn thành ca khám từ trạng thái " + appointment.getStatus() + ". Ca khám phải ở trạng thái CHECKED_IN hoặc IN_PROGRESS.");
        }

        appointment.setStatus(AppointmentStatus.COMPLETED);
        if (req.getChiefComplaint() != null && !req.getChiefComplaint().isBlank()) {
            appointment.setChiefComplaint(req.getChiefComplaint().trim());
        }
        String resolvedIcdCode = (req.getIcdCode() != null && !req.getIcdCode().isBlank())
                ? req.getIcdCode().trim()
                : (req.getIcd10Code() != null && !req.getIcd10Code().isBlank() ? req.getIcd10Code().trim() : null);
        if (resolvedIcdCode != null) {
            appointment.setIcdCode(resolvedIcdCode);
        }
        if (req.getIcdVersion() != null && !req.getIcdVersion().isBlank()) {
            appointment.setIcdVersion(req.getIcdVersion().trim());
        } else if (appointment.getIcdVersion() == null || appointment.getIcdVersion().isBlank()) {
            appointment.setIcdVersion("ICD-10");
        }
        if (req.getIcd10Name() != null && !req.getIcd10Name().isBlank()) {
            appointment.setIcd10Name(req.getIcd10Name().trim());
        }
        if (req.getTreatmentPlan() != null && !req.getTreatmentPlan().isBlank()) {
            appointment.setTreatmentPlan(req.getTreatmentPlan().trim());
        }
        if (req.getConsultationNotes() != null && !req.getConsultationNotes().isBlank()) {
            appointment.setConsultationNotes(req.getConsultationNotes().trim());
        }
        if (req.getFollowUpDate() != null) {
            appointment.setFollowUpDate(req.getFollowUpDate());
        }
        if (req.getClinicRoom() != null && !req.getClinicRoom().isBlank()) {
            appointment.setClinicRoom(req.getClinicRoom().trim());
        }

        Appointment saved = appointmentRepository.save(appointment);

        // Record Audit Log
        AuditLog audit = new AuditLog();
        audit.setUserId(doctorUserId);
        audit.setAction("CLINICAL_ENCOUNTER_COMPLETED");
        audit.setResource("appointments/" + saved.getId());
        audit.setMetadata("ICD10: " + saved.getIcd10Code() + " - " + saved.getIcd10Name() + ", Code: " + saved.getAppointmentCode());
        auditLogRepository.save(audit);

        log.info("🩺 Clinical encounter completed: {} with ICD-10: {}", saved.getAppointmentCode(), saved.getIcd10Code());
        return toDto(saved);
    }

    /**
     * Lấy toàn bộ lịch sử các ca khám của bệnh nhân (dành cho bác sĩ / admin hội chẩn).
     */
    @Transactional(readOnly = true)
    public List<AppointmentDto> getPatientAppointmentHistory(UUID patientId) {
        List<Appointment> list = appointmentRepository.findByPatientIdWithUsersOrderByScheduledStartDesc(patientId);
        if (list == null || list.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return toDtos(list);
    }

    /**
     * Bác sĩ trực tiếp đặt lịch hẹn tái khám cho bệnh nhân ngay từ trạm khám lâm sàng.
     */
    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public AppointmentDto createFollowUpAppointment(UUID doctorUserId, com.mediassist.dto.FollowUpAppointmentRequest req) {
        User patient = userRepository.findById(req.getPatientId())
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Bệnh nhân không tồn tại"));

        User doctor = userRepository.findById(doctorUserId)
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Bác sĩ không tồn tại"));

        if (doctor.getRole() != Role.DOCTOR) {
            throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_ROLE", "Người dùng không phải bác sĩ");
        }

        LocalDateTime scheduledStart = req.getScheduledStart();
        if (scheduledStart.isBefore(LocalDateTime.now())) {
            throw new AppException(HttpStatus.BAD_REQUEST, "PAST_DATE", "Thời gian hẹn tái khám phải lớn hơn thời điểm hiện tại");
        }

        if (appointmentRepository.existsConflict(doctor.getId(), scheduledStart)) {
            throw new AppException(HttpStatus.CONFLICT, "SLOT_CONFLICT", "Khung giờ này bác sĩ đã có lịch hẹn. Vui lòng chọn khung giờ khác.");
        }

        LocalDateTime scheduledEnd = scheduledStart.plusMinutes(30);

        DoctorProfile doctorProfile = doctorProfileRepository.findByUserId(doctor.getId()).orElse(null);
        BigDecimal fee = doctorProfile != null && doctorProfile.getConsultationFee() != null
                ? doctorProfile.getConsultationFee()
                : BigDecimal.valueOf(300000.00);

        String datePrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String randomSuffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        String appointmentCode = "AP-TK-" + datePrefix + "-" + randomSuffix;

        Appointment appointment = Appointment.builder()
                .appointmentCode(appointmentCode)
                .patient(patient)
                .doctor(doctor)
                .scheduledStart(scheduledStart)
                .scheduledEnd(scheduledEnd)
                .status(AppointmentStatus.SCHEDULED)
                .feeAmount(fee)
                .paymentStatus(PaymentStatus.UNPAID)
                .consultationNotes(req.getNotes() != null && !req.getNotes().isBlank() ? req.getNotes().trim() : "Lịch hẹn tái khám theo chỉ định bác sĩ")
                .build();
        appointment.setQueueNumber("TK " + String.format("%02d", (int)(Math.random() * 20 + 1)));
        appointment.setClinicRoom(req.getClinicRoom() != null && !req.getClinicRoom().isBlank() ? req.getClinicRoom().trim() : "Phòng Khám Chuyên Khoa");
        appointment.setChiefComplaint(req.getNotes() != null && !req.getNotes().isBlank() ? req.getNotes().trim() : "Tái khám theo hẹn bác sĩ");

        Appointment saved;
        try {
            saved = appointmentRepository.saveAndFlush(appointment);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new AppException(HttpStatus.CONFLICT, "SLOT_CONFLICT", "Khung giờ này đã có ca khám khác được đặt.");
        }

        AuditLog audit = new AuditLog();
        audit.setUserId(doctorUserId);
        audit.setAction("FOLLOW_UP_APPOINTMENT_CREATED");
        audit.setResource("appointments/" + saved.getId());
        audit.setMetadata("Follow-up: " + appointmentCode + " for patient " + patient.getEmail());
        auditLogRepository.save(audit);

        eventPublisher.publishEvent(new AppointmentBookedEvent(AppointmentMailInfo.from(saved, doctorProfile), true));

        log.info("🩺 Doctor {} scheduled follow-up: {} for patient {}", doctor.getEmail(), appointmentCode, patient.getEmail());
        return toDto(saved);
    }

    @Transactional(isolation = Isolation.REPEATABLE_READ)
    public AppointmentDto rescheduleAppointment(UUID appointmentId, UUID userId, Role role, RescheduleAppointmentRequest req) {
        Appointment appointment = appointmentRepository.findByIdWithUsers(appointmentId)
                .or(() -> appointmentRepository.findById(appointmentId))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy thông tin cuộc hẹn"));

        boolean isDoctor = appointment.getDoctor().getId().equals(userId);
        boolean isPatient = appointment.getPatient().getId().equals(userId);
        boolean isAdmin = role == Role.ADMIN;

        if (!isDoctor && !isPatient && !isAdmin) {
            throw new AppException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Bạn không có quyền đổi lịch hẹn này");
        }

        // Benh nhan tu doi lich phai co email da xac thuc (bac si/admin doi lich thi khong chan)
        if (isPatient && !isDoctor && !isAdmin) {
            EmailVerificationGuard.requireVerifiedPatient(appointment.getPatient());
        }

        if (appointment.getStatus() != AppointmentStatus.SCHEDULED) {
            throw new AppException(HttpStatus.BAD_REQUEST, "CANNOT_RESCHEDULE", "Chỉ có thể đổi lịch cho các cuộc hẹn đang ở trạng thái Đã Đặt (SCHEDULED)");
        }

        LocalDateTime newStart = req.getNewScheduledStart();
        if (newStart.isBefore(LocalDateTime.now().plusHours(2))) {
            throw new AppException(HttpStatus.BAD_REQUEST, "PAST_DATE", "Thời gian hẹn mới phải cách thời điểm hiện tại ít nhất 2 giờ");
        }

        int slotDuration = doctorProfileRepository.findByUserId(appointment.getDoctor().getId())
                .map(DoctorProfile::getSlotDurationMinutes)
                .orElse(30);
        if (doctorService != null) {
            if (!doctorService.isSlotWithinWorkingHours(appointment.getDoctor().getId(), newStart, slotDuration)) {
                throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_TIME",
                        "Khung giờ mới không nằm trong lịch làm việc của bác sĩ.");
            }
        } else {
            if (newStart.getDayOfWeek() == java.time.DayOfWeek.SUNDAY) {
                throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_DAY", "Bệnh viện không tiếp nhận lịch hẹn vào Chủ Nhật.");
            }
            java.time.LocalTime slotTime = newStart.toLocalTime();
            boolean isMorning = !slotTime.isBefore(java.time.LocalTime.of(8, 0)) && slotTime.isBefore(java.time.LocalTime.of(12, 0));
            boolean isAfternoon = !slotTime.isBefore(java.time.LocalTime.of(13, 30)) && slotTime.isBefore(java.time.LocalTime.of(17, 0));
            if (!isMorning && !isAfternoon) {
                throw new AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_TIME", "Khung giờ khám hợp lệ là 08:00-12:00 và 13:30-17:00.");
            }
        }

        if (appointmentRepository.existsConflictExcluding(appointment.getDoctor().getId(), newStart, appointment.getId())) {
            throw new AppException(HttpStatus.CONFLICT, "SLOT_CONFLICT", "Khung giờ mới này đã có bệnh nhân khác đặt trước. Vui lòng chọn khung giờ khác.");
        }

        appointment.setScheduledStart(newStart);
        appointment.setScheduledEnd(newStart.plusMinutes(slotDuration));

        LocalDate apptDate = newStart.toLocalDate();
        long activeCountToday = appointmentRepository.countActiveAppointmentsByDoctorAndDateRange(
                appointment.getDoctor().getId(), apptDate.atStartOfDay(), apptDate.atTime(23, 59, 59));
        appointment.setQueueNumber("STT " + String.format("%02d", activeCountToday + 1));

        if (req.getReason() != null && !req.getReason().isBlank()) {
            String note = (appointment.getConsultationNotes() != null ? appointment.getConsultationNotes() + " | " : "")
                    + "[Đổi Lịch]: " + req.getReason().trim();
            appointment.setConsultationNotes(note);
        }

        Appointment saved;
        try {
            saved = appointmentRepository.saveAndFlush(appointment);
        } catch (org.springframework.dao.DataIntegrityViolationException ex) {
            throw new AppException(HttpStatus.CONFLICT, "SLOT_CONFLICT", "Khung giờ mới này đã có ca khám khác được đặt.");
        }

        AuditLog audit = new AuditLog();
        audit.setUserId(userId);
        audit.setAction("APPOINTMENT_RESCHEDULED");
        audit.setResource("appointments/" + saved.getId());
        audit.setMetadata("Rescheduled: " + saved.getAppointmentCode() + " to " + newStart);
        auditLogRepository.save(audit);

        if (notificationService != null) {
            String meta = "{\"appointmentId\":\"" + saved.getId() + "\",\"appointmentCode\":\"" + saved.getAppointmentCode() + "\"}";
            String newTimeStr = newStart.format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy"));
            notificationService.sendNotification(
                    saved.getDoctor().getId(),
                    "APPOINTMENT_RESCHEDULED",
                    "Đổi Lịch Hẹn: " + saved.getAppointmentCode(),
                    "Cuộc hẹn với bệnh nhân " + saved.getPatient().getFullName() + " đã được dời sang " + newTimeStr + " (" + saved.getClinicRoom() + ").",
                    meta
            );
            notificationService.sendNotification(
                    saved.getPatient().getId(),
                    "APPOINTMENT_RESCHEDULED",
                    "Đổi Lịch Thành Công: " + saved.getAppointmentCode(),
                    "Cuộc hẹn với BS. " + saved.getDoctor().getFullName() + " đã được dời sang " + newTimeStr + " (" + saved.getClinicRoom() + ").",
                    meta
            );
        }

        log.info("🗓️ Appointment {} rescheduled to {} by user {}", saved.getAppointmentCode(), newStart, userId);
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public AppointmentDto getAppointmentTicket(UUID appointmentId, UUID userId, Role role) {
        Appointment appointment = appointmentRepository.findByIdWithUsers(appointmentId)
                .or(() -> appointmentRepository.findById(appointmentId))
                .orElseThrow(() -> new AppException(HttpStatus.NOT_FOUND, "NOT_FOUND", "Không tìm thấy thông tin cuộc hẹn"));

        boolean isPatient = appointment.getPatient().getId().equals(userId);
        boolean isDoctor = appointment.getDoctor().getId().equals(userId);
        boolean isAdmin = role == Role.ADMIN;

        if (!isPatient && !isDoctor && !isAdmin) {
            throw new AppException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Bạn không có quyền truy cập phiếu khám này");
        }

        if (appointment.getStatus() == AppointmentStatus.CANCELLED || appointment.getStatus() == AppointmentStatus.NO_SHOW) {
            throw new AppException(HttpStatus.BAD_REQUEST, "TICKET_INVALID",
                    "Không thể xuất vé khám cho cuộc hẹn đã bị hủy hoặc vắng mặt (Trạng thái: " + appointment.getStatus() + ").");
        }

        return toDto(appointment);
    }

    private List<AppointmentDto> toDtos(List<Appointment> appointments) {
        if (appointments == null || appointments.isEmpty()) {
            return java.util.Collections.emptyList();
        }
        return appointments.stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private AppointmentDto toDto(Appointment a) {
        if (a == null) return null;
        AppointmentDto dto = AppointmentDto.fromEntity(a);
        if (a.getMedicalDocumentId() != null && medicalDocumentRepository != null) {
            try {
                medicalDocumentRepository.findById(a.getMedicalDocumentId())
                        .ifPresent(doc -> dto.setMedicalDocumentFileName(doc.getFileName()));
            } catch (Exception ignored) {}
        }
        if (a.getTriageSessionId() != null && triageSessionRepository != null) {
            try {
                triageSessionRepository.findById(a.getTriageSessionId()).ifPresent(session -> {
                    dto.setTriageSbarSummary(session.getSbarSummary());
                    if (session.getUrgencyLevel() != null) {
                        dto.setTriageUrgencyLevel(session.getUrgencyLevel().name());
                    }
                });
            } catch (Exception ignored) {}
        }
        populateTicketInfo(dto, a);
        return dto;
    }

    private void populateTicketInfo(AppointmentDto dto, Appointment a) {
        if (dto == null || a == null) return;

        // 1. STT Number
        String stt = a.getQueueNumber();
        if (stt == null || stt.isBlank()) {
            int rawHash = a.getId() != null ? a.getId().hashCode() : a.getAppointmentCode().hashCode();
            int codeHash = rawHash & 0x7FFFFFFF;
            stt = "STT-" + String.format("%03d", (codeHash % 999) + 1);
        }
        dto.setSttNumber(stt);

        // 2. Room & Clinic Info (prefer real doctor clinicAddress / hospitalAffiliation when available)
        boolean isOnline = dto.getConsultationType() == ConsultationType.ONLINE;
        DoctorProfile doctorProfile = (a.getDoctor() != null && doctorProfileRepository != null)
                ? doctorProfileRepository.findByUserId(a.getDoctor().getId()).orElse(null)
                : null;
        String room;
        if (isOnline) {
            String roomCode = dto.getMeetingRoomCode() != null && !dto.getMeetingRoomCode().isBlank()
                    ? dto.getMeetingRoomCode()
                    : ("ROOM-" + stt);
            room = "Phòng Khám Trực Tuyến (Online) - " + roomCode;
            dto.setClinicRoom(room);
            dto.setClinicFloor("Trực tuyến (Video/Chat)");
            dto.setClinicBuilding("Hệ thống Telehealth MediAssist-AI");
            dto.setClinicAddress("Phòng khám trực tuyến bảo mật WebRTC");
            dto.setClinicMapUrl(dto.getMeetingUrl() != null ? dto.getMeetingUrl() : ("/consultation/" + a.getId()));
            dto.setPreVisitInstructions(List.of(
                    "Kiểm tra kết nối Internet ổn định, micro và camera trước giờ khám",
                    "Chuẩn bị sẵn các kết quả xét nghiệm hoặc đơn thuốc gần nhất để gửi qua khung chat",
                    "Chọn không gian yên tĩnh, đầy đủ ánh sáng để bác sĩ quan sát rõ",
                    "Nhấn 'Vào Phòng Khám Online' trước giờ hẹn 5-10 phút để check-in trực tuyến"
            ));
        } else {
            room = (a.getClinicRoom() != null && !a.getClinicRoom().isBlank())
                    ? a.getClinicRoom()
                    : (doctorProfile != null && doctorProfile.getDepartment() != null && !doctorProfile.getDepartment().isBlank())
                            ? "Phòng Khám - " + doctorProfile.getDepartment().trim()
                            : "Phòng Khám 205 - Chuyên Khoa Nội";
            dto.setClinicRoom(room);
            dto.setClinicFloor("Tầng 2");
            String building = (doctorProfile != null && doctorProfile.getHospitalAffiliation() != null && !doctorProfile.getHospitalAffiliation().isBlank())
                    ? doctorProfile.getHospitalAffiliation().trim()
                    : "Tòa A - Bệnh viện Đa Khoa MediAssist FPT";
            dto.setClinicBuilding(building);
            String address = (doctorProfile != null && doctorProfile.getClinicAddress() != null && !doctorProfile.getClinicAddress().isBlank())
                    ? doctorProfile.getClinicAddress().trim()
                    : "Lô E2a-7, Đường D1, Khu Công Nghệ Cao, TP. Thủ Đức, TP. Hồ Chí Minh";
            dto.setClinicAddress(address);
            try {
                dto.setClinicMapUrl("https://maps.google.com/?q=" + URLEncoder.encode(address, StandardCharsets.UTF_8));
            } catch (Exception ignored) {
                dto.setClinicMapUrl("https://maps.google.com/?q=" + address);
            }
            dto.setPreVisitInstructions(List.of(
                    "Mang theo CCCD / Căn cước công dân bản gốc để đối chiếu thủ tục",
                    "Mang theo thẻ BHYT (nếu có) để hưởng quyền lợi bảo hiểm y tế",
                    "Nhịn ăn ít nhất 4 tiếng nếu có chỉ định xét nghiệm máu hoặc nội soi",
                    "Đến trước giờ hẹn 15 phút tại bàn đón tiếp để nhận số phòng khám"
            ));
        }

        // 4. QR Code Data
        String patientName = (a.getPatient() != null && a.getPatient().getFullName() != null)
                ? a.getPatient().getFullName() : (dto.getPatientName() != null ? dto.getPatientName() : "Bệnh nhân");
        String doctorName = (a.getDoctor() != null && a.getDoctor().getFullName() != null)
                ? a.getDoctor().getFullName() : (dto.getDoctorName() != null ? dto.getDoctorName() : "Bác sĩ");
        String startStr = a.getScheduledStart() != null ? a.getScheduledStart().toString() : "";

        try {
            Map<String, Object> qrMap = new LinkedHashMap<>();
            qrMap.put("appointmentId", a.getId() != null ? a.getId().toString() : "");
            qrMap.put("code", a.getAppointmentCode() != null ? a.getAppointmentCode() : "");
            qrMap.put("stt", stt);
            qrMap.put("patient", patientName);
            qrMap.put("doctor", doctorName);
            qrMap.put("datetime", startStr);
            qrMap.put("room", room);
            qrMap.put("consultationType", dto.getConsultationType().name());
            if (isOnline && dto.getMeetingRoomCode() != null) {
                qrMap.put("meetingRoomCode", dto.getMeetingRoomCode());
            }
            if (isOnline && dto.getMeetingUrl() != null) {
                qrMap.put("meetingUrl", dto.getMeetingUrl());
            }

            ObjectMapper mapper = this.objectMapper != null ? this.objectMapper : new ObjectMapper();
            dto.setQrCodeData(mapper.writeValueAsString(qrMap));
        } catch (Exception ex) {
            log.warn("⚠️ Error serializing QR JSON via ObjectMapper, using fallback: {}", ex.getMessage());
            String qrJson = String.format(
                    "{\"appointmentId\":\"%s\",\"code\":\"%s\",\"stt\":\"%s\",\"patient\":\"%s\",\"doctor\":\"%s\",\"datetime\":\"%s\",\"room\":\"%s\",\"consultationType\":\"%s\"}",
                    a.getId() != null ? a.getId().toString() : "",
                    a.getAppointmentCode() != null ? a.getAppointmentCode() : "",
                    stt,
                    escapeJson(patientName),
                    escapeJson(doctorName),
                    startStr,
                    escapeJson(room),
                    dto.getConsultationType().name()
            );
            dto.setQrCodeData(qrJson);
        }
    }

    private String buildAppointmentNotificationMeta(Appointment a) {
        StringBuilder sb = new StringBuilder("{");
        sb.append("\"appointmentId\":\"").append(a.getId()).append("\",");
        sb.append("\"appointmentCode\":\"").append(escapeJson(a.getAppointmentCode())).append("\",");
        sb.append("\"consultationType\":\"").append(a.getConsultationType().name()).append("\"");
        if (a.getMeetingRoomCode() != null) {
            sb.append(",\"meetingRoomCode\":\"").append(escapeJson(a.getMeetingRoomCode())).append("\"");
        }
        if (a.getMeetingUrl() != null) {
            sb.append(",\"meetingUrl\":\"").append(escapeJson(a.getMeetingUrl())).append("\"");
        }
        sb.append("}");
        return sb.toString();
    }

    private String escapeJson(String raw) {
        if (raw == null) return "";
        return raw.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", "");
    }
}
