package com.mediassist.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.text.Normalizer;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Service to dynamically fetch random patient personas from Meddies/meddies-persona-vie
 * and format them into authentic hospital medical lab report PDFs using Apache PDFBox 3.0.4.
 */
@Service
public class MeddiesPdfGeneratorService {

    private static final Logger log = LoggerFactory.getLogger(MeddiesPdfGeneratorService.class);
    private static final String MEDDIES_API_URL = "https://datasets-server.huggingface.co/rows?dataset=Meddies%2Fmeddies-persona-vie&config=default&split=train&limit=1&offset=";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(3))
            .build();

    public static class GeneratedPdfResult {
        private final String fileName;
        private final String patientName;
        private final byte[] pdfBytes;

        public GeneratedPdfResult(String fileName, String patientName, byte[] pdfBytes) {
            this.fileName = fileName;
            this.patientName = patientName;
            this.pdfBytes = pdfBytes;
        }

        public String getFileName() {
            return fileName;
        }

        public String getPatientName() {
            return patientName;
        }

        public byte[] getPdfBytes() {
            return pdfBytes;
        }
    }

    public static class IndicatorRow {
        public final String name;
        public final String loincCode;
        public final String value;
        public final String unit;
        public final String refRange;
        public final String status;
        public final String category;

        public IndicatorRow(String name, String loincCode, String value, String unit, String refRange, String status, String category) {
            this.name = name;
            this.loincCode = loincCode;
            this.value = value;
            this.unit = unit;
            this.refRange = refRange;
            this.status = status;
            this.category = category;
        }

        public IndicatorRow(String name, String loincCode, String value, String unit, String refRange, String status) {
            this(name, loincCode, value, unit, refRange, status, "XET NGHIEM TONG QUAT");
        }

        public IndicatorRow(String name, String value, String unit, String refRange, String status) {
            this(name, null, value, unit, refRange, status, "XET NGHIEM TONG QUAT");
        }
    }

    public static class PatientModel {
        public String fullName;
        public int age;
        public String gender;
        public String province;
        public String district;
        public String dialect;
        public String cccd;
        public String bhyt;
        public String insuranceType;
        public String patientCode;
        public String bloodType;
        public String bmi;
        public String allergiesSummary;
        public String medicationsSummary;
        public String traditionalMedicinesSummary;
        public String lifestyleSummary;
        public String pregnancyStatus;
        public String healthLiteracy;
        public String chiefComplaint;
        public String history;
        public String hospitalName;
        public String department;
        public String doctorName;
        public List<IndicatorRow> indicators = new ArrayList<>();
    }

    /**
     * Generates a random medical report PDF by pulling from Hugging Face or the internal resilient pool.
     */
    public GeneratedPdfResult generateRandomMeddiesPdf() {
        PatientModel patient = fetchRandomPersonaFromHuggingFace();
        if (patient == null) {
            patient = pickFallbackPersona();
        }
        return renderPdfForPatient(patient);
    }

    /**
     * Renders a GeneratedPdfResult directly from a populated PatientModel.
     */
    public GeneratedPdfResult renderPdfForPatient(PatientModel patient) {
        byte[] pdfBytes = renderPdf(patient);
        String safeName = stripAccents(patient.fullName).replaceAll("[^a-zA-Z0-9]+", "_");
        String fileName = "Phieu_Xet_Nghiem_" + safeName + ".pdf";

        log.info("📄 [MEDDIES PDF GENERATED] Successfully generated sample PDF: {} ({} bytes) for patient: {}",
                fileName, pdfBytes.length, patient.fullName);

        return new GeneratedPdfResult(fileName, patient.fullName, pdfBytes);
    }

    /**
     * Attempts to query a random record from the 150,000 Meddies Persona VIE Hugging Face dataset.
     */
    private PatientModel fetchRandomPersonaFromHuggingFace() {
        try {
            int offset = ThreadLocalRandom.current().nextInt(0, 150000);
            String url = MEDDIES_API_URL + offset;

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(3))
                    .header("User-Agent", "MediAssist-AI/1.0")
                    .GET()
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                JsonNode root = objectMapper.readTree(resp.body());
                JsonNode rows = root.path("rows");
                if (rows.isArray() && !rows.isEmpty()) {
                    return parseHuggingFaceRow(rows.get(0).path("row"));
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Meddies API request interrupted (falling back to resilient persona pool): {}", e.getMessage());
        } catch (Exception e) {
            log.warn("Could not query HuggingFace Meddies API (falling back to resilient persona pool): {}", e.getMessage());
        }
        return null;
    }

    /**
     * Parses all 8 clinical/context root groups of a Meddies/meddies-persona-vie row into a PatientModel.
     */
    public PatientModel parseHuggingFaceRow(JsonNode row) {
        JsonNode demo = row.path("demographics");
        JsonNode socio = row.path("socioeconomic");
        JsonNode lifestyle = row.path("lifestyle");
        JsonNode med = row.path("medical_history");
        JsonNode meds = row.path("medications");
        JsonNode behavior = row.path("healthcare_behavior");
        JsonNode llm = row.path("llm_fields");

        PatientModel p = new PatientModel();
        p.fullName = demo.path("full_name").asText("Nguyen Van An");
        p.age = demo.path("age").asInt(45);
        p.gender = demo.path("gender").asText("Nam");
        p.province = demo.path("province").asText("Ha Noi");
        p.district = demo.path("district").asText("Dong Da");
        p.dialect = demo.path("dialect").asText("");
        p.insuranceType = socio.path("insurance_type").asText("BHYT");

        p.bloodType = med.path("blood_type").asText("O+");
        JsonNode bmiNode = med.path("bmi");
        p.bmi = bmiNode.isNumber() ? String.format(Locale.US, "%.1f", bmiNode.asDouble()) : bmiNode.asText("22.5");
        p.pregnancyStatus = med.path("pregnancy_status").asText("");

        p.allergiesSummary = summarizeArrayField(med.path("allergies"), "Khong ghi nhan", 2);
        String westernMeds = summarizeArrayField(meds.path("current_medications"), "", 2);
        if (westernMeds.isBlank()) {
            westernMeds = summarizeArrayField(med.path("current_medications"), "", 2);
        }
        p.medicationsSummary = westernMeds.isBlank() ? "Khong dung thuoc" : westernMeds;

        String herbal = summarizeArrayField(meds.path("traditional_medicines"), "", 1);
        if (herbal.isBlank()) {
            herbal = summarizeArrayField(med.path("traditional_remedies"), "", 1);
        }
        p.traditionalMedicinesSummary = herbal;

        String smoking = lifestyle.path("smoking_status").asText("");
        String alcohol = lifestyle.path("alcohol_consumption").asText("");
        List<String> lifeParts = new ArrayList<>();
        if (!smoking.isBlank()) lifeParts.add("Thuoc la: " + smoking);
        if (!alcohol.isBlank()) lifeParts.add("Ruou bia: " + alcohol);
        p.lifestyleSummary = lifeParts.isEmpty() ? "Binh thuong" : String.join(", ", lifeParts);
        p.healthLiteracy = behavior.path("health_literacy_level").asText("");

        p.chiefComplaint = llm.path("chief_complaint").asText("Kham tong quat va xet nghiem dinh ky");
        String hpi = llm.path("history_of_present_illness").asText("");
        p.history = hpi;

        populateClinicalMetadata(p, med);
        return p;
    }

    private String summarizeArrayField(JsonNode arrNode, String fallback, int maxItems) {
        if (arrNode == null || !arrNode.isArray() || arrNode.isEmpty()) {
            return fallback;
        }
        List<String> items = new ArrayList<>();
        for (JsonNode item : arrNode) {
            String text;
            if (item.isObject()) {
                text = item.path("drug_name").asText(
                        item.path("name").asText(
                                item.path("remedy_name").asText(
                                        item.path("allergen").asText(""))));
            } else {
                text = item.asText("");
            }
            text = text == null ? "" : text.trim();
            if (!text.isEmpty() && !"none".equalsIgnoreCase(text) && !"khong".equalsIgnoreCase(stripAccents(text))) {
                items.add(text);
            }
            if (items.size() >= maxItems) {
                break;
            }
        }
        return items.isEmpty() ? fallback : String.join(", ", items);
    }

    private void populateClinicalMetadata(PatientModel p, JsonNode medHistory) {
        if (medHistory != null && (p.history == null || p.history.isBlank())) {
            JsonNode chronic = medHistory.path("chronic_conditions");
            if (chronic.isArray() && !chronic.isEmpty()) {
                p.history = "Tien su benh: " + chronic.get(0).asText("");
            }
        }
        p.cccd = String.format("0%02d%09d",
                ThreadLocalRandom.current().nextInt(1, 99),
                ThreadLocalRandom.current().nextInt(100000000, 999999999));
        p.bhyt = String.format("DN4%02d%010d",
                ThreadLocalRandom.current().nextInt(10, 99),
                ThreadLocalRandom.current().nextLong(1000000000L, 9999999999L));
        p.patientCode = "BN" + LocalDate.now().getYear() % 100 + String.format("%05d", ThreadLocalRandom.current().nextInt(1000, 99999));

        String[] hospitals = {
                "BENH VIEN BACH MAI",
                "BENH VIEN CHO RAY",
                "BENH VIEN DAI HOC Y DUOC TP.HCM",
                "BENH VIEN DA KHOA TRUNG UONG",
                "BENH VIEN THONG NHAT"
        };
        p.hospitalName = hospitals[ThreadLocalRandom.current().nextInt(hospitals.length)];

        String[] doctors = {
                "TS.BS Nguyen Van An",
                "PGS.TS Vu Dinh Hung",
                "BS.CKII Tran Thi Mai",
                "BS.CKI Le Van Cuong",
                "ThS.BS Pham Quoc Thang"
        };
        p.doctorName = doctors[ThreadLocalRandom.current().nextInt(doctors.length)];

        String pregLower = stripAccents(p.pregnancyStatus).toLowerCase();
        boolean isActivePregnancy = !pregLower.isBlank()
                && !pregLower.contains("khong")
                && !pregLower.contains("chua")
                && !pregLower.contains("sau sinh")
                && (pregLower.contains("mang thai") || pregLower.contains("co thai") || pregLower.contains("thai ky") || pregLower.contains("pregnant"));

        boolean isFemale = stripAccents(p.gender).toLowerCase().contains("nu");
        Map<String, IndicatorRow> panel = buildFullClinicalPanel(isFemale);

        String complaintLower = stripAccents((p.chiefComplaint == null ? "" : p.chiefComplaint) + " " + (p.history == null ? "" : p.history)).toLowerCase();
        String lifestyleLower = stripAccents(p.lifestyleSummary).toLowerCase();
        if (isActivePregnancy) {
            p.department = "Khoa San - Phu Khoa";
            overrideIndicator(panel, "718-7", "106.0", "GIAM");
            overrideIndicator(panel, "789-8", "3.55", "GIAM");
            overrideIndicator(panel, "2276-4", "11.2", "GIAM");
            overrideIndicator(panel, "2345-7", "6.8", "TANG");
            overrideIndicator(panel, "3016-3", "4.65", "TANG NHE");
            overrideIndicator(panel, "1988-5", "7.4", "TANG NHE");
        } else if (complaintLower.contains("nguc") || complaintLower.contains("tim") || complaintLower.contains("mach")) {
            p.department = "Khoa Noi Tim Mach";
            overrideIndicator(panel, "2093-3", "6.8", "TANG");
            overrideIndicator(panel, "2571-8", "2.9", "TANG");
            overrideIndicator(panel, "2085-9", "0.82", "GIAM");
            overrideIndicator(panel, "13457-7", "4.35", "TANG");
            overrideIndicator(panel, "6598-7", "0.045", "TANG CAO");
            overrideIndicator(panel, "2823-3", "5.25", "TANG NHE");
            overrideIndicator(panel, "1988-5", "12.4", "TANG");
        } else if (complaintLower.contains("gan") || complaintLower.contains("bung") || complaintLower.contains("vang da") || complaintLower.contains("ruou")) {
            p.department = "Khoa Noi Tieu Hoa - Gan Mat";
            overrideIndicator(panel, "1920-8", "88.0", "TANG CAO");
            overrideIndicator(panel, "1742-6", "95.0", "TANG CAO");
            overrideIndicator(panel, "2324-2", "145.0", "TANG CAO");
            overrideIndicator(panel, "1975-2", "22.5", "TANG");
            overrideIndicator(panel, "1751-7", "32.5", "GIAM");
            overrideIndicator(panel, "2571-8", "2.45", "TANG");
            overrideIndicator(panel, "1988-5", "9.6", "TANG");
        } else if (complaintLower.contains("duong") || complaintLower.contains("tieu") || complaintLower.contains("khat")) {
            p.department = "Khoa Noi Tiet - Dai Thao Duong";
            overrideIndicator(panel, "2345-7", "9.6", "TANG CAO");
            overrideIndicator(panel, "4548-4", "8.7", "TANG CAO");
            overrideIndicator(panel, "2093-3", "5.9", "TANG");
            overrideIndicator(panel, "2571-8", "2.65", "TANG");
            overrideIndicator(panel, "13457-7", "3.8", "TANG");
            overrideIndicator(panel, "2888-6", "0.32", "TANG");
        } else if (complaintLower.contains("suy than") || complaintLower.contains("viem than") || complaintLower.contains("chuc nang than")
                || complaintLower.contains("phu") || complaintLower.contains("tieu dem")
                || (complaintLower.contains("than") && !complaintLower.contains("toan than") && !complaintLower.contains("than kinh"))) {
            p.department = "Khoa Noi Than - Tiet Nieu";
            overrideIndicator(panel, "2160-0", "175.0", "TANG CAO");
            overrideIndicator(panel, "3094-0", "15.2", "TANG CAO");
            overrideIndicator(panel, "33914-3", "36.0", "GIAM NANG");
            overrideIndicator(panel, "3084-1", "495.0", "TANG");
            overrideIndicator(panel, "2823-3", "5.3", "TANG NHE");
            overrideIndicator(panel, "2888-6", "0.85", "TANG CAO");
            overrideIndicator(panel, "718-7", "108.0", "GIAM");
        } else if (lifestyleLower.contains("nhieu") || lifestyleLower.contains("hang ngay") || lifestyleLower.contains("thuong xuyen")) {
            if (lifestyleLower.contains("ruou")) {
                p.department = "Khoa Noi Tieu Hoa - Gan Mat";
                overrideIndicator(panel, "2324-2", "118.0", "TANG CAO");
                overrideIndicator(panel, "1742-6", "74.0", "TANG");
                overrideIndicator(panel, "1920-8", "68.0", "TANG");
                overrideIndicator(panel, "2571-8", "2.6", "TANG");
                overrideIndicator(panel, "3084-1", "455.0", "TANG");
            } else {
                p.department = "Khoa Ho Hap & Phoi";
                overrideIndicator(panel, "6690-2", "11.9", "TANG");
                overrideIndicator(panel, "770-8", "76.4", "TANG");
                overrideIndicator(panel, "1988-5", "18.2", "TANG CAO");
                overrideIndicator(panel, "33959-8", "0.68", "TANG");
                overrideIndicator(panel, "2093-3", "5.6", "TANG");
            }
        } else {
            p.department = "Khoa Xet Nghiem Tong Quat";
            overrideIndicator(panel, "6690-2", "13.8", "TANG");
            overrideIndicator(panel, "770-8", "78.5", "TANG");
            overrideIndicator(panel, "1988-5", "24.5", "TANG CAO");
            overrideIndicator(panel, "33959-8", "0.75", "TANG");
            overrideIndicator(panel, "2345-7", "6.8", "TANG NHE");
            overrideIndicator(panel, "2093-3", "5.5", "TANG");
        }

        p.indicators.clear();
        p.indicators.addAll(panel.values());
    }

    private Map<String, IndicatorRow> buildFullClinicalPanel(boolean isFemale) {
        Map<String, IndicatorRow> panel = new LinkedHashMap<>();

        String c1 = "I. HUYET HOC TE BAO & SAT (CBC / HEMATOLOGY)";
        addRow(panel, "Bach cau (WBC)", "6690-2", "6.8", "G/L", "4.0 - 10.0", "BINH THUONG", c1);
        addRow(panel, "Neutrophil (NEU%)", "770-8", "58.2", "%", "40.0 - 70.0", "BINH THUONG", c1);
        addRow(panel, "Hong cau (RBC)", "789-8", isFemale ? "4.3" : "4.8", "T/L", "3.8 - 5.3", "BINH THUONG", c1);
        addRow(panel, "Hemoglobin (Hb)", "718-7", isFemale ? "132.0" : "145.0", "g/L", "120.0 - 165.0", "BINH THUONG", c1);
        addRow(panel, "Tieu cau (PLT)", "777-3", "255.0", "G/L", "150.0 - 450.0", "BINH THUONG", c1);
        addRow(panel, "Ferritin huyet thanh", "2276-4", isFemale ? "68.0" : "135.0", "ug/L", "15.0 - 300.0", "BINH THUONG", c1);

        String c2 = "II. DUONG HUYET & TUYEN GIAP (ENDOCRINE & THYROID)";
        addRow(panel, "Glucose huyet doi", "2345-7", "5.2", "mmol/L", "3.9 - 6.4", "BINH THUONG", c2);
        addRow(panel, "HbA1c", "4548-4", "5.4", "%", "4.0 - 6.0", "BINH THUONG", c2);
        addRow(panel, "TSH tuyen giap", "3016-3", "1.85", "mIU/L", "0.27 - 4.20", "BINH THUONG", c2);
        addRow(panel, "FT4 tuyen giap", "3024-7", "16.4", "pmol/L", "12.0 - 22.0", "BINH THUONG", c2);

        String c3 = "III. MO MAU & TIM MACH (LIPID & CARDIAC)";
        addRow(panel, "HDL-Cholesterol", "2085-9", "1.45", "mmol/L", "> 0.9", "BINH THUONG", c3);
        addRow(panel, "LDL-Cholesterol", "13457-7", "2.55", "mmol/L", "< 3.4", "BINH THUONG", c3);
        addRow(panel, "Cholesterol toan phan", "2093-3", "4.6", "mmol/L", "3.9 - 5.2", "BINH THUONG", c3);
        addRow(panel, "Triglyceride", "2571-8", "1.32", "mmol/L", "0.46 - 1.88", "BINH THUONG", c3);
        addRow(panel, "Troponin T hs", "6598-7", "0.008", "ng/mL", "< 0.014", "BINH THUONG", c3);

        String c4 = "IV. CHUC NANG GAN MAT & VIEM GAN (LIVER PANEL)";
        addRow(panel, "Men gan AST (SGOT)", "1920-8", "24.0", "U/L", "< 37.0", "BINH THUONG", c4);
        addRow(panel, "Men gan ALT (SGPT)", "1742-6", "26.0", "U/L", "< 41.0", "BINH THUONG", c4);
        addRow(panel, "Gamma-GT (GGT)", "2324-2", "28.0", "U/L", "11.0 - 50.0", "BINH THUONG", c4);
        addRow(panel, "Bilirubin toan phan", "1975-2", "11.2", "umol/L", "5.1 - 17.0", "BINH THUONG", c4);
        addRow(panel, "Albumin huyet thanh", "1751-7", "42.5", "g/L", "35.0 - 52.0", "BINH THUONG", c4);
        addRow(panel, "HBsAg (Viem gan B)", "5195-3", "0.32", "COI", "< 1.0", "BINH THUONG", c4);

        String c5 = "V. CHUC NANG THAN, DIEN GIAI & NUOC TIEU (RENAL)";
        addRow(panel, "Ure mau (BUN)", "3094-0", "5.1", "mmol/L", "2.5 - 7.5", "BINH THUONG", c5);
        addRow(panel, "Creatinine", "2160-0", isFemale ? "68.0" : "84.0", "umol/L", "44.0 - 106.0", "BINH THUONG", c5);
        addRow(panel, "eGFR", "33914-3", "98.0", "mL/min/1.73m2", "> 90.0", "BINH THUONG", c5);
        addRow(panel, "Acid Uric", "3084-1", isFemale ? "265.0" : "335.0", "umol/L", "150.0 - 420.0", "BINH THUONG", c5);
        addRow(panel, "Kali mau (K+)", "2823-3", "4.1", "mmol/L", "3.5 - 5.0", "BINH THUONG", c5);
        addRow(panel, "Natri mau (Na+)", "2951-2", "140.0", "mmol/L", "135.0 - 145.0", "BINH THUONG", c5);
        addRow(panel, "Protein nieu", "2888-6", "0.04", "g/L", "< 0.15", "BINH THUONG", c5);

        String c6 = "VI. MIEN DICH & CHI SO VIEM (INFLAMMATION)";
        addRow(panel, "Protein C phan ung (CRP)", "1988-5", "2.1", "mg/L", "< 5.0", "BINH THUONG", c6);
        addRow(panel, "Procalcitonin (PCT)", "33959-8", "0.08", "ng/mL", "< 0.5", "BINH THUONG", c6);

        return panel;
    }

    private void addRow(Map<String, IndicatorRow> panel, String name, String loincCode, String value, String unit, String refRange, String status, String category) {
        panel.put(loincCode, new IndicatorRow(name, loincCode, value, unit, refRange, status, category));
    }

    private void overrideIndicator(Map<String, IndicatorRow> panel, String loincCode, String newValue, String newStatus) {
        IndicatorRow existing = panel.get(loincCode);
        if (existing != null) {
            panel.put(loincCode, new IndicatorRow(existing.name, existing.loincCode, newValue, existing.unit, existing.refRange, newStatus, existing.category));
        }
    }

    private PatientModel pickFallbackPersona() {
        PatientModel[] pool = new PatientModel[5];

        // 1. Tim mach
        PatientModel p1 = new PatientModel();
        p1.fullName = "Nguyen Van Binh";
        p1.age = 58;
        p1.gender = "Nam";
        p1.province = "Ha Noi";
        p1.district = "Hai Ba Trung";
        p1.bloodType = "A+";
        p1.bmi = "25.4";
        p1.allergiesSummary = "Khong ghi nhan";
        p1.medicationsSummary = "Aspirin 81mg, Atorvastatin 20mg";
        p1.lifestyleSummary = "Thuoc la: Da bo, Ruou bia: Thinh thoang";
        p1.insuranceType = "BHYT 80%";
        p1.chiefComplaint = "Dau that nguc trai khi len cau thang, hoi hop danh trong nguc";
        p1.history = "Tien su tang huyet ap va roi loan lipid mau 3 nam. Khoang 1 tuan nay xuat hien con dau tuc nguc trai...";
        populateClinicalMetadata(p1, null);
        pool[0] = p1;

        // 2. Gan mat
        PatientModel p2 = new PatientModel();
        p2.fullName = "Tran Van Tuan";
        p2.age = 45;
        p2.gender = "Nam";
        p2.province = "TP.HCM";
        p2.district = "Quan 5";
        p2.bloodType = "O+";
        p2.bmi = "24.8";
        p2.allergiesSummary = "Penicillin";
        p2.medicationsSummary = "Silymarin 140mg";
        p2.lifestyleSummary = "Ruou bia: Thuong xuyen";
        p2.insuranceType = "BHYT 80%";
        p2.chiefComplaint = "Met moi, chieu an khong ngon, dau am i ha suon phai";
        p2.history = "Uong bia ruou thuong xuyen. Men gan tang cao trong lan kham suc khoe dinh ky...";
        populateClinicalMetadata(p2, null);
        pool[1] = p2;

        // 3. Dai thao duong
        PatientModel p3 = new PatientModel();
        p3.fullName = "Le Thi Lan";
        p3.age = 52;
        p3.gender = "Nu";
        p3.province = "Da Nang";
        p3.district = "Hai Chau";
        p3.bloodType = "B+";
        p3.bmi = "26.1";
        p3.allergiesSummary = "Khong ghi nhan";
        p3.medicationsSummary = "Metformin 500mg";
        p3.lifestyleSummary = "Binh thuong";
        p3.insuranceType = "BHYT 100%";
        p3.chiefComplaint = "Uong nhieu, tieu nhieu, sut 3kg trong 1 thang";
        p3.history = "Phat hien duong huyet luc doi cao 9.6 mmol/L, mat nhin mo nhe...";
        populateClinicalMetadata(p3, null);
        pool[2] = p3;

        // 4. Than - Tiet nieu
        PatientModel p4 = new PatientModel();
        p4.fullName = "Pham Quoc Dung";
        p4.age = 64;
        p4.gender = "Nam";
        p4.province = "Can Tho";
        p4.district = "Ninh Kieu";
        p4.bloodType = "AB+";
        p4.bmi = "23.2";
        p4.allergiesSummary = "NSAID";
        p4.medicationsSummary = "Losartan 50mg";
        p4.lifestyleSummary = "It van dong";
        p4.insuranceType = "BHYT 100%";
        p4.chiefComplaint = "Phu hai chi duoi vao buoi sang, tieu dem 3-4 lan";
        p4.history = "Tien su tang huyet ap lau nam. Xet nghiem thay Creatinine tang cao, eGFR suy giam...";
        populateClinicalMetadata(p4, null);
        pool[3] = p4;

        // 5. Nhiem trung - Sot
        PatientModel p5 = new PatientModel();
        p5.fullName = "Hoang Thu Trang";
        p5.age = 29;
        p5.gender = "Nu";
        p5.province = "Hai Phong";
        p5.district = "Le Chan";
        p5.bloodType = "O+";
        p5.bmi = "20.8";
        p5.allergiesSummary = "Hai san";
        p5.medicationsSummary = "Paracetamol 500mg";
        p5.lifestyleSummary = "Khong hut thuoc";
        p5.insuranceType = "BHYT 80%";
        p5.chiefComplaint = "Sot cao 39 do C kem ho khan, dau nhuc co toan than";
        p5.history = "Sot lien tuc 3 ngay nay, da uong ha sot Paracetamol nhung con sot tai phat...";
        populateClinicalMetadata(p5, null);
        pool[4] = p5;

        int index = ThreadLocalRandom.current().nextInt(pool.length);
        return pool[index];
    }

    /**
     * Renders a standardized hospital clinical lab report into PDF bytes using Apache PDFBox 3.0.4.
     */
    private byte[] renderPdf(PatientModel p) {
        try (PDDocument document = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);

            PDType1Font fontBold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font fontRegular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            PDType1Font fontOblique = new PDType1Font(Standard14Fonts.FontName.HELVETICA_OBLIQUE);

            float margin = 42;
            float colVal = margin + 190;
            float colUnit = margin + 248;
            float colRef = margin + 322;
            float colStatus = margin + 416;
            int pageNum = 1;

            PDPageContentStream cs = new PDPageContentStream(document, page);
            try {
                float y = 785;

                // 1. Hospital Header
                drawText(cs, fontBold, 15, margin, y, p.hospitalName);

                y -= 16;
                drawText(cs, fontRegular, 9.5f, margin, y, p.department + " - PHONG XET NGHIEM SINH HOA & HUYET HOC");

                // Decorative Line
                y -= 7;
                cs.setLineWidth(1.5f);
                cs.moveTo(margin, y);
                cs.lineTo(PDRectangle.A4.getWidth() - margin, y);
                cs.stroke();

                // 2. Title
                y -= 24;
                drawText(cs, fontBold, 13.5f, 155, y, "KET QUA XET NGHIEM Y KHOA TOAN DIEN");

                y -= 12;
                drawText(cs, fontOblique, 8.5f, 175, y, "(Trich xuat he thong Benh an Dien tu EMR / HIS)");

                // 3. Patient Demographics & Administrative Information
                y -= 20;
                drawText(cs, fontBold, 9.5f, margin, y, "THONG TIN BENH NHAN (PATIENT PROFILE):");

                y -= 14;
                drawText(cs, fontRegular, 8.5f, margin, y, "Ho va ten: " + p.fullName);
                drawText(cs, fontRegular, 8.5f, 238, y, "Tuoi: " + p.age + "  -  Gioi tinh: " + p.gender);
                drawText(cs, fontRegular, 8.5f, 430, y, "Ma BN: " + p.patientCode);

                y -= 13;
                drawText(cs, fontRegular, 8.5f, margin, y, "So CCCD: " + p.cccd);
                drawText(cs, fontRegular, 8.5f, 238, y, "The BHYT: " + p.bhyt);
                drawText(cs, fontRegular, 8.5f, 430, y, "SID: " + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

                y -= 13;
                drawText(cs, fontRegular, 8.5f, margin, y, "Dia chi: " + p.district + ", " + p.province);
                String docDisplay = "BS chi dinh: " + stripAccents(p.doctorName);
                if (docDisplay.length() > 32) docDisplay = docDisplay.substring(0, 32) + "...";
                drawText(cs, fontRegular, 8.5f, 238, y, docDisplay);
                drawText(cs, fontRegular, 8.5f, 430, y, "Ngay xet nghiem: " + LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));

                y -= 13;
                String complaint = stripAccents(p.chiefComplaint);
                if (complaint.length() > 86) complaint = complaint.substring(0, 86) + "...";
                drawText(cs, fontRegular, 8.5f, margin, y, "Ly do kham: " + complaint);

                y -= 12;
                String blood = (p.bloodType != null && !p.bloodType.isBlank()) ? p.bloodType : "O+";
                String bmiVal = (p.bmi != null && !p.bmi.isBlank()) ? p.bmi : "22.5";
                String allergyVal = (p.allergiesSummary != null && !p.allergiesSummary.isBlank()) ? p.allergiesSummary : "Khong ghi nhan";
                String insVal = (p.insuranceType != null && !p.insuranceType.isBlank()) ? p.insuranceType : "BHYT";
                String contextLine1 = stripAccents("Nhom mau / BMI: " + blood + " | BMI " + bmiVal + "  -  Di ung: " + allergyVal + "  -  BHYT: " + insVal);
                if (contextLine1.length() > 96) contextLine1 = contextLine1.substring(0, 96) + "...";
                drawText(cs, fontRegular, 8.5f, margin, y, contextLine1);

                y -= 12;
                String medsVal = (p.medicationsSummary != null && !p.medicationsSummary.isBlank()) ? p.medicationsSummary : "Khong dung thuoc";
                String lifeVal = (p.lifestyleSummary != null && !p.lifestyleSummary.isBlank()) ? p.lifestyleSummary : "Binh thuong";
                String contextLine2 = stripAccents("Thuoc dang dung: " + medsVal + "  |  Loi song: " + lifeVal);
                if (contextLine2.length() > 96) contextLine2 = contextLine2.substring(0, 96) + "...";
                drawText(cs, fontRegular, 8.5f, margin, y, contextLine2);

                // Divider line
                y -= 9;
                cs.setLineWidth(0.5f);
                cs.moveTo(margin, y);
                cs.lineTo(PDRectangle.A4.getWidth() - margin, y);
                cs.stroke();

                // 4. Lab Indicators Table Header
                int totalCount = (p.indicators != null) ? p.indicators.size() : 0;
                y -= 16;
                drawText(cs, fontBold, 9.5f, margin, y, "BANG CHI SO CAN LAM SANG DAY DU (" + totalCount + " CHI SO CHUAN LOINC / BYT):");

                y -= 15;
                drawTableHeader(cs, fontBold, margin, colVal, colUnit, colRef, colStatus, y);

                y -= 5;
                drawHorizontalLine(cs, margin, y, 0.8f);

                // Table Rows across groups with clean automatic pagination
                String currentCategory = null;
                if (p.indicators != null) {
                    for (IndicatorRow row : p.indicators) {
                        if (row == null) continue;
                        boolean hasNewCategory = row.category != null && !row.category.equals(currentCategory);
                        float neededHeight = hasNewCategory ? 32f : 15f;

                        if (y - neededHeight < 60) {
                            cs.close();
                            pageNum++;
                            PDPage nextPage = new PDPage(PDRectangle.A4);
                            document.addPage(nextPage);
                            cs = new PDPageContentStream(document, nextPage);
                            y = drawContinuationHeader(cs, fontBold, fontRegular, margin, colVal, colUnit, colRef, colStatus, p, pageNum);
                            if (row.category != null && !hasNewCategory) {
                                y -= 14;
                                drawText(cs, fontBold, 8.5f, margin, y, row.category + " (tiep)");
                            }
                        }

                        if (hasNewCategory) {
                            currentCategory = row.category;
                            y -= 15;
                            drawText(cs, fontBold, 8.5f, margin, y, currentCategory);
                        }

                        y -= 13.5f;
                        String displayName = row.name + (row.loincCode != null ? " [" + row.loincCode + "]" : "");
                        drawText(cs, fontRegular, 8.5f, margin, y, displayName);
                        drawText(cs, fontBold, 8.5f, colVal, y, row.value);
                        drawText(cs, fontRegular, 8.5f, colUnit, y, row.unit);
                        drawText(cs, fontRegular, 8.5f, colRef, y, row.refRange);

                        if ("TANG".equals(row.status) || "TANG CAO".equals(row.status) || "TANG NHE".equals(row.status)) {
                            drawText(cs, fontBold, 8.5f, colStatus, y, "[!] " + row.status);
                        } else if ("GIAM".equals(row.status) || "GIAM NANG".equals(row.status)) {
                            drawText(cs, fontBold, 8.5f, colStatus, y, "[v] " + row.status);
                        } else {
                            drawText(cs, fontRegular, 8.5f, colStatus, y, row.status);
                        }
                    }
                }

                // Table Bottom Border
                y -= 8;
                drawHorizontalLine(cs, margin, y, 0.5f);

                // Ensure enough space for Clinical Notes + Signature block
                if (y < 145) {
                    cs.close();
                    pageNum++;
                    PDPage footerPage = new PDPage(PDRectangle.A4);
                    document.addPage(footerPage);
                    cs = new PDPageContentStream(document, footerPage);
                    y = 770;
                    drawText(cs, fontBold, 10, margin, y, "PHIEU KET QUA XET NGHIEM Y KHOA (TRANG " + pageNum + ")");
                    y -= 14;
                    drawText(cs, fontRegular, 8.5f, margin, y, "Benh nhan: " + p.fullName + "  |  Ma BN: " + p.patientCode);
                    y -= 8;
                    drawHorizontalLine(cs, margin, y, 0.5f);
                }

                // 5. Clinical Summary & Recommendations
                y -= 20;
                drawText(cs, fontBold, 9, margin, y, "GHI CHU LAM SANG:");
                y -= 13;
                drawText(cs, fontRegular, 8.5f, margin, y, "- Phieu bao cao gom " + totalCount + " chi so Xet nghiem chuan LOINC / QD 3280/QD-BYT (Bo Y Te).");
                y -= 12;
                drawText(cs, fontRegular, 8.5f, margin, y, "- Cac chi so bat thuong can duoc doi chieu voi trieu chung lam sang boi Bac si chuyen khoa.");
                y -= 12;
                drawText(cs, fontRegular, 8.5f, margin, y, "- De nghi benh nhan giu gin phieu ket qua de tai kham hoac tham van Telehealth truc tuyen.");

                // 6. Signature Area
                y -= 36;
                drawText(cs, fontRegular, 8.5f, margin + 335, y, "Ngay " + LocalDate.now().getDayOfMonth() + " thang " + LocalDate.now().getMonthValue() + " nam " + LocalDate.now().getYear());
                y -= 12;
                drawText(cs, fontBold, 9, margin + 350, y, "TRUONG KHOA XET NGHIEM");
                y -= 32;
                drawText(cs, fontBold, 9, margin + 360, y, p.doctorName);
            } finally {
                if (cs != null) {
                    cs.close();
                }
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            document.save(baos);
            return baos.toByteArray();
        } catch (IOException | IllegalArgumentException e) {
            log.error("Failed to render PDF using PDFBox: {}", e.getMessage(), e);
            throw new RuntimeException("Lỗi sinh tệp PDF: " + e.getMessage(), e);
        } catch (Exception e) {
            log.error("Unexpected error during PDF generation: {}", e.getMessage(), e);
            throw new RuntimeException("Lỗi sinh tệp PDF: " + e.getMessage(), e);
        }
    }

    private void drawTableHeader(PDPageContentStream cs, PDType1Font fontBold, float margin, float colVal, float colUnit, float colRef, float colStatus, float y) throws IOException {
        drawText(cs, fontBold, 8.5f, margin, y, "TEN CHI SO [LOINC]");
        drawText(cs, fontBold, 8.5f, colVal, y, "KET QUA");
        drawText(cs, fontBold, 8.5f, colUnit, y, "DON VI");
        drawText(cs, fontBold, 8.5f, colRef, y, "THAM CHIEU");
        drawText(cs, fontBold, 8.5f, colStatus, y, "DANH GIA");
    }

    private float drawContinuationHeader(PDPageContentStream cs, PDType1Font fontBold, PDType1Font fontRegular, float margin, float colVal, float colUnit, float colRef, float colStatus, PatientModel p, int pageNum) throws IOException {
        float y = 792;
        drawText(cs, fontBold, 10.5f, margin, y, p.hospitalName + " - KET QUA XET NGHIEM (Trang " + pageNum + ")");
        y -= 14;
        drawText(cs, fontRegular, 8.5f, margin, y, "Benh nhan: " + p.fullName + "  |  Ma BN: " + p.patientCode + "  |  Khoa: " + p.department);
        y -= 7;
        drawHorizontalLine(cs, margin, y, 0.6f);
        y -= 15;
        drawTableHeader(cs, fontBold, margin, colVal, colUnit, colRef, colStatus, y);
        y -= 5;
        drawHorizontalLine(cs, margin, y, 0.8f);
        return y;
    }

    private void drawHorizontalLine(PDPageContentStream cs, float margin, float y, float width) throws IOException {
        cs.setLineWidth(width);
        cs.moveTo(margin, y);
        cs.lineTo(PDRectangle.A4.getWidth() - margin, y);
        cs.stroke();
    }

    private void drawText(PDPageContentStream cs, PDType1Font font, float fontSize, float x, float y, String text) throws IOException {
        String safeText = stripAccents(text);
        cs.beginText();
        cs.setFont(font, fontSize);
        cs.newLineAtOffset(x, y);
        cs.showText(safeText);
        cs.endText();
    }

    private String stripAccents(String s) {
        if (s == null) return "";
        String normalized = Normalizer.normalize(s, Normalizer.Form.NFD);
        return normalized.replaceAll("\\p{InCombiningDiacriticalMarks}+", "")
                .replace('Đ', 'D')
                .replace('đ', 'd')
                .replaceAll("[^\\x20-\\x7E]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }
}
