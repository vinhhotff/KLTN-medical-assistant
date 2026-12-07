package com.mediassist.model.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "doctor_profiles", indexes = {
        @Index(name = "idx_doctor_verified", columnList = "is_verified"),
        @Index(name = "idx_doctor_verification_status", columnList = "verification_status")
})
public class DoctorProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(unique = true)
    private String licenseNumber;

    @Column
    private String licenseDocumentUrl;

    @Column(name = "license_document_storage_path", columnDefinition = "TEXT")
    private String licenseDocumentStoragePath;

    @Column(precision = 10, scale = 2)
    private BigDecimal consultationFee = BigDecimal.ZERO;

    @Column
    private int yearsOfExperience = 0;

    @Column(nullable = false)
    private boolean isVerified = false;

    @Column
    private LocalDateTime verifiedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "verification_status", length = 30)
    private VerificationStatus verificationStatus = VerificationStatus.UNSUBMITTED;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "rejection_at")
    private LocalDateTime rejectionAt;

    @Column(name = "license_issued_date")
    private LocalDate licenseIssuedDate;

    @Column(name = "scope_of_practice", columnDefinition = "TEXT")
    private String scopeOfPractice;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "doctor_specialties",
            joinColumns = @JoinColumn(name = "doctor_profile_id"),
            inverseJoinColumns = @JoinColumn(name = "specialty_id")
    )
    private Set<Specialty> specialties = new HashSet<>();

    @Column(length = 50)
    private String academicTitle; // GS.TS, PGS.TS, TS.BS, ThS.BS, BS.CKII, BS.CKI

    @Column(length = 150)
    private String hospitalAffiliation; // BV Đại Học Y Dược TP.HCM, BV Chợ Rẫy, BV Bạch Mai

    @Column(length = 100)
    private String city; // TP. Hồ Chí Minh, TP. Quy Nhơn, Hà Nội, Đà Nẵng

    @Column(length = 100)
    private String district; // Quận 5, Bình Định...

    @Column(name = "clinic_address", length = 300)
    private String clinicAddress; // Địa chỉ phòng khám / nơi tiếp nhận bệnh nhân trực tiếp

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    @Column(length = 150)
    private String department; // Khoa Tim Mạch Can Thiệp, Khoa Tiêu Hóa Gan Mật...

    @Column(length = 150)
    private String licenseIssuedBy; // Bộ Y Tế / Sở Y Tế

    @Column
    private Double rating = 4.9;

    @Column
    private Integer totalConsultations = 1250;

    @Column(name = "review_count")
    private Integer reviewCount = 0;

    @Column(name = "slot_duration_minutes", nullable = false)
    private Integer slotDurationMinutes = 30;

    @Column(name = "buffer_time_minutes", nullable = false)
    private Integer bufferTimeMinutes = 0;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    public DoctorProfile() {}

    public VerificationStatus getVerificationStatus() { return verificationStatus != null ? verificationStatus : (isVerified ? VerificationStatus.APPROVED : VerificationStatus.UNSUBMITTED); }
    public void setVerificationStatus(VerificationStatus verificationStatus) { this.verificationStatus = verificationStatus; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public LocalDateTime getRejectionAt() { return rejectionAt; }
    public void setRejectionAt(LocalDateTime rejectionAt) { this.rejectionAt = rejectionAt; }

    public LocalDate getLicenseIssuedDate() { return licenseIssuedDate; }
    public void setLicenseIssuedDate(LocalDate licenseIssuedDate) { this.licenseIssuedDate = licenseIssuedDate; }

    public String getScopeOfPractice() { return scopeOfPractice; }
    public void setScopeOfPractice(String scopeOfPractice) { this.scopeOfPractice = scopeOfPractice; }

    public String getLicenseDocumentStoragePath() { return licenseDocumentStoragePath; }
    public void setLicenseDocumentStoragePath(String licenseDocumentStoragePath) { this.licenseDocumentStoragePath = licenseDocumentStoragePath; }

    public String getAcademicTitle() { return academicTitle; }
    public void setAcademicTitle(String academicTitle) { this.academicTitle = academicTitle; }

    public String getHospitalAffiliation() { return hospitalAffiliation; }
    public void setHospitalAffiliation(String hospitalAffiliation) { this.hospitalAffiliation = hospitalAffiliation; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }

    public String getClinicAddress() { return clinicAddress; }
    public void setClinicAddress(String clinicAddress) { this.clinicAddress = clinicAddress; }

    public Double getLatitude() { return latitude; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }

    public Double getLongitude() { return longitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public String getLicenseIssuedBy() { return licenseIssuedBy; }
    public void setLicenseIssuedBy(String licenseIssuedBy) { this.licenseIssuedBy = licenseIssuedBy; }

    public Double getRating() { return rating; }
    public void setRating(Double rating) { this.rating = rating; }

    public Integer getTotalConsultations() { return totalConsultations; }
    public void setTotalConsultations(Integer totalConsultations) { this.totalConsultations = totalConsultations; }

    public Integer getReviewCount() { return reviewCount != null ? reviewCount : 0; }
    public void setReviewCount(Integer reviewCount) { this.reviewCount = reviewCount; }

    public int getSlotDurationMinutes() {
        return slotDurationMinutes != null && slotDurationMinutes > 0 ? slotDurationMinutes : 30;
    }

    public void setSlotDurationMinutes(Integer slotDurationMinutes) {
        this.slotDurationMinutes = (slotDurationMinutes != null && slotDurationMinutes > 0) ? slotDurationMinutes : 30;
    }

    public int getBufferTimeMinutes() {
        return bufferTimeMinutes != null && bufferTimeMinutes >= 0 ? bufferTimeMinutes : 0;
    }

    public void setBufferTimeMinutes(Integer bufferTimeMinutes) {
        this.bufferTimeMinutes = (bufferTimeMinutes != null && bufferTimeMinutes >= 0) ? bufferTimeMinutes : 0;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getLicenseDocumentUrl() { return licenseDocumentUrl; }
    public void setLicenseDocumentUrl(String licenseDocumentUrl) { this.licenseDocumentUrl = licenseDocumentUrl; }

    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }

    public int getYearsOfExperience() { return yearsOfExperience; }
    public void setYearsOfExperience(int yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }

    public boolean isVerified() { return isVerified; }
    public void setVerified(boolean verified) { isVerified = verified; }

    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }

    public Set<Specialty> getSpecialties() { return specialties; }
    public void setSpecialties(Set<Specialty> specialties) { this.specialties = specialties; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
