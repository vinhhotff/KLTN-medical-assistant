package com.mediassist.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.mediassist.service.ClinicalOntologyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ClinicalOntologyControllerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        ClinicalOntologyService ontologyService = new ClinicalOntologyService(new ObjectMapper());
        ontologyService.initOntologies();
        mockMvc = MockMvcBuilders.standaloneSetup(new ClinicalOntologyController(ontologyService)).build();
    }

    @Test
    @DisplayName("GET /api/v1/clinical/ontology/icd10 returns full 120 WHO ICD-10 catalog when unfiltered")
    void searchIcd10_ReturnsAllCanonicalRecords() throws Exception {
        mockMvc.perform(get("/api/v1/clinical/ontology/icd10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(120)));
    }

    @Test
    @DisplayName("GET /api/v1/clinical/ontology/icd10 filters accurately by specialty and query keyword")
    void searchIcd10_FiltersByQueryAndSpecialty() throws Exception {
        mockMvc.perform(get("/api/v1/clinical/ontology/icd10")
                        .param("query", "B08.4")
                        .param("specialty", "pediatrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].code").value("B08.4"))
                .andExpect(jsonPath("$.data[0].urgencyHint").value("URGENT"));
    }

    @Test
    @DisplayName("GET /api/v1/clinical/ontology/icd10/{code} returns 200 with Zero-Rx guidance for known code")
    void getIcd10ByCode_ValidReturns200() throws Exception {
        mockMvc.perform(get("/api/v1/clinical/ontology/icd10/I21.9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.code").value("I21.9"))
                .andExpect(jsonPath("$.data.specialtySlug").value("cardiology"))
                .andExpect(jsonPath("$.data.urgencyHint").value("EMERGENCY"));
    }

    @Test
    @DisplayName("GET /api/v1/clinical/ontology/icd10/{code} returns 404 when code is unknown")
    void getIcd10ByCode_UnknownReturns404() throws Exception {
        mockMvc.perform(get("/api/v1/clinical/ontology/icd10/UNKNOWN-999"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /api/v1/clinical/ontology/lab-indicators returns 45 LOINC indicators and supports search")
    void searchLabIndicators_ReturnsFilteredLoincCatalog() throws Exception {
        mockMvc.perform(get("/api/v1/clinical/ontology/lab-indicators"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(45)));

        mockMvc.perform(get("/api/v1/clinical/ontology/lab-indicators")
                        .param("query", "HbA1c"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].targetSpecialty").value("endocrinology"));
    }

    @Test
    @DisplayName("GET /api/v1/clinical/ontology/lab-indicators/{loincCode} handles valid and unknown LOINC codes")
    void getLabIndicatorByLoinc_ValidAndUnknown() throws Exception {
        mockMvc.perform(get("/api/v1/clinical/ontology/lab-indicators/4548-4"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.loincCode").value("4548-4"));

        mockMvc.perform(get("/api/v1/clinical/ontology/lab-indicators/0000-0"))
                .andExpect(status().isNotFound());
    }
}
