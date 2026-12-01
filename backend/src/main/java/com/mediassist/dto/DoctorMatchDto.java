package com.mediassist.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
public class DoctorMatchDto {

    private UUID doctorId;
    private String fullName;
    private String bio;
    private String licenseNumber;
    private int yearsOfExperience;
    private BigDecimal consultationFee;
    private double similarityScore;
    private List<String> specialties;
    private String academicTitle;
    private String hospitalAffiliation;
    private String city;
    private String district;
    private String clinicAddress;
    private Double latitude;
    private Double longitude;
    private Double distanceKm;
    private Double rating = null;
    private int reviewCount = 0;
    private boolean aiRecommended;
    private String aiRecommendationReason;

    // Clinical Input Defense metadata
    private boolean emergencyRedFlag;
    private String emergencyWarning;
    private boolean outOfDomain;
    private String outOfDomainGuidance;
    private String normalizedClinicalQuery;
    private List<String> affirmedSymptoms;
    private List<String> negatedSymptoms;

    public DoctorMatchDto() {}

    public DoctorMatchDto(UUID doctorId, String fullName, String bio, String licenseNumber,
                          int yearsOfExperience, BigDecimal consultationFee, double similarityScore,
                          List<String> specialties) {
        this(doctorId, fullName, bio, licenseNumber, yearsOfExperience, consultationFee, similarityScore, specialties, "TS.BS", "BV Đại Học Y Dược TP.HCM", null, 0);
    }

    public DoctorMatchDto(UUID doctorId, String fullName, String bio, String licenseNumber,
                          int yearsOfExperience, BigDecimal consultationFee, double similarityScore,
                          List<String> specialties, String academicTitle, String hospitalAffiliation) {
        this(doctorId, fullName, bio, licenseNumber, yearsOfExperience, consultationFee, similarityScore, specialties, academicTitle, hospitalAffiliation, null, 0);
    }

    public DoctorMatchDto(UUID doctorId, String fullName, String bio, String licenseNumber,
                          int yearsOfExperience, BigDecimal consultationFee, double similarityScore,
                          List<String> specialties, String academicTitle, String hospitalAffiliation,
                          Double rating, int reviewCount) {
        this.doctorId = doctorId;
        this.fullName = fullName;
        this.bio = bio;
        this.licenseNumber = licenseNumber;
        this.yearsOfExperience = yearsOfExperience;
        this.consultationFee = consultationFee;
        this.similarityScore = similarityScore;
        this.specialties = specialties;
        this.academicTitle = academicTitle != null ? academicTitle : "TS.BS";
        this.hospitalAffiliation = hospitalAffiliation != null ? hospitalAffiliation : "BV Đại Học Y Dược TP.HCM";
        this.rating = (reviewCount > 0) ? rating : null;
        this.reviewCount = reviewCount;
    }

    public UUID getDoctorId() { return doctorId; }
    public void setDoctorId(UUID doctorId) { this.doctorId = doctorId; }

    @com.fasterxml.jackson.annotation.JsonProperty("id")
    public UUID getId() { return doctorId; }

    @com.fasterxml.jackson.annotation.JsonProperty("id")
    public void setId(UUID id) { this.doctorId = id; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public int getYearsOfExperience() { return yearsOfExperience; }
    public void setYearsOfExperience(int yearsOfExperience) { this.yearsOfExperience = yearsOfExperience; }

    public BigDecimal getConsultationFee() { return consultationFee; }
    public void setConsultationFee(BigDecimal consultationFee) { this.consultationFee = consultationFee; }

    public double getSimilarityScore() { return similarityScore; }
    public void setSimilarityScore(double similarityScore) { this.similarityScore = similarityScore; }

    public List<String> getSpecialties() { return specialties; }
    public void setSpecialties(List<String> specialties) { this.specialties = specialties; }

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

    public Double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(Double distanceKm) { this.distanceKm = distanceKm; }

    public boolean isAiRecommended() { return aiRecommended; }
    public void setAiRecommended(boolean aiRecommended) { this.aiRecommended = aiRecommended; }

    public String getAiRecommendationReason() { return aiRecommendationReason; }
    public void setAiRecommendationReason(String aiRecommendationReason) { this.aiRecommendationReason = aiRecommendationReason; }

    public Double getRating() { return rating != null ? rating : 4.9; }
    public void setRating(Double rating) { this.rating = rating; }

    public int getReviewCount() { return reviewCount; }
    public void setReviewCount(int reviewCount) { this.reviewCount = reviewCount; }

    public boolean isEmergencyRedFlag() { return emergencyRedFlag; }
    public void setEmergencyRedFlag(boolean emergencyRedFlag) { this.emergencyRedFlag = emergencyRedFlag; }

    public String getEmergencyWarning() { return emergencyWarning; }
    public void setEmergencyWarning(String emergencyWarning) { this.emergencyWarning = emergencyWarning; }

    public boolean isOutOfDomain() { return outOfDomain; }
    public void setOutOfDomain(boolean outOfDomain) { this.outOfDomain = outOfDomain; }

    public String getOutOfDomainGuidance() { return outOfDomainGuidance; }
    public void setOutOfDomainGuidance(String outOfDomainGuidance) { this.outOfDomainGuidance = outOfDomainGuidance; }

    public String getNormalizedClinicalQuery() { return normalizedClinicalQuery; }
    public void setNormalizedClinicalQuery(String normalizedClinicalQuery) { this.normalizedClinicalQuery = normalizedClinicalQuery; }

    public List<String> getAffirmedSymptoms() { return affirmedSymptoms; }
    public void setAffirmedSymptoms(List<String> affirmedSymptoms) { this.affirmedSymptoms = affirmedSymptoms; }

    public List<String> getNegatedSymptoms() { return negatedSymptoms; }
    public void setNegatedSymptoms(List<String> negatedSymptoms) { this.negatedSymptoms = negatedSymptoms; }
}
