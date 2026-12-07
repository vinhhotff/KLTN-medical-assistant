package com.mediassist.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediassist.dto.clinical.Icd10DiagnosisDto;
import com.mediassist.dto.clinical.LabIndicatorDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ClinicalOntologyServiceTest {

    private ClinicalOntologyService ontologyService;

    @BeforeEach
    void setUp() {
        ObjectMapper objectMapper = new ObjectMapper();
        ontologyService = new ClinicalOntologyService(objectMapper);
        ontologyService.initOntologies();
    }

    @Test
    @DisplayName("Should load ICD-10 and LOINC lab ontologies successfully from classpath")
    void testInitOntologies_LoadsDataCorrectly() {
        List<Icd10DiagnosisDto> icdList = ontologyService.searchIcd10(null, null);
        assertNotNull(icdList);
        assertFalse(icdList.isEmpty(), "ICD-10 ontology should contain standard diagnoses");
        assertEquals(120, icdList.size(), "Should contain exactly 120 standard outpatient ICD-10 diagnoses across 12 specialties");
        assertFalse(ontologyService.searchIcd10(null, "pediatrics").isEmpty(), "Pediatrics specialty must be populated in ICD-10 ontology");
        assertTrue(icdList.stream().allMatch(d -> d.getUrgencyHint() != null && !d.getUrgencyHint().isBlank()
                && d.getInitialGuidance() != null && !d.getInitialGuidance().isBlank()),
                "Every ICD-10 record must provide urgencyHint and initialGuidance for Strict Vector-RAG");
        assertEquals("EMERGENCY", ontologyService.getIcd10ByCode("I21.9").orElseThrow().getUrgencyHint());
        assertEquals("URGENT", ontologyService.getIcd10ByCode("B08.4").orElseThrow().getUrgencyHint());
        assertEquals("ROUTINE", ontologyService.getIcd10ByCode("K29.7").orElseThrow().getUrgencyHint());

        List<LabIndicatorDto> labList = ontologyService.searchLabIndicators(null, null);
        assertNotNull(labList);
        assertFalse(labList.isEmpty(), "LOINC lab indicator ontology should contain standard tests");
        assertEquals(45, labList.size(), "Should contain 45 standard LOINC lab indicators");
    }

    @Test
    @DisplayName("Should search ICD-10 diagnoses by code, name or clinical symptom")
    void testSearchIcd10_ByCodeAndName() {
        // Search by code
        List<Icd10DiagnosisDto> byCode = ontologyService.searchIcd10("I20", null);
        assertFalse(byCode.isEmpty());
        assertTrue(byCode.stream().anyMatch(d -> d.getCode().startsWith("I20")));

        // Search by Vietnamese name
        List<Icd10DiagnosisDto> byName = ontologyService.searchIcd10("đái tháo đường", null);
        assertFalse(byName.isEmpty());
        assertTrue(byName.stream().anyMatch(d -> d.getCode().equals("E11.9")));

        // Search by symptom
        List<Icd10DiagnosisDto> bySymptom = ontologyService.searchIcd10("ợ chua", null);
        assertFalse(bySymptom.isEmpty());
        assertTrue(bySymptom.stream().anyMatch(d -> d.getSpecialtySlug().equals("gastroenterology")));
    }

    @Test
    @DisplayName("Should filter ICD-10 diagnoses by medical specialty")
    void testSearchIcd10_BySpecialty() {
        List<Icd10DiagnosisDto> cardioList = ontologyService.searchIcd10(null, "cardiology");
        assertFalse(cardioList.isEmpty());
        assertTrue(cardioList.stream().allMatch(d -> d.getSpecialtySlug().equals("cardiology")));

        List<Icd10DiagnosisDto> gastroList = ontologyService.searchIcd10("dạ dày", "gastroenterology");
        assertFalse(gastroList.isEmpty());
        assertTrue(gastroList.stream().anyMatch(d -> d.getCode().equals("K29.7")));
    }

    @Test
    @DisplayName("Should retrieve ICD-10 diagnosis by exact uppercase or lowercase code")
    void testGetIcd10ByCode() {
        Optional<Icd10DiagnosisDto> resUpper = ontologyService.getIcd10ByCode("I10");
        assertTrue(resUpper.isPresent());
        assertEquals("I10", resUpper.get().getCode());
        assertEquals("Tăng huyết áp nguyên phát (vô căn)", resUpper.get().getNameVi());

        Optional<Icd10DiagnosisDto> resLower = ontologyService.getIcd10ByCode("k29.7");
        assertTrue(resLower.isPresent());
        assertEquals("K29.7", resLower.get().getCode());

        Optional<Icd10DiagnosisDto> resNotFound = ontologyService.getIcd10ByCode("INVALID_CODE");
        assertTrue(resNotFound.isEmpty());
    }

    @Test
    @DisplayName("Should search LOINC laboratory indicators by code, name and specialty")
    void testSearchLabIndicators() {
        // Search by LOINC code
        List<LabIndicatorDto> byLoinc = ontologyService.searchLabIndicators("2345-7", null);
        assertFalse(byLoinc.isEmpty());
        assertEquals("GLUCOSE_FASTING", byLoinc.get(0).getId());

        // Search by name
        List<LabIndicatorDto> byName = ontologyService.searchLabIndicators("Troponin", null);
        assertFalse(byName.isEmpty());
        assertEquals("6598-7", byLoinc.get(0).getLoincCode().equals("6598-7") ? byLoinc.get(0).getLoincCode() : byName.get(0).getLoincCode());

        // Filter by specialty
        List<LabIndicatorDto> nephroList = ontologyService.searchLabIndicators(null, "nephrology");
        assertFalse(nephroList.isEmpty());
        assertTrue(nephroList.stream().allMatch(i -> i.getTargetSpecialty().equals("nephrology")));
    }

    @Test
    @DisplayName("Should retrieve LOINC laboratory indicator by exact LOINC code")
    void testGetLabIndicatorByLoinc() {
        Optional<LabIndicatorDto> res = ontologyService.getLabIndicatorByLoinc("6598-7");
        assertTrue(res.isPresent());
        assertEquals("TROPONIN_T_HS", res.get().getId());
        assertEquals("Troponin T hs (Độ nhạy cao)", res.get().getNameVi());
        assertEquals("< 0.014 (< 14 ng/L)", res.get().getRefRangeText());

        Optional<LabIndicatorDto> resAlt = ontologyService.getLabIndicatorByLoinc("1742-6");
        assertTrue(resAlt.isPresent());
        assertEquals("ALT_GPT", resAlt.get().getId());

        Optional<LabIndicatorDto> resNotFound = ontologyService.getLabIndicatorByLoinc("99999-9");
        assertTrue(resNotFound.isEmpty());
    }

    @Test
    @DisplayName("Should fuzzy match laboratory indicators by OCR name, alias, and substring")
    void testFuzzyMatchIndicator_Variations() {
        // 1. Direct name match (Vietnamese / ID)
        Optional<LabIndicatorDto> exactMatch = ontologyService.fuzzyMatchIndicator("Glucose máu lúc đói");
        assertTrue(exactMatch.isPresent());
        assertEquals("2345-7", exactMatch.get().getLoincCode());

        // 2. Alias match (e.g. OCR reports "men gan AST" or "SGOT")
        Optional<LabIndicatorDto> aliasAst = ontologyService.fuzzyMatchIndicator("Men gan AST");
        assertTrue(aliasAst.isPresent());
        assertEquals("AST_GOT", aliasAst.get().getId());
        assertEquals("1920-8", aliasAst.get().getLoincCode());

        Optional<LabIndicatorDto> aliasSgpt = ontologyService.fuzzyMatchIndicator("SGPT");
        assertTrue(aliasSgpt.isPresent());
        assertEquals("ALT_GPT", aliasSgpt.get().getId());

        // 3. Common Vietnamese alias: "Đường huyết", "Axit Uric", "Độ lọc cầu thận"
        Optional<LabIndicatorDto> aliasDuongHuyet = ontologyService.fuzzyMatchIndicator("Đường huyết mao mạch");
        assertTrue(aliasDuongHuyet.isPresent());
        assertEquals("GLUCOSE_FASTING", aliasDuongHuyet.get().getId());

        Optional<LabIndicatorDto> aliasUric = ontologyService.fuzzyMatchIndicator("Acid uric máu");
        assertTrue(aliasUric.isPresent());
        assertEquals("URIC_ACID", aliasUric.get().getId());

        // 4. Substring containment
        Optional<LabIndicatorDto> subMatch = ontologyService.fuzzyMatchIndicator("Creatinine huyết thanh (Serum)");
        assertTrue(subMatch.isPresent());
        assertEquals("2160-0", subMatch.get().getLoincCode());

        // 5. Unrecognized indicator
        Optional<LabIndicatorDto> unknown = ontologyService.fuzzyMatchIndicator("Chỉ số không xác định XYZ123");
        assertTrue(unknown.isEmpty());
    }

    @Test
    @DisplayName("Should retrieve lab indicator by internal ID and bulk list")
    void testGetLabIndicatorById_AndGetAll() {
        Optional<LabIndicatorDto> byId = ontologyService.getLabIndicatorById("HBA1C");
        assertTrue(byId.isPresent());
        assertEquals("4548-4", byId.get().getLoincCode());
        assertEquals("Nội tiết - Chuyển hóa", byId.get().getCategory());

        List<LabIndicatorDto> all = ontologyService.getAllLabIndicators();
        assertNotNull(all);
        assertEquals(45, all.size(), "Should contain 45 standard LOINC lab indicators including SODIUM and extended thyroid/hepatitis/cardiac panels");
    }

    @Test
    @DisplayName("Should evaluate lab indicator panic values and standard ranges correctly")
    void testEvaluateIndicatorStatus_PanicAndRanges() {
        // 1. Potassium: min 3.5, max 5.0, critLow 2.8, critHigh 6.2
        assertEquals("NORMAL", ontologyService.evaluateIndicatorStatus("POTASSIUM", 4.2));
        assertEquals("ELEVATED", ontologyService.evaluateIndicatorStatus("POTASSIUM", 5.5));
        assertEquals("LOW", ontologyService.evaluateIndicatorStatus("POTASSIUM", 3.2));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("POTASSIUM", 2.5));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("POTASSIUM", 6.8));

        // 2. Glucose: min 3.9, max 6.4, critLow 2.2, critHigh 25.0
        assertEquals("NORMAL", ontologyService.evaluateIndicatorStatus("GLUCOSE_FASTING", 5.2));
        assertEquals("ELEVATED", ontologyService.evaluateIndicatorStatus("GLUCOSE_FASTING", 12.0));
        assertEquals("LOW", ontologyService.evaluateIndicatorStatus("GLUCOSE_FASTING", 3.0));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("GLUCOSE_FASTING", 1.9));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("GLUCOSE_FASTING", 28.5));

        // 3. Sodium: min 135.0, max 145.0, critLow 120.0, critHigh 160.0
        assertEquals("NORMAL", ontologyService.evaluateIndicatorStatus("SODIUM", 138.0));
        assertEquals("LOW", ontologyService.evaluateIndicatorStatus("SODIUM", 128.0));
        assertEquals("ELEVATED", ontologyService.evaluateIndicatorStatus("SODIUM", 152.0));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("SODIUM", 115.0));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("SODIUM", 168.0));

        // 4. Platelets: min 150.0, max 450.0, critLow 30.0
        assertEquals("NORMAL", ontologyService.evaluateIndicatorStatus("PLATELETS", 220.0));
        assertEquals("LOW", ontologyService.evaluateIndicatorStatus("PLATELETS", 80.0));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("PLATELETS", 18.0));

        // 5. Troponin T hs: max 0.014, critHigh 0.05
        assertEquals("NORMAL", ontologyService.evaluateIndicatorStatus("TROPONIN_T_HS", 0.008));
        assertEquals("ELEVATED", ontologyService.evaluateIndicatorStatus("TROPONIN_T_HS", 0.030));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("TROPONIN_T_HS", 0.095));

        // Evaluation by LOINC code and fuzzy match
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("2823-3", 2.1));
        assertEquals("CRITICAL_PANIC", ontologyService.evaluateIndicatorStatus("Đường huyết mao mạch", 32.0));
        assertEquals("UNKNOWN", ontologyService.evaluateIndicatorStatus("NON_EXISTING_INDICATOR", 5.0));
        assertEquals("UNKNOWN", ontologyService.evaluateIndicatorStatus("POTASSIUM", null));
    }
}
