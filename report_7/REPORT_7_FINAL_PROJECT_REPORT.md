# Capstone Project Report — Report 7: Final Project Report (MediAssist-AI)

| Field | Details |
| :--- | :--- |
| **Institution** | Ministry of Education and Training — FPT University (Da Nang / Quy Nhon Campus) |
| **Document Type** | Capstone Project Document — Report 7: Final Project Report (Comprehensive Baseline) |
| **Project Name** | **[MediAssist-AI]** Intelligent Clinical Triage, Multimodal Lab Explanation & Semantic Doctor Matching Telehealth Platform |
| **Capstone Project ID** | `FPTU-KLTN-2026-MEDIASSIST` |
| **Repository** | `https://github.com/vinhhotff/KLTN-medical-assistant` |
| **Project Team** | Tech Lead & Solution Architect (`VinhHT`), Core Backend & Security Engineer, AI & Data Engineer, Frontend Engineer, QA & Docs Specialist |
| **Supervisors** | Faculty Supervisors & Clinical Advisory Panel — FPT University Software Engineering |
| **Completion Date** | Da Nang / Quy Nhon — October–November 2026 |
| **Engineering Baseline** | 49+ Use Cases, 17 Controllers / 103 REST Endpoints (+ 2 STOMP WebSocket), 33 Services, 17 Repositories, 18 PostgreSQL 3NF Tables (Flyway V1–V26), 24 React Page Components (23 Routed Pages), 43 Test Classes / 368 Unit Tests (100% PASS) |

### Document Record of Changes

| Version | Date | Author | Description of Baseline Synchronization |
| :---: | :---: | :--- | :--- |
| v1.0 | 2026-06-15 | Capstone Team | Initial Charter, Problem Statement, and Domain Modeling baseline (Reports 1 & 2). |
| v2.0 | 2026-09-20 | Tech Lead | Full SRS (49 Use Cases) and SDD (17 Tables, 28 Detailed Design Sequences) synchronization. |
| v3.0 | 2026-10-24 | QA & Dev Team | Verified M1–M7 completion: 308/308 JUnit/Mockito Tests PASS, Playwright E2E, k6 500-VU stress test, Flyway V23 (`icd_code`, `icd_version`). |
| v3.1 | 2026-11-19 | Coordinator & Tech Lead | Exhaustive 1-to-1 Final Project Report (Report 7) mirror mapped directly to verified source code (`15 Controllers / 87 Endpoints`, `31 Services`, `Stripe & Mock PaymentGateways`, `V1-V23`). |
| v3.2 | 2026-11-28 | Coordinator & Tech Lead | Synchronized `feature/telehealth-stripe-storage`: Flyway V25 (Doctor Vetting & Credentials) & V26 (Hybrid Telehealth Video/Chat & `consultation_messages`), 17 Controllers / 103 REST Endpoints + STOMP WebSocket, `StripeCheckoutPage`, Supabase Multipart Storage, `ClinicalSafetyGuardrailService` zero-prescription guardrail, 12-domain `SpecialtyDomain` WHRF calibration, Unicode NLP boundary defense, `gemini-3.8-flash`, and 43 Test Classes / 368/368 PASS (2,338 Vite modules). |

> **Live Publication Google Doc (With 89 Embedded Vector-Rendered Diagrams & Stamped Test Evidence Screenshots):** [Open Report 7 on Google Docs](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit)  
> **Interactive Diagram Studio (17-Table ERD, Architecture, Use Cases):** [Interactive Vector Viewer](../docs/diagrams/interactive_viewer.html)  
> **Official Separated FPT Templates:** [Report 5 (Test Docs + Excels)](../report_5/REPORT_5_SOFTWARE_TEST_DOCUMENTATION.md) | [Report 6 (Release & User Guide)](../report_6/REPORT_6_RELEASE_PACKAGE_AND_USER_GUIDES.md)

---

## Acknowledgement

We wish to express our deepest gratitude to the Software Engineering Faculty Board and our project supervisors at FPT University for their rigorous architectural guidance, thoughtful feedback, and clinical domain mentorship throughout the design, engineering, and verification of **MediAssist-AI**. Their insistence on empirical benchmarks, defensive clinical AI safety, and strict software engineering standards transformed this capstone from an academic prototype into a production-resilient healthcare platform.

We are equally grateful to our clinical advisors and peer reviewers whose insights on Vietnamese outpatient hospital workflows, MOH Decision 7603/QD-BYT ICD-10 coding, LOINC 3280/QD-BYT laboratory standards, and Decree 13/2023/ND-CP health data privacy directly shaped our domain architecture. Finally, we extend sincere appreciation to all project team members for their tireless engineering discipline across 146+ documented development sessions.

## Definition and Acronyms

The table below standardizes all technical, clinical, and architectural acronyms used throughout this Final Project Report for MediAssist-AI.

| Acronym | Definition |
| :--- | :--- |
| **AI** | Artificial Intelligence — Large Language Models (Google Gemini, OpenRouter) and Dense Vector Embeddings (`text-embedding-3-small`). |
| **BHYT** | Bao Hiem Y Te — Vietnamese National Social Health Insurance identifier tracked in Patient EMR Passports. |
| **BOLA / IDOR** | Broken Object Level Authorization / Insecure Direct Object Reference (mitigated by `PatientAccessGuard`). |
| **CCCD** | Can Cuoc Cong Dan — 12-digit Vietnamese National Citizen ID masked by `MedicalPiiService` under Decree 13/2023/ND-CP. |
| **CCHN** | Chung Chi Hanh Nghe — Official Ministry of Health Medical Practice License audited by Admins before listing doctors. |
| **EMR** | Electronic Medical Record — Outpatient clinical encounter record holding vital signs, WHO ICD-10 diagnosis, and e-prescriptions. |
| **FINOPS** | Cloud & AI Financial Operations — Real-time token consumption and USD/VND cost tracking (`ai_token_usage` V18). |
| **HIPAA** | Health Insurance Portability and Accountability Act privacy & audit logging principles enforced via `audit_logs`. |
| **HNSW** | Hierarchical Navigable Small World — Sub-linear `pgvector` index (`m=24, ef_construction=128`) powering doctor semantic search. |
| **ICD-10 / ICD-11** | WHO International Classification of Diseases stored in `appointments.icd_code` and `appointments.icd_version` (Flyway V23). |
| **JWT** | JSON Web Token — Stateless cryptographic session credential delivered via Dual-Transport (`Authorization` Bearer + `HttpOnly` Cookie). |
| **LOINC** | Logical Observation Identifiers Names and Codes mapped to Vietnamese lab indicators under Decision 3280/QD-BYT. |
| **NegEx** | Clinical Negation Extraction — Vietnamese clause splitter preventing negated symptoms (e.g., no chest pain) from polluting triage vectors. |
| **O2O** | Online-to-Offline Healthcare Flow connecting online AI symptom triage & lab explanation directly to verified in-clinic visits with queue STT. |
| **OCR** | Optical Character Recognition — Multimodal extraction of lab biomarkers from uploaded PDFs and diagnostic photographs. |
| **PHI / PII** | Protected Health Information / Personally Identifiable Information redacted from emails and AI research prompts. |
| **RBAC** | Role-Based Access Control segregating `PATIENT`, `DOCTOR`, and `ADMIN` privileges across Spring Security and React Router. |
| **SBAR** | Situation-Background-Assessment-Recommendation standardized clinical handover summary generated during AI triage. |
| **WHRF-SOTA** | Weighted Harmonic Ranking Function — Multi-objective re-ranking combining Cosine similarity, clinical rating, bookings, and specialty match. |

## I. Project Introduction

### 1. Overview

#### 1.1 Project Information

MediAssist-AI is an enterprise-grade, Online-to-Offline (O2O) telehealth platform engineered to modernize patient intake, clinical triage, diagnostic explanation, and outpatient appointment coordination in Vietnam. Below is the official project metadata recorded in the repository.

- **Project Name:** MediAssist-AI: Intelligent Clinical Triage, Multimodal Lab Explanation & Semantic Doctor Matching Telehealth Platform
- **Project Code:** `FPTU-KLTN-2026-MEDIASSIST` (`MediAssist-AI`)
- **Track:** Software Engineering & Applied Artificial Intelligence (SEP490 Capstone)
- **Software Type:** Full-Stack Cloud-Ready Web Application (Spring Boot 3.4.3 / Java 21 LTS Modular Monolith Backend + React 18 / TypeScript SPA Frontend)
- **Primary Source Repository:** `https://github.com/vinhhotff/KLTN-medical-assistant`

#### 1.2 Project Team

Project governance separates system architecture, core full-stack implementation, and quality assurance documentation so that every requirement is audited against live builds and automated tests.

| Role / Track | Responsibility Scope | Allocation | Primary Technical Ownership |
| :--- | :--- | :---: | :--- |
| **Tech Lead & Solution Architect (`VinhHT`)** | Overall architecture, SecurityConfig, PatientAccessGuard, Two-Layer Cache, Nginx TLS, CI/CD, PR Review | 30% Code / 50% Review / 20% Mgmt | Spring Boot Core, Security, Infrastructure, Master Reports |
| **Core Backend & Security Developer** | 17 REST Controllers (103 endpoints + STOMP), 33 Services, Flyway V1-V26, PaymentGatewayRouter (Stripe & Mock), MailListener | 80% Code / 15% Test / 5% Docs | Java 21, PostgreSQL 16 + pgvector, Stripe/Mock Gateways |
| **Core AI & Clinical Data Engineer** | `ClinicalQueryDefenseEngine` (`Pattern.UNICODE_CHARACTER_CLASS`), NegEx, 115 Red-Flag Rules, `ClinicalSafetyGuardrailService`, `EmbeddingService`, 12-Domain WHRF, Vision OCR (`gemini-3.8-flash`) & LOINC | 80% Code / 15% Test / 5% Docs | Gemini AI / OpenRouter / FNV-1a Hashing, ICD-10/LOINC Ontology |
| **Core Frontend Developer** | React 18 SPA (24 Pages, 3 Layouts, TelehealthRoomModal, StripeCheckoutPage), Zustand Zero-Flicker Store, Tailwind CSS, Recharts | 80% Code / 15% Test / 5% Docs | `frontend/src/`, Patient/Doctor/Admin Workstations |
| **QA Specialist & Technical Writer** | 43 JUnit/Mockito Test Suites (368 Tests), Playwright E2E, k6 500-VU Stress Suite, Meddies Synthetic Seeds | 15% Code / 25% QA / 60% Docs | JUnit 5, Mockito, Playwright, k6, Capstone Reports 1-7 |

### 2. Product Background

Across Vietnam's tertiary public and private hospitals, outpatient clinics face chronic congestion characterized by long waiting queues, fragmented paper records, and misrouted specialty bookings. Patients experiencing complex, non-localized symptoms frequently choose the wrong medical specialty or fail to recognize critical emergency signs requiring immediate 115 intervention. At the same time, laypersons receiving biochemical blood panels or diagnostic imaging reports struggle to understand clinical abbreviations such as ALT, HbA1c, eGFR, or LOINC indicators without waiting hours for a brief face-to-face explanation.

From the clinician's perspective, specialist doctors spend excessive consultation minutes manually reconstructing patient history, screening allergic contraindications, and deciphering poorly photographed paper lab slips. Recent breakthroughs in Large Language Models (LLMs), multimodal Vision OCR, and high-dimensional vector search inside PostgreSQL (`pgvector`) make it possible to solve these pain points safely—provided strict clinical defense rules, privacy-by-design redaction (Decree 13/2023/ND-CP), BOLA access controls, and resilient zero-downtime caching protect every request.

### 3. Existing Systems

#### 3.1 Existing Vietnamese Telehealth & Booking Platforms (BookingCare, Medpro, eDoctor)

Existing healthcare platforms in Vietnam—most notably **BookingCare**, **Medpro**, and **eDoctor**—popularized online clinic registration and basic video teleconsultation, establishing the commercial baseline that MediAssist-AI advances.

##### A. Patient (Healthcare Consumer)

Patients browse static hospital lists organized by rigid department names, read doctor biographies, select an available time slot, and pay registration fees at the hospital or via e-wallets.

##### B. Doctor (Clinical Practitioner)

Doctors receive scheduled patient lists synchronized with clinic reception desks, review patient demographics, and perform either brief video consultations or standard in-clinic visits.

##### C. Admin (Hospital & Platform Operator)

Platform administrators onboard partner clinics, update physician rosters manually, reconcile booking settlements, and handle customer support tickets when schedules change.

#### 3.1.2 Existing Systems' Key Features

##### A. Department Directory & Static Keyword Search

Conventional platforms group physicians strictly under predefined department categories, requiring patients to already know whether chest tightness or epigastric burning belongs to Cardiology, Gastroenterology, or Pulmonology.

##### B. Hospital Counter Queue & Payment Registration

Systems like Medpro focus heavily on printing electronic queue numbers for partner public hospitals and collecting booking deposits prior to hospital arrival.

##### C. Basic Prescription & Appointment Reminders

Notifications remind patients of upcoming visit hours, while electronic encounter notes generally remain locked inside closed hospital HIS installations.

#### 3.1.3 Specific Benefits for Each User Group

##### A. For Patient

Reduces physical registration queue times at hospital reception counters and provides transparent visibility into consultation pricing.

##### B. For Doctor

Evens out daily outpatient volume through pre-allocated booking intervals and basic online visibility.

##### C. For Admin

Centralizes basic clinic scheduling rosters and financial booking reconciliation logs.

#### 3.1.4 Disadvantages of Existing Systems

Despite widespread adoption, legacy platforms exhibit four critical clinical and engineering gaps that **MediAssist-AI** directly resolves:

- **No Defensive Clinical Triage or Red-Flag Screening:** Legacy booking portals offer passive keyword filters without multi-turn symptom elicitation, Vietnamese teen-code normalization, NegEx negation handling, or instant 115 emergency interception.

- **Zero Semantic Bio Matching:** Patients cannot search using natural vernacular complaints (e.g., pain behind sternum after meals) mapped mathematically via 1536-d pgvector HNSW embeddings and WHRF multi-objective re-ranking to verified specialists.

- **No Plain-Language Multimodal Lab OCR:** Uploaded lab photos are treated as passive image attachments instead of extracting structured LOINC biomarkers, abnormal reference flags, and non-alarmist patient explanations.

- **Disconnected Doctor Pre-Check & BOLA Governance:** Attending physicians rarely receive an AI SBAR clinical handover alongside split-screen lab inspection guarded by strict care-relationship BOLA audit trails and WHO ICD-10 autocomplete.

| Evaluation Dimension | Legacy Portals (BookingCare / Medpro) | MediAssist-AI (Proposed System) |
| :--- | :--- | :--- |
| **Discovery Mechanism** | Manual department browse + LIKE keyword query | 1536-d `pgvector` HNSW cosine search + WHRF-SOTA re-ranking |
| **Clinical Safety Guard** | None (passive form submission) | 5-Stage `ClinicalQueryDefenseEngine` (115 Red-Flag, Slang, NegEx, OOD) |
| **Diagnostic Lab Support** | Raw file storage only | Gemini Vision OCR + LOINC 3280/QD-BYT mapping + SHA-256 deduplication |
| **Resilience / Offline AI** | Single-provider outage stops search | `AiModelRouter` Hedged Requests + FNV-1a 1536-d Local Hashing Fallback |
| **EMR Security & Privacy** | Basic role check | `PatientAccessGuard` BOLA defense + 15-min HMAC S3 URLs + PII Redaction |

### 4. Business Opportunity

#### 4.1 Business Opportunity

The rapid expansion of private multi-specialty clinics and corporate wellness programs in Vietnam creates high demand for a hybrid Online-to-Offline telehealth intake layer. Clinics lose up to 25% of prospective bookings when overwhelmed patients abandon confusing department menus or arrive late with unorganized paper tests. Simultaneously, freemium document analysis quotas paired with `MEDIPASS_VIP` memberships create recurring SaaS-style diagnostic revenue alongside per-visit booking conversion.

#### 4.2 Integrated System

MediAssist-AI unifies AI symptom assessment, multimodal lab biomarker interpretation, semantic doctor discovery, collision-guarded appointment scheduling, dual-gateway billing, and split-screen EMR completion inside a single coherent O2O loop.

> **[Embedded Visual Diagram in Live Google Doc: Figure 1.1: MediAssist-AI Online-to-Offline (O2O) Clinical Ecosystem & Value Flow]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 1.1: MediAssist-AI Online-to-Offline (O2O) Clinical Ecosystem & Value Flow*

### 5. Software Product Vision

For patients seeking reliable medical guidance, attending physicians demanding distraction-free clinical preparation, and clinic administrators governing AI safety and operational throughput, **MediAssist-AI** provides an intelligent, auditable O2O telehealth ecosystem that combines 5-stage defensive symptom triage, plain-language LOINC lab interpretation, 1536-d pgvector specialist matching, and structured WHO ICD-10 EMR workflows under Zero-Trust security and Two-Layer sub-3ms caching.

### 6. Project Scope & Limitations

#### 6.1 Major Features

##### 6.1.1 For Patient Role (18 Domain Features + Common Auth)

1. Dual-Transport Login (Bearer JWT + HttpOnly Cookie), Google OAuth2 SSO, Email Verification Gate, Forgot/Reset Password (SHA-256 hash tokens), and Patient EMR Medical Passport management (`CCCD`, `BHYT`, blood type, allergies, emergency contacts).
2. Multi-turn AI Symptom Triage outputting structured SBAR handovers protected by the 5-Stage `ClinicalQueryDefenseEngine` (115 Red-Flag interception, teen-code normalization, Vietnamese NegEx negation splitting, OOD filtering).
3. Semantic Doctor Discovery via 1536-d `pgvector` HNSW search and WHRF-SOTA re-ranking, interactive slot browsing, and concurrency-locked appointment booking issuing E-Admission QR tickets with sequential STT queue numbers.
4. Multimodal Lab Document OCR (`PDF`/`PNG`/`JPEG <= 10MB`), SHA-256 deduplication, LOINC biomarker & abnormal flag inspection, 15-minute signed private S3 URLs, scan quota / `MEDIPASS_VIP` purchasing via Stripe Checkout Sandbox / Mock VietQR, clinical PII de-identification (`Decree 13/2023/ND-CP`), rescheduling, policy-tiered auto-refunds on cancellation, and 5-star post-visit doctor reviews.

##### 6.1.2 For Doctor Role (14 Clinical Workstation Features)

1. Real-time Doctor Workstation KPIs (`appointments today`, `completed`, `lifetime revenue` from PAID+COMPLETED visits, active queue progress) and recurring weekly 30-minute consultation slot configuration.
2. Sequential daily patient queue management (`CHECKED_IN` priority -> `SCHEDULED` call-next advancement) and split-screen Pre-Encounter Clinical Inspection (uploaded lab scans side-by-side with AI SBAR summary).
3. Strictly guarded longitudinal patient record access enforced by `PatientAccessGuard`, sub-30ms L1-cached autocomplete for WHO ICD-10 (`7603/QD-BYT`) and LOINC (`3280/QD-BYT`) codes, complete EMR locking (`vital_signs_json`, `icd_code`, `icd_version`, `prescription_json`, `treatment_plan`), follow-up visit scheduling, emergency 100%-refund cancellation, PDF export (`MeddiesPdfGeneratorService`), patient review analytics, and profile editing with automatic vector re-embedding.

##### 6.1.3 For Admin Role (11 Governance & FinOps Features)

1. Executive platform telemetry dashboard (`AdminController` + `HealthController`), AI Token & FinOps Cost Analytics (`ai_token_usage` in USD/VND), and live runtime AI Engine Mode switcher (`Online Neural AI` vs `Offline Feature Hashing` + batch vector sync).
2. Rigorous Doctor CCHN license vetting (`approve`/`reject`), paginated doctor directory CRUD & status toggles, user RBAC & security lockout management, specialty catalog management, hospital-wide appointment supervision & force cancellation with refund, anonymized AI Triage safety supervision, and immutable `audit_logs` inspection (including `VIEW_PATIENT_RECORD` IDOR alerts).

#### 6.2 Limitations & Exclusions

- **Advisory Decision Support Only:** MediAssist-AI explicitly enforces fixed medical disclaimer banners across patient views and never claims autonomous clinical diagnosis; a human verified doctor remains the sole legal prescribing authority.
- **Outpatient Scope:** Inpatient bed occupancy, surgical operating room scheduling, and hardware LIS/PACS DICOM instrumentation integration are out of scope for the current release.
- **Sandbox Financial Processing:** Financial settlements run in Stripe Checkout Sandbox and Mock VietQR/MoMo modes without live bank clearinghouse settlement certificates.

## II. Project Management Plan

### 1. Overview

#### 1.1 Scope & Estimation

Engineering effort across all seven Agile Milestones (M1–M7) was decomposed into a 4-level Work Breakdown Structure totaling **760 person-hours** across architecture, core backend/AI implementation, React SPA engineering, quality assurance, and technical documentation.

| WBS ID | Work Package / Sprint Milestone | Complexity | Estimated Effort (Hours) | Key Deliverable |
| :---: | :--- | :---: | :---: | :--- |
| **1** | **M1: Inception, Project Charter & Auth Core** | Medium | 85 | `PROJECT_CHARTER`, Dual JWT, Google SSO, Lockout V3, Flyway V1-V8 |
| **2** | **M2: AI Triage & pgvector Semantic Search Engine** | Complex | 135 | `ClinicalQueryDefenseEngine`, NegEx, Red-Flag, `pgvector` HNSW V10/V19, WHRF |
| **3** | **M3: Multimodal Lab OCR, Storage & Meddies Pipeline** | Complex | 120 | Gemini Vision OCR, LOINC 3280/QD-BYT, Supabase Private S3 V20, Scan Quota V4 |
| **4** | **M4: O2O Scheduling, Queue STT & Multi-Gateway Billing** | Complex | 115 | Collision Guard V7, Tiered Refund, `StripePaymentGateway` & `MockPaymentGateway` V13 |
| **5** | **M5: Doctor Clinical Workstation & EMR Standards** | Complex | 110 | Split-Screen Desk, WHO ICD-10 `icd_code`/`icd_version` V23, `PatientAccessGuard` |
| **6** | **M6: Admin Governance, Email Gate & AI FinOps** | Medium | 85 | CCHN Vetting, FinOps Analytics V18, Email Verify V22, PII Shield, After-Commit Mail |
| **7** | **M7: Verification, k6 Stress Benchmarking & Defense Packaging** | Complex | 110 | 43 Test Suites (368 Tests), Playwright E2E, k6 500 VUs, Reports 1-7, Git Tag Release |
| **Total** | **Complete MediAssist-AI Capstone Scope (M1 – M7)** | — | **760 Hours** | **100% Scope Completed & Verified** |

#### 1.2 Project Objectives

Quality objectives required zero unverified regressions prior to each milestone merge to `develop`. Across internal reviews and automated suites, 112 tracked engineering defects and edge cases were caught and resolved systematically, distributed by verification phase as shown below.

| No | Testing / Verification Stage | Defects Detected & Resolved | % Share | Verification Evidence Notes |
| :---: | :--- | :---: | :---: | :--- |
| 1 | Requirements & Architecture Design Review | 18 | 16.1% | Resolved 17-table 3NF normalization, V20 private bucket keys, V21 SHA-256 tokens, V23 ICD column standardization. |
| 2 | Unit & Algorithm Testing (JUnit 5 + Mockito) | 42 | 37.5% | Fixed STT integer overflow (`0x7FFFFFFF`), NegEx splitting edge cases, and AFTER_COMMIT mail leaks. |
| 3 | Integration & Security Penetration Testing | 31 | 27.7% | Fixed BOLA `FORBIDDEN_CARE_RELATIONSHIP` gaps, interval slot overlap collisions, and email PHI leakage. |
| 4 | System, Load & Frontend Build Verification | 21 | 18.7% | Eliminated Vite build TS strict warnings, Zustand hydration flicker, and N+1 queries via V11/V12 indexes. |
| — | **Total Defects Resolved Prior to Release** | **112** | **100.0%** | **0 Open Critical Defects; 368/368 Unit Tests PASS; 0 TS Errors** |

#### 1.3 Project Risks

Risk governance continuously monitored clinical AI safety, external cloud API instability, concurrency data corruption, and health privacy compliance.

| No | Risk Category | Risk Description | Impact | Likelihood | Mitigation & Architectural Safeguard Implemented |
| :---: | :--- | :--- | :---: | :---: | :--- |
| 1 | Clinical Safety | LLM hallucinates safe advice during life-threatening cardiac/stroke emergencies | Critical | Medium | Hard-coded `RedFlagService` Regex intercepts FAST/chest pain in < 1ms before LLM invocation and triggers 115 alert. |
| 2 | Technical / Availability | External Gemini/OpenAI rate-limits (HTTP 429) or API outage degrades search/triage | High | High | `AiModelRouter` Hedged Requests + OpenRouter pool + `DeterministicFallbackAiProvider` & FNV-1a local 1536-d vector hashing. |
| 3 | Data Consistency | Concurrent patients book the exact same 30-minute doctor slot simultaneously | High | Medium | PostgreSQL unique collision guard constraints (V7), JPA `@Version` optimistic lock, and deterministic transaction rollback. |
| 4 | Security / Privacy | Doctor or attacker attempts BOLA/IDOR access to unrelated patient lab documents | Critical | Medium | `PatientAccessGuard` enforces verified `CARE_RELATIONSHIP`, signs private S3 URLs for 15 min (V20), and logs `VIEW_PATIENT_RECORD`. |
| 5 | Financial Integrity | Duplicate Stripe webhook delivery double-credits VIP quota or corrupts ledger | High | Low | Cryptographic Stripe signature verification + idempotent `PENDING -> COMPLETED` check + `@Version` on `payment_transactions`. |
| 6 | Performance / Stampede | High concurrent traffic invalidates Redis cache causing DB CPU saturation | High | Medium | Two-Layer Cache (`L1 Caffeine < 1ms` + `L2 Redis`) with XFetch Probabilistic Early Expiration & V19 HNSW tuning. |
| 7 | Compliance / Email | SMTP outage blocks booking/checkout thread or emails leak sensitive medical notes | Medium | Medium | Loom Virtual Threads (`@Async('mailExecutor')`), `AFTER_COMMIT` listeners, and privacy-stripped `AppointmentMailInfo`. |

### 2. Management Approach

#### 2.1 Project Process

The team executes an **Iterative Agile Scrum** workflow structured into seven engineering milestones (M1 through M7), enforcing peer code review, mandatory documentation synchronization (`AGENTS.md` Rule 1.1), and automated verification gates before advancing milestones.

> **[Embedded Visual Diagram in Live Google Doc: Figure 2.1: Iterative Agile Scrum Process & 7 Engineering Milestones (M1 - M7)]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 2.1: Iterative Agile Scrum Process & 7 Engineering Milestones (M1 - M7)*

#### 2.2 Quality Management

Quality management combines static analysis (`tsc --noEmit` + Vite production bundling), isolated unit & slice tests (JUnit 5 + Mockito across 43 test classes), hermetic Playwright browser workflows, and k6 high-concurrency stress runs. Every code change updates the engineering journal (`docs/WORK_LOG.md`), database schema spec (`docs/DATABASE_DESIGN.md`), and master traceability index (`docs/MASTER_TRACEABILITY_INDEX.md`) within the same commit.

#### 2.3 Training Plan

Team onboarding established shared mastery over Java 21 Project Loom Virtual Threads, PostgreSQL `pgvector` HNSW indexing, React 18 state management, and clinical health data regulations before Sprint 2.

| Training Domain | Target Participants | Timing & Duration | Completion Criteria |
| :--- | :--- | :--- | :--- |
| Spring Boot 3.4, Java 21 Virtual Threads & Dual-Transport JWT | Backend & Security Devs | Week 1 (5 days) | Mandatory — auth smoke tests pass |
| PostgreSQL 16 `pgvector` HNSW, GIN Trigram & Flyway Idempotent DDL | Backend & AI Devs | Week 2 (5 days) | Mandatory — V1-V23 migrations clean |
| Clinical AI Safety (NegEx, 115 Red-Flags, SBAR) & LOINC / ICD-10 | AI & Clinical Team | Week 2 (4 days) | Mandatory — defense tests pass |
| React 18, TypeScript 5.8 Strict, Tailwind CSS & Zustand Zero-Flicker | Frontend Developers | Week 1 (5 days) | Mandatory — `npm run build` 0 TS errors |
| JUnit 5, Mockito, Playwright E2E & k6 Performance Benchmarking | QA & Full Team | Week 4 (4 days) | Mandatory — 308 unit tests 100% pass |

### 3. Project Deliverables

All Capstone artifacts map directly to living source directories and synchronized report bundles maintained via `scripts/compile_docs_bundle.py`.

| No | Deliverable Artifact | Target Path / Location | Verification Status |
| :---: | :--- | :--- | :---: |
| 1 | Report 1: Project Charter & Management Plan | `docs/PROJECT_CHARTER_AND_PLAN.md` & `report_1/` | Approved |
| 2 | Report 2: Requirements Analysis & Domain Model | `docs/REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md` & `report_2/` | Approved |
| 3 | Report 3: Software Requirement Specification (49 UCs) | `docs/SRS_MediAssist_AI.md` & `report_3/` | Approved |
| 4 | Report 4: Software Design Document (18 Tables, 28+ Flows) | `docs/SDD_MediAssist_AI.md` & `report_4/` | Approved |
| 5 | Report 5: Software Test & QA Verification Report (368 Tests) | `docs/TEST_REPORT_MediAssist_AI.md` & `report_5/` | Approved |
| 6 | Report 6 & Interactive Architecture Diagrams | `docs/USE_CASES.md`, `docs/DATABASE_DESIGN.md`, `docs/diagrams/interactive_viewer.html` | Approved |
| 7 | Report 7: Final Project Report (Master Consolidated Doc) | `docs/REPORT_7_FINAL_PROJECT_REPORT.md` + Google Doc | Active Release |
| 8 | Production Source Code & Flyway V1-V26 Migrations | `backend/` (17 Controllers, 33 Services) & `frontend/` (24 Page Components / 23 Routed) | Build & Test PASS |
| 9 | Traceability Index & Engineering Work Log | `docs/MASTER_TRACEABILITY_INDEX.md` & `docs/WORK_LOG.md` (#001-#114) | 100% Synced |

### 4. Responsibility Assignments

Accountability follows a formal RACI matrix (Responsible, Accountable, Consulted, Informed) synchronized with the hierarchy diagram below.

> **[Embedded Visual Diagram in Live Google Doc: Figure 2.2: MediAssist-AI Team Organization & Technical Governance Structure]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 2.2: MediAssist-AI Team Organization & Technical Governance Structure*

| Deliverable / Engineering Stream | Tech Lead | Core Backend/Sec | AI / Data Eng | Core Frontend | QA & Tech Writer |
| :--- | :---: | :---: | :---: | :---: | :---: |
| System Architecture, SecurityConfig & BOLA Guards | **A / R** | C | C | I | I |
| REST Controllers (103 Endpoints + STOMP) & Flyway V1-V26 | **A** | **R** | C | I | C |
| AI Triage Defense, NegEx, pgvector HNSW & Vision OCR | **A** | C | **R** | I | C |
| Stripe/Mock Billing, Refund Tiers & Async Mail Listener | **A** | **R** | I | C | C |
| React 18 SPA (24 Pages, Telehealth/Stripe, Zustand Store) | **A** | C | C | **R** | C |
| 368 Unit Tests, Playwright E2E, k6 & Reports 1-7 | **A** | C | C | C | **R** |

### 5. Project Communications

Structured engineering communication combines asynchronous GitHub/Work Log traceability with scheduled sprint ceremonies so all changes remain auditable by both the Tech Lead and Faculty Supervisors.

| Communication Channel | Cadence | Participants | Primary Purpose & Record |
| :--- | :--- | :--- | :--- |
| Technical Architecture Sync | Weekly / Bi-weekly | Supervisors, Tech Lead, Team | Review milestone velocity, clinical safety rules, and schema changes. |
| PR & Commit Code Review | Every `feature/*` -> `develop` | Tech Lead & Authoring Dev | Verify `mvn test`, `npm run build`, and `WORK_LOG.md` sync before merge. |
| Engineering Journal (`WORK_LOG.md`) | Every commit / session | All Devs & AI Assistants | Record `[NEW]`/`[MOD]` files, empirical test logs, and review hot-spots (#001-#114). |

### 6. Configuration Management

#### 6.1 Document Management

All authoritative Markdown specifications reside under `docs/`, compiled atomically into standalone HTML bundles (`docs-bundle.js`) across `report_1/` through `report_5/` via `scripts/compile_docs_bundle.py`, while vector diagrams render seamlessly through `docs/diagrams/interactive_viewer.html`.

#### 6.2 Source Code Management

Version control strictly enforces **GitFlow**: `master` holds tagged defense-ready releases (`vX.Y.Z-m*`) and never accepts direct commits; `develop` acts as the continuous integration baseline; and all tasks branch from `develop` via `feature/*` with Conventional Commits (`feat:`, `fix:`, `docs:`).

#### 6.3 Tools & Infrastructures

Table 6.3 catalogs the exact verified technology stack configured in `pom.xml`, `package.json`, and `docker-compose.yml`.

| Category | Tools & Verified Versions |
| :--- | :--- |
| **Backend Core** | Java 21 LTS (Virtual Threads Project Loom), Spring Boot `3.4.3`, Spring Security 6, JJWT `0.12.6`, SpringDoc OpenAPI `2.8.5` |
| **Frontend Core** | React `18.3.1`, TypeScript `5.8.2`, Vite `6.2.0`, Tailwind CSS `3.4.17`, React Router `6.29.0`, Zustand `5.0.3`, Axios `1.8.1`, Recharts `3.10.1`, GSAP `3.15.0`, Three.js `0.186.0`, `qrcode.react` `4.2.0` |
| **Database & Vector Index** | PostgreSQL `16` + `pgvector 0.7+` (port `5433`), `pg_trgm` GIN FTS, HNSW (`m=24, ef_construction=128`), Flyway (26 migrations `V1-V26`) |
| **Caching & Resilience** | Two-Layer Hybrid Cache: L1 In-Memory Caffeine (< 1ms) + L2 Redis `7-alpine` (port `6379`) with XFetch Probabilistic Early Expiration; Spring WebSocket + STOMP (`/ws`, `/api/v1/ws`, `/ws-sockjs`) |
| **AI / ML Providers** | `AiModelRouter` orchestration: Google Gemini `gemini-3.8-flash` (Vision OCR & Triage), `ClinicalSafetyGuardrailService`, 12-Domain `SpecialtyDomain` WHRF, OpenAI `text-embedding-3-small` (1536-d), OpenRouter Fallback, FNV-1a Local Feature Hashing |
| **Storage, Mail & Payments** | Supabase Private S3 Storage (15-min HMAC signed URLs + multipart upload/local fallback), Mailpit SMTP (`1025`/`8025`), Stripe Checkout Sandbox (`StripePaymentGateway` + `StripeCheckoutPage`) + Mock VietQR/MoMo (`MockPaymentGateway`) |
| **Testing & DevOps** | JUnit 5, Mockito, Spring Boot Test (43 classes / 368 tests), Playwright `1.50.0`, k6 Load Suite, Docker Compose, Nginx TLS 1.3 |

## III. Software Requirement Specification

### 1. Product Overview

MediAssist-AI functions as a clinical intake, diagnostic assistance, and clinic orchestration hub bridging four interacting planes: a modern React 18 SPA frontend for three user roles, a Java 21 Spring Boot 3.4.3 REST/Security API core, an external AI/Storage/Billing adapter layer, and a dual-tier Redis + PostgreSQL `pgvector` persistence engine.

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.1: MediAssist-AI Platform End-to-End Overview]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 3.1: MediAssist-AI Platform End-to-End Overview*

### 2. User Requirements

#### 2.1 Actors

Table 2.1 defines every human and external system actor interacting with MediAssist-AI across its 49 Use Cases.

| # | Actor | Description & Authorization Scope |
| :---: | :--- | :--- |
| 1 | **Patient** (`ROLE_PATIENT`) | End-user seeking clinical guidance: runs symptom triage, uploads lab documents for OCR & LOINC analysis, purchases scan quota/VIP, discovers verified doctors, books/reschedules/cancels visits, pays fees, and submits reviews. |
| 2 | **Doctor** (`ROLE_DOCTOR`) | Licensed specialist (CCHN-verified): manages recurring schedule slots, views daily checked-in queues, inspects patient SBAR/lab docs via `PatientAccessGuard`, records vital signs/WHO ICD-10 diagnoses/e-prescriptions, and schedules follow-ups. |
| 3 | **Admin** (`ROLE_ADMIN`) | Governance operator: views system KPIs & AI FinOps cost telemetry, switches AI Engine Online/Offline simulation mode, syncs vector embeddings, vets CCHN certificates, manages RBAC & specialties, supervises appointments/triage, and audits security logs. |
| 4 | **External Systems** (AI / Stripe / Google / Supabase / SMTP) | Collaborating external gateways providing Google OAuth2 OIDC login, LLM inference & embeddings, multimodal OCR, Stripe Checkout webhooks, 15-min signed private S3 downloads, and async transactional emails. |

#### 2.2 Use Cases

##### 2.2.1 Diagram(s)

The three diagrams below decompose MediAssist-AI's complete **49 Use Cases** cleanly from the system boundary down to individual role workflows.

> **[Embedded Visual Diagram in Live Google Doc: Figure 2.2.1A: Global High-Level Use Case Architecture (49 Use Cases across 4 Domains)]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 2.2.1A: Global High-Level Use Case Architecture (49 Use Cases across 4 Domains)*

> **[Embedded Visual Diagram in Live Google Doc: Figure 2.2.1B: Common (06) & Patient Subsystem (18) Use Case Diagram]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 2.2.1B: Common (06) & Patient Subsystem (18) Use Case Diagram*

> **[Embedded Visual Diagram in Live Google Doc: Figure 2.2.1C: Doctor Workstation (14) & Admin Governance (11) Use Case Diagram]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 2.2.1C: Doctor Workstation (14) & Admin Governance (11) Use Case Diagram*

##### 2.2.2 Descriptions

Table 2.2.2 catalogs all **49 Use Cases** (`UC-COMM-01..06`, `UC-PAT-01..18`, `UC-DOC-01..14`, `UC-ADM-01..11`) mapped 1-to-1 to their owning backend controllers, routes, tables, and test classes.

| Use Case ID | Use Case Name | Primary Actor | Backend Controller & Primary Endpoint | Brief Purpose & Functional Description |
| :--- | :--- | :--- | :--- | :--- |
| **UC-COMM-01** | Sign In | Patient, Doctor, Admin, Guest | `AuthController` (`POST /api/v1/auth/login`) | MediAssist-AI Identity & Access Management (IAM) — - User session is established.<br>- Server issues dual-transport JWT: HttpOnly Secure Cookie + Response JSON Body.<br>- User redirected to role-based dashboard:<br>* `PATIENT` -> `/patient`<br>* `DOCTOR` -> `/doctor`<br>* `ADMIN` -> `/admin` |
| **UC-COMM-02** | Sign Out | All authenticated users (Patient, Doctor, Admin) | `AuthController` (`POST /api/v1/auth/logout`) | MediAssist-AI Identity & Access Management (IAM) — - Client in-memory auth state, user profile, and cached tokens are wiped.<br>- Server clears the HttpOnly `jwt_token` cookie via zero-max-age expiration header.<br>- User is redirected to `/login` with an informational sign-out toast. |
| **UC-COMM-03** | Change Password | Patient, Doctor, Admin | `AuthController` (`POST /api/v1/auth/reset-password`) | MediAssist-AI Identity & Access Management (IAM) — - Old password hash in database is replaced with new Bcrypt hash.<br>- Security confirmation notification is dispatched. |
| **UC-COMM-04** | View & Update Patient Profile | Patient | `PatientProfileController` (`GET /api/v1/patient/profile`) | MediAssist-AI Patient Profile Subsystem — Patient entity in `patient_profiles` is retrieved or updated. |
| **UC-COMM-05** | Forgot Password & Token Hash Reset | Unauthenticated User (Patient, Doctor, Admin) | `AuthController` (`POST /api/v1/auth/forgot-password`) | MediAssist-AI Identity & Access Management (IAM) — - Single-use SHA-256 hashed password reset token is generated with 15-minute TTL.<br>- Password reset email containing secure redemption link is dispatched asynchronously.<br>- Upon token redemption, user's password is reset and token marked as consumed. |
| **UC-COMM-06** | Email Verification Gate | Newly registered user | `AuthController` (`POST /api/v1/auth/verify-email`) | MediAssist-AI Identity & Access Management (IAM) — - User account marked `email_verified = true`.<br>- User is permitted to access full clinical features (booking, triage, consultation). |
| **UC-PAT-01** | Conversational AI Symptom Triage | Patient | `TriageController` (`POST /api/v1/triage/assess`) | MediAssist-AI Clinical Triage Subsystem — - Symptom input processed by 5-Stage Defense Engine.<br>- AI generates structured SBAR clinical report (Situation, Background, Assessment, Recommendation).<br>- Clinical urgency level (`ROUTINE`, `URGENT`, `EMERGENCY`) and recommended specialty determined.<br>- Triage record persisted in `triage_sessions` table (Flyway V1, V15).<br>- Matching specialist doctors retrieved via pgvector semantic search. |
| **UC-PAT-02** | 5-Stage Clinical Query Defense Screening | Patient (System Interceptor) | `TriageController, MedicalDocumentController` (`POST /api/v1/triage/assess (Interception Layer)`) | MediAssist-AI Clinical Query Defense Engine — - Query sanitized, normalized, and categorized, OR intercepted with emergency lockout / administrative redirect. |
| **UC-PAT-03** | Semantic Doctor Search via pgvector HNSW | Patient | `TriageController, DoctorController` (`GET /api/v1/triage/search/semantic`) | MediAssist-AI Vector Search Subsystem — - System executes session-tuned vector similarity query.<br>- Candidates re-ranked using Weighted Hybrid Re-Ranking Formula (WHRF) in a bounded min-heap.<br>- Ranked list of qualified specialist doctors returned with match compatibility scores. |
| **UC-PAT-04** | View Doctor Details & Available Slots | Patient | `DoctorController` (`GET /api/v1/doctors/{id}`) | MediAssist-AI Doctor Directory Subsystem — Doctor bio, credentials, CCHN number, and 30-min consultation slots rendered. |
| **UC-PAT-05** | Upload Medical Document & Vision OCR | Patient | `MedicalDocumentController` (`POST /api/v1/documents/analyze`) | MediAssist-AI Document Ingestion Subsystem — - SHA-256 checksum computed for deduplication.<br>- Document stored in private Supabase S3 bucket `medical-documents`.<br>- Record inserted in `medical_documents` with status `ANALYZED`.<br>- OCR extraction saved in `document_analyses` table (Flyway V1, V5, V20). |
| **UC-PAT-06** | Inspect Extracted Biomarkers & LOINC Codes | Patient, Attending Doctor | `MedicalDocumentController` (`GET /api/v1/documents/{id}/analysis`) | MediAssist-AI Clinical Analysis Subsystem — Structured biomarker table and layperson summary displayed. |
| **UC-PAT-07** | Download Document File via 15-Minute Signed URL | Patient, Authorized Doctor | `MedicalDocumentController` (`GET /api/v1/documents/{id}/signed-url`) | MediAssist-AI Storage Subsystem — 15-minute temporary signed URL generated; file stream returned. |
| **UC-PAT-08** | Purchase AI Analysis Quota | Patient | `MedicalDocumentController, PaymentController` (`GET /api/v1/documents/quota`) | MediAssist-AI Payment & Quota Subsystem — Payment checkout initiated; quota credited upon successful transaction. |
| **UC-PAT-09** | Book In-Clinic Appointment & Slot Reservation | Patient | `AppointmentController` (`POST /api/v1/appointments`) | MediAssist-AI Clinical Scheduling Subsystem — - Appointment record created with status `SCHEDULED` and payment status `UNPAID`.<br>- Sequential daily STT queue number assigned (`queue_number = 'STT 01'`).<br>- Clinic room assigned from doctor profile. |
| **UC-PAT-10** | Process Payment via Stripe Sandbox / Mock VietQR | Patient | `PaymentController` (`POST /api/v1/payments/checkout`) | MediAssist-AI Payment Gateway Subsystem — - Payment authorized and settled.<br>- `appointments.payment_status` updated to `PAID`.<br>- Record inserted in `payment_transactions` with status `SUCCESS`.<br>- Confirmation notification dispatched to patient. |
| **UC-PAT-11** | View Electronic Encounter Slip & Admission STT | Patient, Clinic Reception | `AppointmentController` (`GET /api/v1/appointments/{id}/ticket`) | MediAssist-AI Appointment Subsystem — Electronic admission slip rendered with clinic navigation details. |
| **UC-PAT-12** | View Patient Appointment History | Patient | `AppointmentController` (`GET /api/v1/appointments/my`) | MediAssist-AI Patient Appointment Subsystem — List of user appointments rendered with status badges. |
| **UC-PAT-13** | Patient Check-In for In-Clinic Appointment | Patient, Clinic Receptionist | `AppointmentController` (`PATCH /api/v1/appointments/{id}/check-in`) | MediAssist-AI Clinical Scheduling Subsystem — `checked_in_at` timestamp recorded; appointment marked ready in doctor queue. |
| **UC-PAT-14** | Reschedule Active Appointment | Patient | `AppointmentController` (`PATCH /api/v1/appointments/{id}/reschedule`) | MediAssist-AI Clinical Scheduling Subsystem — `scheduled_start` and `scheduled_end` updated to new available slot. |
| **UC-PAT-15** | Cancel Appointment with Automated Policy Refund | Patient | `AppointmentController` (`PATCH /api/v1/appointments/{id}/status`) | MediAssist-AI Refund Subsystem — - `appointments.status` updated to `CANCELLED`.<br>- Automated refund calculated via `AppointmentRefundService`.<br>- Slot freed for other patients. |
| **UC-PAT-16** | Submit Doctor Review and Rating | Patient | `DoctorReviewController` (`POST /api/v1/appointments/{id}/review`) | MediAssist-AI Feedback Subsystem — - Review saved in `doctor_reviews` table (Flyway V17).<br>- `doctor_profiles.rating_avg` and `review_count` updated. |
| **UC-PAT-17** | View Patient Triage History | Patient | `TriageController` (`GET /api/v1/triage/history`) | MediAssist-AI Clinical Triage Subsystem — List of past triage sessions and SBAR summaries rendered. |
| **UC-PAT-18** | De-identify Medical PII in Text | Patient (System Pre-processor) | `MedicalPiiController` (`POST /api/v1/pii/deidentify`) | MediAssist-AI Privacy Engine — PII tokens (names, phone numbers, CCCD) redacted with privacy placeholders. |
| **UC-DOC-01** | View Doctor Workstation Dashboard & Stats | Doctor | `DoctorController` (`GET /api/v1/doctors/me/stats`) | MediAssist-AI Doctor Workstation Subsystem — Workstation rendered with queue metrics and active patient list. |
| **UC-DOC-02** | Configure Doctor Schedule Slots | Doctor | `DoctorController` (`GET /api/v1/doctors/me/schedules`) | MediAssist-AI Scheduling Subsystem — `doctor_schedule_slots` records persisted for days of the week. |
| **UC-DOC-03** | View Daily Patient Queue & Call Next Patient | Doctor | `DoctorController` (`GET /api/v1/doctors/me/patients`) | MediAssist-AI Doctor Workstation Subsystem — - Next waiting patient in queue selected by sequential STT.<br>- `appointments.status` transitions from `SCHEDULED` to `IN_PROGRESS`.<br>- Active clinical encounter opened on doctor workstation. |
| **UC-DOC-04** | Pre-Encounter Split-Screen Clinical Inspection | Doctor | `MedicalDocumentController, TriageController` (`GET /api/v1/documents/{id}/file`) | MediAssist-AI Doctor Workstation Subsystem — Split-screen view renders raw lab scan alongside AI SBAR synthesis. |
| **UC-DOC-05** | Access Patient Records via PatientAccessGuard | Doctor | `AppointmentController, PatientProfileController, MedicalDocumentController` (`GET /api/v1/appointments/patient/{patientId}`) | MediAssist-AI Security Subsystem — - Access granted ONLY IF doctor has an active care relationship (`SCHEDULED`, `IN_PROGRESS`, `COMPLETED` appointment).<br>- Access event recorded in `audit_logs` (`VIEW_PATIENT_RECORD`). |
| **UC-DOC-06** | Autocomplete Diagnosis with WHO ICD-10 | Doctor | `ClinicalOntologyController` (`GET /api/v1/clinical/ontology/icd10`) | MediAssist-AI Clinical Ontology Subsystem — Standardized ICD-10 code and Vietnamese clinical term selected. |
| **UC-DOC-07** | Autocomplete Lab Indicators with LOINC | Doctor | `ClinicalOntologyController` (`GET /api/v1/clinical/ontology/lab-indicators`) | MediAssist-AI Clinical Ontology Subsystem — Standardized LOINC lab test code and description selected. |
| **UC-DOC-08** | Complete Clinical Encounter & Record EMR | Doctor | `AppointmentController` (`POST /api/v1/appointments/{id}/complete-clinical`) | MediAssist-AI Doctor Workstation Subsystem — - `appointments.status` updated to `COMPLETED`.<br>- Vital signs JSON, ICD-10 code/name, prescription JSON, treatment plan, and notes saved directly on `Appointment` entity.<br>- Medical record locked as legally immutable.<br>- Completion email notification dispatched to patient. |
| **UC-DOC-09** | Schedule In-Clinic Follow-up Visit | Doctor | `AppointmentController` (`POST /api/v1/appointments/follow-up`) | MediAssist-AI Clinical Scheduling Subsystem — New appointment created linked as follow-up visit. |
| **UC-DOC-10** | Doctor Cancel Appointment with 100% Refund | Doctor | `AppointmentController` (`PATCH /api/v1/appointments/{id}/status`) | MediAssist-AI Scheduling Subsystem — - `appointments.status` updated to `CANCELLED`.<br>- 100% full refund automatically issued to patient via `AppointmentRefundService`. |
| **UC-DOC-11** | View Patient Reviews & Ratings | Doctor | `DoctorReviewController` (`GET /api/v1/doctors/{doctorId}/reviews`) | MediAssist-AI Feedback Subsystem — List of patient reviews and rating breakdown rendered. |
| **UC-DOC-12** | Update Doctor Profile & Biography | Doctor | `DoctorController` (`PUT /api/v1/doctors/me/profile`) | MediAssist-AI Doctor Subsystem — - `doctor_profiles` updated.<br>- If bio changed, 1536-d vector embedding re-computed asynchronously. |
| **UC-DOC-13** | Export Medical Record & Prescription PDF | Doctor, Patient | `MedicalDocumentController, AppointmentController` (`GET /api/v1/documents/sample-random-pdf`) | MediAssist-AI Document Generation Subsystem — Printable PDF file generated via `MeddiesPdfGeneratorService`. |
| **UC-DOC-14** | Manage Assigned Clinical Specialties | Doctor, Admin | `SpecialtyController, DoctorController` (`GET /api/v1/specialties`) | MediAssist-AI Specialty Subsystem — Association records saved in `doctor_specialties` table (Flyway V1). |
| **UC-ADM-01** | View Executive Statistics & Overview | Admin | `AdminController, HealthController` (`GET /api/v1/admin/stats`) | MediAssist-AI Admin Subsystem — Executive telemetry and platform metrics displayed. |
| **UC-ADM-02** | Monitor AI Token Usage & FinOps | Admin | `AdminController` (`GET /api/v1/admin/ai-usage`) | MediAssist-AI FinOps Subsystem — Token consumption charts and cost projections displayed. |
| **UC-ADM-03** | Toggle System-wide AI Provider & Fallback Mode | Admin | `SystemConfigController` (`GET /api/v1/system/ai-mode`) | MediAssist-AI Inference Routing Subsystem — Runtime AI provider mode updated in Redis and application memory. |
| **UC-ADM-04** | Sync Doctor Vector Embeddings | Admin | `AdminController, SystemConfigController` (`POST /api/v1/admin/doctors/sync-vectors`) | MediAssist-AI Vector Subsystem — 1536-d vectors generated for all doctor profiles and HNSW index synced. |
| **UC-ADM-05** | Vet & Approve Doctor CCHN License | Admin | `AdminController` (`GET /api/v1/admin/doctors/pending`) | MediAssist-AI Vetting Subsystem — Doctor verified (`is_verified = true`) and activated for public search. |
| **UC-ADM-06** | Manage Doctor Directory | Admin | `AdminController` (`GET /api/v1/admin/doctors`) | MediAssist-AI Admin Subsystem — Doctor record in `doctor_profiles` and `users` updated. |
| **UC-ADM-07** | User Access Control & Account Locking | Admin | `AdminController` (`GET /api/v1/admin/users`) | MediAssist-AI Admin Subsystem — `users.is_active` updated; user sessions invalidated. |
| **UC-ADM-08** | Manage Clinical Specialties & Taxonomy | Admin | `AdminController, SpecialtyController` (`GET /api/v1/specialties`) | MediAssist-AI Clinical Subsystem — Specialty record created in `specialties` table. |
| **UC-ADM-09** | Supervise Appointments & Force Cancel | Admin | `AdminController` (`GET /api/v1/admin/appointments`) | MediAssist-AI Supervision Subsystem — Appointment details audited; force-cancel override executed if needed. |
| **UC-ADM-10** | Supervise AI Triage Sessions | Admin | `AdminController` (`GET /api/v1/admin/triage-sessions`) | MediAssist-AI Supervision Subsystem — Anonymized triage session logs and SBAR summaries rendered. |
| **UC-ADM-11** | View Security Audit Logs & IDOR Records | Admin | `AdminController` (`GET /api/v1/admin/audit-logs`) | MediAssist-AI Audit Subsystem — Immutable audit trail records rendered. |

#### 2.3 Use Case Specification(s)

Every Use Case below specifies exact pre-conditions, post-conditions, primary flow, alternatives, exception paths, business rules, and its **1-to-1 codebase traceability mapping**.

##### 2.3.1 Common Use Case Specifications (UC-COMM-01 to UC-COMM-06)

###### 2.3.1.1 Sign In (UC-COMM-01)

| Use Case ID | UC-COMM-01 | Use Case Name | Sign In |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient, Doctor, Admin, Guest | **Secondary Actor** | Google Identity Provider, Transactional Email Gateway |
| **Description** | MediAssist-AI Identity & Access Management (IAM) — - User session is established.<br>- Server issues dual-transport JWT: HttpOnly Secure Cookie + Response JSON Body.<br>- User redirected to role-based dashboard:<br>* `PATIENT` -> `/patient`<br>* `DOCTOR` -> `/doctor`<br>* `ADMIN` -> `/admin` | **Priority** | High (P0 - Architectural Blocker) |
| **Trigger** | User clicks "Sign In" or submits authentication form. | **Frontend Screen** | `LoginPage.tsx, OAuth2CallbackPage.tsx` (`/login, /oauth2/callback`) |
| **Pre-conditions** | - User has network connection to MediAssist-AI.<br>- If signing in with email/password, account exists in `users` table. | **Post-conditions** | - User session is established.<br>- Server issues dual-transport JWT: HttpOnly Secure Cookie + Response JSON Body.<br>- User redirected to role-based dashboard:<br>* `PATIENT` -> `/patient`<br>* `DOCTOR` -> `/doctor`<br>* `ADMIN` -> `/admin` |
| **Normal Flow** | Step 1: User navigates to `/login` and selects authentication mode (Password or Google OAuth2).<br>Step 2: User provides email and password or clicks "Sign in with Google".<br>Step 3: Frontend validates non-empty inputs and valid email format regex.<br>Step 4: Frontend sends HTTP POST request to `/api/v1/auth/login` with `LoginRequest` DTO.<br>Step 5: Backend `AuthenticationManager` verifies credentials against Bcrypt hash (cost 12) in `users`.<br>Step 6: Backend checks account status (`is_active == true` and `email_verified == true`).<br>Step 7: Backend generates signed JWT access token (24-hour expiration).<br>Step 8: Backend attaches `Set-Cookie: jwt_token=...; HttpOnly; Secure; SameSite=Lax; Path=/api`.<br>Step 9: Backend returns HTTP 200 OK with `AuthResponse` DTO containing token and user profile metadata.<br>Step 10: Client stores token in Zustand store (`useAuthStore`) and redirects user to target dashboard. | **Alternative Flow** | - Alt Flow 11a: Google OAuth2 Sign-In:<br>1. User clicks "Sign in with Google".<br>2. Browser navigates to `/login/oauth2/code/google` authorization endpoint.<br>3. Google returns authorization code; backend exchanges for Google ID and user email.<br>4. If user does not exist, backend auto-provisions account with role `PATIENT` (Flyway V8 `google_id`).<br>5. Backend redirects to frontend `/oauth2/callback` with JWT token.<br>- Alt Flow 11b: Unverified Email Login:<br>1. Backend detects `email_verified == false` (Flyway V22 gate).<br>2. Backend throws `AppException(HttpStatus.FORBIDDEN, "EMAIL_NOT_VERIFIED", ...)`.<br>3. Frontend displays verification notification with "Resend Verification Link" button. |
| **Exceptions** | - Exc Flow 12a: Invalid Credentials (Wrong email or password):<br>1. Backend throws `AppException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS", ...)`.<br>2. Backend returns HTTP 401 Unauthorized.<br>3. Frontend displays inline alert: "Email hoặc mật khẩu không chính xác."<br>- Exc Flow 12b: Account Locked:<br>1. Backend detects `is_active == false`.<br>2. Backend throws `AppException(HttpStatus.LOCKED, "ACCOUNT_LOCKED", ...)`.<br>3. Frontend displays modal directing user to contact administrative support. | **Business Rules** | - BR-01: Password complexity must be enforced (Min 8 chars, 1 uppercase, 1 digit, 1 special char).<br>- BR-02: Maximum 5 consecutive failed login attempts before 15-minute IP/account rate lock.<br>- BR-03: JWT secret key must have at least 256 bits entropy (`APP_JWT_SECRET`). |
| **API & Service Mapping** | `AuthController` -> `POST /api/v1/auth/login, GET /oauth2/authorization/google` / `AuthService, SecurityRateLimiterService` | **DB & Tests (1:1)** | `users` (V1__initial_schema.sql, V3__account_lockout_and_security_hardening.sql, V8__allow_null_password_hash_for_oauth.sql) / `AuthServiceTest.java, OAuth2SecurityTest.java, SecurityHardeningTest.java` |

###### 2.3.1.2 Sign Out (UC-COMM-02)

| Use Case ID | UC-COMM-02 | Use Case Name | Sign Out |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | All authenticated users (Patient, Doctor, Admin) | **Secondary Actor** | Google Identity Provider, Transactional Email Gateway |
| **Description** | MediAssist-AI Identity & Access Management (IAM) — - Client in-memory auth state, user profile, and cached tokens are wiped.<br>- Server clears the HttpOnly `jwt_token` cookie via zero-max-age expiration header.<br>- User is redirected to `/login` with an informational sign-out toast. | **Priority** | High (P1) |
| **Trigger** | User clicks "Sign Out" / "Đăng Xuất" in top navbar or drawer. | **Frontend Screen** | `Navbar / Sidebar Logout Button` (`Tất cả layouts (AdminLayout, DoctorLayout, PatientLayout)`) |
| **Pre-conditions** | User is actively authenticated with a valid JWT token. | **Post-conditions** | - Client in-memory auth state, user profile, and cached tokens are wiped.<br>- Server clears the HttpOnly `jwt_token` cookie via zero-max-age expiration header.<br>- User is redirected to `/login` with an informational sign-out toast. |
| **Normal Flow** | Step 1: User clicks "Đăng Xuất" from the user menu avatar dropdown.<br>Step 2: Frontend dispatches HTTP POST to `/api/v1/auth/logout`.<br>Step 3: Backend invalidates session cookies: `Set-Cookie: jwt_token=; Max-Age=0; Path=/; HttpOnly`.<br>Step 4: Backend logs audit entry: `USER_LOGOUT` for telemetry compliance.<br>Step 5: Backend returns HTTP 200 OK with `{"message": "Logged out successfully"}`.<br>Step 6: Frontend clears Zustand stores (`useAuthStore.getState().logout()`).<br>Step 7: Frontend purges all cached sensitive clinical records from browser memory.<br>Step 8: Frontend redirects browser to `/login`. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | - BR-04: Terminating the session must invalidate client access immediately. |
| **API & Service Mapping** | `AuthController` -> `POST /api/v1/auth/logout` / `AuthService` | **DB & Tests (1:1)** | `users` (V1__initial_schema.sql) / `AuthServiceTest.java` |

###### 2.3.1.3 Change Password (UC-COMM-03)

| Use Case ID | UC-COMM-03 | Use Case Name | Change Password |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient, Doctor, Admin | **Secondary Actor** | Google Identity Provider, Transactional Email Gateway |
| **Description** | MediAssist-AI Identity & Access Management (IAM) — - Old password hash in database is replaced with new Bcrypt hash.<br>- Security confirmation notification is dispatched. | **Priority** | Medium (P2) |
| **Trigger** | User submits password update form in settings. | **Frontend Screen** | `ResetPasswordPage.tsx, DoctorProfilePage.tsx` (`/reset-password`) |
| **Pre-conditions** | User is authenticated and knows their current password. | **Post-conditions** | - Old password hash in database is replaced with new Bcrypt hash.<br>- Security confirmation notification is dispatched. |
| **Normal Flow** | Step 1: User navigates to security settings and inputs Current and New Password.<br>Step 2: Client validates matching passwords and complexity regex in real time.<br>Step 3: Frontend sends HTTP POST to `/api/v1/auth/reset-password` with `ResetPasswordRequest`.<br>Step 4: Backend verifies password complexity.<br>Step 5: Backend encodes new password with `BCryptPasswordEncoder(12)`.<br>Step 6: Backend commits update to `users.password_hash` within `@Transactional`.<br>Step 7: Backend publishes `PasswordChangedEvent` -> triggers async security notice email.<br>Step 8: Backend returns HTTP 200 OK.<br>Step 9: Frontend displays success toast: "Mật khẩu đã được cập nhật thành công." | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Weak New Password:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "WEAK_PASSWORD", ...)`.<br>2. Frontend displays: "Mật khẩu mới phải có ít nhất 8 ký tự, bao gồm chữ hoa, chữ thường và chữ số." | **Business Rules** | - BR-01: Minimum 8 characters, at least 1 uppercase letter, 1 number, and 1 special symbol.<br>- BR-05: New password cannot be identical to the previous password. |
| **API & Service Mapping** | `AuthController` -> `POST /api/v1/auth/reset-password` / `AuthService` | **DB & Tests (1:1)** | `users` (V1__initial_schema.sql, V21__password_reset_token_hash.sql) / `AuthServicePasswordResetTest.java, AuthControllerPasswordResetTest.java` |

###### 2.3.1.4 View & Update Patient Profile (UC-COMM-04)

| Use Case ID | UC-COMM-04 | Use Case Name | View & Update Patient Profile |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | Google Identity Provider, Transactional Email Gateway |
| **Description** | MediAssist-AI Patient Profile Subsystem — Patient entity in `patient_profiles` is retrieved or updated. | **Priority** | Medium (P2) |
| **Trigger** | Patient navigates to profile view or updates clinical demographics. | **Frontend Screen** | `PatientDashboard.tsx (Tab Hồ sơ bệnh án), DoctorPatientRecordsPage.tsx` (`/patient`) |
| **Pre-conditions** | User is authenticated as `PATIENT`. | **Post-conditions** | Patient entity in `patient_profiles` is retrieved or updated. |
| **Normal Flow** | Step 1: Patient accesses profile modal/page.<br>Step 2: Frontend calls HTTP GET `/api/v1/patient/profile`.<br>Step 3: Backend retrieves `PatientProfile` linked to `user_id`.<br>Step 4: Backend returns `PatientProfileDto` (date of birth, gender, blood type, allergies, emergency contact, remaining AI quota).<br>Step 5: Patient updates Blood Type, Allergies, or Emergency Contact Phone.<br>Step 6: Frontend dispatches HTTP PUT `/api/v1/patient/profile` with updated DTO.<br>Step 7: Backend validates phone format and citizen ID regex if present.<br>Step 8: Backend commits update to `patient_profiles` table.<br>Step 9: Backend returns HTTP 200 OK with refreshed profile.<br>Step 10: Frontend renders toast: "Hồ sơ sức khỏe đã được cập nhật." | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Invalid Phone Format:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INVALID_PHONE", ...)`.<br>2. Frontend displays: "Số điện thoại không đúng định dạng Việt Nam (VD: 0901234567)." | **Business Rules** | - BR-06: Vietnamese phone numbers must match regex `^(0\/\+84)(3\/5\/7\/8\/9)[0-9]{8}USD `. |
| **API & Service Mapping** | `PatientProfileController` -> `GET /api/v1/patient/profile, PUT /api/v1/patient/profile, GET /api/v1/patient/profile/by-user/{userId}` / `PatientProfileService` | **DB & Tests (1:1)** | `patient_profiles, users` (V1__initial_schema.sql, V6__fix_user_status_and_audit_logs.sql) / `PatientProfileServiceTest.java` |

###### 2.3.1.5 Forgot Password & Token Hash Reset (UC-COMM-05)

| Use Case ID | UC-COMM-05 | Use Case Name | Forgot Password & Token Hash Reset |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Unauthenticated User (Patient, Doctor, Admin) | **Secondary Actor** | Google Identity Provider, Transactional Email Gateway |
| **Description** | MediAssist-AI Identity & Access Management (IAM) — - Single-use SHA-256 hashed password reset token is generated with 15-minute TTL.<br>- Password reset email containing secure redemption link is dispatched asynchronously.<br>- Upon token redemption, user's password is reset and token marked as consumed. | **Priority** | High (P1) |
| **Trigger** | User clicks "Quên mật khẩu?" on login page. | **Frontend Screen** | `ForgotPasswordPage.tsx, ResetPasswordPage.tsx` (`/forgot-password, /reset-password`) |
| **Pre-conditions** | User account exists with a verified email address. | **Post-conditions** | - Single-use SHA-256 hashed password reset token is generated with 15-minute TTL.<br>- Password reset email containing secure redemption link is dispatched asynchronously.<br>- Upon token redemption, user's password is reset and token marked as consumed. |
| **Normal Flow** | Step 1: User navigates to `/forgot-password`, inputs registered email, and clicks "Gửi Yêu Cầu".<br>Step 2: Frontend sends HTTP POST to `/api/v1/auth/forgot-password` with `ForgotPasswordRequest(email)`.<br>Step 3: Backend searches `userRepository.findByEmail(email)`.<br>(Security note: If email not found, backend still returns 200 OK to prevent account enumeration).<br>Step 4: Backend generates 32-byte cryptographically secure random token (`SecureRandom`).<br>Step 5: Backend computes SHA-256 hash of raw token (`DigestUtils.sha256Hex(rawToken)`).<br>Step 6: Backend stores hash, user ID, expiration timestamp (`now() + 15 minutes`), and `consumed = false`<br>in `password_reset_tokens` table (Flyway V21 migration).<br>Step 7: Backend asynchronously invokes `EmailService.sendPasswordResetMail(email, rawToken)`.<br>Step 8: User opens email, clicks reset link: `https://mediassist.local/reset-password?token={rawToken}`.<br>Step 9: Frontend calls HTTP GET `/api/v1/auth/reset-password/validate?token={rawToken}` to verify validity.<br>Step 10: User enters new password and confirms password on the reset page.<br>Step 11: Frontend sends HTTP POST to `/api/v1/auth/reset-password` with `rawToken` and `newPassword`.<br>Step 12: Backend hashes `rawToken` with SHA-256 and searches `password_reset_tokens.token_hash`.<br>Step 13: Backend verifies token is not expired (`expires_at > now()`) and not consumed (`consumed == false`).<br>Step 14: Backend updates user's `password_hash` with Bcrypt(cost 12) and marks `consumed = true`.<br>Step 15: Backend returns HTTP 200 OK. Frontend redirects to `/login` with success banner. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Expired or Already Consumed Token:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "TOKEN_EXPIRED", ...)`.<br>2. Backend returns HTTP 400 Bad Request.<br>3. Frontend displays: "Đường dẫn đặt lại mật khẩu đã hết hạn hoặc đã được sử dụng. Vui lòng thử lại." | **Business Rules** | - BR-07: Plaintext reset tokens must NEVER be stored in the database. Only SHA-256 hashes are persisted (Flyway V21).<br>- BR-08: Token lifespan is strictly limited to 15 minutes. |
| **API & Service Mapping** | `AuthController` -> `POST /api/v1/auth/forgot-password, GET /api/v1/auth/reset-password/validate, POST /api/v1/auth/reset-password` / `AuthService, SecurityRateLimiterService, EmailService` | **DB & Tests (1:1)** | `password_reset_tokens, users` (V16__create_password_reset_and_notifications.sql, V21__password_reset_token_hash.sql) / `AuthServicePasswordResetTest.java, AuthControllerPasswordResetTest.java, EmailServiceTest.java` |

###### 2.3.1.6 Email Verification Gate (UC-COMM-06)

| Use Case ID | UC-COMM-06 | Use Case Name | Email Verification Gate |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Newly registered user | **Secondary Actor** | Google Identity Provider, Transactional Email Gateway |
| **Description** | MediAssist-AI Identity & Access Management (IAM) — - User account marked `email_verified = true`.<br>- User is permitted to access full clinical features (booking, triage, consultation). | **Priority** | High (P1) |
| **Trigger** | User clicks the activation link received upon account registration. | **Frontend Screen** | `VerifyEmailPage.tsx, EmailVerificationBanner.tsx, EmailNotVerifiedHint.tsx` (`/verify-email`) |
| **Pre-conditions** | Account created with `email_verified = false` (Flyway V22). | **Post-conditions** | - User account marked `email_verified = true`.<br>- User is permitted to access full clinical features (booking, triage, consultation). |
| **Normal Flow** | Step 1: Upon registration, backend generates verification token stored in `email_verification_tokens`.<br>Step 2: Backend dispatches HTML email containing activation link: `/verify-email?token={token}`.<br>Step 3: User clicks activation link in email client navigating to `/verify-email`.<br>Step 4: Frontend calls HTTP POST `/api/v1/auth/verify-email` with `VerifyEmailRequest(token)`.<br>Step 5: Backend verifies token validity, matches user, updates `users.email_verified = true`.<br>Step 6: Backend deletes consumed verification token.<br>Step 7: Backend returns HTTP 200 OK with `TokenValidationResponse`.<br>Step 8: Frontend renders success celebration screen with button to proceed to login. | **Alternative Flow** | - Alt Flow 11a: Resend Verification Email:<br>1. User calls HTTP POST `/api/v1/auth/resend-verification`.<br>2. Backend enforces rate limiting (`RATE_LIMIT_EXCEEDED`), generates fresh token, and sends new email. |
| **Exceptions** | - Exc Flow 12a: Invalid or Expired Token:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "TOKEN_EXPIRED", "Liên kết xác thực email đã hết hạn.")`.<br>2. Frontend displays error message with option to request a fresh verification link. | **Business Rules** | - BR-09: Unverified accounts cannot book clinical appointments or access medical records (`EmailVerificationGuard`). |
| **API & Service Mapping** | `AuthController` -> `POST /api/v1/auth/verify-email, POST /api/v1/auth/resend-verification` / `AuthService, EmailVerificationGuard, SecurityRateLimiterService, EmailService` | **DB & Tests (1:1)** | `email_verification_tokens, users` (V22__email_verification.sql) / `AuthServiceEmailVerificationTest.java, SecurityRateLimiterEmailFlowTest.java` |

##### 2.3.2 Patient (UC-PAT-01 to UC-PAT-18)

###### 2.3.2.1 Conversational AI Symptom Triage (UC-PAT-01)

| Use Case ID | UC-PAT-01 | Use Case Name | Conversational AI Symptom Triage |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | Google Gemini 1.5 Flash Vision, OpenAI text-embedding-3-small |
| **Description** | MediAssist-AI Clinical Triage Subsystem — - Symptom input processed by 5-Stage Defense Engine.<br>- AI generates structured SBAR clinical report (Situation, Background, Assessment, Recommendation).<br>- Clinical urgency level (`ROUTINE`, `URGENT`, `EMERGENCY`) and recommended specialty determined.<br>- Triage record persisted in `triage_sessions` table (Flyway V1, V15).<br>- Matching specialist doctors retrieved via pgvector semantic search. | **Priority** | High (P0 - Core Differentiator) |
| **Trigger** | Patient sends symptom description on `/patient/triage`. | **Frontend Screen** | `SymptomTriagePage.tsx, LandingPage.tsx (Live Triage Simulator)` (`/patient/triage, /`) |
| **Pre-conditions** | - Patient is authenticated (or accessing guest preview).<br>- AI Inference Gateway (Gemini 1.5 Flash / OpenRouter) is operational. | **Post-conditions** | - Symptom input processed by 5-Stage Defense Engine.<br>- AI generates structured SBAR clinical report (Situation, Background, Assessment, Recommendation).<br>- Clinical urgency level (`ROUTINE`, `URGENT`, `EMERGENCY`) and recommended specialty determined.<br>- Triage record persisted in `triage_sessions` table (Flyway V1, V15).<br>- Matching specialist doctors retrieved via pgvector semantic search. |
| **Normal Flow** | Step 1: Patient enters symptom query into chat box on `/patient/triage` (e.g., "Tôi bị sốt cao 39 độ, ho có đờm xanh và tức ngực 3 ngày nay").<br>Step 2: Frontend sends HTTP POST to `/api/v1/triage/assess` with `TriageRequest(symptoms, conversationHistory, age, gender)`.<br>Step 3: Backend passes input through `ClinicalQueryDefenseEngine` (UC-PAT-02).<br>Step 4: System verifies non-emergency clinical symptom description.<br>Step 5: Backend constructs clinical prompt with SBAR format directives and clinical safety boundaries:<br>- Prohibit definitive diagnosis and medication prescriptions.<br>- Instruct model to suggest clarifying questions if clinical details are ambiguous.<br>Step 6: Backend dispatches prompt to Google Gemini 1.5 Flash API (Priority 1) or OpenRouter (Priority 2).<br>Step 7: AI inference returns structured `ClinicalAiResult` containing:<br>- `sbarSummary`: Situation, Background, Assessment, Recommendation.<br>- `urgencyLevel`: `ROUTINE` or `URGENT`.<br>- `recommendedSpecialtyId`: UUID of matched medical specialty.<br>- `clarifyingQuestions`: 1-2 follow-up questions to refine presentation.<br>Step 8: Backend calls `DoctorSemanticSearchService` to match top 3 specialist doctors for the recommended specialty.<br>Step 9: Backend saves session record into `triage_sessions` table (`sbar_summary`, `urgency_level`, `recommended_specialty_id`).<br>Step 10: Backend returns HTTP 200 OK with `TriageResponse` DTO.<br>Step 11: Frontend renders conversational response bubble, SBAR assessment card, and matched specialist doctor cards. | **Alternative Flow** | - Alt Flow 11a: Acute Red-Flag Emergency Detected:<br>1. Defense Engine flags acute emergency condition (FAST stroke, acute myocardial infarction, severe anaphylaxis).<br>2. Normal flow interrupted immediately (Divert to UC-PAT-02 Alt Flow 10a).<br>- Alt Flow 11b: AI Gateway Overloaded / Rate Limited:<br>1. Gemini API throws `AiProviderOverloadedException` (HTTP 429).<br>2. Router falls back to OpenRouter pool or `DeterministicFallbackAiProvider` (local keyword heuristics). |
| **Exceptions** | - Exc Flow 12a: Empty or Too Short Input:<br>1. Symptoms text is under 3 characters.<br>2. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INPUT_TOO_SHORT", "Vui lòng mô tả triệu chứng cụ thể hơn (tối thiểu 3 ký tự).")`.<br>- Exc Flow 12b: Input Exceeds Maximum Length:<br>1. Symptoms text exceeds 2,000 characters.<br>2. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INPUT_TOO_LONG", "Mô tả triệu chứng không được vượt quá 2000 ký tự.")`. | **Business Rules** | - BR-10: Medical disclaimer mandatory: "Kết quả sàng lọc mang tính chất tham khảo, không thay thế chẩn đoán y khoa chính thức từ bác sĩ."<br>- BR-11: Triage rate limited to prevent API abuse (`TriageRateLimiterService`). |
| **API & Service Mapping** | `TriageController` -> `POST /api/v1/triage/assess` / `TriageService, RedFlagService, ClinicalRagService, ClinicalOntologyService, TriageRateLimiterService` | **DB & Tests (1:1)** | `triage_sessions, specialties, doctor_profiles` (V1__initial_schema.sql, V15__add_triage_session_and_refund_to_appointments.sql, V19__optimize_clinical_pgvector_hnsw_and_hybrid_gin.sql) / `TriageServiceTest.java, RedFlagServiceTest.java` |

###### 2.3.2.2 5-Stage Clinical Query Defense Screening (UC-PAT-02)

| Use Case ID | UC-PAT-02 | Use Case Name | 5-Stage Clinical Query Defense Screening |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient (System Interceptor) | **Secondary Actor** | Google Gemini 1.5 Flash Vision, OpenAI text-embedding-3-small |
| **Description** | MediAssist-AI Clinical Query Defense Engine — - Query sanitized, normalized, and categorized, OR intercepted with emergency lockout / administrative redirect. | **Priority** | High (P0 - Patient Safety Critical) |
| **Trigger** | Invoked automatically on every natural language symptom query. | **Frontend Screen** | `SymptomTriagePage.tsx, ClinicalDefenseBar.tsx` (`/patient/triage`) |
| **Pre-conditions** | Raw text received by `TriageController` or `DoctorSemanticSearchService`. | **Post-conditions** | - Query sanitized, normalized, and categorized, OR intercepted with emergency lockout / administrative redirect. |
| **Normal Flow** | Step 1: Input text passes to `ClinicalQueryDefenseEngine.process(rawInput)`.<br>Step 2: Stage 1 — Acute Red-Flag Emergency Interception:<br>Engine checks input against regex patterns for acute emergencies:<br>- Đột quỵ não (FAST): "méo miệng", "liệt nửa người", "nói ngọng", "mờ mắt đột ngột".<br>- Nhồi máu cơ tim: "đau thắt ngực lan ra cánh tay trái", "vã mồ hôi lạnh", "khó thở dữ dội".<br>- Sốc phản vệ / Cấp cứu: "khó thở sau dùng thuốc", "sưng phù môi họng", "nôn ra máu tươi".<br>If match found -> Divert to Alternative Flow 10a.<br>Step 3: Stage 2 — Vietnamese Slang & Teen-Code Normalization:<br>Engine converts informal phrasing into medical terminology:<br>- `ko`, `k`, `khg` -> `không`<br>- `bs`, `bsi` -> `bác sĩ`<br>- `dau da day` -> `đau dạ dày`<br>- `met` -> `mệt mỏi`<br>- `sot cao` -> `sốt cao`<br>Step 4: Stage 3 — Vietnamese NegEx Clause-Level Negation Splitting:<br>Engine identifies negation trigger terms: `không bị`, `chưa từng`, `không có`, `không sốt`.<br>Input is split into Affirmative Clause and Negated Clause.<br>Negated symptoms (e.g., "không sốt") are quarantined to prevent false routing to infectious disease doctors.<br>Step 5: Stage 4 — Out-of-Domain (OOD) Intent Gating:<br>Engine checks if query is administrative or greeting chatter (viện phí, giờ khám, bảo hiểm).<br>If OOD found -> Divert to Alternative Flow 10b.<br>Step 6: Stage 5 — Compound Multi-Symptom Decomposition:<br>Engine splits multi-symptom conjunctions (`đồng thời`, `kèm theo`, `và`) into sub-queries.<br>Step 7: Engine outputs sanitized string and affirmative clause for downstream embedding generation. | **Alternative Flow** | - Alt Flow 10a: Emergency Red-Flag Interception:<br>1. Engine sets `isEmergency = true`, `urgency = EMERGENCY`.<br>2. Engine attaches emergency response banner:<br>"CẢNH BÁO NGUY HIỂM: Triệu chứng của bạn có dấu hiệu cấp cứu y khoa đe dọa tính mạng! Vui lòng gọi ngay Cấp cứu 115 hoặc đến khoa Cấp cứu bệnh viện gần nhất!"<br>3. Booking controls locked; 115 call hotline button highlighted in red.<br>- Alt Flow 10b: Out-of-Domain Administrative Gating:<br>1. Engine identifies administrative query.<br>2. Returns guidance text directing user to hospital customer service hotline (1900-xxxx). |
| **Exceptions** | None. | **Business Rules** | - BR-12: Red-flag check must run in-memory synchronously with zero external network dependencies. |
| **API & Service Mapping** | `TriageController, MedicalDocumentController` -> `POST /api/v1/triage/assess (Interception Layer)` / `ClinicalQueryDefenseEngine, RedFlagService` | **DB & Tests (1:1)** | `specialties` (V1__initial_schema.sql) / `ClinicalQueryDefenseEngineTest.java, RedFlagServiceTest.java` |

###### 2.3.2.3 Semantic Doctor Search via pgvector HNSW (UC-PAT-03)

| Use Case ID | UC-PAT-03 | Use Case Name | Semantic Doctor Search via pgvector HNSW |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | Google Gemini 1.5 Flash Vision, OpenAI text-embedding-3-small |
| **Description** | MediAssist-AI Vector Search Subsystem — - System executes session-tuned vector similarity query.<br>- Candidates re-ranked using Weighted Hybrid Re-Ranking Formula (WHRF) in a bounded min-heap.<br>- Ranked list of qualified specialist doctors returned with match compatibility scores. | **Priority** | High (P0 - Core Differentiator) |
| **Trigger** | Patient enters symptoms into search bar on `/patient/doctors`. | **Frontend Screen** | `DoctorSearchPage.tsx` (`/patient/doctors`) |
| **Pre-conditions** | - Verified doctor profiles have pre-computed 1536-d embeddings in `doctor_profiles.bio_embedding`.<br>- PostgreSQL 16 HNSW index `idx_doctor_bio_hnsw_verified` is active (Flyway V11). | **Post-conditions** | - System executes session-tuned vector similarity query.<br>- Candidates re-ranked using Weighted Hybrid Re-Ranking Formula (WHRF) in a bounded min-heap.<br>- Ranked list of qualified specialist doctors returned with match compatibility scores. |
| **Normal Flow** | Step 1: Patient types symptoms on `/patient/doctors` (e.g., "đau dạ dày ợ chua trào ngược").<br>Step 2: Frontend dispatches HTTP GET to `/api/v1/triage/search/semantic?query=...&limit=5`.<br>Step 3: Backend passes query through `ClinicalQueryDefenseEngine`.<br>Step 4: Backend calls `EmbeddingService` to compute 1536-d dense vector using `openai/text-embedding-3-small`.<br>Step 5: Backend applies PostgreSQL session tuning:<br>- `SET LOCAL hnsw.ef_search = 120;`<br>- `SET LOCAL enable_seqscan = off;`<br>- `SET LOCAL work_mem = '64MB';`<br>Step 6: Backend executes vector similarity query against `doctor_profiles`:<br>`SELECT d.*, 1 - (d.bio_embedding <=> :queryEmbedding) AS cosine_sim FROM doctor_profiles d WHERE d.is_verified = true ...`<br>Step 7: Candidates processed through Bounded Min-Heap executing WHRF Re-ranking:<br>- Sigmoid Contrastive Sharpening: USD S_{dense} = \frac{1}{1 + e^{-8.0(cosine\_sim - 0.65)}}USD <br>- Sparse lexical overlap bonus<br>- Specialty Match Boost: USD +0.12USD <br>- Divergence Penalty: USD -0.10USD <br>- Credibility Damper: USD \log_{10}(\text{review\_count} + 1) / \log_{10}(100)USD <br>Step 8: Top USD K=5USD doctors serialized into `DoctorMatchDto` list.<br>Step 9: Frontend renders doctor cards with match percentage, specialty badge, rating, fee, and available slots. | **Alternative Flow** | - Alt Flow 11a: Embedding Service Offline:<br>1. Backend falls back to local Unsupervised Feature Hashing (Character N-gram FNV-1a).<br>2. Search completes with degraded semantic precision. |
| **Exceptions** | None. | **Business Rules** | - BR-13: Only verified doctors (`is_verified = true`) are visible in search results. |
| **API & Service Mapping** | `TriageController, DoctorController` -> `GET /api/v1/triage/search/semantic, GET /api/v1/doctors` / `DoctorSemanticSearchService, EmbeddingService, DoctorService, TwoLayerCacheService` | **DB & Tests (1:1)** | `doctor_profiles, doctor_specialties, specialties, users` (V1__initial_schema.sql, V10__optimize_doctor_hnsw_index.sql, V11__add_composite_performance_indexes.sql, V19__optimize_clinical_pgvector_hnsw_and_hybrid_gin.sql) / `DoctorSemanticSearchServiceTest.java, EmbeddingServiceTest.java, DoctorServiceTest.java, TwoLayerCacheServiceTest.java` |

###### 2.3.2.4 View Doctor Details & Available Slots (UC-PAT-04)

| Use Case ID | UC-PAT-04 | Use Case Name | View Doctor Details & Available Slots |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Doctor Directory Subsystem — Doctor bio, credentials, CCHN number, and 30-min consultation slots rendered. | **Priority** | Medium (P1) |
| **Trigger** | Patient selects doctor card to view schedule and credentials. | **Frontend Screen** | `DoctorSearchPage.tsx, SlotPicker.tsx` (`/patient/doctors`) |
| **Pre-conditions** | Doctor account exists and is verified. | **Post-conditions** | Doctor bio, credentials, CCHN number, and 30-min consultation slots rendered. |
| **Normal Flow** | Step 1: Patient clicks doctor card on `/patient/doctors`.<br>Step 2: Frontend calls HTTP GET `/api/v1/doctors/{id}` to fetch `DoctorDetailDto`.<br>Step 3: Frontend calls HTTP GET `/api/v1/doctors/{id}/slots?date=YYYY-MM-DD` to fetch available slots.<br>Step 4: Backend retrieves `doctor_schedule_slots` and filters out existing bookings from `appointments`.<br>Step 5: Backend returns list of `DoctorSlotDto` (startTime, endTime, isAvailable).<br>Step 6: Frontend renders doctor profile header, CCHN license badge, bio, fee, and slot grid. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Doctor Not Found:<br>1. Backend throws HTTP 404 Not Found. | **Business Rules** | - BR-14: Doctor practice certificate number (CCHN) must be publicly displayed. |
| **API & Service Mapping** | `DoctorController` -> `GET /api/v1/doctors/{id}, GET /api/v1/doctors/{id}/slots` / `DoctorService, TwoLayerCacheService` | **DB & Tests (1:1)** | `doctor_profiles, doctor_schedule_slots, specialties` (V1__initial_schema.sql, V2__seed_rich_hospital_data.sql) / `DoctorServiceTest.java` |

###### 2.3.2.5 Upload Medical Document & Vision OCR (UC-PAT-05)

| Use Case ID | UC-PAT-05 | Use Case Name | Upload Medical Document & Vision OCR |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | Google Gemini 1.5 Flash Vision, OpenAI text-embedding-3-small |
| **Description** | MediAssist-AI Document Ingestion Subsystem — - SHA-256 checksum computed for deduplication.<br>- Document stored in private Supabase S3 bucket `medical-documents`.<br>- Record inserted in `medical_documents` with status `ANALYZED`.<br>- OCR extraction saved in `document_analyses` table (Flyway V1, V5, V20). | **Priority** | High (P0) |
| **Trigger** | Patient uploads a medical document file on `/patient/documents`. | **Frontend Screen** | `DocumentSummarizerPage.tsx, DocumentAnalysisModal.tsx` (`/patient/documents`) |
| **Pre-conditions** | - Patient is authenticated.<br>- File format: PDF, PNG, or JPEG; size <= 10MB; PDF pages <= 10. | **Post-conditions** | - SHA-256 checksum computed for deduplication.<br>- Document stored in private Supabase S3 bucket `medical-documents`.<br>- Record inserted in `medical_documents` with status `ANALYZED`.<br>- OCR extraction saved in `document_analyses` table (Flyway V1, V5, V20). |
| **Normal Flow** | Step 1: Patient drops lab test file (blood test, urinalysis, ultrasound) onto upload zone.<br>Step 2: Frontend validates file size (<= 10MB) and MIME type.<br>Step 3: Frontend calls HTTP POST `/api/v1/documents/analyze` with multipart file.<br>Step 4: Backend `MedicalDocumentValidator` validates PDF page limit (<= 10 pages) and checks file signature.<br>Step 5: Backend computes SHA-256 hash (`file_hash`).<br>Step 6: Backend checks for duplicate upload in `medical_documents`.<br>Step 7: Backend streams file to Supabase S3 private bucket under path `documents/{patientId}/{uuid}.ext`.<br>Step 8: Backend calls Google Gemini 1.5 Flash Vision API to perform multimodal OCR and clinical extraction.<br>Step 9: Backend extracts biomarkers table, abnormal indicators, LOINC codes, and layperson summary.<br>Step 10: Backend saves metadata in `medical_documents` (`storage_path`) and extraction in `document_analyses`.<br>Step 11: Backend decrements user's remaining AI quota in `patient_profiles.remaining_ai_quota`.<br>Step 12: Backend returns HTTP 200 OK with `DocumentAnalysisResponse`.<br>Step 13: Frontend renders split-view modal with extracted indicators and plain-text summary. | **Alternative Flow** | - Alt Flow 11a: Identical Duplicate Document:<br>1. Backend finds existing document with matching SHA-256 hash for this patient.<br>2. Backend returns cached analysis without re-uploading or consuming AI quota. |
| **Exceptions** | - Exc Flow 12a: File Too Large (> 10MB):<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "FILE_TOO_LARGE", ...)`.<br>- Exc Flow 12b: Quota Depleted:<br>1. Patient has 0 remaining AI quota.<br>2. Backend prompts patient to purchase additional analysis quota (UC-PAT-08). | **Business Rules** | - BR-15: Medical documents must reside strictly in private S3 buckets. Public URLs forbidden (V20). |
| **API & Service Mapping** | `MedicalDocumentController` -> `POST /api/v1/documents/analyze, POST /api/v1/documents/analyze-preview` / `MedicalDocumentAnalysisService, MedicalDocumentValidator, PdfExtractionService, SupabaseStorageService, StorageService` | **DB & Tests (1:1)** | `medical_documents, document_analyses, users` (V4__cloud_storage_and_quota_management.sql, V5__add_document_analysis_metadata.sql, V20__private_document_storage_path.sql) / `MedicalDocumentAnalysisServiceTest.java, MedicalDocumentValidatorTest.java, SupabaseStorageServiceTest.java` |

###### 2.3.2.6 Inspect Extracted Biomarkers & LOINC Codes (UC-PAT-06)

| Use Case ID | UC-PAT-06 | Use Case Name | Inspect Extracted Biomarkers & LOINC Codes |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient, Attending Doctor | **Secondary Actor** | Google Gemini 1.5 Flash Vision, OpenAI text-embedding-3-small |
| **Description** | MediAssist-AI Clinical Analysis Subsystem — Structured biomarker table and layperson summary displayed. | **Priority** | High (P0) |
| **Trigger** | User clicks "Xem Phân Tích" on an uploaded medical document. | **Frontend Screen** | `DocumentSummarizerPage.tsx, DocumentAnalysisModal.tsx` (`/patient/documents`) |
| **Pre-conditions** | Document has been analyzed (`document_analyses` record exists). | **Post-conditions** | Structured biomarker table and layperson summary displayed. |
| **Normal Flow** | Step 1: User selects document from document list on `/patient/documents`.<br>Step 2: Frontend calls HTTP GET `/api/v1/documents/{id}/analysis`.<br>Step 3: Backend enforces `PatientAccessGuard` verifying patient ownership or doctor care relationship.<br>Step 4: Backend retrieves `document_analyses` record joined with `medical_documents`.<br>Step 5: Backend returns payload containing:<br>- Table of biomarkers: Test name, measured value, unit, reference range, status (`NORMAL`, `ELEVATED`, `LOW`).<br>- Standardized LOINC codes.<br>- Layperson clinical summary in plain Vietnamese.<br>- Recommended medical specialty.<br>Step 6: Frontend renders interactive table with abnormal rows highlighted in red or amber. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Unauthorized Access (IDOR Attempt):<br>1. Backend throws `AppException(HttpStatus.FORBIDDEN, "FORBIDDEN_PATIENT_ACCESS", ...)`. | **Business Rules** | - BR-10: Medical safety disclaimer mandatory on all biomarker views.<br>- BR-16: Numerical lab values must retain exact precision extracted from the scan. |
| **API & Service Mapping** | `MedicalDocumentController` -> `GET /api/v1/documents/{id}/analysis, GET /api/v1/documents/my` / `MedicalDocumentAnalysisService, ClinicalOntologyService` | **DB & Tests (1:1)** | `medical_documents, document_analyses` (V4__cloud_storage_and_quota_management.sql, V5__add_document_analysis_metadata.sql) / `MedicalDocumentAnalysisServiceTest.java, ClinicalOntologyServiceTest.java` |

###### 2.3.2.7 Download Document File via 15-Minute Signed URL (UC-PAT-07)

| Use Case ID | UC-PAT-07 | Use Case Name | Download Document File via 15-Minute Signed URL |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient, Authorized Doctor | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Storage Subsystem — 15-minute temporary signed URL generated; file stream returned. | **Priority** | High (P1) |
| **Trigger** | User clicks "Tải Tệp Gốc" or previews source file. | **Frontend Screen** | `DocumentSummarizerPage.tsx, DoctorPatientRecordsPage.tsx` (`/patient/documents, /doctor/patients`) |
| **Pre-conditions** | Document exists in private Supabase S3 bucket. | **Post-conditions** | 15-minute temporary signed URL generated; file stream returned. |
| **Normal Flow** | Step 1: User clicks download/preview icon for document ID.<br>Step 2: Frontend calls HTTP GET `/api/v1/documents/{id}/file` or `/api/v1/documents/{id}/signed-url`.<br>Step 3: Backend verifies authorization via `PatientAccessGuard`.<br>Step 4: Backend retrieves `storage_path` from `medical_documents`.<br>Step 5: Backend invokes `SupabaseStorageService.createSignedUrl(storagePath, 900)` (TTL = 15 minutes / 900 seconds).<br>Step 6: Backend returns `DocumentFileAccessDto(signedUrl, expiresInSeconds=900)`.<br>Step 7: Browser opens secure preview or initiates direct download. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: File Missing from Storage:<br>1. Backend throws `AppException(HttpStatus.NOT_FOUND, "FILE_NOT_FOUND", ...)`. | **Business Rules** | - BR-15: Direct public links to medical files are strictly forbidden (Flyway V20). |
| **API & Service Mapping** | `MedicalDocumentController` -> `GET /api/v1/documents/{id}/signed-url, GET /api/v1/documents/{id}/file` / `MedicalDocumentFileAccessService, SupabaseStorageService, PatientAccessGuard` | **DB & Tests (1:1)** | `medical_documents, audit_logs` (V20__private_document_storage_path.sql, V1__initial_schema.sql) / `MedicalDocumentFileAccessServiceTest.java, MedicalDocumentFileEndpointTest.java, PatientAccessGuardTest.java` |

###### 2.3.2.8 Purchase AI Analysis Quota (UC-PAT-08)

| Use Case ID | UC-PAT-08 | Use Case Name | Purchase AI Analysis Quota |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | Stripe / Mock Gateway Payment Gateway, Mock Payment Sandbox |
| **Description** | MediAssist-AI Payment & Quota Subsystem — Payment checkout initiated; quota credited upon successful transaction. | **Priority** | Medium (P2) |
| **Trigger** | Patient clicks "Mua Thêm Hạn Ngạch" on `/patient/documents`. | **Frontend Screen** | `DocumentSummarizerPage.tsx (Nạp lượt phân tích), useScanPackages.ts` (`/patient/documents`) |
| **Pre-conditions** | Patient is authenticated. | **Post-conditions** | Payment checkout initiated; quota credited upon successful transaction. |
| **Normal Flow** | Step 1: Patient opens Quota Purchase modal on `/patient/documents`.<br>Step 2: Frontend calls HTTP GET `/api/v1/payments/packages` to display quota tiers:<br>- Gói Tiêu Chuẩn: 5 lượt phân tích (50.000 VNĐ).<br>- Gói Nâng Cao: 15 lượt phân tích (120.000 VNĐ).<br>- Gói Không Giới Hạn: 50 lượt phân tích (300.000 VNĐ).<br>Step 3: Patient selects package and clicks "Thanh Toán".<br>Step 4: Frontend calls HTTP POST `/api/v1/payments/create-url` with `orderType = QUOTA_PURCHASE`.<br>Step 5: Backend initializes payment via Stripe / Mock Gateway or Mock Sandbox.<br>Step 6: Patient completes payment; transaction verified via `POST /api/v1/payments/verify`.<br>Step 7: Backend increments `patient_profiles.remaining_ai_quota`.<br>Step 8: Frontend updates quota balance badge. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `MedicalDocumentController, PaymentController` -> `GET /api/v1/documents/quota, POST /api/v1/documents/quota/purchase, GET /api/v1/payments/packages` / `MedicalDocumentAnalysisService, PaymentService` | **DB & Tests (1:1)** | `users, payment_transactions` (V4__cloud_storage_and_quota_management.sql, V13__create_payment_transactions.sql) / `MedicalDocumentAnalysisServiceTest.java, PaymentServiceTest.java` |

###### 2.3.2.9 Book In-Clinic Appointment & Slot Reservation (UC-PAT-09)

| Use Case ID | UC-PAT-09 | Use Case Name | Book In-Clinic Appointment & Slot Reservation |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Clinical Scheduling Subsystem — - Appointment record created with status `SCHEDULED` and payment status `UNPAID`.<br>- Sequential daily STT queue number assigned (`queue_number = 'STT 01'`).<br>- Clinic room assigned from doctor profile. | **Priority** | High (P0) |
| **Trigger** | Patient confirms slot selection in `BookingModal`. | **Frontend Screen** | `DoctorSearchPage.tsx, BookingModal.tsx, PatientDashboard.tsx` (`/patient/doctors, /patient`) |
| **Pre-conditions** | - Patient is authenticated with verified email (`email_verified = true`).<br>- Doctor is verified (`is_verified = true`) and active (`is_active = true`). | **Post-conditions** | - Appointment record created with status `SCHEDULED` and payment status `UNPAID`.<br>- Sequential daily STT queue number assigned (`queue_number = 'STT 01'`).<br>- Clinic room assigned from doctor profile. |
| **Normal Flow** | Step 1: Patient selects doctor and 30-min slot on `/patient/doctors` (e.g., 2026-10-20 09:00:00 to 09:30:00).<br>Step 2: Patient opens `BookingModal`, enters chief complaint, and optionally selects an uploaded `medicalDocumentId`.<br>Step 3: Frontend calls HTTP POST `/api/v1/appointments` with `CreateAppointmentRequest`.<br>Step 4: Backend checks doctor status (`DOCTOR_NOT_ACTIVE`, `DOCTOR_NOT_VERIFIED`).<br>Step 5: Backend checks clinic hours: Monday–Saturday, 08:00–12:00 & 13:30–17:00 (Sundays blocked).<br>Step 6: Backend verifies slot vacancy:<br>`SELECT COUNT(*) FROM appointments WHERE doctor_id = :d AND scheduled_start = :s AND status NOT IN ('CANCELLED')`<br>Step 7: Backend calculates next daily sequential queue number:<br>`queue_number = String.format("STT %02d", countToday + 1)`.<br>Step 8: Backend generates unique `appointment_code` (e.g., `AP-20261020-XXXX`).<br>Step 9: Backend sets `clinic_room = doctorProfile.getClinicRoom()`.<br>Step 10: Backend inserts record into `appointments` with status `SCHEDULED`.<br>Step 11: Backend returns HTTP 201 Created with `AppointmentDto`.<br>Step 12: Frontend opens payment modal or redirects to checkout. | **Alternative Flow** | - Alt Flow 11a: Concurrent Slot Collision:<br>1. Another patient booked the same slot milliseconds earlier.<br>2. Backend detects conflict and throws `AppException(HttpStatus.CONFLICT, "SLOT_CONFLICT", "Khung giờ này đã có bệnh nhân khác nhanh tay đặt trước. Vui lòng chọn khung giờ khác.")`.<br>3. Frontend refreshes slot picker. |
| **Exceptions** | - Exc Flow 12a: Sunday Booking Attempt:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_DAY", "Bệnh viện không tiếp nhận lịch hẹn vào Chủ Nhật.")`.<br>- Exc Flow 12b: Outside Operating Hours:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_TIME", "Khung giờ khám hợp lệ là 08:00-12:00 và 13:30-17:00.")`. | **Business Rules** | - BR-17: In-clinic consultations operate strictly Monday–Saturday, 08:00–12:00 & 13:30–17:00.<br>- BR-20: Queue numbers (STT) are sequential per doctor per calendar date starting at STT 01. |
| **API & Service Mapping** | `AppointmentController` -> `POST /api/v1/appointments` / `AppointmentService, EmailVerificationGuard, NotificationService` | **DB & Tests (1:1)** | `appointments, doctor_schedule_slots, notifications, users` (V1__initial_schema.sql, V7__slot_collision_guard_and_dedup_constraints.sql, V14__add_medical_document_to_appointments.sql, V15__add_triage_session_and_refund_to_appointments.sql) / `AppointmentServiceTest.java, NotificationServiceTest.java` |

###### 2.3.2.10 Process Payment via Stripe Sandbox / Mock VietQR (UC-PAT-10)

| Use Case ID | UC-PAT-10 | Use Case Name | Process Payment via Stripe Sandbox / Mock VietQR |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | Stripe / Mock Gateway Payment Gateway, Mock Payment Sandbox |
| **Description** | MediAssist-AI Payment Gateway Subsystem — - Payment authorized and settled.<br>- `appointments.payment_status` updated to `PAID`.<br>- Record inserted in `payment_transactions` with status `SUCCESS`.<br>- Confirmation notification dispatched to patient. | **Priority** | High (P0) |
| **Trigger** | Patient proceeds to pay consultation fee for scheduled appointment. | **Frontend Screen** | `PaymentSuccessPage.tsx, DocumentSummarizerPage.tsx` (`/payment/success, /patient/documents`) |
| **Pre-conditions** | Appointment exists with `payment_status = UNPAID`. | **Post-conditions** | - Payment authorized and settled.<br>- `appointments.payment_status` updated to `PAID`.<br>- Record inserted in `payment_transactions` with status `SUCCESS`.<br>- Confirmation notification dispatched to patient. |
| **Normal Flow** | Step 1: Patient selects payment method (Stripe / Mock Gateway QR / ATM Card or Mock Sandbox).<br>Step 2: Frontend calls HTTP POST `/api/v1/payments/checkout` with `CreatePaymentRequest(orderType=APPOINTMENT_FEE, appointmentId=...)`.<br>Step 3: Backend verifies `app.payment.mock.enabled`:<br>- If production (`mock.enabled = false`): Routes to Stripe / Mock Gateway Payment Gateway, generates HMAC-SHA512 checksum URL.<br>- If demo/dev (`mock.enabled = true`): Routes to Mock Payment Gateway.<br>Step 4: Backend creates `PaymentTransaction` record with status `PENDING`.<br>Step 5: Patient submits payment details; gateway returns transaction confirmation.<br>Step 6: Frontend calls HTTP Stripe Webhook / Payment Verification Webhook `/api/v1/payments/vnpay-ipn` with `VerifyPaymentRequest(transactionCode)`.<br>Step 7: Backend verifies transaction with gateway and updates `payment_transactions.status = SUCCESS`.<br>Step 8: Backend updates `appointments.payment_status = PAID`.<br>Step 9: Backend publishes `PaymentCompletedEvent` -> dispatches confirmation email.<br>Step 10: Frontend redirects to `/payment/success` with receipt details. | **Alternative Flow** | - Alt Flow 11a: Stripe Webhook / Payment Verification Webhook Asynchronous Capture:<br>1. Stripe / Mock Gateway posts webhook to `/api/v1/payments/vnpay-ipn`.<br>2. Backend validates HMAC-SHA512 checksum and auto-fulfills with idempotency lock appointment payment status. |
| **Exceptions** | - Exc Flow 12a: Mock Payment Attempt in Production:<br>1. Backend detects `mock.enabled = false` and throws `AppException(HttpStatus.FORBIDDEN, "MOCK_PAYMENT_DISABLED", ...)`. | **Business Rules** | - BR-19: Mock payment permanently disabled in production mode (Security Audit BE-10). |
| **API & Service Mapping** | `PaymentController` -> `POST /api/v1/payments/checkout, POST /api/v1/payments/verify, POST /api/v1/payments/webhook/stripe, GET /api/v1/payments/transactions/{code}` / `PaymentService, NotificationService, EmailService` | **DB & Tests (1:1)** | `payment_transactions, appointments, users` (V13__create_payment_transactions.sql) / `PaymentServiceTest.java` |

###### 2.3.2.11 View Electronic Encounter Slip & Admission STT (UC-PAT-11)

| Use Case ID | UC-PAT-11 | Use Case Name | View Electronic Encounter Slip & Admission STT |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient, Clinic Reception | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Appointment Subsystem — Electronic admission slip rendered with clinic navigation details. | **Priority** | High (P1) |
| **Trigger** | Patient accesses ticket view for confirmed appointment. | **Frontend Screen** | `PatientDashboard.tsx, AdmissionTicketModal.tsx` (`/patient`) |
| **Pre-conditions** | Appointment exists. | **Post-conditions** | Electronic admission slip rendered with clinic navigation details. |
| **Normal Flow** | Step 1: Patient clicks "Xem Phiếu Khám" from dashboard or appointment card.<br>Step 2: Frontend calls HTTP GET `/api/v1/appointments/{id}/ticket`.<br>Step 3: Backend verifies user ownership or staff access via `PatientAccessGuard`.<br>Step 4: Backend returns ticket DTO:<br>- Sequential Queue Number (e.g., `STT 05`).<br>- Appointment Code (e.g., `AP-20261020-0012`).<br>- Patient Name, Scheduled Date & Time Window.<br>- Attending Doctor Name, Academic Title, Specialty.<br>- Clinic Room (e.g., "Phòng Khám 204 - Khu Khám Yêu Cầu").<br>- Preparation Instructions (nhịn ăn 8h nếu xét nghiệm máu, mang CCCD).<br>Step 5: Frontend renders styled digital encounter ticket card with print button. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | - BR-20: Sequential STT displayed prominently on all tickets. |
| **API & Service Mapping** | `AppointmentController` -> `GET /api/v1/appointments/{id}/ticket` / `AppointmentService` | **DB & Tests (1:1)** | `appointments, doctor_profiles, specialties` (V1__initial_schema.sql, V14__add_medical_document_to_appointments.sql) / `AppointmentServiceTest.java` |

###### 2.3.2.12 View Patient Appointment History (UC-PAT-12)

| Use Case ID | UC-PAT-12 | Use Case Name | View Patient Appointment History |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Patient Appointment Subsystem — List of user appointments rendered with status badges. | **Priority** | Medium (P1) |
| **Trigger** | Patient navigates to appointments section on `/patient`. | **Frontend Screen** | `PatientDashboard.tsx (Tab Lịch hẹn)` (`/patient`) |
| **Pre-conditions** | Patient is authenticated. | **Post-conditions** | List of user appointments rendered with status badges. |
| **Normal Flow** | Step 1: Patient views appointments section on `/patient`.<br>Step 2: Frontend calls HTTP GET `/api/v1/appointments/my`.<br>Step 3: Backend queries `appointments` for `patient_id = currentUserId` ordered by `scheduled_start DESC`.<br>Step 4: Backend returns `List<AppointmentDto>`.<br>Step 5: Frontend renders cards showing Doctor name, Date/Time, STT, and status badge (`SCHEDULED`, `CONFIRMED`, `COMPLETED`, `CANCELLED`). | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `AppointmentController` -> `GET /api/v1/appointments/my` / `AppointmentService` | **DB & Tests (1:1)** | `appointments, doctor_profiles, specialties` (V1__initial_schema.sql, V11__add_composite_performance_indexes.sql) / `AppointmentServiceTest.java` |

###### 2.3.2.13 Patient Check-In for In-Clinic Appointment (UC-PAT-13)

| Use Case ID | UC-PAT-13 | Use Case Name | Patient Check-In for In-Clinic Appointment |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient, Clinic Receptionist | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Clinical Scheduling Subsystem — `checked_in_at` timestamp recorded; appointment marked ready in doctor queue. | **Priority** | Medium (P2) |
| **Trigger** | Patient arrives at hospital and checks in. | **Frontend Screen** | `DoctorDashboard.tsx, AppointmentSupervisionPage.tsx` (`/doctor, /admin/appointments`) |
| **Pre-conditions** | Appointment status is `SCHEDULED`. | **Post-conditions** | `checked_in_at` timestamp recorded; appointment marked ready in doctor queue. |
| **Normal Flow** | Step 1: Patient clicks "Tôi Đã Đến Phòng Khám (Check-in)" on appointment card.<br>Step 2: Frontend calls HTTP PATCH `/api/v1/appointments/{id}/check-in`.<br>Step 3: Backend verifies user is the appointment patient or assigned doctor.<br>Step 4: Backend sets `checkedInAt = LocalDateTime.now()`.<br>Step 5: Backend commits update to `appointments` table.<br>Step 6: Backend returns HTTP 200 OK with updated appointment DTO.<br>Step 7: Frontend updates appointment badge to "Đã Check-in / Sẵn Sàng Khám". | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Check-in on non-scheduled appointment:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INVALID_CHECKIN", ...)`. | **Business Rules** | None. |
| **API & Service Mapping** | `AppointmentController` -> `PATCH /api/v1/appointments/{id}/check-in` / `AppointmentService, NotificationService` | **DB & Tests (1:1)** | `appointments, notifications` (V1__initial_schema.sql) / `AppointmentServiceTest.java` |

###### 2.3.2.14 Reschedule Active Appointment (UC-PAT-14)

| Use Case ID | UC-PAT-14 | Use Case Name | Reschedule Active Appointment |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Clinical Scheduling Subsystem — `scheduled_start` and `scheduled_end` updated to new available slot. | **Priority** | Medium (P2) |
| **Trigger** | Patient selects "Dời Lịch Khám" on active appointment. | **Frontend Screen** | `PatientDashboard.tsx (Action Đổi lịch)` (`/patient`) |
| **Pre-conditions** | - Appointment is in `SCHEDULED` status.<br>- New appointment time is at least 2 hours in the future. | **Post-conditions** | `scheduled_start` and `scheduled_end` updated to new available slot. |
| **Normal Flow** | Step 1: Patient opens reschedule dialog on appointment card.<br>Step 2: Patient selects new date and slot from doctor's available schedule.<br>Step 3: Frontend calls HTTP PATCH `/api/v1/appointments/{id}/reschedule` with `RescheduleAppointmentRequest(newScheduledStart, newScheduledEnd)`.<br>Step 4: Backend checks current appointment status is `SCHEDULED`.<br>Step 5: Backend verifies new slot is >= 2 hours from current time (`PAST_DATE`).<br>Step 6: Backend verifies clinic hours (Monday–Saturday, 08:00–12:00 / 13:30–17:00).<br>Step 7: Backend checks new slot vacancy to prevent conflict (`SLOT_CONFLICT`).<br>Step 8: Backend updates appointment schedule times and re-computes queue number.<br>Step 9: Backend sends email notice of schedule change.<br>Step 10: Frontend displays toast: "Đã dời lịch hẹn thành công." | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Reschedule within 2 hours of appointment:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "PAST_DATE", "Thời gian hẹn mới phải cách thời điểm hiện tại ít nhất 2 giờ")`. | **Business Rules** | - BR-21: Rescheduling allowed up to 2 hours prior to scheduled appointment. |
| **API & Service Mapping** | `AppointmentController` -> `PATCH /api/v1/appointments/{id}/reschedule` / `AppointmentService, NotificationService` | **DB & Tests (1:1)** | `appointments, doctor_schedule_slots, notifications` (V1__initial_schema.sql, V7__slot_collision_guard_and_dedup_constraints.sql) / `AppointmentServiceTest.java` |

###### 2.3.2.15 Cancel Appointment with Automated Policy Refund (UC-PAT-15)

| Use Case ID | UC-PAT-15 | Use Case Name | Cancel Appointment with Automated Policy Refund |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Refund Subsystem — - `appointments.status` updated to `CANCELLED`.<br>- Automated refund calculated via `AppointmentRefundService`.<br>- Slot freed for other patients. | **Priority** | High (P1) |
| **Trigger** | Patient clicks "Hủy Lịch Hẹn" and confirms cancellation reason. | **Frontend Screen** | `PatientDashboard.tsx (Action Hủy lịch)` (`/patient`) |
| **Pre-conditions** | Appointment status is `SCHEDULED`. | **Post-conditions** | - `appointments.status` updated to `CANCELLED`.<br>- Automated refund calculated via `AppointmentRefundService`.<br>- Slot freed for other patients. |
| **Normal Flow** | Step 1: Patient clicks "Hủy Lịch" on `/patient` and inputs cancellation reason.<br>Step 2: Frontend calls HTTP PATCH `/api/v1/appointments/{id}/status` with `{"status": "CANCELLED", "cancellationReason": "..."}`.<br>Step 3: Backend verifies user is the appointment patient.<br>Step 4: Backend invokes unified `AppointmentRefundService.processRefund(appointment, PATIENT)`.<br>Step 5: Refund Service calculates refund tier:<br>- Cancelled > 24 hours in advance: 100% full refund.<br>- Cancelled 2 to 24 hours in advance: 80% refund (20% administrative retention).<br>- Cancelled < 2 hours in advance: 0% refund.<br>Step 6: Backend updates `appointments.status = CANCELLED` and records `cancellation_reason`.<br>Step 7: Backend triggers refund via payment gateway if fee was paid.<br>Step 8: Backend sends cancellation email with refund statement.<br>Step 9: Frontend renders cancellation confirmation toast. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Attempt to cancel completed appointment:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "CANNOT_CANCEL", ...)`. | **Business Rules** | - BR-22: Cancellation refund tiers: >24h = 100%, 2-24h = 80%, <2h = 0%. |
| **API & Service Mapping** | `AppointmentController` -> `PATCH /api/v1/appointments/{id}/status` / `AppointmentService, AppointmentRefundService, NotificationService, EmailService` | **DB & Tests (1:1)** | `appointments, payment_transactions, notifications` (V1__initial_schema.sql, V13__create_payment_transactions.sql, V15__add_triage_session_and_refund_to_appointments.sql) / `AppointmentServiceTest.java, MailTransactionPhaseTest.java` |

###### 2.3.2.16 Submit Doctor Review and Rating (UC-PAT-16)

| Use Case ID | UC-PAT-16 | Use Case Name | Submit Doctor Review and Rating |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Feedback Subsystem — - Review saved in `doctor_reviews` table (Flyway V17).<br>- `doctor_profiles.rating_avg` and `review_count` updated. | **Priority** | Low (P3) |
| **Trigger** | Patient rates completed consultation. | **Frontend Screen** | `PatientDashboard.tsx, DoctorReviewModal.tsx` (`/patient`) |
| **Pre-conditions** | - Appointment is in `COMPLETED` status.<br>- Patient has not previously reviewed this appointment. | **Post-conditions** | - Review saved in `doctor_reviews` table (Flyway V17).<br>- `doctor_profiles.rating_avg` and `review_count` updated. |
| **Normal Flow** | Step 1: Patient clicks "Đánh Giá Bác Sĩ" on a completed appointment card.<br>Step 2: Patient selects star rating (1 to 5) and writes feedback comment.<br>Step 3: Frontend calls HTTP POST `/api/v1/appointments/{id}/review` with `DoctorReviewRequest(rating, comment)`.<br>Step 4: Backend checks appointment status is `COMPLETED` (`APPOINTMENT_NOT_COMPLETED`).<br>Step 5: Backend checks for duplicate review (`REVIEW_ALREADY_EXISTS`).<br>Step 6: Backend saves record in `doctor_reviews`.<br>Step 7: Backend recalculates doctor's average rating and updates `doctor_profiles`.<br>Step 8: Backend returns HTTP 201 Created with `DoctorReviewDto`.<br>Step 9: Frontend renders review confirmation. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Reviewing Incomplete Appointment:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "APPOINTMENT_NOT_COMPLETED", "Chỉ có thể đánh giá ca khám đã hoàn tất.")`. | **Business Rules** | - BR-23: Only patients with verified `COMPLETED` appointments can submit reviews. |
| **API & Service Mapping** | `DoctorReviewController` -> `POST /api/v1/appointments/{id}/review, GET /api/v1/appointments/{id}/review, GET /api/v1/reviews/my` / `DoctorReviewService, TwoLayerCacheService` | **DB & Tests (1:1)** | `doctor_reviews, appointments, doctor_profiles` (V17__create_doctor_reviews_and_rating_system.sql) / `DoctorReviewServiceTest.java` |

###### 2.3.2.17 View Patient Triage History (UC-PAT-17)

| Use Case ID | UC-PAT-17 | Use Case Name | View Patient Triage History |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Clinical Triage Subsystem — List of past triage sessions and SBAR summaries rendered. | **Priority** | Low (P3) |
| **Trigger** | Patient accesses historical triage conversations on `/patient/triage`. | **Frontend Screen** | `SymptomTriagePage.tsx (Tab Lịch sử tư vấn)` (`/patient/triage`) |
| **Pre-conditions** | Patient is authenticated. | **Post-conditions** | List of past triage sessions and SBAR summaries rendered. |
| **Normal Flow** | Step 1: Patient opens history tab on `/patient/triage`.<br>Step 2: Frontend calls HTTP GET `/api/v1/triage/history`.<br>Step 3: Backend queries `triage_sessions` for `user_id = currentUserId` ordered by `created_at DESC`.<br>Step 4: Backend returns `List<TriageSessionDto>`.<br>Step 5: Frontend renders past symptom cards with urgency badges and SBAR summaries. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `TriageController` -> `GET /api/v1/triage/history` / `TriageService` | **DB & Tests (1:1)** | `triage_sessions` (V1__initial_schema.sql, V15__add_triage_session_and_refund_to_appointments.sql) / `TriageServiceTest.java` |

###### 2.3.2.18 De-identify Medical PII in Text (UC-PAT-18)

| Use Case ID | UC-PAT-18 | Use Case Name | De-identify Medical PII in Text |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Patient (System Pre-processor) | **Secondary Actor** | External Gateway |
| **Description** | MediAssist-AI Privacy Engine — PII tokens (names, phone numbers, CCCD) redacted with privacy placeholders. | **Priority** | High (P1) |
| **Trigger** | Patient submits clinical text for PII sanitization. | **Frontend Screen** | `DocumentSummarizerPage.tsx (Bảo vệ PII trước khi gửi AI)` (`/patient/documents`) |
| **Pre-conditions** | Input text length <= 20,000 characters (`@Size(max = 20000)`). | **Post-conditions** | PII tokens (names, phone numbers, CCCD) redacted with privacy placeholders. |
| **Normal Flow** | Step 1: Frontend calls HTTP POST `/api/v1/pii/deidentify` with `DeidentifyTextRequest(text)`.<br>Step 2: Backend `MedicalPiiService` scans for Vietnamese identifiers:<br>- Phone numbers: replaced with `[PHONE_REDACTED]`<br>- Citizen ID / CCCD: replaced with `[CITIZEN_ID_REDACTED]`<br>- Email addresses: replaced with `[EMAIL_REDACTED]`<br>- Personal patient names: replaced with `[PATIENT_NAME]`<br>Step 3: Backend returns `DeidentificationResult(sanitizedText, entitiesFound)`. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Text Exceeds 20,000 Characters:<br>1. Validation fails; backend returns HTTP 400 Bad Request (Security Fix BE-12). | **Business Rules** | - BR-24: De-identification complies with Decree 13/2023/NĐ-CP and HIPAA Safe Harbor. |
| **API & Service Mapping** | `MedicalPiiController` -> `POST /api/v1/pii/deidentify` / `MedicalPiiService` | **DB & Tests (1:1)** | `N/A (Stateless Memory)` (N/A) / `MedicalPiiServiceTest.java` |

##### 2.3.3 Doctor (UC-DOC-01 to UC-DOC-14)

###### 2.3.3.1 View Doctor Workstation Dashboard & Stats (UC-DOC-01)

| Use Case ID | UC-DOC-01 | Use Case Name | View Doctor Workstation Dashboard & Stats |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Doctor Workstation Subsystem — Workstation rendered with queue metrics and active patient list. | **Priority** | High (P0) |
| **Trigger** | Doctor opens Doctor Dashboard (`/doctor`). | **Frontend Screen** | `DoctorDashboard.tsx` (`/doctor`) |
| **Pre-conditions** | Doctor is authenticated and profile is verified (`is_verified = true`). | **Post-conditions** | Workstation rendered with queue metrics and active patient list. |
| **Normal Flow** | Step 1: Doctor navigates to `/doctor`.<br>Step 2: Frontend calls HTTP GET `/api/v1/doctors/me/stats`.<br>Step 3: Backend queries `appointments` table for `doctor_id = currentUserId` on current date.<br>Step 4: Backend aggregates:<br>- `todayPatients`: Total patients scheduled today.<br>- `completedToday`: Consultations finished.<br>- `inProgressCount`: Currently active consultation.<br>- `pendingCount`: Patients remaining in queue.<br>Step 5: Backend returns `DoctorStatsDto`.<br>Step 6: Frontend renders workstation summary cards and today's sequential patient queue. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | - BR-13: Only verified doctors can access the clinical workstation. |
| **API & Service Mapping** | `DoctorController` -> `GET /api/v1/doctors/me/stats` / `DoctorService` | **DB & Tests (1:1)** | `doctor_profiles, appointments` (V1__initial_schema.sql, V12__supervision_and_realtime_performance_indexes.sql) / `DoctorServiceTest.java` |

###### 2.3.3.2 Configure Doctor Schedule Slots (UC-DOC-02)

| Use Case ID | UC-DOC-02 | Use Case Name | Configure Doctor Schedule Slots |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Scheduling Subsystem — `doctor_schedule_slots` records persisted for days of the week. | **Priority** | High (P0) |
| **Trigger** | Doctor updates weekly shifts on `/doctor/profile`. | **Frontend Screen** | `DoctorProfilePage.tsx` (`/doctor/profile`) |
| **Pre-conditions** | Doctor is authenticated. | **Post-conditions** | `doctor_schedule_slots` records persisted for days of the week. |
| **Normal Flow** | Step 1: Doctor navigates to Schedule tab on `/doctor/profile`.<br>Step 2: Frontend calls HTTP GET `/api/v1/doctors/me/schedules`.<br>Step 3: Backend returns existing `doctor_schedule_slots` records.<br>Step 4: Doctor configures operational time windows (Monday through Saturday, 08:00–12:00 and 13:30–17:00).<br>Step 5: Frontend sends HTTP PUT `/api/v1/doctors/me/schedules` with `UpdateDoctorScheduleRequest`.<br>Step 6: Backend validates shifts fall within hospital working hours (Sunday blocked).<br>Step 7: Backend updates `doctor_schedule_slots` table within a transaction.<br>Step 8: Backend invalidates doctor slot cache in Redis.<br>Step 9: Frontend displays toast: "Lịch khám đã được cập nhật thành công." | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Invalid Slot Window:<br>1. Doctor attempts to configure Sunday or hours outside 08:00–17:00.<br>2. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INVALID_SLOT_TIME", ...)`. | **Business Rules** | - BR-17: Clinic operating hours: Monday–Saturday, 08:00–12:00 and 13:30–17:00. |
| **API & Service Mapping** | `DoctorController` -> `GET /api/v1/doctors/me/schedules, PUT /api/v1/doctors/me/schedules` / `DoctorService` | **DB & Tests (1:1)** | `doctor_schedule_slots, doctor_profiles` (V1__initial_schema.sql, V7__slot_collision_guard_and_dedup_constraints.sql) / `DoctorServiceTest.java` |

###### 2.3.3.3 View Daily Patient Queue & Call Next Patient (UC-DOC-03)

| Use Case ID | UC-DOC-03 | Use Case Name | View Daily Patient Queue & Call Next Patient |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Doctor Workstation Subsystem — - Next waiting patient in queue selected by sequential STT.<br>- `appointments.status` transitions from `SCHEDULED` to `IN_PROGRESS`.<br>- Active clinical encounter opened on doctor workstation. | **Priority** | High (P0) |
| **Trigger** | Doctor clicks "Gọi Bệnh Nhân Tiếp Theo" on workstation. | **Frontend Screen** | `DoctorDashboard.tsx` (`/doctor`) |
| **Pre-conditions** | There are waiting patients scheduled today. | **Post-conditions** | - Next waiting patient in queue selected by sequential STT.<br>- `appointments.status` transitions from `SCHEDULED` to `IN_PROGRESS`.<br>- Active clinical encounter opened on doctor workstation. |
| **Normal Flow** | Step 1: Doctor inspects today's patient queue on `/doctor`.<br>Step 2: Doctor clicks "Gọi Khám Tiếp" (`POST /api/v1/doctors/me/call-next`).<br>Step 3: Backend locates next appointment for this doctor today where `status IN ('SCHEDULED')` ordered by `queue_number ASC`.<br>Step 4: If previous appointment was `IN_PROGRESS`, backend marks it completed or requires finalization.<br>Step 5: Backend updates target appointment `status = IN_PROGRESS`.<br>Step 6: Backend logs call event in application log.<br>Step 7: Backend returns `AppointmentDto` with patient details, STT, and attached document ID.<br>Step 8: Frontend opens Split-Screen Clinical Encounter Modal with patient's case loaded. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Queue Empty:<br>1. No patients waiting in queue today.<br>2. Backend throws `AppException(HttpStatus.NOT_FOUND, "QUEUE_EMPTY", "Đã phục vụ hết tất cả bệnh nhân trong hàng đợi hôm nay.")`.<br>3. Frontend displays: "Đã phục vụ hết tất cả bệnh nhân trong hàng đợi hôm nay." | **Business Rules** | - BR-20: Queue strictly follows sequential STT ordering. |
| **API & Service Mapping** | `DoctorController` -> `GET /api/v1/doctors/me/patients, POST /api/v1/doctors/me/call-next` / `DoctorService, NotificationService` | **DB & Tests (1:1)** | `doctor_profiles, appointments, notifications` (V1__initial_schema.sql, V12__supervision_and_realtime_performance_indexes.sql) / `DoctorServiceTest.java, NotificationServiceTest.java` |

###### 2.3.3.4 Pre-Encounter Split-Screen Clinical Inspection (UC-DOC-04)

| Use Case ID | UC-DOC-04 | Use Case Name | Pre-Encounter Split-Screen Clinical Inspection |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Doctor Workstation Subsystem — Split-screen view renders raw lab scan alongside AI SBAR synthesis. | **Priority** | High (P0) |
| **Trigger** | Doctor opens patient case in Clinical Encounter Modal. | **Frontend Screen** | `DoctorDashboard.tsx (Split View), DoctorPatientRecordsPage.tsx` (`/doctor, /doctor/patients`) |
| **Pre-conditions** | - Active appointment in `IN_PROGRESS` or `SCHEDULED` status.<br>- Patient attached a lab document (`medical_document_id != null`). | **Post-conditions** | Split-screen view renders raw lab scan alongside AI SBAR synthesis. |
| **Normal Flow** | Step 1: Doctor opens active patient encounter modal on `/doctor`.<br>Step 2: Frontend checks if `appointment.medicalDocumentId` exists.<br>Step 3: Frontend calls HTTP GET `/api/v1/documents/{id}/signed-url` to fetch secure S3 view link.<br>Step 4: Frontend calls HTTP GET `/api/v1/documents/{id}/analysis` to fetch structured extraction.<br>Step 5: Frontend renders Split-Screen Workspace:<br>- Left Pane: Embedded PDF / Image viewer rendering original scan (zoom, pan, rotate).<br>- Right Pane: AI Clinical Synthesis Panel:<br>* Chief complaint and triage urgency.<br>* Extracted Biomarkers table with abnormal flags highlighted (`NORMAL`, `ELEVATED`, `LOW`).<br>* Matched LOINC standard terminology.<br>* AI clinical impressions.<br>Step 6: Doctor cross-examines AI findings against original report prior to physical examination. | **Alternative Flow** | - Alt Flow 11a: No Document Attached:<br>1. Left pane displays patient's conversational triage history and chief complaint. |
| **Exceptions** | None. | **Business Rules** | - BR-25: Doctor must review clinical evidence before completing encounter. |
| **API & Service Mapping** | `MedicalDocumentController, TriageController` -> `GET /api/v1/documents/{id}/file, GET /api/v1/triage/patient/{patientId}` / `MedicalDocumentFileAccessService, TriageService, PatientAccessGuard` | **DB & Tests (1:1)** | `medical_documents, triage_sessions` (V20__private_document_storage_path.sql, V15__add_triage_session_and_refund_to_appointments.sql) / `MedicalDocumentFileAccessServiceTest.java, PatientAccessGuardTest.java` |

###### 2.3.3.5 Access Patient Records via PatientAccessGuard (UC-DOC-05)

| Use Case ID | UC-DOC-05 | Use Case Name | Access Patient Records via PatientAccessGuard |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Security Subsystem — - Access granted ONLY IF doctor has an active care relationship (`SCHEDULED`, `IN_PROGRESS`, `COMPLETED` appointment).<br>- Access event recorded in `audit_logs` (`VIEW_PATIENT_RECORD`). | **Priority** | High (P0 - Security Fix) |
| **Trigger** | Doctor accesses patient historical medical documents or appointment history. | **Frontend Screen** | `DoctorPatientRecordsPage.tsx` (`/doctor/patients`) |
| **Pre-conditions** | Doctor is authenticated. | **Post-conditions** | - Access granted ONLY IF doctor has an active care relationship (`SCHEDULED`, `IN_PROGRESS`, `COMPLETED` appointment).<br>- Access event recorded in `audit_logs` (`VIEW_PATIENT_RECORD`). |
| **Normal Flow** | Step 1: Doctor navigates to Patient Records (`/doctor/patients`).<br>Step 2: Frontend calls HTTP GET `/api/v1/appointments/patient/{patientId}` or `/api/v1/documents/patient/{patientId}`.<br>Step 3: Backend invokes `PatientAccessGuard.assertCanAccessPatient(doctorId, DOCTOR, patientId, resource)`.<br>Step 4: Guard executes care relationship check:<br>`appointmentRepository.existsByDoctorIdAndPatientIdAndStatusIn(doctorId, patientId, ['SCHEDULED', 'IN_PROGRESS', 'COMPLETED'])`.<br>Step 5: Care relationship confirmed (true).<br>Step 6: Guard records security audit entry in `audit_logs`:<br>`recordView(doctorId, DOCTOR, patientId, resource)`.<br>Step 7: Backend queries records and returns patient clinical history.<br>Step 8: Frontend renders patient encounter timeline and past lab reports. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: BOLA/IDOR Violation (No Care Relationship):<br>1. Doctor attempts to access patient with whom they have no appointment.<br>2. Guard check evaluates to false.<br>3. Guard throws `AppException(HttpStatus.FORBIDDEN, "FORBIDDEN_PATIENT_ACCESS", "Bạn không có quyền xem hồ sơ của bệnh nhân này. Chỉ bác sĩ có lịch hẹn điều trị với bệnh nhân mới được truy cập.")`.<br>4. Backend returns HTTP 403 Forbidden. | **Business Rules** | - BR-26: Doctors cannot access records of patients they do not treat (BOLA/IDOR Defense). |
| **API & Service Mapping** | `AppointmentController, PatientProfileController, MedicalDocumentController` -> `GET /api/v1/appointments/patient/{patientId}, GET /api/v1/patient/profile/by-user/{userId}, GET /api/v1/documents/patient/{patientId}` / `PatientAccessGuard, AppointmentService, PatientProfileService` | **DB & Tests (1:1)** | `appointments, patient_profiles, audit_logs` (V1__initial_schema.sql, V6__fix_user_status_and_audit_logs.sql) / `PatientAccessGuardTest.java, PatientRecordAccessControllerTest.java` |

###### 2.3.3.6 Autocomplete Diagnosis with WHO ICD-10 (UC-DOC-06)

| Use Case ID | UC-DOC-06 | Use Case Name | Autocomplete Diagnosis with WHO ICD-10 |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Clinical Ontology Subsystem — Standardized ICD-10 code and Vietnamese clinical term selected. | **Priority** | High (P0 - Clinical Standardization) |
| **Trigger** | Doctor types diagnosis search query in Clinical Encounter Modal. | **Frontend Screen** | `DoctorDashboard.tsx (Modal Kết thúc ca khám)` (`/doctor`) |
| **Pre-conditions** | Clinical Ontology Service loaded with WHO ICD-10 and MOH Decision 7603/QĐ-BYT. | **Post-conditions** | Standardized ICD-10 code and Vietnamese clinical term selected. |
| **Normal Flow** | Step 1: In the Encounter Modal, doctor focuses on "Mã bệnh / Chẩn đoán (ICD-10)".<br>Step 2: Doctor types query (e.g., "tang huyet ap" or "I10").<br>Step 3: Frontend calls HTTP GET `/api/v1/clinical/ontology/icd10?query=tang+huyet+ap&limit=10`.<br>Step 4: Backend `ClinicalOntologyService` searches in-memory index or database for prefix and text matches.<br>Step 5: Backend returns list of `Icd10DiagnosisDto` (code="I10", name="Bệnh tăng huyết áp vô căn (nguyên phát)", chapter="Bệnh hệ tuần hoàn").<br>Step 6: Frontend renders autocomplete dropdown with ICD-10 badges.<br>Step 7: Doctor clicks item; system populates `icd10Code = 'I10'` and `icd10Name`. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | - BR-27: Finalized clinical encounter must include at least 1 standardized ICD-10 diagnosis. |
| **API & Service Mapping** | `ClinicalOntologyController` -> `GET /api/v1/clinical/ontology/icd10, GET /api/v1/clinical/ontology/icd10/{code}` / `ClinicalOntologyService, TwoLayerCacheService` | **DB & Tests (1:1)** | `N/A (In-Memory Caffeine L1 + QĐ 7603/QĐ-BYT)` (V23__refactor_icd_code_and_version.sql) / `ClinicalOntologyServiceTest.java` |

###### 2.3.3.7 Autocomplete Lab Indicators with LOINC (UC-DOC-07)

| Use Case ID | UC-DOC-07 | Use Case Name | Autocomplete Lab Indicators with LOINC |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Clinical Ontology Subsystem — Standardized LOINC lab test code and description selected. | **Priority** | High (P1) |
| **Trigger** | Doctor searches lab test indicator in encounter form. | **Frontend Screen** | `DoctorDashboard.tsx, DocumentSummarizerPage.tsx` (`/doctor`) |
| **Pre-conditions** | LOINC and MOH Decision 3280/QĐ-BYT loaded in `ClinicalOntologyService`. | **Post-conditions** | Standardized LOINC lab test code and description selected. |
| **Normal Flow** | Step 1: Doctor types test name in "Chỉ định cận lâm sàng" (e.g., "glucose", "2345-7").<br>Step 2: Frontend calls HTTP GET `/api/v1/clinical/ontology/lab-indicators?query=glucose&limit=10`.<br>Step 3: Backend returns `List<LabIndicatorDto>` (loincCode, testName, category, referenceRange).<br>Step 4: Doctor selects test item; test code is appended to clinical notes. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `ClinicalOntologyController` -> `GET /api/v1/clinical/ontology/lab-indicators, GET /api/v1/clinical/ontology/lab-indicators/{loincCode}` / `ClinicalOntologyService, TwoLayerCacheService` | **DB & Tests (1:1)** | `N/A (In-Memory Caffeine L1)` (N/A) / `ClinicalOntologyServiceTest.java` |

###### 2.3.3.8 Complete Clinical Encounter & Record EMR (UC-DOC-08)

| Use Case ID | UC-DOC-08 | Use Case Name | Complete Clinical Encounter & Record EMR |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Doctor Workstation Subsystem — - `appointments.status` updated to `COMPLETED`.<br>- Vital signs JSON, ICD-10 code/name, prescription JSON, treatment plan, and notes saved directly on `Appointment` entity.<br>- Medical record locked as legally immutable.<br>- Completion email notification dispatched to patient. | **Priority** | High (P0 - Clinical Closure) |
| **Trigger** | Doctor clicks "Hoàn Thành Ca Khám" in Encounter Modal. | **Frontend Screen** | `DoctorDashboard.tsx (Modal Khám lâm sàng), VitalValue.tsx` (`/doctor`) |
| **Pre-conditions** | - Appointment is in `IN_PROGRESS` status.<br>- Doctor provides vital signs, consultation notes, and ICD-10 diagnosis. | **Post-conditions** | - `appointments.status` updated to `COMPLETED`.<br>- Vital signs JSON, ICD-10 code/name, prescription JSON, treatment plan, and notes saved directly on `Appointment` entity.<br>- Medical record locked as legally immutable.<br>- Completion email notification dispatched to patient. |
| **Normal Flow** | Step 1: Doctor fills out Clinical Encounter Form in modal:<br>- Vital Signs: Huyết áp (mmHg), Mạch (bpm), Nhiệt độ (°C), SpO2 (%), Chiều cao (cm), Cân nặng (kg), BMI.<br>- ICD-10 Code & Name (e.g., "I10 - Bệnh tăng huyết áp vô căn").<br>- Consultation Notes & Physical Examination findings.<br>- Prescription JSON (Tên thuốc, số lượng, đơn vị, liều dùng, cách dùng).<br>- Treatment Plan & Patient Instructions.<br>- Follow-up date (optional).<br>Step 2: Doctor clicks "Hoàn Thành Ca Khám".<br>Step 3: Frontend calls HTTP POST `/api/v1/appointments/{id}/complete-clinical` with `ClinicalEncounterRequest`.<br>Step 4: Backend verifies user is the assigned doctor (`FORBIDDEN`).<br>Step 5: Backend checks appointment status is `IN_PROGRESS`.<br>Step 6: Backend updates `Appointment` fields:<br>`appt.setVitalSignsJson(req.getVitalSignsJson())`;<br>`appt.setIcd10Code(req.getIcd10Code())`;<br>`appt.setIcd10Name(req.getIcd10Name())`;<br>`appt.setConsultationNotes(req.getConsultationNotes())`;<br>`appt.setPrescriptionJson(req.getPrescriptionJson())`;<br>`appt.setTreatmentPlan(req.getTreatmentPlan())`;<br>`appt.setFollowUpDate(req.getFollowUpDate())`;<br>`appt.setStatus(AppointmentStatus.COMPLETED)`.<br>Step 7: Backend commits transaction.<br>Step 8: Backend triggers `MeddiesPdfGeneratorService` to generate encounter summary.<br>Step 9: Backend returns HTTP 200 OK with finalized `AppointmentDto`.<br>Step 10: Workstation closes modal and refreshes queue. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Invalid Appointment Status:<br>1. Appointment is not `IN_PROGRESS`.<br>2. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INVALID_STATUS_TRANSITION", ...)`. | **Business Rules** | - BR-27: ICD-10 diagnosis mandatory for encounter completion.<br>- BR-29: Finalized encounter records are legally immutable. |
| **API & Service Mapping** | `AppointmentController` -> `POST /api/v1/appointments/{id}/complete-clinical` / `AppointmentService, NotificationService, EmailService` | **DB & Tests (1:1)** | `appointments, notifications` (V1__initial_schema.sql, V18__align_ai_token_usage_schema.sql, V23__refactor_icd_code_and_version.sql) / `AppointmentServiceTest.java, MailNotificationListenerTest.java` |

###### 2.3.3.9 Schedule In-Clinic Follow-up Visit (UC-DOC-09)

| Use Case ID | UC-DOC-09 | Use Case Name | Schedule In-Clinic Follow-up Visit |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Clinical Scheduling Subsystem — New appointment created linked as follow-up visit. | **Priority** | Medium (P2) |
| **Trigger** | Doctor schedules a follow-up appointment for patient. | **Frontend Screen** | `DoctorDashboard.tsx (Form Hẹn tái khám)` (`/doctor`) |
| **Pre-conditions** | Prior appointment exists. | **Post-conditions** | New appointment created linked as follow-up visit. |
| **Normal Flow** | Step 1: Doctor selects follow-up date and time slot in encounter form.<br>Step 2: Frontend calls HTTP POST `/api/v1/appointments/follow-up` with `FollowUpAppointmentRequest(appointmentId, scheduledStart, scheduledEnd, chiefComplaint)`.<br>Step 3: Backend verifies slot vacancy and clinic hours.<br>Step 4: Backend creates new `Appointment` record for the patient with assigned doctor.<br>Step 5: Backend returns HTTP 201 Created with new appointment details. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `AppointmentController` -> `POST /api/v1/appointments/follow-up` / `AppointmentService, NotificationService` | **DB & Tests (1:1)** | `appointments, doctor_schedule_slots, notifications` (V1__initial_schema.sql, V7__slot_collision_guard_and_dedup_constraints.sql) / `AppointmentServiceTest.java` |

###### 2.3.3.10 Doctor Cancel Appointment with 100% Refund (UC-DOC-10)

| Use Case ID | UC-DOC-10 | Use Case Name | Doctor Cancel Appointment with 100% Refund |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Scheduling Subsystem — - `appointments.status` updated to `CANCELLED`.<br>- 100% full refund automatically issued to patient via `AppointmentRefundService`. | **Priority** | Medium (P1) |
| **Trigger** | Doctor cancels appointment due to emergency medical duties. | **Frontend Screen** | `DoctorDashboard.tsx (Action Hủy ca khám)` (`/doctor`) |
| **Pre-conditions** | Appointment status is `SCHEDULED`. | **Post-conditions** | - `appointments.status` updated to `CANCELLED`.<br>- 100% full refund automatically issued to patient via `AppointmentRefundService`. |
| **Normal Flow** | Step 1: Doctor clicks "Hủy Ca Khám" on queue item and inputs reason.<br>Step 2: Frontend calls HTTP PATCH `/api/v1/appointments/{id}/status` with `{"status": "CANCELLED", "cancellationReason": "..."}`.<br>Step 3: Backend verifies user is the assigned doctor.<br>Step 4: Backend invokes `AppointmentRefundService.processRefund(appointment, DOCTOR)`.<br>Step 5: Refund service unconditionally grants 100% full refund because cancellation is doctor-initiated.<br>Step 6: Backend updates appointment status to `CANCELLED`.<br>Step 7: Backend dispatches apology email to patient with refund statement. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | - BR-30: Doctor-initiated cancellations always issue 100% full patient refunds. |
| **API & Service Mapping** | `AppointmentController` -> `PATCH /api/v1/appointments/{id}/status` / `AppointmentService, AppointmentRefundService, NotificationService, EmailService` | **DB & Tests (1:1)** | `appointments, payment_transactions, notifications` (V1__initial_schema.sql, V13__create_payment_transactions.sql, V15__add_triage_session_and_refund_to_appointments.sql) / `AppointmentServiceTest.java, AppointmentMailPrivacyTest.java` |

###### 2.3.3.11 View Patient Reviews & Ratings (UC-DOC-11)

| Use Case ID | UC-DOC-11 | Use Case Name | View Patient Reviews & Ratings |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Feedback Subsystem — List of patient reviews and rating breakdown rendered. | **Priority** | Low (P3) |
| **Trigger** | Doctor navigates to reviews tab on `/doctor/profile`. | **Frontend Screen** | `DoctorProfilePage.tsx, DoctorReviewsListModal.tsx` (`/doctor/profile`) |
| **Pre-conditions** | Doctor is authenticated. | **Post-conditions** | List of patient reviews and rating breakdown rendered. |
| **Normal Flow** | Step 1: Doctor opens reviews section.<br>Step 2: Frontend calls HTTP GET `/api/v1/doctors/{doctorId}/reviews`.<br>Step 3: Backend queries `doctor_reviews` table for `doctor_id = currentUserId` ordered by `created_at DESC`.<br>Step 4: Backend returns `List<DoctorReviewDto>`.<br>Step 5: Frontend renders review cards with star ratings and patient comments. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `DoctorReviewController` -> `GET /api/v1/doctors/{doctorId}/reviews` / `DoctorReviewService` | **DB & Tests (1:1)** | `doctor_reviews, users` (V17__create_doctor_reviews_and_rating_system.sql) / `DoctorReviewServiceTest.java` |

###### 2.3.3.12 Update Doctor Profile & Biography (UC-DOC-12)

| Use Case ID | UC-DOC-12 | Use Case Name | Update Doctor Profile & Biography |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Doctor Subsystem — - `doctor_profiles` updated.<br>- If bio changed, 1536-d vector embedding re-computed asynchronously. | **Priority** | Medium (P2) |
| **Trigger** | Doctor updates bio, consultation fee, or clinic room. | **Frontend Screen** | `DoctorProfilePage.tsx` (`/doctor/profile`) |
| **Pre-conditions** | Doctor is authenticated. | **Post-conditions** | - `doctor_profiles` updated.<br>- If bio changed, 1536-d vector embedding re-computed asynchronously. |
| **Normal Flow** | Step 1: Doctor edits bio, fee, or clinic room on `/doctor/profile`.<br>Step 2: Frontend calls HTTP PUT `/api/v1/doctors/me/profile` with `UpdateDoctorProfileRequest`.<br>Step 3: Backend updates `doctor_profiles` table.<br>Step 4: If bio was modified, backend triggers asynchronous re-embedding via `EmbeddingService`.<br>Step 5: Backend updates `doctor_profiles.bio_embedding`.<br>Step 6: Backend invalidates doctor cache in Redis.<br>Step 7: Frontend displays success notification. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | - BR-31: CCHN license number cannot be altered without admin re-vetting. |
| **API & Service Mapping** | `DoctorController` -> `PUT /api/v1/doctors/me/profile` / `DoctorService, EmbeddingService, TwoLayerCacheService` | **DB & Tests (1:1)** | `doctor_profiles` (V1__initial_schema.sql, V10__optimize_doctor_hnsw_index.sql) / `DoctorServiceTest.java, EmbeddingServiceTest.java` |

###### 2.3.3.13 Export Medical Record & Prescription PDF (UC-DOC-13)

| Use Case ID | UC-DOC-13 | Use Case Name | Export Medical Record & Prescription PDF |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor, Patient | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Document Generation Subsystem — Printable PDF file generated via `MeddiesPdfGeneratorService`. | **Priority** | Medium (P2) |
| **Trigger** | User clicks "In Đơn Thuốc / Bệnh Án" on completed encounter. | **Frontend Screen** | `DoctorDashboard.tsx, PatientDashboard.tsx` (`/doctor, /patient`) |
| **Pre-conditions** | Appointment status is `COMPLETED`. | **Post-conditions** | Printable PDF file generated via `MeddiesPdfGeneratorService`. |
| **Normal Flow** | Step 1: User clicks print icon on encounter card.<br>Step 2: Backend generates official medical report PDF including hospital header, patient info, vital signs, ICD-10 diagnosis, prescription table, and doctor sign-off.<br>Step 3: Browser opens PDF print preview. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `MedicalDocumentController, AppointmentController` -> `GET /api/v1/documents/sample-random-pdf, GET /api/v1/appointments/{id}/ticket` / `MeddiesPdfGeneratorService` | **DB & Tests (1:1)** | `appointments` (V1__initial_schema.sql) / `MeddiesPdfGeneratorServiceTest.java` |

###### 2.3.3.14 Manage Assigned Clinical Specialties (UC-DOC-14)

| Use Case ID | UC-DOC-14 | Use Case Name | Manage Assigned Clinical Specialties |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Doctor, Admin | **Secondary Actor** | Clinical Ontology Registry (WHO ICD-10 & LOINC), PDF Scribe |
| **Description** | MediAssist-AI Specialty Subsystem — Association records saved in `doctor_specialties` table (Flyway V1). | **Priority** | Low (P3) |
| **Trigger** | Doctor or Admin links secondary medical specialties to doctor profile. | **Frontend Screen** | `DoctorProfilePage.tsx` (`/doctor/profile`) |
| **Pre-conditions** | Doctor profile exists. | **Post-conditions** | Association records saved in `doctor_specialties` table (Flyway V1). |
| **Normal Flow** | Step 1: Doctor selects additional clinical sub-specialties.<br>Step 2: Backend updates `doctor_specialties` join table.<br>Step 3: Doctor profile reflects multi-specialty clinical scope. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `SpecialtyController, DoctorController` -> `GET /api/v1/specialties, PUT /api/v1/doctors/me/profile` / `DoctorService` | **DB & Tests (1:1)** | `specialties, doctor_specialties, doctor_profiles` (V1__initial_schema.sql, V9__verify_all_specialties_and_seed_pending_doctors.sql) / `DoctorServiceTest.java` |

##### 2.3.4 Admin (UC-ADM-01 to UC-ADM-11)

###### 2.3.4.1 View Executive Statistics & Overview (UC-ADM-01)

| Use Case ID | UC-ADM-01 | Use Case Name | View Executive Statistics & Overview |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Admin Subsystem — Executive telemetry and platform metrics displayed. | **Priority** | High (P1) |
| **Trigger** | Admin logs in and accesses `/admin`. | **Frontend Screen** | `AdminDashboard.tsx` (`/admin`) |
| **Pre-conditions** | User possesses `ADMIN` role. | **Post-conditions** | Executive telemetry and platform metrics displayed. |
| **Normal Flow** | Step 1: Admin navigates to `/admin`.<br>Step 2: Frontend calls HTTP GET `/api/v1/admin/stats`.<br>Step 3: Backend aggregates metrics from database:<br>- `totalUsers`: Total registered accounts.<br>- `totalDoctors`: Active doctors.<br>- `totalPatients`: Patient accounts.<br>- `totalAppointments`: System-wide consultations.<br>- `totalRevenue`: Gross revenue settled.<br>Step 4: Backend returns `AdminSystemStatsDto`.<br>Step 5: Frontend renders executive dashboard KPI cards and activity trends. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `AdminController, HealthController` -> `GET /api/v1/admin/stats, GET /, GET /ready` / `AdminVettingService, TwoLayerCacheService` | **DB & Tests (1:1)** | `users, doctor_profiles, appointments, triage_sessions` (V1__initial_schema.sql, V12__supervision_and_realtime_performance_indexes.sql) / `AdminVettingServiceTest.java` |

###### 2.3.4.2 Monitor AI Token Usage & FinOps (UC-ADM-02)

| Use Case ID | UC-ADM-02 | Use Case Name | Monitor AI Token Usage & FinOps |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI FinOps Subsystem — Token consumption charts and cost projections displayed. | **Priority** | High (P1) |
| **Trigger** | Admin inspects AI usage on `/admin`. | **Frontend Screen** | `AdminDashboard.tsx (Card FinOps AI Analytics)` (`/admin`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | Token consumption charts and cost projections displayed. |
| **Normal Flow** | Step 1: Admin views AI Usage widget on `/admin`.<br>Step 2: Frontend calls HTTP GET `/api/v1/admin/ai-usage`.<br>Step 3: Backend queries `ai_token_usage` table (Flyway V1, V12) aggregating prompt/completion tokens:<br>- Gemini 1.5 Flash tokens and cost.<br>- OpenAI text-embedding-3-small tokens and cost.<br>- OpenRouter tokens and cost.<br>- Total cost converted to VNĐ (`AI_COST_VND_PER_USD = 25450`).<br>Step 4: Backend returns `AiUsageStatsDto`.<br>Step 5: Frontend renders token distribution charts and daily cost trends. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `AdminController` -> `GET /api/v1/admin/ai-usage` / `AiUsageAnalyticsService` | **DB & Tests (1:1)** | `ai_token_usage` (V18__align_ai_token_usage_schema.sql) / `AiUsageAnalyticsServiceTest.java` |

###### 2.3.4.3 Toggle System-wide AI Provider & Fallback Mode (UC-ADM-03)

| Use Case ID | UC-ADM-03 | Use Case Name | Toggle System-wide AI Provider & Fallback Mode |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Inference Routing Subsystem — Runtime AI provider mode updated in Redis and application memory. | **Priority** | High (P1) |
| **Trigger** | Admin switches active AI provider on system console. | **Frontend Screen** | `AdminDashboard.tsx (Công tắc AI Engine Switcher)` (`/admin`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | Runtime AI provider mode updated in Redis and application memory. |
| **Normal Flow** | Step 1: Frontend calls HTTP GET `/api/v1/system/ai-mode` to check current provider.<br>Step 2: Admin selects target provider mode:<br>- Primary: Google Gemini 1.5 Flash Direct.<br>- Secondary: OpenRouter Free-tier Pool.<br>- Fallback: Local Rule-based Triage & FNV-1a Vector Hashing.<br>Step 3: Frontend calls HTTP POST `/api/v1/system/ai-mode/toggle` (Backend Security Fix BE-1).<br>Step 4: Backend verifies `@PreAuthorize("hasRole('ADMIN')")`.<br>Step 5: Backend updates provider flag in Redis (`system:ai:mode`).<br>Step 6: Backend logs `ADMIN_TOGGLE_AI_MODE` in `audit_logs`.<br>Step 7: Frontend updates active AI mode indicator badge. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Non-Admin Access:<br>1. Backend throws HTTP 403 Forbidden. | **Business Rules** | - BR-33: Only ADMIN role can modify system-wide AI provider configuration. |
| **API & Service Mapping** | `SystemConfigController` -> `GET /api/v1/system/ai-mode, POST /api/v1/system/ai-mode/toggle, POST /api/v1/system/ai-mode/sync-vectors` / `EmbeddingService, DoctorSemanticSearchService` | **DB & Tests (1:1)** | `doctor_profiles` (V10__optimize_doctor_hnsw_index.sql) / `SystemConfigControllerTest.java, AiModelRouterTest.java` |

###### 2.3.4.4 Sync Doctor Vector Embeddings (UC-ADM-04)

| Use Case ID | UC-ADM-04 | Use Case Name | Sync Doctor Vector Embeddings |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Vector Subsystem — 1536-d vectors generated for all doctor profiles and HNSW index synced. | **Priority** | Medium (P2) |
| **Trigger** | Admin clicks "Đồng Bộ Toàn Bộ Vector Bác Sĩ". | **Frontend Screen** | `DoctorManagementPage.tsx (Nút Đồng bộ Vector)` (`/admin/doctors`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | 1536-d vectors generated for all doctor profiles and HNSW index synced. |
| **Normal Flow** | Step 1: Admin clicks "Sync Vectors" on `/admin/doctors`.<br>Step 2: Frontend calls HTTP POST `/api/v1/admin/doctors/sync-vectors` or `/api/v1/system/ai-mode/sync-vectors`.<br>Step 3: Backend iterates over `doctor_profiles`:<br>- Combines doctor bio, specialty name, and academic title into text string.<br>- Calls `EmbeddingService.generateEmbedding(text)` -> produces 1536-d vector.<br>- Updates `doctor_profiles.bio_embedding`.<br>Step 4: Backend commits updates in batch.<br>Step 5: Backend returns count of synchronized vectors.<br>Step 6: Frontend renders completion toast: "Đã đồng bộ vector thành công cho {count} bác sĩ." | **Alternative Flow** | - Alt Flow 11a: Single Doctor Vector Sync:<br>1. Admin calls `POST /api/v1/admin/doctors/{id}/sync-vector` for a specific doctor. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `AdminController, SystemConfigController` -> `POST /api/v1/admin/doctors/sync-vectors, POST /api/v1/admin/doctors/{id}/sync-vector, POST /api/v1/system/ai-mode/sync-vectors` / `DoctorService, EmbeddingService` | **DB & Tests (1:1)** | `doctor_profiles` (V10__optimize_doctor_hnsw_index.sql, V19__optimize_clinical_pgvector_hnsw_and_hybrid_gin.sql) / `EmbeddingServiceTest.java, DoctorServiceTest.java` |

###### 2.3.4.5 Vet & Approve Doctor CCHN License (UC-ADM-05)

| Use Case ID | UC-ADM-05 | Use Case Name | Vet & Approve Doctor CCHN License |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Vetting Subsystem — Doctor verified (`is_verified = true`) and activated for public search. | **Priority** | High (P0 - Legal Compliance) |
| **Trigger** | Admin reviews pending doctor license applications. | **Frontend Screen** | `DoctorManagementPage.tsx, DoctorVettingPage.tsx` (`/admin/doctors`) |
| **Pre-conditions** | Doctor account exists with `is_verified = false`. | **Post-conditions** | Doctor verified (`is_verified = true`) and activated for public search. |
| **Normal Flow** | Step 1: Admin navigates to `/admin/doctors`.<br>Step 2: Frontend calls HTTP GET `/api/v1/admin/doctors/pending`.<br>Step 3: Backend returns doctors with `is_verified = false`.<br>Step 4: Admin inspects CCHN license number, issuing authority, and specialty credentials.<br>Step 5: Admin clicks "Phê Duyệt" (Approve).<br>Step 6: Frontend calls HTTP POST `/api/v1/admin/doctors/{id}/vet` with `VetDoctorRequest(approved=true)`.<br>Step 7: Backend sets `doctor_profiles.is_verified = true`.<br>Step 8: Backend triggers vector embedding generation if missing.<br>Step 9: Backend sends approval email to doctor.<br>Step 10: Frontend removes doctor from pending queue. | **Alternative Flow** | - Alt Flow 11a: Reject Application:<br>1. Admin calls vetting endpoint with `approved = false` and rejection reason.<br>2. Backend sends rejection email prompting re-submission. |
| **Exceptions** | None. | **Business Rules** | - BR-13: Unverified doctors are strictly excluded from public search and booking. |
| **API & Service Mapping** | `AdminController` -> `GET /api/v1/admin/doctors/pending, POST /api/v1/admin/doctors/{id}/vet` / `AdminVettingService, NotificationService, EmailService` | **DB & Tests (1:1)** | `doctor_profiles, audit_logs, notifications` (V1__initial_schema.sql, V9__verify_all_specialties_and_seed_pending_doctors.sql) / `AdminVettingServiceTest.java` |

###### 2.3.4.6 Manage Doctor Directory (UC-ADM-06)

| Use Case ID | UC-ADM-06 | Use Case Name | Manage Doctor Directory |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Admin Subsystem — Doctor record in `doctor_profiles` and `users` updated. | **Priority** | Medium (P1) |
| **Trigger** | Admin creates, edits, or toggles status of a doctor. | **Frontend Screen** | `DoctorManagementPage.tsx, Pagination.tsx` (`/admin/doctors`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | Doctor record in `doctor_profiles` and `users` updated. |
| **Normal Flow** | Step 1: Admin navigates to `/admin/doctors`.<br>Step 2: Frontend calls HTTP GET `/api/v1/admin/doctors/paged?page=0&size=10`.<br>Step 3: Admin clicks "Tạo Bác Sĩ Mới" and inputs Name, Email, License Number, Specialty, Fee, Clinic Room.<br>Step 4: Frontend calls HTTP POST `/api/v1/admin/doctors` with `AdminCreateDoctorRequest`.<br>Step 5: Backend creates `User` (role=`DOCTOR`) and `DoctorProfile` within a transaction.<br>Step 6: Backend sends welcome email with temporary credentials.<br>Step 7: Admin can also toggle doctor status via `PATCH /api/v1/admin/doctors/{id}/toggle-status`. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Duplicate Email or License:<br>1. Backend throws `AppException(HttpStatus.CONFLICT, "EMAIL_EXISTS", ...)` or `"LICENSE_EXISTS"`. | **Business Rules** | None. |
| **API & Service Mapping** | `AdminController` -> `GET /api/v1/admin/doctors, GET /api/v1/admin/doctors/paged, POST /api/v1/admin/doctors, PUT /api/v1/admin/doctors/{id}, PATCH /api/v1/admin/doctors/{id}/toggle-status` / `DoctorService, TwoLayerCacheService` | **DB & Tests (1:1)** | `doctor_profiles, users, specialties` (V1__initial_schema.sql, V2__seed_rich_hospital_data.sql) / `DoctorServiceTest.java` |

###### 2.3.4.7 User Access Control & Account Locking (UC-ADM-07)

| Use Case ID | UC-ADM-07 | Use Case Name | User Access Control & Account Locking |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Admin Subsystem — `users.is_active` updated; user sessions invalidated. | **Priority** | High (P1) |
| **Trigger** | Admin searches users on `/admin/users` and modifies account status. | **Frontend Screen** | `UserManagementPage.tsx` (`/admin/users`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | `users.is_active` updated; user sessions invalidated. |
| **Normal Flow** | Step 1: Admin navigates to `/admin/users`.<br>Step 2: Frontend calls HTTP GET `/api/v1/admin/users?query=...&page=0&size=20`.<br>Step 3: Admin inspects user details and clicks "Khóa Tài Khoản".<br>Step 4: Admin inputs mandatory lock reason (min 10 characters).<br>Step 5: Frontend calls HTTP PATCH `/api/v1/admin/users/{id}/status` with `UpdateUserStatusRequest(status, reason)`.<br>Step 6: Backend updates `users.is_active = false`.<br>Step 7: Backend logs `ADMIN_LOCK_USER` in `audit_logs`.<br>Step 8: Frontend updates user status badge to `Bị Khóa`. | **Alternative Flow** | None. |
| **Exceptions** | - Exc Flow 12a: Lock Reason Too Short:<br>1. Backend throws `AppException(HttpStatus.BAD_REQUEST, "INVALID_REASON", "Lý do khóa tài khoản bắt buộc tối thiểu 10 ký tự")`. | **Business Rules** | - BR-32: Locking an account immediately terminates active web and mobile sessions. |
| **API & Service Mapping** | `AdminController` -> `GET /api/v1/admin/users, PATCH /api/v1/admin/users/{id}/status` / `AuthService, SecurityRateLimiterService` | **DB & Tests (1:1)** | `users, audit_logs` (V1__initial_schema.sql, V3__account_lockout_and_security_hardening.sql, V6__fix_user_status_and_audit_logs.sql) / `SecurityHardeningTest.java` |

###### 2.3.4.8 Manage Clinical Specialties & Taxonomy (UC-ADM-08)

| Use Case ID | UC-ADM-08 | Use Case Name | Manage Clinical Specialties & Taxonomy |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Clinical Subsystem — Specialty record created in `specialties` table. | **Priority** | Medium (P2) |
| **Trigger** | Admin creates specialty on `/admin/specialties`. | **Frontend Screen** | `SpecialtyManagementPage.tsx` (`/admin/specialties`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | Specialty record created in `specialties` table. |
| **Normal Flow** | Step 1: Admin navigates to `/admin/specialties`.<br>Step 2: Admin clicks "Thêm Chuyên Khoa Mới".<br>Step 3: Admin enters Name (e.g., "Tim Mạch Can Thiệp"), Code (`CARDIO`), Description, and Icon Name.<br>Step 4: Frontend calls HTTP POST `/api/v1/admin/specialties` with `CreateSpecialtyRequest`.<br>Step 5: Backend verifies code uniqueness (`SPECIALTY_SLUG_EXISTS`).<br>Step 6: Backend saves record in `specialties`.<br>Step 7: Backend refreshes specialty cache in Redis.<br>Step 8: Frontend updates specialties list. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `AdminController, SpecialtyController` -> `GET /api/v1/specialties, POST /api/v1/admin/specialties` / `DoctorService, TwoLayerCacheService` | **DB & Tests (1:1)** | `specialties` (V1__initial_schema.sql, V9__verify_all_specialties_and_seed_pending_doctors.sql) / `DoctorServiceTest.java` |

###### 2.3.4.9 Supervise Appointments & Force Cancel (UC-ADM-09)

| Use Case ID | UC-ADM-09 | Use Case Name | Supervise Appointments & Force Cancel |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Supervision Subsystem — Appointment details audited; force-cancel override executed if needed. | **Priority** | Medium (P2) |
| **Trigger** | Admin inspects appointments on `/admin/appointments`. | **Frontend Screen** | `AppointmentSupervisionPage.tsx` (`/admin/appointments`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | Appointment details audited; force-cancel override executed if needed. |
| **Normal Flow** | Step 1: Admin navigates to `/admin/appointments`.<br>Step 2: Frontend calls HTTP GET `/api/v1/admin/appointments`.<br>Step 3: Backend returns system-wide appointments list with status filters.<br>Step 4: In case of dispute, Admin clicks "Hủy Bắt Buộc & Hoàn Tiền".<br>Step 5: Admin enters cancellation reason (min 10 characters).<br>Step 6: Frontend calls HTTP PATCH `/api/v1/admin/appointments/{id}/cancel` with reason.<br>Step 7: Backend invokes `AppointmentRefundService` and updates status to `CANCELLED`.<br>Step 8: Backend logs administrative override in `audit_logs`.<br>Step 9: Frontend updates appointment status badge. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `AdminController` -> `GET /api/v1/admin/appointments, PATCH /api/v1/admin/appointments/{id}/cancel` / `AppointmentService, AppointmentRefundService, NotificationService` | **DB & Tests (1:1)** | `appointments, payment_transactions, notifications` (V1__initial_schema.sql, V12__supervision_and_realtime_performance_indexes.sql, V13__create_payment_transactions.sql) / `AppointmentServiceTest.java, AdminVettingServiceTest.java` |

###### 2.3.4.10 Supervise AI Triage Sessions (UC-ADM-10)

| Use Case ID | UC-ADM-10 | Use Case Name | Supervise AI Triage Sessions |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Supervision Subsystem — Anonymized triage session logs and SBAR summaries rendered. | **Priority** | Low (P3) |
| **Trigger** | Admin navigates to `/admin/triage`. | **Frontend Screen** | `TriageSupervisionPage.tsx` (`/admin/triage`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | Anonymized triage session logs and SBAR summaries rendered. |
| **Normal Flow** | Step 1: Admin accesses `/admin/triage`.<br>Step 2: Frontend calls HTTP GET `/api/v1/admin/triage-sessions`.<br>Step 3: Backend queries `triage_sessions` table (Flyway V1, V15).<br>Step 4: Backend returns list of `AdminTriageSessionDto` (chiefComplaint, sbarSummary, urgencyLevel, recommendedSpecialty, redFlagsDetected, createdAt).<br>Step 5: Frontend renders triage supervision table showing urgency level breakdown and SBAR details. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | None. |
| **API & Service Mapping** | `AdminController` -> `GET /api/v1/admin/triage-sessions` / `TriageService` | **DB & Tests (1:1)** | `triage_sessions` (V1__initial_schema.sql, V12__supervision_and_realtime_performance_indexes.sql, V15__add_triage_session_and_refund_to_appointments.sql) / `TriageServiceTest.java` |

###### 2.3.4.11 View Security Audit Logs & IDOR Records (UC-ADM-11)

| Use Case ID | UC-ADM-11 | Use Case Name | View Security Audit Logs & IDOR Records |
| :--- | :--- | :--- | :--- |
| **Primary Actor** | Admin | **Secondary Actor** | PostgreSQL Audit Subsystem, Redis Telemetry Aggregator |
| **Description** | MediAssist-AI Audit Subsystem — Immutable audit trail records rendered. | **Priority** | High (P1 - Compliance) |
| **Trigger** | Admin accesses `/admin/audit-logs`. | **Frontend Screen** | `AuditLogPage.tsx` (`/admin/audit-logs`) |
| **Pre-conditions** | Admin is authenticated. | **Post-conditions** | Immutable audit trail records rendered. |
| **Normal Flow** | Step 1: Admin navigates to `/admin/audit-logs`.<br>Step 2: Frontend calls HTTP GET `/api/v1/admin/audit-logs`.<br>Step 3: Backend queries `audit_logs` table (Flyway V1) ordered by `created_at DESC`.<br>Step 4: Admin filters by action:<br>- `VIEW_PATIENT_RECORD` (Doctor patient record inspection under `PatientAccessGuard`).<br>- `USER_LOGIN`, `USER_LOGOUT`, `PASSWORD_RESET`.<br>- `ADMIN_LOCK_USER`, `ADMIN_TOGGLE_AI_MODE`, `FORCE_CANCEL_APPOINTMENT`.<br>Step 5: Backend returns list of `AuditLogDto` (action, entityType, entityId, userId, ipAddress, detailsJson, createdAt).<br>Step 6: Frontend renders audit table with expandable JSON details. | **Alternative Flow** | None. |
| **Exceptions** | None. | **Business Rules** | - BR-34: Audit logs are append-only and strictly immutable. Deletions/updates blocked. |
| **API & Service Mapping** | `AdminController` -> `GET /api/v1/admin/audit-logs` / `PatientAccessGuard` | **DB & Tests (1:1)** | `audit_logs` (V1__initial_schema.sql, V6__fix_user_status_and_audit_logs.sql) / `PatientAccessGuardTest.java` |

### 3. Functional Requirements

#### 3.1 System Functional Overview

##### 3.1.1 Screens Flow

Frontend navigation is enforced by `App.tsx` and `ProtectedRoute` components wrapped inside three role-specific layouts (`PatientLayout`, `DoctorLayout`, `AdminLayout`).

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.1.1A: Web Application Screens Flow — Public, Authentication & Patient Portal]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 3.1.1A: Web Application Screens Flow — Public, Authentication & Patient Portal*

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.1.1B: Web Application Screens Flow — Doctor Clinical Workstation & Admin Console]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 3.1.1B: Web Application Screens Flow — Doctor Clinical Workstation & Admin Console*

##### 3.1.2 Screen Descriptions

Table 3.1.2 inventories **all 22 routed Frontend pages** plus interactive clinical modals mapped directly to `frontend/src/App.tsx` and `frontend/src/pages/`.

| Screen ID | Domain | React Page Component | Route Path | Allowed Roles | Description & Key Modals |
| :---: | :--- | :--- | :--- | :---: | :--- |
| **SCR-01** | Public / Core | `LandingPage.tsx` | `/`, `/landing` | `PUBLIC` | Landing page with interactive Three.js Medical World Canvas, EKG monitor & Live Triage Simulator. |
| **SCR-02** | Authentication | `LoginPage.tsx` | `/login` | `PUBLIC` | Unified sign-in & registration form with Google OAuth2 SSO button and email-unverified hints. |
| **SCR-03** | Authentication | `OAuth2CallbackPage.tsx` | `/oauth2/callback` | `PUBLIC` | Handles Google OAuth2 redirect payload, hydrates Zustand store, and routes by role. |
| **SCR-04** | Authentication | `ForgotPasswordPage.tsx` | `/forgot-password` | `PUBLIC` | Requests anti-enumeration password reset email link with 30-min SHA-256 token. |
| **SCR-05** | Authentication | `ResetPasswordPage.tsx` | `/reset-password` | `PUBLIC` | Validates reset token query param and commits new BCrypt-hashed password. |
| **SCR-06** | Authentication | `VerifyEmailPage.tsx` | `/verify-email` | `PUBLIC` | Validates 24h email verification token (`email_verified=true`) enabling booking/payment. |
| **SCR-07** | Patient Portal | `PatientDashboard.tsx` | `/patient` | `PATIENT, ADMIN` | EMR Medical Passport editor (`CCCD`, `BHYT`, allergies), appointment history, E-Ticket & Review modals. |
| **SCR-08** | Patient AI | `SymptomTriagePage.tsx` | `/patient/triage` | `PATIENT, ADMIN` | Multi-turn AI symptom consultation with `ClinicalDefenseBar`, 115 emergency banner, SBAR output & history. |
| **SCR-09** | Patient AI / OCR | `DocumentSummarizerPage.tsx` | `/patient/documents` | `PATIENT, ADMIN` | Multi-file Lab PDF/Image OCR uploader, Meddies random sample PDF downloader, biomarker modal, PII de-identification & VIP quota checkout. |
| **SCR-10** | Patient Search | `DoctorSearchPage.tsx` | `/patient/doctors` | `PATIENT, ADMIN` | Hybrid semantic `pgvector` + WHRF doctor discovery, filter bar, slot picker & `BookingModal`. |
| **SCR-11** | Patient Billing | `PaymentSuccessPage.tsx` | `/payment/success` | `PATIENT, ADMIN` | Verifies Stripe / Mock checkout transaction completion and refreshes user scan quota or ticket status. |
| **SCR-12** | Doctor Desk | `DoctorDashboard.tsx` | `/doctor` | `DOCTOR` | Live clinical KPIs, daily patient check-in queue, Call-Next STT advance, Split-Screen SBAR/OCR preview & ICD-10/Rx EMR modal. |
| **SCR-13** | Doctor EMR | `DoctorPatientRecordsPage.tsx` | `/doctor/patients` | `DOCTOR` | Guarded longitudinal patient medical records, triage timeline & attached lab files (`PatientAccessGuard`). |
| **SCR-14** | Doctor Profile | `DoctorProfilePage.tsx` | `/doctor/profile` | `DOCTOR` | Updates doctor bio, CCHN, consultation fee (auto re-embeds 1536-d vector), weekly schedules & patient reviews. |
| **SCR-15** | Admin Overview | `AdminDashboard.tsx` | `/admin` | `ADMIN` | Executive KPI telemetry charts, FinOps AI Token Analytics (`ai_token_usage`), and Online/Offline AI Engine runtime toggle. |
| **SCR-16** | Admin Supervision | `AppointmentSupervisionPage.tsx` | `/admin/appointments` | `ADMIN` | Platform-wide encounter monitor with admin check-in and force-cancel + automated refund override. |
| **SCR-17** | Admin Safety | `TriageSupervisionPage.tsx` | `/admin/triage` | `ADMIN` | Inspects AI triage sessions, red-flag emergency escalations, urgency breakdown & clinical safety logs. |
| **SCR-18** | Admin Directory | `DoctorManagementPage.tsx` | `/admin/doctors` | `ADMIN` | Paginated doctor management, profile creation/updates, active status toggles & single/batch vector sync. |
| **SCR-19** | Admin Vetting | `DoctorVettingPage.tsx` | `/admin/doctors` (Vetting) | `ADMIN` | Dedicated CCHN credential review workflow (`GET /pending` & `POST /vet` approve/reject with audit trail). |
| **SCR-20** | Admin RBAC | `UserManagementPage.tsx` | `/admin/users` | `ADMIN` | Manages all registered user accounts, RBAC role assignments, active/suspended account locking & verification flags. |
| **SCR-21** | Admin Taxonomy | `SpecialtyManagementPage.tsx` | `/admin/specialties` | `ADMIN` | Administers clinical specialty taxonomy and triggers Two-Layer Cache eviction on updates. |
| **SCR-22** | Admin Security | `AuditLogPage.tsx` | `/admin/audit-logs` | `ADMIN` | Searchable immutable security audit ledger highlighting logins, vetting approvals, signed URL downloads & BOLA `VIEW_PATIENT_RECORD` events. |

**Shared Clinical Components & Modals (10 Core UI Modules):** `BookingModal.tsx`, `SlotPicker.tsx`, `AdmissionTicketModal.tsx`, `DoctorReviewModal.tsx`, `DoctorReviewsListModal.tsx`, `DocumentAnalysisModal.tsx`, `ClinicalDefenseBar.tsx`, `MedicalDisclaimerBanner.tsx`, `NotificationBell.tsx`, `VitalValue.tsx`.

##### 3.1.3 Screen Authorization

Table 3.1.3 documents exact route-level access control enforced by `ProtectedRoute.tsx` paired with backend `SecurityConfig` and `@PreAuthorize` guards (`X` = Permitted).

| Screen ID | Page Name | Route Path | Guest | Patient | Doctor | Admin |
| :---: | :--- | :--- | :---: | :---: | :---: | :---: |
| **SCR-01** | LandingPage | `/`, `/landing` | X | X | X | X |
| **SCR-02** | LoginPage | `/login` | X | X | X | X |
| **SCR-03** | OAuth2CallbackPage | `/oauth2/callback` | X | X | X | X |
| **SCR-04** | ForgotPasswordPage | `/forgot-password` | X | X | X | X |
| **SCR-05** | ResetPasswordPage | `/reset-password` | X | X | X | X |
| **SCR-06** | VerifyEmailPage | `/verify-email` | X | X | X | X |
| **SCR-07** | PatientDashboard | `/patient` |  | X |  | X |
| **SCR-08** | SymptomTriagePage | `/patient/triage` |  | X |  | X |
| **SCR-09** | DocumentSummarizerPage | `/patient/documents` |  | X |  | X |
| **SCR-10** | DoctorSearchPage | `/patient/doctors` |  | X |  | X |
| **SCR-11** | PaymentSuccessPage | `/payment/success` |  | X |  | X |
| **SCR-12** | DoctorDashboard | `/doctor` |  |  | X |  |
| **SCR-13** | DoctorPatientRecordsPage | `/doctor/patients` |  |  | X |  |
| **SCR-14** | DoctorProfilePage | `/doctor/profile` |  |  | X |  |
| **SCR-15** | AdminDashboard | `/admin` |  |  |  | X |
| **SCR-16** | AppointmentSupervisionPage | `/admin/appointments` |  |  |  | X |
| **SCR-17** | TriageSupervisionPage | `/admin/triage` |  |  |  | X |
| **SCR-18** | DoctorManagementPage | `/admin/doctors` |  |  |  | X |
| **SCR-19** | DoctorVettingPage | `/admin/doctors` (Vetting) |  |  |  | X |
| **SCR-20** | UserManagementPage | `/admin/users` |  |  |  | X |
| **SCR-21** | SpecialtyManagementPage | `/admin/specialties` |  |  |  | X |
| **SCR-22** | AuditLogPage | `/admin/audit-logs` |  |  |  | X |

##### 3.1.4 Non-Screen Functions

Table 3.1.4 summarizes autonomous backend engines and security pipelines operating without direct screen UI.

| # | Subsystem | Non-Screen Backend Engine | Engineering Responsibility |
| :---: | :--- | :--- | :--- |
| 1 | Security & Auth | `JwtAuthenticationFilter` + `SecurityRateLimiterService` | Validates Dual-Transport JWTs (`Cookie`/`Bearer`), throttles brute-force logins (lock after 5 fails), and enforces OTP rate limits (60s cooldown, 5/hr). |
| 2 | BOLA & Privacy | `PatientAccessGuard` + `MedicalPiiService` | Validates active care-relationship before doctor chart reads, logs immutable `VIEW_PATIENT_RECORD` audits, and redacts Vietnamese PII. |
| 3 | Clinical Defense | `ClinicalQueryDefenseEngine` + `RedFlagService` | Runs 5-Stage screening (115 Red-Flag Regex, teen-code normalization, NegEx negation splitter, OOD suppression) prior to LLM calls. |
| 4 | AI Orchestrator | `AiModelRouter` + `EmbeddingService` | Executes Hedged Requests across Gemini / OpenRouter and deterministically degrades to FNV-1a 1536-d vector hashing offline. |
| 5 | Two-Layer Cache | `TwoLayerCacheService` (Caffeine L1 + Redis L2) | Serves < 1ms L1 reads and 1-3ms L2 distributed reads protected by XFetch probabilistic early expiration & write-through eviction. |
| 6 | Private Storage | `SupabaseStorageService` + `SupabaseStorageUrls` | Uploads documents to private bucket using V20 object keys (`storage_path`) and mints 15-minute HMAC signed URLs. |
| 7 | Billing & Refund | `PaymentGatewayRouter` + `AppointmentRefundService` | Routes checkout across `StripePaymentGateway` and `MockPaymentGateway`, verifies webhooks idempotently, and computes tiered refunds (100%/80%/0%). |
| 8 | Async Email Bus | `MailNotificationListener` + `EmailService` | Dispatches privacy-safe Thymeleaf HTML emails strictly `AFTER_COMMIT` on Java 21 Project Loom Virtual Threads (`mailExecutor`). |
| 9 | FinOps Telemetry | `AiUsageAnalyticsService` | Persists token counts and USD/VND costs inside isolated `Propagation.REQUIRES_NEW` transactions unaffected by caller rollbacks. |
| 10 | DB Schema Mgmt | Flyway Migration Engine (`V1` - `V23`) | Applies idempotent schema upgrades, HNSW/GIN indexes, collision constraints, and ICD-10 `icd_code` normalization automatically on startup. |

##### 3.1.5 Entity Relationship Diagram

Figures 3.1.5a, 3.1.5b, and 3.1.5c present the complete 17-table normalized Third Normal Form (3NF) schema across PostgreSQL 16 + `pgvector`, organized cleanly across Identity/Directory, Clinical/AI/OCR, and Billing/Operations/Security Audit domains.

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.1.5a: 3NF Physical ERD Part 1 — Identity, Profiles, Specialties, Schedules & Verification Tokens (8 Tables)]** — Inspect live vector in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) or pan/zoom 1500% in [Interactive ERD Viewer](../docs/diagrams/interactive_viewer.html?diagram=erd_full).

*Figure 3.1.5a: 3NF Physical ERD Part 1 — Identity, Profiles, Specialties, Schedules & Verification Tokens (8 Tables)*

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.1.5b: 3NF Physical ERD Part 2 — Clinical Appointments, Reviews, AI Triage & Document OCR (6 Tables)]** — Inspect live vector in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) or pan/zoom 1500% in [Interactive ERD Viewer](../docs/diagrams/interactive_viewer.html?diagram=erd_full).

*Figure 3.1.5b: 3NF Physical ERD Part 2 — Clinical Appointments, Reviews, AI Triage & Document OCR (6 Tables)*

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.1.5c: 3NF Physical ERD Part 3 — Payment Ledger, FinOps Tokens, Notifications & Audit Trail (6 Tables + Hubs)]** — Inspect live vector in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) or pan/zoom 1500% in [Interactive ERD Viewer](../docs/diagrams/interactive_viewer.html?diagram=erd_full).

*Figure 3.1.5c: 3NF Physical ERD Part 3 — Payment Ledger, FinOps Tokens, Notifications & Audit Trail (6 Tables + Hubs)*

**Entity Descriptions Summary (18 Physical Tables & 9 Domain Enums):**

| # | Physical Table | JPA Entity | Role in MediAssist-AI Domain Model |
| :---: | :--- | :--- | :--- |
| 1 | `users` | `User.java` | Core identity, RBAC roles, Dual-Transport auth state, Google SSO linkage, brute-force lockout counters, document analysis quota, MediPass VIP subscription, and mandatory email verification status. |
| 2 | `specialties` | `Specialty.java` | Clinical specialty taxonomy with URL-safe slug and GIN FTS trigram indexing for hybrid lexical + semantic matching. |
| 3 | `doctor_profiles` | `DoctorProfile.java` | Verified medical practitioner profiles storing CCHN license credentials, clinical bio, 1536-dimensional pgvector HNSW embeddings, consultation fees, and aggregated review scores. |
| 4 | `doctor_specialties` | `DoctorProfile.specialties (@JoinTable)` | Many-to-many junction table binding each doctor profile to one or more clinical specialties. |
| 5 | `doctor_schedule_slots` | `DoctorScheduleSlot.java` | Weekly recurring doctor consultation schedule configuration supporting configurable 30-minute time slots. |
| 6 | `patient_profiles` | `PatientProfile.java` | Electronic Medical Record (EMR) Medical Passport storing verified national ID (CCCD), BHYT health insurance, blood type, drug allergies, chronic history, and emergency contacts. |
| 7 | `appointments` | `Appointment.java` | Central clinical encounter and booking entity enforcing concurrency collision guards, sequential clinic STT queue numbers, attached triage/lab records, vital signs, structured WHO ICD coding (V23 icd_code & icd_version), e-prescriptions, and optimistic locking. |
| 8 | `triage_sessions` | `TriageSession.java` | Multi-turn AI symptom assessment history capturing urgency classification, 115 emergency red-flag flags, structured SBAR clinical handover summary, and recommended specialty. |
| 9 | `medical_documents` | `MedicalDocument.java` | Uploaded diagnostic PDF and lab image metadata with SHA-256 deduplication hash and private Supabase S3 bucket object key (V20 storage_path). |
| 10 | `document_analyses` | `DocumentAnalysis.java` | Multimodal AI Vision OCR output linked 1-to-1 with medical_documents, storing extracted biomarkers, LOINC reference alignment, layperson explanations, and specialty suggestions. |
| 11 | `payment_transactions` | `PaymentTransaction.java` | Immutable financial transaction ledger tracking Stripe Checkout Sandbox, VietQR, MoMo, and Local Mock orders for both appointment fees and document analysis quotas. |
| 12 | `password_reset_tokens` | `PasswordResetToken.java` | Zero-Trust single-use password reset token store persisting only the 64-character SHA-256 hex digest (V21) rather than raw secret tokens. |
| 13 | `email_verification_tokens` | `EmailVerificationToken.java` | SHA-256 hashed 24-hour verification tokens proving mailbox ownership for newly registered accounts. |
| 14 | `notifications` | `Notification.java` | In-app notification inbox indexed by unread state for booking, reschedule, check-in, call-next, refund, and credential vetting alerts. |
| 15 | `doctor_reviews` | `DoctorReview.java` | Verified 1-to-5 star post-consultation patient ratings (strictly 1 review per COMPLETED appointment) dynamically updating WHRF doctor ranking. |
| 16 | `audit_logs` | `AuditLog.java` | Immutable HIPAA & Circular 46/2018/TT-BYT compliance audit ledger capturing login attempts, CCHN vetting, signed-URL access, and VIEW_PATIENT_RECORD BOLA/IDOR traces. |
| 17 | `ai_token_usage` | `AiTokenUsage.java` | AI FinOps telemetry tracking model usage, prompt/completion tokens, USD cost, request status (REQUIRES_NEW isolated transaction), and linked appointment. |

**Domain Enums (`com.mediassist.model.entity`):** `Role` (`ADMIN`, `DOCTOR`, `PATIENT`); `UserStatus` (`ACTIVE`, `PENDING_VERIFICATION`, `SUSPENDED`); `AppointmentStatus` (`SCHEDULED`, `CHECKED_IN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`, `NO_SHOW`); `PaymentStatus` (`UNPAID`, `PAID`, `REFUNDED`); `OrderType` (`QUOTA_PURCHASE`, `APPOINTMENT_FEE`); `TransactionStatus` (`PENDING`, `COMPLETED`, `FAILED`, `CANCELLED`, `REFUNDED`); `TriageUrgencyLevel` (`ROUTINE`, `URGENT`, `EMERGENCY`); `AiTokenUsage.ServiceType` (`TRIAGE`, `DOCUMENT_ANALYSIS`).

#### 3.2 Applications for Patients, Doctors, and Admins

Each of the 22 routed web screens is specified below with its exact functional description, UI trigger, interactive controls, and mapped backend REST APIs.

##### 3.2.1 Public & Authentication Flow (SCR-01 to SCR-06)

###### 3.2.1.1 LandingPage (SCR-01)

- **Function Description:** Landing page with interactive Three.js Medical World Canvas, EKG monitor & Live Triage Simulator.
- **Function Trigger:** Accessed via route `/, /landing` protected by `ProtectedRoute` (`allowedRoles=PUBLIC`).
- **Connected REST APIs:** POST `/api/v1/triage/assess` (Simulator preview), GET `/api/v1/specialties`

###### 3.2.1.2 LoginPage (SCR-02)

- **Function Description:** Unified sign-in & registration form with Google OAuth2 SSO button and email-unverified hints.
- **Function Trigger:** Accessed via route `/login` protected by `ProtectedRoute` (`allowedRoles=PUBLIC`).
- **Connected REST APIs:** POST `/api/v1/auth/login`, POST `/api/v1/auth/register`, GET `/oauth2/authorization/google`

###### 3.2.1.3 OAuth2CallbackPage (SCR-03)

- **Function Description:** Handles Google OAuth2 redirect payload, hydrates Zustand store, and routes by role.
- **Function Trigger:** Accessed via route `/oauth2/callback` protected by `ProtectedRoute` (`allowedRoles=PUBLIC`).
- **Connected REST APIs:** GET `/login/oauth2/code/google`, GET `/api/v1/auth/me`

###### 3.2.1.4 ForgotPasswordPage (SCR-04)

- **Function Description:** Requests anti-enumeration password reset email link with 30-min SHA-256 token.
- **Function Trigger:** Accessed via route `/forgot-password` protected by `ProtectedRoute` (`allowedRoles=PUBLIC`).
- **Connected REST APIs:** POST `/api/v1/auth/forgot-password`

###### 3.2.1.5 ResetPasswordPage (SCR-05)

- **Function Description:** Validates reset token query param and commits new BCrypt-hashed password.
- **Function Trigger:** Accessed via route `/reset-password` protected by `ProtectedRoute` (`allowedRoles=PUBLIC`).
- **Connected REST APIs:** GET `/api/v1/auth/reset-password/validate`, POST `/api/v1/auth/reset-password`

###### 3.2.1.6 VerifyEmailPage (SCR-06)

- **Function Description:** Validates 24h email verification token (`email_verified=true`) enabling booking/payment.
- **Function Trigger:** Accessed via route `/verify-email` protected by `ProtectedRoute` (`allowedRoles=PUBLIC`).
- **Connected REST APIs:** POST `/api/v1/auth/verify-email`, POST `/api/v1/auth/resend-verification`

##### 3.2.2 Patient Portal Screens (SCR-07 to SCR-11)

###### 3.2.2.1 PatientDashboard (SCR-07)

- **Function Description:** EMR Medical Passport editor (`CCCD`, `BHYT`, allergies), appointment history, E-Ticket & Review modals.
- **Function Trigger:** Accessed via route `/patient` protected by `ProtectedRoute` (`allowedRoles=PATIENT, ADMIN`).
- **Connected REST APIs:** GET/PUT `/api/v1/patient/profile`, GET `/api/v1/appointments/my`, GET `/api/v1/appointments/{id}/ticket`, PATCH `/api/v1/appointments/{id}/reschedule`, PATCH `/api/v1/appointments/{id}/status`, POST `/api/v1/appointments/{id}/review`, GET `/api/v1/notifications/my`

###### 3.2.2.2 SymptomTriagePage (SCR-08)

- **Function Description:** Multi-turn AI symptom consultation with `ClinicalDefenseBar`, 115 emergency banner, SBAR output & history.
- **Function Trigger:** Accessed via route `/patient/triage` protected by `ProtectedRoute` (`allowedRoles=PATIENT, ADMIN`).
- **Connected REST APIs:** POST `/api/v1/triage/assess`, GET `/api/v1/triage/history`

###### 3.2.2.3 DocumentSummarizerPage (SCR-09)

- **Function Description:** Multi-file Lab PDF/Image OCR uploader, Meddies random sample PDF downloader, biomarker modal, PII de-identification & VIP quota checkout.
- **Function Trigger:** Accessed via route `/patient/documents` protected by `ProtectedRoute` (`allowedRoles=PATIENT, ADMIN`).
- **Connected REST APIs:** POST `/api/v1/documents/analyze`, POST `/api/v1/documents/analyze-preview`, GET `/api/v1/documents/my`, GET `/api/v1/documents/{id}/analysis`, GET `/api/v1/documents/{id}/signed-url`, GET `/api/v1/documents/quota`, POST `/api/v1/documents/quota/purchase`, GET `/api/v1/documents/sample-random-pdf`, POST `/api/v1/pii/deidentify`, GET `/api/v1/payments/packages`, POST `/api/v1/payments/checkout`

###### 3.2.2.4 DoctorSearchPage (SCR-10)

- **Function Description:** Hybrid semantic `pgvector` + WHRF doctor discovery, filter bar, slot picker & `BookingModal`.
- **Function Trigger:** Accessed via route `/patient/doctors` protected by `ProtectedRoute` (`allowedRoles=PATIENT, ADMIN`).
- **Connected REST APIs:** GET `/api/v1/triage/search/semantic`, GET `/api/v1/doctors`, GET `/api/v1/doctors/{id}`, GET `/api/v1/doctors/{id}/slots`, GET `/api/v1/doctors/{doctorId}/reviews`, POST `/api/v1/appointments`, POST `/api/v1/payments/checkout`

###### 3.2.2.5 PaymentSuccessPage (SCR-11)

- **Function Description:** Verifies Stripe / Mock checkout transaction completion and refreshes user scan quota or ticket status.
- **Function Trigger:** Accessed via route `/payment/success` protected by `ProtectedRoute` (`allowedRoles=PATIENT, ADMIN`).
- **Connected REST APIs:** POST `/api/v1/payments/verify`, GET `/api/v1/payments/transactions/{code}`, GET `/api/v1/payments/history`

##### 3.2.3 Doctor Clinical Workstation Screens (SCR-12 to SCR-14)

###### 3.2.3.1 DoctorDashboard (SCR-12)

- **Function Description:** Live clinical KPIs, daily patient check-in queue, Call-Next STT advance, Split-Screen SBAR/OCR preview & ICD-10/Rx EMR modal.
- **Function Trigger:** Accessed via route `/doctor` protected by `ProtectedRoute` (`allowedRoles=DOCTOR`).
- **Connected REST APIs:** GET `/api/v1/doctors/me/stats`, GET `/api/v1/doctors/me/patients`, POST `/api/v1/doctors/me/call-next`, PATCH `/api/v1/appointments/{id}/check-in`, GET `/api/v1/triage/patient/{patientId}`, GET `/api/v1/documents/{id}/file`, GET `/api/v1/clinical/ontology/icd10`, GET `/api/v1/clinical/ontology/lab-indicators`, POST `/api/v1/appointments/{id}/complete-clinical`, POST `/api/v1/appointments/follow-up`

###### 3.2.3.2 DoctorPatientRecordsPage (SCR-13)

- **Function Description:** Guarded longitudinal patient medical records, triage timeline & attached lab files (`PatientAccessGuard`).
- **Function Trigger:** Accessed via route `/doctor/patients` protected by `ProtectedRoute` (`allowedRoles=DOCTOR`).
- **Connected REST APIs:** GET `/api/v1/appointments/patient/{patientId}`, GET `/api/v1/patient/profile/by-user/{userId}`, GET `/api/v1/documents/patient/{patientId}`, GET `/api/v1/triage/patient/{patientId}`

###### 3.2.3.3 DoctorProfilePage (SCR-14)

- **Function Description:** Updates doctor bio, CCHN, consultation fee (auto re-embeds 1536-d vector), weekly schedules & patient reviews.
- **Function Trigger:** Accessed via route `/doctor/profile` protected by `ProtectedRoute` (`allowedRoles=DOCTOR`).
- **Connected REST APIs:** PUT `/api/v1/doctors/me/profile`, GET/PUT `/api/v1/doctors/me/schedules`, GET `/api/v1/doctors/{doctorId}/reviews`, GET `/api/v1/specialties`

##### 3.2.4 Admin Enterprise Console Screens (SCR-15 to SCR-22)

###### 3.2.4.1 AdminDashboard (SCR-15)

- **Function Description:** Executive KPI telemetry charts, FinOps AI Token Analytics (`ai_token_usage`), and Online/Offline AI Engine runtime toggle.
- **Function Trigger:** Accessed via route `/admin` protected by `ProtectedRoute` (`allowedRoles=ADMIN`).
- **Connected REST APIs:** GET `/api/v1/admin/stats`, GET `/api/v1/admin/ai-usage`, GET `/api/v1/system/ai-mode`, POST `/api/v1/system/ai-mode/toggle`, POST `/api/v1/system/ai-mode/sync-vectors`, GET `/ready`

###### 3.2.4.2 AppointmentSupervisionPage (SCR-16)

- **Function Description:** Platform-wide encounter monitor with admin check-in and force-cancel + automated refund override.
- **Function Trigger:** Accessed via route `/admin/appointments` protected by `ProtectedRoute` (`allowedRoles=ADMIN`).
- **Connected REST APIs:** GET `/api/v1/admin/appointments`, PATCH `/api/v1/admin/appointments/{id}/check-in`, PATCH `/api/v1/admin/appointments/{id}/cancel`

###### 3.2.4.3 TriageSupervisionPage (SCR-17)

- **Function Description:** Inspects AI triage sessions, red-flag emergency escalations, urgency breakdown & clinical safety logs.
- **Function Trigger:** Accessed via route `/admin/triage` protected by `ProtectedRoute` (`allowedRoles=ADMIN`).
- **Connected REST APIs:** GET `/api/v1/admin/triage-sessions`

###### 3.2.4.4 DoctorManagementPage (SCR-18)

- **Function Description:** Paginated doctor management, profile creation/updates, active status toggles & single/batch vector sync.
- **Function Trigger:** Accessed via route `/admin/doctors` protected by `ProtectedRoute` (`allowedRoles=ADMIN`).
- **Connected REST APIs:** GET `/api/v1/admin/doctors`, GET `/api/v1/admin/doctors/paged`, POST `/api/v1/admin/doctors`, PUT `/api/v1/admin/doctors/{id}`, PATCH `/api/v1/admin/doctors/{id}/toggle-status`, POST `/api/v1/admin/doctors/{id}/sync-vector`, POST `/api/v1/admin/doctors/sync-vectors`

###### 3.2.4.5 DoctorVettingPage (SCR-19)

- **Function Description:** Dedicated CCHN credential review workflow (`GET /pending` & `POST /vet` approve/reject with audit trail).
- **Function Trigger:** Accessed via route `/admin/doctors (Vetting)` protected by `ProtectedRoute` (`allowedRoles=ADMIN`).
- **Connected REST APIs:** GET `/api/v1/admin/doctors/pending`, POST `/api/v1/admin/doctors/{id}/vet`

###### 3.2.4.6 UserManagementPage (SCR-20)

- **Function Description:** Manages all registered user accounts, RBAC role assignments, active/suspended account locking & verification flags.
- **Function Trigger:** Accessed via route `/admin/users` protected by `ProtectedRoute` (`allowedRoles=ADMIN`).
- **Connected REST APIs:** GET `/api/v1/admin/users`, PATCH `/api/v1/admin/users/{id}/status`

###### 3.2.4.7 SpecialtyManagementPage (SCR-21)

- **Function Description:** Administers clinical specialty taxonomy and triggers Two-Layer Cache eviction on updates.
- **Function Trigger:** Accessed via route `/admin/specialties` protected by `ProtectedRoute` (`allowedRoles=ADMIN`).
- **Connected REST APIs:** GET `/api/v1/specialties`, POST `/api/v1/admin/specialties`

###### 3.2.4.8 AuditLogPage (SCR-22)

- **Function Description:** Searchable immutable security audit ledger highlighting logins, vetting approvals, signed URL downloads & BOLA `VIEW_PATIENT_RECORD` events.
- **Function Trigger:** Accessed via route `/admin/audit-logs` protected by `ProtectedRoute` (`allowedRoles=ADMIN`).
- **Connected REST APIs:** GET `/api/v1/admin/audit-logs`

### 4. Non-Functional Requirements

#### 4.1 External Interfaces

##### 4.1.1 User Interfaces

All views follow responsive Tailwind CSS breakpoints (desktop split-screen clinical desk, tablet/mobile drawer sidebars), high-contrast clinical palettes (`#1E2761`, `#0F766E`), skeleton loaders, optimistic UI feedback, and mandatory fixed **Medical Disclaimer Banners** across patient AI screens.

##### 4.1.2 Hardware Interfaces

Deployable via Docker Compose containers targeting standard Linux x86_64/ARM64 hosts with minimum 2 vCPU / 4 GB RAM (`8 GB+` recommended for local PostgreSQL + pgvector + Redis + JVM runtime) and standard web browsers on desktop or mobile clients.

##### 4.1.3 Software Interfaces

Integrates with PostgreSQL 16 + `pgvector 0.7`, Redis 7 (`allkeys-lru`), Google OAuth2/OIDC, Gemini 1.5 Flash/Pro & OpenAI `text-embedding-3-small`, OpenRouter fallback endpoints, Supabase Private S3 REST storage, Stripe Checkout & Webhooks (`Stripe-Signature`), and Mailpit / production STARTTLS SMTP.

#### 4.2 Quality Attributes

##### 4.2.1 Usability

Zero-flicker Zustand auth hydration avoids login screen flashes; ICD-10 and LOINC autocompletes return sub-30ms dropdown results; and layperson lab translations pair color-coded abnormal reference ranges with plain Vietnamese explanations.

##### 4.2.2 Reliability

Hedged multi-LLM requests and automatic fallback to FNV-1a 1536-d Local Hashing guarantee 100% doctor search & triage uptime even if external AI keys expire or rate-limit. Mail events execute strictly `AFTER_COMMIT` on Virtual Threads so transient SMTP faults never roll back clinical writes.

##### 4.2.3 Performance

Validated under k6 500 Virtual Users achieving **6,447 req/s**, **0.00% HTTP error rate**, **95.03% Cache Hit Rate** (`1.80ms` L1 Caffeine average vs `7.50ms` L2 Redis), and sub-50ms `pgvector` HNSW cosine retrieval (`m=24, ef_construction=128`).

##### 4.2.4 Security

Enforces Dual-Transport JWT (`HttpOnly` Cookie + Bearer Header), BCrypt hashing, 5-attempt / 15-minute brute-force lockout, SHA-256 hashed verification/reset tokens, `EmailVerificationGuard`, `PatientAccessGuard` BOLA/IDOR checks, 15-minute HMAC private S3 signed URLs, and Decree 13/2023/ND-CP PII redaction.

##### 4.2.5 Maintainability

Layered Clean Modular Monolith separating 17 Controllers, 33 Services, 17 Repositories, isolated `ai/`/`payment/`/`mail/` adapters, explicit Java getters/setters (JDK 21/25 friendly without fragile Lombok processors), and 26 idempotent Flyway migrations.

### 5. Requirement Appendix

#### 5.1 Business Rules

| Rule ID | Rule Title | Enforceable System Rule Definition |
| :--- | :--- | :--- |
| **BR-01** | Dual-Transport Identity Security | JWTs are issued cleanly via HttpOnly Cookies + response body, with accounts locked for 15 minutes after 5 consecutive failed logins. |
| **BR-02** | Email Verification Gate | Newly registered PATIENT accounts (`email_verified=false`) cannot book appointments or initiate checkouts until verified within 24h. |
| **BR-03** | Emergency 115 Intercept Priority | `RedFlagService` screens patient prompts prior to calling any external LLM; detected emergencies force `EMERGENCY` urgency and 115 instructions. |
| **BR-04** | Vietnamese NegEx & OOD Filtering | `ClinicalQueryDefenseEngine` isolates negated symptom clauses and suppresses doctor matching for non-medical/off-topic prompts. |
| **BR-05** | CCHN Public Directory Gate | Only doctors with `is_verified = true` approved via Admin vetting appear in public listings and `pgvector` HNSW search results. |
| **BR-06** | Non-Destructive Slot Collision Guard | Duplicate bookings on an active slot are blocked atomically by DB constraints (V7) and optimistic locking, raising `SLOT_CONFLICT`. |
| **BR-07** | Clinic Operating Hours Guard | Booking & rescheduling strictly enforce `08:00-17:00` local clinic hours Monday–Saturday, rejecting Sunday or < 2-hour past-window changes. |
| **BR-08** | Sequential Admission Queue (STT) | Each booked appointment receives a deterministic positive daily queue ticket (`STT xx`) avoiding signed 32-bit hash overflow (`0x7FFFFFFF`). |
| **BR-09** | Call-Next Queue Prioritization | `DoctorController.callNextPatient` always advances `CHECKED_IN` patients before waiting `SCHEDULED` patients. |
| **BR-10** | Automated Tiered Refund Policy | Cancelling >= 24h prior or by Doctor/Admin refunds 100%; cancelling 2h–24h prior refunds 80%; < 2h prior yields 0% refund. |
| **BR-11** | Checked-In Cancellation Protection | Patients cannot cancel an appointment once clinic staff has marked it `CHECKED_IN`, `IN_PROGRESS`, or `COMPLETED`. |
| **BR-12** | Care-Relationship BOLA Defense | `PatientAccessGuard` blocks any doctor without an active/historical appointment link to that patient (`403 FORBIDDEN_CARE_RELATIONSHIP`) and audits every valid read. |
| **BR-13** | Private Storage & 15-Min Signed URLs | Uploaded PDF/PNG/JPEG lab files (`<= 10MB`) store only private keys (`storage_path`, V20) and require freshly signed 15-minute URLs. |
| **BR-14** | SHA-256 Document Deduplication & Quota | Identical file checksums reuse existing cached OCR analyses without wasting external Vision AI tokens; FREE users enforce `scan_quota > 0`. |
| **BR-15** | Clinical Diagnosis Normalization | EMR encounter completion strictly validates status (`CHECKED_IN`/`IN_PROGRESS`) and persists standardized `icd_code` + `icd_version` (V23). |
| **BR-16** | Single Verified Review Per Visit | Only the owning patient of a `COMPLETED` appointment may submit exactly one 1-to-5 star review updating WHRF ratings. |
| **BR-17** | Revenue Accounting Accuracy | Doctor and platform financial totals count strictly `status = COMPLETED AND payment_status = PAID` encounters. |
| **BR-18** | Email Privacy & Post-Commit Delivery | Transactional emails strip clinical chief complaints/notes (`AppointmentMailInfo`) and dispatch asynchronously only after DB commit. |

#### 5.2 Acronyms and Abbreviations

Refer to the master **Definition and Acronyms** registry at the front of this report (`AI`, `BHYT`, `BOLA/IDOR`, `CCCD`, `CCHN`, `EMR`, `FINOPS`, `HIPAA`, `HNSW`, `ICD-10`, `JWT`, `LOINC`, `NegEx`, `O2O`, `OCR`, `PHI/PII`, `RBAC`, `SBAR`, `WHRF-SOTA`).

#### 5.3 Common Requirements

| Req ID | Standard Constraint | Implementation Detail |
| :--- | :--- | :--- |
| **CR-01** | Standardized `ApiResponse<T>` Envelope | All controllers wrap payloads inside `{ success, data, error: { code, message }, timestamp }` intercepted uniformly by `GlobalExceptionHandler`. |
| **CR-02** | Dual-Transport Session Security | JWT Bearer tokens and `HttpOnly` SameSite cookies support browser SPA hydration and stateless mobile/API clients seamlessly. |
| **CR-03** | Jakarta Bean Validation | All incoming DTOs enforce `@Valid`, `@NotBlank`, `@Email`, `@Size(max=20000)` before reaching service logic. |
| **CR-04** | Idempotent Database Migrations | All 23 Flyway scripts (`V1`–`V23`) are guarded with `IF NOT EXISTS` / `DO USD USD ` blocks for zero-downtime repeatability. |
| **CR-05** | Project Loom Virtual Threads | Async mail dispatch and parallel vector sync leverage Java 21 Virtual Threads without thread-pool starvation. |
| **CR-06** | Privacy-Safe Telemetry | FinOps token logs run in `REQUIRES_NEW` sub-transactions without storing raw patient PII. |

#### 5.4 Application Messages List

| Code | Severity (HTTP) | Module | Standardized Message |
| :--- | :--- | :--- | :--- |
| `MSG-AUTH-001` | Error (401) | Login | Invalid email or password. |
| `MSG-AUTH-002` | Error (423) | Account Lockout | Account temporarily locked for 15 minutes after 5 failed attempts. |
| `MSG-AUTH-003` | Error (403) | Email Gate | Please verify your email address before booking an appointment or making payments. |
| `MSG-AUTH-004` | Success (200) | Password Reset | If an account exists for that email, a password reset link has been sent. |
| `MSG-TRG-001` | Alert (200) | Red-Flag 115 | EMERGENCY DETECTED: Seek immediate hospital emergency care or call 115. |
| `MSG-DOC-001` | Error (400) | File Validator | Invalid file format or exceeds 10 MB limit (PDF, PNG, JPEG only). |
| `MSG-DOC-002` | Error (402) | Scan Quota | Document scan quota exhausted. Upgrade to MediPass VIP or purchase a scan pack. |
| `MSG-BOK-001` | Error (409) | Slot Booking | Selected consultation slot is already booked (SLOT_CONFLICT). |
| `MSG-BOK-002` | Error (400) | Clinic Hours | Appointments must fall within clinic hours 08:00-17:00 (Monday-Saturday). |
| `MSG-BOK-003` | Error (400) | Reschedule Window | Appointments can only be rescheduled at least 2 hours prior to start time. |
| `MSG-SEC-001` | Error (403) | PatientAccessGuard | FORBIDDEN_CARE_RELATIONSHIP: Attending physician has no active care relationship with this patient. |
| `MSG-PAY-001` | Error (400) | Stripe Webhook | Invalid Stripe-Signature HMAC webhook verification header. |
| `MSG-ADM-001` | Success (200) | AI Mode Toggle | Switched AI Vector Engine between Online Neural Mode and Offline Feature Hashing Mode. |

## IV. Software Design Description

### 1. System Design

#### 1.1 System Architecture

MediAssist-AI implements a **Tiered Modular Monolith** architecture on Java 21 LTS (Virtual Threads Project Loom) and Spring Boot 3.4.3 behind an Nginx TLS 1.3 gateway, paired with a lazy-loaded React 18 TypeScript SPA, Two-Layer Cache (Caffeine L1 + Redis L2 with XFetch), and PostgreSQL 16 + `pgvector`.

> **[Embedded Visual Diagram in Live Google Doc: Figure 4.1.1: MediAssist-AI Enterprise System Architecture]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 4.1.1: MediAssist-AI Enterprise System Architecture*

Table 1.1 summarizes every physical architectural tier and runtime collaboration boundary.

| No | Architecture Tier / Component | Implemented Modules & Responsibilities |
| :---: | :--- | :--- |
| 1 | **Client Presentation Tier** | React `18.3.1` + TypeScript `5.8.2` + Vite `6.2.0` SPA (`24` pages across `PatientLayout`, `DoctorLayout`, `AdminLayout`, `TelehealthRoomModal`, `StripeCheckoutPage`, `useAuthStore` Zustand state, Axios Bearer/Cookie client). |
| 2 | **Edge Security Gateway** | Nginx TLS `1.3` reverse proxy terminating HTTPS, enforcing security headers, routing `/api/*`, `/ws*`, & `/oauth2/*` to Spring Boot and static assets to Vite dist. |
| 3 | **REST Ingress & Security Filter Tier** | `17` REST Controllers (`103` endpoints + `2` STOMP WebSocket mappings), `GlobalExceptionHandler`, `SecurityConfig`, `JwtAuthenticationFilter`, Google OAuth2/OIDC handlers, and `PatientAccessGuard` (BOLA). |
| 4 | **Domain Service Tier** | `31` cohesive Java services covering AI Triage, 5-Stage Defense, `ClinicalSafetyGuardrailService`, 12-Domain WHRF Semantic Search, Telehealth `ConsultationService`, Gemini Vision OCR, LOINC/ICD-10 Ontology, Appointments, Refunds, Billing, PII & Vetting. |
| 5 | **AI & External Adapter Tier** | `AiModelRouter` (`GeminiAiProvider` `gemini-3.8-flash`, `OpenRouterAiProvider`, `DeterministicFallbackAiProvider`), `PaymentGatewayRouter` (`StripePaymentGateway`, `MockPaymentGateway`), `SupabaseStorageService`, `MailNotificationListener`. |
| 6 | **Hybrid Cache & Persistence Tier** | `TwoLayerCacheService` (Caffeine L1 `< 1ms` + Redis L2 `1-3ms` XFetch) in front of PostgreSQL 16 (`18` 3NF tables, `V1-V26`, HNSW `m=24, ef=128`, GIN trigram). |

#### 1.2 Package Diagram

##### 1.2.1 Front-end

The React SPA separates routing, layouts, feature screens, clinical UI primitives, hooks, Axios API clients, and Zustand store slices cleanly inside `frontend/src/`.

> **[Embedded Visual Diagram in Live Google Doc: Figure 4.1.2.1: Front-end React 18 Layered Package Architecture]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 4.1.2.1: Front-end React 18 Layered Package Architecture*

Table 1.2.1 documents every verified frontend package directory and its complete file inventory.

| No | Package Path | Complete Inventory of Verified Modules | Responsibility |
| :---: | :--- | :--- | :--- |
| 1 | `src/` Root | `App.tsx`, `main.tsx`, `index.css`, `vite-env.d.ts` | Lazy code-splitting router, Suspense fallback, ErrorBoundary & ToastProvider root. |
| 2 | `src/layouts/` | `AdminLayout.tsx`, `DoctorLayout.tsx`, `PatientLayout.tsx` | Role-specific responsive sidebars, notification bell header & medical disclaimers. |
| 3 | `src/pages/` & `auth/` | `LandingPage.tsx`, `LoginPage.tsx`, `OAuth2CallbackPage.tsx`, `ForgotPasswordPage.tsx`, `ResetPasswordPage.tsx`, `VerifyEmailPage.tsx` | Public portal, EKG Three.js simulator, login/registration, SSO callback & password recovery. |
| 4 | `src/pages/patient/` | `PatientDashboard.tsx`, `SymptomTriagePage.tsx`, `DocumentSummarizerPage.tsx`, `DoctorSearchPage.tsx`, `PaymentSuccessPage.tsx` | All 5 patient workflow hubs: EMR passport, triage, OCR analysis, semantic booking & checkout return. |
| 5 | `src/pages/doctor/` | `DoctorDashboard.tsx`, `DoctorPatientRecordsPage.tsx`, `DoctorProfilePage.tsx` | Real-time clinical desk, split-screen pre-check, guarded EMR lookup & schedule config. |
| 6 | `src/pages/admin/` | `AdminDashboard.tsx`, `AppointmentSupervisionPage.tsx`, `TriageSupervisionPage.tsx`, `DoctorManagementPage.tsx`, `DoctorVettingPage.tsx`, `UserManagementPage.tsx`, `SpecialtyManagementPage.tsx`, `AuditLogPage.tsx` | All 8 enterprise observability, CCHN vetting, FinOps token chart, RBAC & audit consoles. |
| 7 | `src/components/` | `AuthCard`, `BookingModal`, `SlotPicker`, `VitalValue`, `DoctorReviewModal`, `DoctorReviewsListModal`, `DocumentAnalysisModal`, `EmailVerificationBanner`, `EmailNotVerifiedHint`, `GoogleLoginButton`, `MedicalDisclaimerBanner`, `NotificationBell`, `Pagination`, `PatientAccessDeniedNotice`, `ProtectedRoute`, `AdmissionTicketModal`, `ClinicalDefenseBar`, `EcgMonitor`, `MedicalWorldCanvas`, UI primitives (`Button`, `Modal`, `Toast`, `ConfirmDialog`, `Field`, `States`) | Reusable domain widgets, clinical vital badges, RBAC guard wrappers & GSAP/Three.js visuals. |
| 8 | `src/hooks/` & `store/` | `useDebounce`, `useDemoToolsHotkey`, `useEmailVerification`, `useScanPackages`, `useUrlToken`, `useAuthStore.ts` | Stateful hooks, hotkey demo toggles & zero-flicker Zustand persisted session hydration. |
| 9 | `src/services/` & `utils/` | `api.ts`, `documentFileService.ts`, `notificationService.ts`, `pricingService.ts`, `apiError.ts`, `clinicalStaging.ts`, `date.ts`, `display.ts`, `logger.ts`, `vitals.ts` | Centralized Axios interceptors, 15-min signed URL fetching, vital range formatters & mock plugin support. |

##### 1.2.2 Back-end

The Spring Boot 3.4.3 backend obeys strict Clean Architecture boundaries inside `com.mediassist.*`, exposing all **17 Controllers**, **103 Endpoints** (+ 2 STOMP WebSocket mappings), **33 Services**, **17 Repositories**, and **26 Entity/Enum classes** (`16` JPA Entities + `10` Domain Enums across `18` physical database tables).

> **[Embedded Visual Diagram in Live Google Doc: Figure 4.1.2.2: Back-end Clean Modular Monolith Package Architecture]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 4.1.2.2: Back-end Clean Modular Monolith Package Architecture*

Table 1.2.2 catalogs every single Java package and **100% of verified classes** in the repository.

| No | Java Package | Complete Physical Class & Interface Inventory | Architectural Role |
| :---: | :--- | :--- | :--- |
| 1 | `com.mediassist.controller` | **17 Controllers (103 Endpoints + 2 STOMP):** `AdminController` (18), `AppointmentController` (9), `AuthController` (11), `ClinicalOntologyController` (4), `ConsultationController` (8 REST + 2 STOMP), `DoctorController` (9), `DoctorReviewController` (4), `HealthController` (2), `MedicalDocumentController` (10), `MedicalPiiController` (1), `NotificationController` (4), `PatientProfileController` (3), `PaymentController` (8), `SpecialtyController` (1), `StorageController` (4), `SystemConfigController` (3), `TriageController` (4) | HTTP REST & STOMP ingress, `@Valid` payload enforcement, RBAC annotations & `ApiResponse<T>` envelopes. |
| 2 | `com.mediassist.service` | **33 Services:** `AdminVettingService`, `AiUsageAnalyticsService`, `AppointmentRefundService`, `AppointmentService`, `AuthService`, `ClinicalOntologyService`, `ClinicalQueryDefenseEngine`, `ClinicalRagService`, `ClinicalSafetyGuardrailService`, `ConsultationService`, `DoctorReviewService`, `DoctorSemanticSearchService`, `DoctorService`, `EmailVerificationGuard`, `EmbeddingService`, `MeddiesPdfGeneratorService`, `MedicalDocumentAnalysisService`, `MedicalDocumentFileAccessService`, `MedicalDocumentValidator`, `MedicalPiiService`, `NotificationService`, `PatientAccessGuard`, `PatientProfileService`, `PaymentService`, `PdfExtractionService`, `RedFlagService`, `SecurityRateLimiterService`, `StorageService`, `SupabaseStorageService`, `SupabaseStorageUrls`, `TriageRateLimiterService`, `TriageService`, `TwoLayerCacheService` | Complete domain business workflows, transactional boundaries, BOLA/IDOR guards, clinical NLP & safety guardrails, telehealth, caching & private storage. |
| 3 | `com.mediassist.repository` | **17 Spring Data Repositories:** `AiTokenUsageRepository`, `AppointmentRepository`, `AuditLogRepository`, `ConsultationMessageRepository`, `DoctorProfileRepository`, `DoctorReviewRepository`, `DoctorScheduleSlotRepository`, `DocumentAnalysisRepository`, `EmailVerificationTokenRepository`, `MedicalDocumentRepository`, `NotificationRepository`, `PasswordResetTokenRepository`, `PatientProfileRepository`, `PaymentTransactionRepository`, `SpecialtyRepository`, `TriageSessionRepository`, `UserRepository` | JPA persistence & native PostgreSQL queries targeting `pgvector` HNSW & `pg_trgm` GIN indexes. |
| 4 | `com.mediassist.model.entity` | **26 Entity & Enum Classes (+ `doctor_specialties` join):** `16` JPA Entities (`AiTokenUsage`, `Appointment`, `AuditLog`, `ConsultationMessage`, `DoctorProfile`, `DoctorReview`, `DoctorScheduleSlot`, `DocumentAnalysis`, `EmailVerificationToken`, `MedicalDocument`, `Notification`, `PasswordResetToken`, `PatientProfile`, `PaymentTransaction`, `Specialty`, `TriageSession`, `User` — 17 entities total) + `9` Enums (`AppointmentStatus`, `ConsultationMessageType`, `ConsultationType`, `OrderType`, `PaymentStatus`, `Role`, `TransactionStatus`, `TriageUrgencyLevel`, `UserStatus`) | 3NF persistence mapping across all 18 physical database tables. |
| 5 | `com.mediassist.ai` | `AiModelRouter`, `AiProvider`, `AiProviderOverloadedException`, `ClinicalAiResult`, `DeterministicFallbackAiProvider`, `GeminiAiProvider`, `OpenRouterAiProvider` | Hedged multi-LLM orchestration, provider failover & deterministic zero-cost offline fallback. |
| 6 | `com.mediassist.payment` | `PaymentGateway`, `PaymentGatewayRouter`, `StripePaymentGateway`, `MockPaymentGateway`, `PaymentInitiationResult`, `PaymentVerificationResult` | Pluggable strategy router handling Stripe Checkout/Webhooks & VietQR/MoMo/Local Mock payments. |
| 7 | `com.mediassist.mail` & `event/` | `EmailService`, `MailFormat`, `MailNotificationListener`, domain events (`AppointmentBookedEvent`, `AppointmentCancelledEvent`, `PaymentCompletedEvent`, `EmailVerificationRequestedEvent`, `PasswordResetRequestedEvent`, `PasswordChangedEvent`) | `@Async('mailExecutor')` Loom virtual-thread transactional email delivery triggered strictly `AFTER_COMMIT`. |
| 8 | `com.mediassist.security`, `config/`, `common/` | `SecurityConfig`, `JwtAuthenticationFilter`, `JwtTokenProvider`, `CustomOAuth2UserService`, `CustomOidcUserService`, `OAuth2AuthenticationSuccessHandler`, `OAuth2AuthenticationFailureHandler`, `GlobalExceptionHandler`, `AppException`, `ApiResponse` | Stateless JWT, Google OAuth2/OIDC SSO, CORS, SecurityFilterChain & structured error translation. |

##### Complete REST API Endpoint Inventory (17 Controllers / 103 Physical Endpoints + 2 STOMP WebSocket Mappings)

The table below lists **all physical REST endpoints** discovered via static inspection of `backend/src/main/java/com/mediassist/controller/` (including `ConsultationController` for hybrid telehealth & `StorageController` for multipart uploads) paired with their effective `SecurityConfig` + `@PreAuthorize` enforcement.

| # | Controller | Verb | Endpoint Path | Java Method | Effective Security Guard | Use Case |
| :---: | :--- | :---: | :--- | :--- | :--- | :---: |
| 1 | `AdminController` | `GET` | `/api/v1/admin/ai-usage` | `getAiUsageStats` | `hasRole('ADMIN')` | **UC-ADM-02** |
| 2 | `AdminController` | `GET` | `/api/v1/admin/doctors` | `getAllDoctors` | `hasRole('ADMIN')` | **UC-ADM-06** |
| 3 | `AdminController` | `GET` | `/api/v1/admin/doctors/paged` | `getDoctorsPaged` | `hasRole('ADMIN')` | **UC-ADM-06** |
| 4 | `AdminController` | `POST` | `/api/v1/admin/doctors` | `createDoctor` | `hasRole('ADMIN')` | **UC-ADM-06** |
| 5 | `AdminController` | `PUT` | `/api/v1/admin/doctors/{id}` | `updateDoctor` | `hasRole('ADMIN')` | **UC-ADM-06** |
| 6 | `AdminController` | `PATCH` | `/api/v1/admin/doctors/{id}/toggle-status` | `toggleDoctorStatus` | `hasRole('ADMIN')` | **UC-ADM-06** |
| 7 | `AdminController` | `POST` | `/api/v1/admin/doctors/{id}/sync-vector` | `syncDoctorVector` | `hasRole('ADMIN')` | **UC-ADM-04** |
| 8 | `AdminController` | `POST` | `/api/v1/admin/doctors/sync-vectors` | `syncAllDoctorVectors` | `hasRole('ADMIN')` | **UC-ADM-04** |
| 9 | `AdminController` | `GET` | `/api/v1/admin/doctors/pending` | `getPendingDoctors` | `hasRole('ADMIN')` | **UC-ADM-05** |
| 10 | `AdminController` | `POST` | `/api/v1/admin/doctors/{id}/vet` | `vetDoctor` | `hasRole('ADMIN')` | **UC-ADM-05** |
| 11 | `AdminController` | `GET` | `/api/v1/admin/users` | `getAllUsers` | `hasRole('ADMIN')` | **UC-ADM-07** |
| 12 | `AdminController` | `PATCH` | `/api/v1/admin/users/{id}/status` | `updateUserStatus` | `hasRole('ADMIN')` | **UC-ADM-07** |
| 13 | `AdminController` | `POST` | `/api/v1/admin/specialties` | `createSpecialty` | `hasRole('ADMIN')` | **UC-ADM-08** |
| 14 | `AdminController` | `GET` | `/api/v1/admin/stats` | `getSystemStats` | `hasRole('ADMIN')` | **UC-ADM-01** |
| 15 | `AdminController` | `GET` | `/api/v1/admin/appointments` | `getAllAppointments` | `hasRole('ADMIN')` | **UC-ADM-09** |
| 16 | `AdminController` | `PATCH` | `/api/v1/admin/appointments/{id}/cancel` | `adminCancelAppointment` | `hasRole('ADMIN')` | **UC-ADM-09** |
| 17 | `AdminController` | `GET` | `/api/v1/admin/triage-sessions` | `getTriageSessions` | `hasRole('ADMIN')` | **UC-ADM-10** |
| 18 | `AdminController` | `GET` | `/api/v1/admin/audit-logs` | `getAuditLogs` | `hasRole('ADMIN')` | **UC-ADM-11** |
| 19 | `AppointmentController` | `POST` | `/api/v1/appointments` | `bookAppointment` | `hasAnyRole('PATIENT', 'ADMIN')` | **UC-PAT-09** |
| 20 | `AppointmentController` | `GET` | `/api/v1/appointments/my` | `getMyAppointments` | `isAuthenticated()` | **UC-PAT-12** |
| 21 | `AppointmentController` | `PATCH` | `/api/v1/appointments/{id}/status` | `updateStatus` | `isAuthenticated()` | **UC-PAT-15, UC-DOC-10** |
| 22 | `AppointmentController` | `PATCH` | `/api/v1/appointments/{id}/reschedule` | `rescheduleAppointment` | `isAuthenticated()` | **UC-PAT-14** |
| 23 | `AppointmentController` | `POST` | `/api/v1/appointments/{id}/complete-clinical` | `completeClinical` | `hasRole('DOCTOR')` | **UC-DOC-08** |
| 24 | `AppointmentController` | `GET` | `/api/v1/appointments/patient/{patientId}` | `getPatientHistory` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-DOC-05** |
| 25 | `AppointmentController` | `POST` | `/api/v1/appointments/follow-up` | `createFollowUp` | `hasRole('DOCTOR')` | **UC-DOC-09** |
| 26 | `AppointmentController` | `GET` | `/api/v1/appointments/{id}/ticket` | `getTicket` | `isAuthenticated()` | **UC-PAT-11, UC-DOC-13** |
| 27 | `AppointmentController` | `PATCH` | `/api/v1/appointments/{id}/check-in` | `checkIn` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-PAT-13** |
| 28 | `AuthController` | `POST` | `/api/v1/auth/login` | `login` | `permitAll() [Public]` | **UC-COMM-01** |
| 29 | `AuthController` | `POST` | `/api/v1/auth/register` | `register` | `permitAll() [Public]` | **UC-COMM-01, UC-COMM-06** |
| 30 | `AuthController` | `GET` | `/api/v1/auth/me` | `getCurrentUser` | `authenticated() [Bearer / HttpOnly Cookie]` | **UC-COMM-01** |
| 31 | `AuthController` | `POST` | `/api/v1/auth/logout` | `logout` | `authenticated() [Bearer / HttpOnly Cookie]` | **UC-COMM-02** |
| 32 | `AuthController` | `POST` | `/api/v1/auth/forgot-password` | `forgotPassword` | `permitAll() [Public]` | **UC-COMM-05** |
| 33 | `AuthController` | `GET` | `/api/v1/auth/reset-password/validate` | `validateResetToken` | `permitAll() [Public]` | **UC-COMM-05** |
| 34 | `AuthController` | `POST` | `/api/v1/auth/reset-password` | `resetPassword` | `permitAll() [Public]` | **UC-COMM-03, UC-COMM-05** |
| 35 | `AuthController` | `POST` | `/api/v1/auth/verify-email` | `verifyEmail` | `permitAll() [Public]` | **UC-COMM-06** |
| 36 | `AuthController` | `POST` | `/api/v1/auth/resend-verification` | `resendVerification` | `authenticated() [Bearer / HttpOnly Cookie]` | **UC-COMM-06** |
| 37 | `ClinicalOntologyController` | `GET` | `/api/v1/clinical/ontology/icd10` | `searchIcd10` | `permitAll() [Public Reference Ontology]` | **UC-DOC-06** |
| 38 | `ClinicalOntologyController` | `GET` | `/api/v1/clinical/ontology/icd10/{code}` | `getIcd10ByCode` | `permitAll() [Public Reference Ontology]` | **UC-DOC-06** |
| 39 | `ClinicalOntologyController` | `GET` | `/api/v1/clinical/ontology/lab-indicators` | `searchLabIndicators` | `permitAll() [Public Reference Ontology]` | **UC-DOC-07** |
| 40 | `ClinicalOntologyController` | `GET` | `/api/v1/clinical/ontology/lab-indicators/{loincCode}` | `getLabIndicatorByLoinc` | `permitAll() [Public Reference Ontology]` | **UC-DOC-07** |
| 41 | `DoctorController` | `GET` | `/api/v1/doctors` | `getDoctors` | `permitAll() [Public Verified Listing]` | **UC-PAT-03** |
| 42 | `DoctorController` | `GET` | `/api/v1/doctors/{id}` | `getDoctorById` | `permitAll() [Public Verified Listing]` | **UC-PAT-04** |
| 43 | `DoctorController` | `GET` | `/api/v1/doctors/{id}/slots` | `getDoctorSlots` | `permitAll() [Public Verified Listing]` | **UC-PAT-04** |
| 44 | `DoctorController` | `PUT` | `/api/v1/doctors/me/profile` | `updateMyProfile` | `hasRole('DOCTOR')` | **UC-DOC-12, UC-DOC-14** |
| 45 | `DoctorController` | `GET` | `/api/v1/doctors/me/stats` | `getMyStats` | `hasRole('DOCTOR')` | **UC-DOC-01** |
| 46 | `DoctorController` | `GET` | `/api/v1/doctors/me/schedules` | `getMySchedules` | `hasRole('DOCTOR')` | **UC-DOC-02** |
| 47 | `DoctorController` | `PUT` | `/api/v1/doctors/me/schedules` | `updateMySchedules` | `hasRole('DOCTOR')` | **UC-DOC-02** |
| 48 | `DoctorController` | `GET` | `/api/v1/doctors/me/patients` | `getMyPatients` | `hasRole('DOCTOR')` | **UC-DOC-03** |
| 49 | `DoctorController` | `POST` | `/api/v1/doctors/me/call-next` | `callNextPatient` | `hasRole('DOCTOR')` | **UC-DOC-03** |
| 50 | `DoctorReviewController` | `POST` | `/api/v1/appointments/{id}/review` | `submitReview` | `hasRole('PATIENT')` | **UC-PAT-16** |
| 51 | `DoctorReviewController` | `GET` | `/api/v1/appointments/{id}/review` | `getAppointmentReview` | `authenticated()` | **UC-PAT-16** |
| 52 | `DoctorReviewController` | `GET` | `/api/v1/doctors/{doctorId}/reviews` | `getDoctorReviews` | `permitAll() [Public Verified Listing]` | **UC-DOC-11** |
| 53 | `DoctorReviewController` | `GET` | `/api/v1/reviews/my` | `getMyReviews` | `hasRole('PATIENT')` | **UC-PAT-16** |
| 54 | `HealthController` | `GET` | `/` | `checkLiveness` | `permitAll() [Public]` | **UC-ADM-01** |
| 55 | `HealthController` | `GET` | `/ready` | `checkReadiness` | `permitAll() [Public]` | **UC-ADM-01** |
| 56 | `MedicalDocumentController` | `POST` | `/api/v1/documents/analyze` | `analyzeDocument` | `authenticated() [+ PatientAccessGuard]` | **UC-PAT-05** |
| 57 | `MedicalDocumentController` | `POST` | `/api/v1/documents/analyze-preview` | `analyzeDocumentPreview` | `permitAll() [IP Rate-Limited 3 req/10m]` | **UC-PAT-05** |
| 58 | `MedicalDocumentController` | `GET` | `/api/v1/documents/my` | `getMyDocuments` | `authenticated() [+ PatientAccessGuard]` | **UC-PAT-06** |
| 59 | `MedicalDocumentController` | `GET` | `/api/v1/documents/patient/{patientId}` | `getPatientDocuments` | `authenticated() [+ PatientAccessGuard]` | **UC-DOC-05** |
| 60 | `MedicalDocumentController` | `GET` | `/api/v1/documents/quota` | `getUserQuota` | `authenticated() [+ PatientAccessGuard]` | **UC-PAT-08** |
| 61 | `MedicalDocumentController` | `POST` | `/api/v1/documents/quota/purchase` | `purchaseQuota` | `authenticated() [+ PatientAccessGuard]` | **UC-PAT-08** |
| 62 | `MedicalDocumentController` | `GET` | `/api/v1/documents/sample-random-pdf` | `downloadSampleRandomPdf` | `permitAll() [IP Rate-Limited 3 req/10m]` | **UC-DOC-13** |
| 63 | `MedicalDocumentController` | `GET` | `/api/v1/documents/{id}/analysis` | `getDocumentAnalysis` | `authenticated() [+ PatientAccessGuard]` | **UC-PAT-06** |
| 64 | `MedicalDocumentController` | `GET` | `/api/v1/documents/{id}/signed-url` | `getSignedFileUrl` | `authenticated() [+ PatientAccessGuard]` | **UC-PAT-07** |
| 65 | `MedicalDocumentController` | `GET` | `/api/v1/documents/{id}/file` | `viewOrDownloadFile` | `authenticated() [+ PatientAccessGuard]` | **UC-PAT-07, UC-DOC-04** |
| 66 | `MedicalPiiController` | `POST` | `/api/v1/pii/deidentify` | `deidentifyText` | `permitAll() [Stateless PII Shield]` | **UC-PAT-18** |
| 67 | `NotificationController` | `GET` | `/api/v1/notifications/my` | `getMyNotifications` | `isAuthenticated()` | **UC-COMM-04, UC-PAT-09** |
| 68 | `NotificationController` | `GET` | `/api/v1/notifications/unread-count` | `getUnreadCount` | `isAuthenticated()` | **UC-COMM-04, UC-PAT-09** |
| 69 | `NotificationController` | `PATCH` | `/api/v1/notifications/{id}/read` | `markAsRead` | `isAuthenticated()` | **UC-COMM-04, UC-PAT-09** |
| 70 | `NotificationController` | `PATCH` | `/api/v1/notifications/read-all` | `markAllAsRead` | `isAuthenticated()` | **UC-COMM-04, UC-PAT-09** |
| 71 | `PatientProfileController` | `GET` | `/api/v1/patient/profile` | `getMyProfile` | `hasAnyRole('PATIENT','DOCTOR','ADMIN')` | **UC-COMM-04** |
| 72 | `PatientProfileController` | `PUT` | `/api/v1/patient/profile` | `updateMyProfile` | `hasAnyRole('PATIENT','DOCTOR','ADMIN')` | **UC-COMM-04** |
| 73 | `PatientProfileController` | `GET` | `/api/v1/patient/profile/by-user/{userId}` | `getProfileByUserId` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-DOC-05** |
| 74 | `PaymentController` | `POST` | `/api/v1/payments/checkout` | `createCheckout` | `authenticated() [+ EmailVerificationGuard]` | **UC-PAT-10** |
| 75 | `PaymentController` | `POST` | `/api/v1/payments/verify` | `verifyPayment` | `authenticated() [+ EmailVerificationGuard]` | **UC-PAT-10** |
| 76 | `PaymentController` | `POST` | `/api/v1/payments/webhook/stripe` | `handleStripeWebhook` | `permitAll() [HMAC Stripe-Signature Verified]` | **UC-PAT-10** |
| 77 | `PaymentController` | `GET` | `/api/v1/payments/history` | `getPaymentHistory` | `authenticated() [+ EmailVerificationGuard]` | **UC-PAT-10** |
| 78 | `PaymentController` | `GET` | `/api/v1/payments/packages` | `getPricingPackages` | `permitAll() [Public Pricing]` | **UC-PAT-08** |
| 79 | `PaymentController` | `GET` | `/api/v1/payments/transactions/{code}` | `getTransactionDetails` | `authenticated() [+ EmailVerificationGuard]` | **UC-PAT-10** |
| 80 | `SpecialtyController` | `GET` | `/api/v1/specialties` | `getSpecialties` | `permitAll() [Public Catalog]` | **UC-DOC-14, UC-ADM-08** |
| 81 | `SystemConfigController` | `GET` | `/api/v1/system/ai-mode` | `getAiModeStatus` | `permitAll() [Telemetry Read]` | **UC-ADM-03** |
| 82 | `SystemConfigController` | `POST` | `/api/v1/system/ai-mode/toggle` | `toggleAiMode` | `hasRole('ADMIN')` | **UC-ADM-03** |
| 83 | `SystemConfigController` | `POST` | `/api/v1/system/ai-mode/sync-vectors` | `syncDoctorVectors` | `hasRole('ADMIN')` | **UC-ADM-03, UC-ADM-04** |
| 84 | `TriageController` | `POST` | `/api/v1/triage/assess` | `assessSymptoms` | `authenticated()` | **UC-PAT-01, UC-PAT-02** |
| 85 | `TriageController` | `GET` | `/api/v1/triage/history` | `getHistory` | `authenticated()` | **UC-PAT-17** |
| 86 | `TriageController` | `GET` | `/api/v1/triage/search/semantic` | `searchDoctorsSemantic` | `authenticated()` | **UC-PAT-03** |
| 87 | `TriageController` | `GET` | `/api/v1/triage/patient/{patientId}` | `getPatientTriageHistory` | `hasAnyRole('DOCTOR', 'ADMIN')` | **UC-DOC-04, UC-DOC-05** |
| 88 | `AuthController` | `POST` | `/api/v1/auth/register/doctor` (JSON) | `registerDoctor` | `permitAll() [Public]` | **UC-ADM-05** |
| 89 | `AuthController` | `POST` | `/api/v1/auth/register/doctor` (Multipart) | `registerDoctorMultipart` | `permitAll() [Public]` | **UC-ADM-05 (V25)** |
| 90 | `ConsultationController` | `GET` | `/api/v1/consultations/{appointmentId}/room` | `getRoom` | `isAuthenticated()` | **Telehealth (V26)** |
| 91 | `ConsultationController` | `POST` | `/api/v1/consultations/{appointmentId}/join` | `joinRoom` | `isAuthenticated()` | **Telehealth (V26)** |
| 92 | `ConsultationController` | `POST` | `/api/v1/consultations/{appointmentId}/leave` | `leaveRoom` | `isAuthenticated()` | **Telehealth (V26)** |
| 93 | `ConsultationController` | `POST` | `/api/v1/consultations/{appointmentId}/start` | `startSession` | `hasAnyRole('DOCTOR', 'ADMIN')` | **Telehealth (V26)** |
| 94 | `ConsultationController` | `GET` | `/api/v1/consultations/{appointmentId}/messages` | `getMessages` | `isAuthenticated()` | **Telehealth Chat (V26)** |
| 95 | `ConsultationController` | `POST` | `/api/v1/consultations/{appointmentId}/messages` | `sendMessage` | `isAuthenticated()` | **Telehealth Chat (V26)** |
| 96 | `ConsultationController` | `POST` | `/api/v1/consultations/{appointmentId}/signal` | `sendSignal` | `isAuthenticated()` | **WebRTC Signaling** |
| 97 | `ConsultationController` | `GET` | `/api/v1/consultations/{appointmentId}/signals` | `getSignals` | `isAuthenticated()` | **WebRTC Signaling** |
| 98 | `PaymentController` | `GET` | `/api/v1/payments/config` | `getPaymentConfig` | `permitAll() [Public Config]` | **UC-PAT-10 (Stripe)** |
| 99 | `PaymentController` | `POST` | `/api/v1/payments/transactions/{code}/cancel` | `cancelTransaction` | `authenticated() [+ EmailVerificationGuard]` | **UC-PAT-10 (Stripe)** |
| 100 | `StorageController` | `POST` | `/api/v1/storage/upload` | `uploadFile` | `isAuthenticated()` | **Supabase Storage** |
| 101 | `StorageController` | `POST` | `/api/v1/storage/avatar` | `uploadAvatar` | `isAuthenticated()` | **Supabase Storage** |
| 102 | `StorageController` | `POST` | `/api/v1/storage/doctor/license` | `uploadDoctorLicense` | `hasRole('DOCTOR')` | **V25 CCHN Storage** |
| 103 | `StorageController` | `GET` | `/api/v1/storage/files/{folder}/{owner}/{filename}` | `serveLocalFile` | `permitAll() [Local Fallback]` | **Supabase Fallback** |
| S1 | `ConsultationController` | `STOMP` | `/app/consultation/{appointmentId}/chat` | `handleStompChat` | `WebSocketConfig JWT` | **Telehealth STOMP** |
| S2 | `ConsultationController` | `STOMP` | `/app/consultation/{appointmentId}/signal` | `handleStompSignal` | `WebSocketConfig JWT` | **WebRTC STOMP** |

### 2. Database Design

PostgreSQL 16 LTS (`pgvector 0.7+` + `pg_trgm`) enforces strict Third Normal Form across **18 physical tables** (including `consultation_messages`), maintained by **26 idempotent Flyway migrations (`V1` through `V26`)**. Figures 4.2.1a, 4.2.1b, and 4.2.1c reproduce the verified physical ERDs across all schema domains alongside complete column tables.

> **[Embedded Visual Diagram in Live Google Doc: Figure 4.2.1a: PostgreSQL 16 Physical Schema Part 1 — Identity, Profiles, Specialties, Schedules & Verification (V1 - V26)]** — Inspect live vector in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) or pan/zoom 1500% in [Interactive ERD Viewer](../docs/diagrams/interactive_viewer.html?diagram=erd_full).

*Figure 4.2.1a: PostgreSQL 16 Physical Schema Part 1 — Identity, Profiles, Specialties, Schedules & Verification (V1 - V26)*

> **[Embedded Visual Diagram in Live Google Doc: Figure 4.2.1b: PostgreSQL 16 Physical Schema Part 2 — Clinical Appointments, Reviews, AI Triage & OCR (V1 - V26)]** — Inspect live vector in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) or pan/zoom 1500% in [Interactive ERD Viewer](../docs/diagrams/interactive_viewer.html?diagram=erd_full).

*Figure 4.2.1b: PostgreSQL 16 Physical Schema Part 2 — Clinical Appointments, Reviews, AI Triage & OCR (V1 - V26)*

> **[Embedded Visual Diagram in Live Google Doc: Figure 4.2.1c: PostgreSQL 16 Physical Schema Part 3 — Payments, FinOps AI Usage, Notifications & Audit (V1 - V26)]** — Inspect live vector in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) or pan/zoom 1500% in [Interactive ERD Viewer](../docs/diagrams/interactive_viewer.html?diagram=erd_full).

*Figure 4.2.1c: PostgreSQL 16 Physical Schema Part 3 — Payments, FinOps AI Usage, Notifications & Audit (V1 - V26)*

#### Complete 26 Flyway Database Migrations (V1 - V26)

| Version | Migration SQL File | Key Schema & Performance Changes |
| :---: | :--- | :--- |
| **V1** | `V1__initial_schema.sql` | Bootstraps extensions (`uuid-ossp`, `vector`, `pg_trgm`) and 12 core tables (`users`, `specialties`, `doctor_profiles` + initial HNSW, `doctor_specialties`, `doctor_schedule_slots`, `patient_profiles`, `appointments`, `triage_sessions`, `medical_documents`, `document_analyses`, `audit_logs`, `ai_token_usage`). |
| **V2** | `V2__seed_rich_hospital_data.sql` | Seeds clinical specialties, 10 verified physicians with hospital credentials, patient accounts, schedules & initial encounters. |
| **V3** | `V3__account_lockout_and_security_hardening.sql` | Adds brute-force columns `failed_login_attempts`, `locked_until` + `idx_users_locked_until` on `users`. |
| **V4** | `V4__cloud_storage_and_quota_management.sql` | Adds `scan_quota`, `subscription_tier`, `vip_valid_until` on `users`; `storage_url`, `file_hash`, `is_valid_medical` + hash index on `medical_documents`. |
| **V5** | `V5__add_document_analysis_metadata.sql` | Adds `metadata_json TEXT` on `document_analyses` for OCR confidence, model metrics & multi-patient segregation metadata. |
| **V6** | `V6__fix_user_status_and_audit_logs.sql` | Aligns `users_status_check`, adds `users.version`, adds `user_id`/`user_agent`/`metadata` on `audit_logs`, indexes `appointments(doctor_id, scheduled_start)`. |
| **V7** | `V7__slot_collision_guard_and_dedup_constraints.sql` | Adds unique booking collision guard constraints preventing double-booking race conditions. |
| **V8** | `V8__allow_null_password_hash_for_oauth.sql` | Makes `users.password_hash` nullable and adds `google_id VARCHAR(255)` for Google OAuth2/OIDC sign-on. |
| **V9** | `V9__verify_all_specialties_and_seed_pending_doctors.sql` | Verifies clinical specialty taxonomy completeness and seeds pending doctors for CCHN vetting. |
| **V10** | `V10__optimize_doctor_hnsw_index.sql` | Creates partial HNSW index `idx_doctor_bio_hnsw_verified` scoped exclusively to `is_verified = TRUE`. |
| **V11** | `V11__add_composite_performance_indexes.sql` | Adds composite B-Tree indexes across `appointments`, `medical_documents`, `triage_sessions`, and `doctor_specialties`. |
| **V12** | `V12__supervision_and_realtime_performance_indexes.sql` | Adds Admin dashboard & Doctor workstation descending/partial emergency supervision indexes. |
| **V13** | `V13__create_payment_transactions.sql` | Creates `payment_transactions` financial ledger (`Stripe` / `Mock`) with `version`, `gateway_reference` & 5 indexes. |
| **V14** | `V14__add_medical_document_to_appointments.sql` | Adds nullable FK `medical_document_id` on `appointments` linking lab OCR scans directly to visits. |
| **V15** | `V15__add_triage_session_and_refund_to_appointments.sql` | Adds nullable FK `triage_session_id` on `appointments` linking AI SBAR handovers directly to bookings. |
| **V16** | `V16__create_password_reset_and_notifications.sql` | Creates `password_reset_tokens` and `notifications` tables with unread index `idx_notifications_user_read`. |
| **V17** | `V17__create_doctor_reviews_and_rating_system.sql` | Adds `review_count` on `doctor_profiles` and creates 1-to-1 `doctor_reviews` table with initial completed visit reviews. |
| **V18** | `V18__align_ai_token_usage_schema.sql` | Adds `service_type`, `request_status`, `cost_usd`, and FK `appointment_id` + FinOps indexes on `ai_token_usage`. |
| **V19** | `V19__optimize_clinical_pgvector_hnsw_and_hybrid_gin.sql` | Rebuilds HNSW vector index (`m=24, ef_construction=128`) and adds `pg_trgm` GIN FTS indexes on doctors, specialties & users. |
| **V20** | `V20__private_document_storage_path.sql` | Renames `storage_url` -> `storage_path`, strips public Supabase prefixes to enforce 15-min signed URLs. |
| **V21** | `V21__password_reset_token_hash.sql` | Replaces plaintext `token` with 64-char SHA-256 hex `token_hash` UNIQUE index on `password_reset_tokens`. |
| **V22** | `V22__email_verification.sql` | Standardizes `users.email_verified` + `email_verified_at` and creates `email_verification_tokens` (`token_hash`). |
| **V23** | `V23__refactor_icd_code_and_version.sql` | Standardizes diagnostic column `icd10_code` -> `icd_code VARCHAR(20)`, adds `icd_version VARCHAR(10) DEFAULT 'ICD-10'` + partial B-Tree indexes. |
| **V24** | `V24__fix_users_version_not_null.sql` | Backfills NULL optimistic-lock `users.version` to `0` and sets `DEFAULT 0 NOT NULL` preventing Hibernate NPE during admin status updates. |
| **V25** | `V25__enhance_doctor_vetting_and_credentials.sql` | Adds `verification_status` (default `UNSUBMITTED`), `rejection_reason`, `rejection_at`, `license_issued_date`, `scope_of_practice`, and `license_document_storage_path` to `doctor_profiles`, backfills `APPROVED`/`PENDING_VERIFICATION`/`UNSUBMITTED`, and creates `idx_doctor_verification_status`. |
| **V26** | `V26__telehealth_online_and_chat.sql` | Extends `appointments` with `consultation_type` (`IN_PERSON` \| `ONLINE`), `meeting_room_code`, `meeting_url`, `checked_in_at`; updates `appointments_status_check` to include `CHECKED_IN`; adds `idx_appointments_consultation_type`, `idx_appointments_meeting_room_code`; creates `consultation_messages` table (`TEXT` \| `IMAGE` \| `PRESCRIPTION_NOTE`) with `idx_consultation_messages_appt_created`. |

#### 2.1. users Table

Core identity, RBAC roles, Dual-Transport auth state, Google SSO linkage, brute-force lockout counters, document analysis quota, MediPass VIP subscription, and mandatory email verification status. (Entity: `User.java`; Flyway: `V1, V3, V4, V6, V8, V22`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Globally unique user identifier (UUIDv4) |
| 2 | `email` | `VARCHAR(255)` | Yes | UK | UNIQUE NOT NULL | Login email address (RFC 5322) |
| 3 | `password_hash` | `VARCHAR(255)` | No | - | Nullable (V8) | BCrypt hashed password; NULL permitted for Google OAuth2-only users |
| 4 | `full_name` | `VARCHAR(150)` | Yes | - | NOT NULL | User display name shown on EMR, tickets, and prescriptions |
| 5 | `phone` | `VARCHAR(20)` | No | UK | UNIQUE | Contact telephone number |
| 6 | `avatar_url` | `TEXT` | No | - | - | Profile image URL (Cloud or Google Avatar) |
| 7 | `role` | `VARCHAR(30)` | Yes | IDX | CHECK ('ADMIN','DOCTOR','PATIENT') | RBAC role binding |
| 8 | `status` | `VARCHAR(30)` | Yes | IDX | DEFAULT 'ACTIVE' | Account status: ACTIVE, PENDING_VERIFICATION, SUSPENDED |
| 9 | `is_active` | `BOOLEAN` | Yes | - | DEFAULT TRUE | Soft-enable administrative flag |
| 10 | `email_verified` | `BOOLEAN` | Yes | - | DEFAULT FALSE (V22) | Renamed from is_email_verified; enforces booking/payment gate for PATIENT |
| 11 | `email_verified_at` | `TIMESTAMPTZ` | No | - | (V22) | UTC timestamp when email ownership was verified |
| 12 | `google_id` | `VARCHAR(255)` | No | - | (V8) | Google OIDC subject identifier ('sub') |
| 13 | `failed_login_attempts` | `INT` | Yes | - | DEFAULT 0 (V3) | Consecutive failed login attempts for brute-force mitigation |
| 14 | `locked_until` | `TIMESTAMPTZ` | No | IDX | (V3) | Temporary lockout expiration timestamp after 5 failed attempts |
| 15 | `last_login_at` | `TIMESTAMPTZ` | No | - | - | Timestamp of most recent successful authentication |
| 16 | `scan_quota` | `INT` | Yes | - | DEFAULT 1 (V4) | Remaining document OCR analysis credits for non-VIP users |
| 17 | `subscription_tier` | `VARCHAR(30)` | Yes | - | DEFAULT 'FREE' (V4) | Plan tier: FREE or MEDIPASS_VIP |
| 18 | `vip_valid_until` | `TIMESTAMPTZ` | No | - | (V4) | Expiration timestamp for active MediPass VIP membership |
| 19 | `version` | `BIGINT` | Yes | - | DEFAULT 0 (V6) | JPA @Version optimistic locking counter |
| 20 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Record creation timestamp |
| 21 | `updated_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Last update timestamp |

#### 2.2. specialties Table

Clinical specialty taxonomy with URL-safe slug and GIN FTS trigram indexing for hybrid lexical + semantic matching. (Entity: `Specialty.java`; Flyway: `V1, V9, V19`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Unique specialty identifier |
| 2 | `name` | `VARCHAR(150)` | Yes | - | NOT NULL | Official Vietnamese clinical specialty name |
| 3 | `slug` | `VARCHAR(100)` | Yes | UK, IDX | UNIQUE NOT NULL | Canonical slug identifier (e.g., noi-tim-mach) |
| 4 | `description` | `TEXT` | No | - | - | Clinical scope description (indexed by GIN full-text search V19) |
| 5 | `icon_url` | `TEXT` | No | - | - | Specialty badge icon URI |
| 6 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Record creation timestamp |
| 7 | `updated_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Last update timestamp |

#### 2.3. doctor_profiles Table

Verified medical practitioner profiles storing CCHN license credentials, clinical bio, 1536-dimensional pgvector HNSW embeddings, consultation fees, and aggregated review scores. (Entity: `DoctorProfile.java`; Flyway: `V1, V2, V9, V10, V17, V19`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Doctor profile primary key |
| 2 | `user_id` | `UUID` | Yes | FK, UK | REFERENCES users(id) ON DELETE CASCADE | 1-to-1 link to identity record |
| 3 | `bio` | `TEXT` | No | - | - | Detailed clinical biography used to compute vector embedding & FTS |
| 4 | `license_number` | `VARCHAR(255)` | No | UK, IDX | UNIQUE | Medical Practice Certificate (CCHN) number |
| 5 | `license_document_url` | `VARCHAR(255)` | No | - | - | Uploaded credential artifact reference |
| 6 | `consultation_fee` | `NUMERIC(10,2)` | No | - | DEFAULT 0.00 | Standard in-clinic consultation fee in VND |
| 7 | `years_of_experience` | `INT` | No | - | DEFAULT 0 | Years of clinical practice experience |
| 8 | `academic_title` | `VARCHAR(50)` | No | - | - | Academic/clinical title (GS, PGS, TS, BSCKII, ThS, BS) |
| 9 | `hospital_affiliation` | `VARCHAR(150)` | No | - | - | Primary affiliated hospital or clinic |
| 10 | `department` | `VARCHAR(150)` | No | - | - | Clinical department name |
| 11 | `license_issued_by` | `VARCHAR(150)` | No | - | - | Issuing health authority (e.g., Bo Y Te) |
| 12 | `rating` | `DOUBLE PRECISION` | No | - | DEFAULT 4.9 | Aggregated star rating fed into WHRF ranking |
| 13 | `total_consultations` | `INT` | No | - | DEFAULT 1250 | Cumulative completed clinical consultations |
| 14 | `review_count` | `INT` | Yes | - | DEFAULT 0 (V17) | Cumulative count of verified patient reviews |
| 15 | `is_verified` | `BOOLEAN` | Yes | IDX | DEFAULT FALSE | Admin CCHN verification flag gating public listing & vector index |
| 16 | `verified_at` | `TIMESTAMPTZ` | No | - | - | Timestamp when Admin approved the doctor profile |
| 17 | `bio_embedding` | `vector(1536)` | No | HNSW | (V1, V10, V19: m=24, ef=128) | 1536-d pgvector normalized embedding for cosine similarity search |
| 18 | `verification_status` | `VARCHAR(30)` | No | IDX (V25) | DEFAULT 'UNSUBMITTED' | V25 vetting state (`UNSUBMITTED`, `PENDING_VERIFICATION`, `APPROVED`, `REJECTED`) |
| 19 | `rejection_reason` | `TEXT` | No | - | (V25) | Admin rejection reason when vetting fails |
| 20 | `rejection_at` | `TIMESTAMPTZ` | No | - | (V25) | Timestamp of last vetting rejection |
| 21 | `license_issued_date` | `DATE` | No | - | (V25) | CCHN medical license issue date |
| 22 | `scope_of_practice` | `TEXT` | No | - | (V25) | Registered clinical scope of practice |
| 23 | `license_document_storage_path` | `TEXT` | No | - | (V25) | Supabase/local storage key for uploaded CCHN license file |
| 24 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Record creation timestamp |
| 25 | `updated_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Last update timestamp |

#### 2.4. doctor_specialties Table

Many-to-many junction table binding each doctor profile to one or more clinical specialties. (Entity: `DoctorProfile.specialties (@JoinTable)`; Flyway: `V1, V11`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `doctor_profile_id` | `UUID` | Yes | PK, FK | REFERENCES doctor_profiles(id) ON DELETE CASCADE | Composite PK referencing doctor_profiles |
| 2 | `specialty_id` | `UUID` | Yes | PK, FK, IDX | REFERENCES specialties(id) ON DELETE RESTRICT | Composite PK referencing specialties |

#### 2.5. doctor_schedule_slots Table

Weekly recurring doctor consultation schedule configuration supporting configurable 30-minute time slots. (Entity: `DoctorScheduleSlot.java`; Flyway: `V1, V7`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Schedule slot primary key |
| 2 | `doctor_profile_id` | `UUID` | Yes | FK, IDX | REFERENCES doctor_profiles(id) ON DELETE CASCADE | Owning doctor profile |
| 3 | `day_of_week` | `VARCHAR(20)` | Yes | IDX | NOT NULL | Day of week enum name (MONDAY..SATURDAY) |
| 4 | `start_time` | `TIME` | Yes | - | NOT NULL | Shift opening time (within 08:00-17:00) |
| 5 | `end_time` | `TIME` | Yes | - | NOT NULL | Shift closing time |
| 6 | `slot_duration_minutes` | `INT` | Yes | - | DEFAULT 30 | Standard encounter slot duration in minutes |
| 7 | `is_active` | `BOOLEAN` | Yes | IDX | DEFAULT TRUE | Active toggle for slot generation |
| 8 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Record creation timestamp |

#### 2.6. patient_profiles Table

Electronic Medical Record (EMR) Medical Passport storing verified national ID (CCCD), BHYT health insurance, blood type, drug allergies, chronic history, and emergency contacts. (Entity: `PatientProfile.java`; Flyway: `V1`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Patient profile primary key |
| 2 | `user_id` | `UUID` | Yes | FK, UK | REFERENCES users(id) ON DELETE CASCADE | 1-to-1 link to patient User account |
| 3 | `patient_code` | `VARCHAR(50)` | Yes | UK, IDX | UNIQUE NOT NULL | Unique EMR code (e.g., BN-2026-08492) |
| 4 | `citizen_id` | `VARCHAR(20)` | No | UK, IDX | UNIQUE | 12-digit Vietnamese National ID (CCCD) |
| 5 | `health_insurance_number` | `VARCHAR(30)` | No | - | - | National Health Insurance card number (BHYT) |
| 6 | `date_of_birth` | `DATE` | No | - | - | Patient date of birth |
| 7 | `gender` | `VARCHAR(10)` | No | - | - | Patient biological gender |
| 8 | `blood_group` | `VARCHAR(10)` | No | - | - | Blood group (A+, B+, AB+, O+, etc.) |
| 9 | `address` | `TEXT` | No | - | - | Residential address |
| 10 | `allergies` | `TEXT` | No | - | - | Critical drug/food allergy alerts surfaced during prescribing |
| 11 | `medical_history` | `TEXT` | No | - | - | Longitudinal chronic conditions and surgical history |
| 12 | `emergency_contact_name` | `VARCHAR(150)` | No | - | - | Designated emergency contact full name |
| 13 | `emergency_contact_phone` | `VARCHAR(20)` | No | - | - | Emergency contact phone number |
| 14 | `emergency_contact_relationship` | `VARCHAR(50)` | No | - | - | Relationship to patient |
| 15 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Record creation timestamp |
| 16 | `updated_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Last update timestamp |

#### 2.7. appointments Table

Central clinical encounter and booking entity enforcing concurrency collision guards, sequential clinic STT queue numbers, attached triage/lab records, vital signs, structured WHO ICD coding (V23 icd_code & icd_version), e-prescriptions, and optimistic locking. (Entity: `Appointment.java`; Flyway: `V1, V6, V7, V11, V12, V14, V15, V23`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Unique encounter identifier |
| 2 | `appointment_code` | `VARCHAR(50)` | Yes | UK, IDX | UNIQUE NOT NULL | Human-readable ticket code (e.g., APT-20261018-0042) |
| 3 | `patient_id` | `UUID` | Yes | FK, IDX | REFERENCES users(id) ON DELETE RESTRICT | Booked patient user ID |
| 4 | `doctor_id` | `UUID` | Yes | FK, IDX | REFERENCES users(id) ON DELETE RESTRICT | Assigned attending doctor user ID |
| 5 | `scheduled_start` | `TIMESTAMPTZ` | Yes | IDX | NOT NULL | Appointment slot start timestamp (collision-guarded V7) |
| 6 | `scheduled_end` | `TIMESTAMPTZ` | Yes | - | NOT NULL | Appointment slot end timestamp |
| 7 | `status` | `VARCHAR(30)` | Yes | IDX | DEFAULT 'SCHEDULED' | AppointmentStatus: SCHEDULED, CHECKED_IN, IN_PROGRESS, COMPLETED, CANCELLED, NO_SHOW |
| 8 | `payment_status` | `VARCHAR(30)` | Yes | - | DEFAULT 'UNPAID' | PaymentStatus: UNPAID, PAID, REFUNDED |
| 9 | `fee_amount` | `NUMERIC(12,2)` | Yes | - | DEFAULT 0 | Consultation fee in VND |
| 10 | `queue_number` | `VARCHAR(20)` | No | - | - | Sequential daily clinic admission queue number (STT xx) |
| 11 | `clinic_room` | `VARCHAR(100)` | No | - | - | Physical clinic examination room assignment |
| 12 | `chief_complaint` | `TEXT` | No | - | - | Patient primary reason for visit |
| 13 | `vital_signs_json` | `TEXT` | No | - | - | JSON object holding BP, HR, Temp, RR, SpO2, Height, Weight, BMI |
| 14 | `icd_code` | `VARCHAR(20)` | No | IDX (V23) | Normalized from icd10_code (V23) | Standardized international disease code (e.g., I10, K21.0, E11.9) |
| 15 | `icd_version` | `VARCHAR(10)` | Yes | IDX (V23) | DEFAULT 'ICD-10' NOT NULL | International classification standard version (ICD-10 / ICD-11 ready) |
| 16 | `icd10_name` | `VARCHAR(255)` | No | - | - | Official WHO / MOH disease diagnosis description |
| 17 | `prescription_json` | `TEXT` | No | - | - | Structured outpatient e-prescription array JSON |
| 18 | `treatment_plan` | `TEXT` | No | - | - | Doctor clinical advice and treatment regimen |
| 19 | `follow_up_date` | `DATE` | No | - | - | Recommended follow-up visit date |
| 20 | `cancellation_reason` | `TEXT` | No | - | - | Recorded reason for patient, doctor, or admin cancellation |
| 21 | `consultation_notes` | `TEXT` | No | - | - | Confidential clinical examination notes |
| 22 | `medical_document_id` | `UUID` | No | FK, IDX | REFERENCES medical_documents(id) (V14) | Attached pre-encounter laboratory document |
| 23 | `triage_session_id` | `UUID` | No | FK, IDX | REFERENCES triage_sessions(id) (V15) | Linked AI symptom triage & SBAR session |
| 24 | `checked_in_at` | `TIMESTAMPTZ` | No | - | (V26) | Timestamp when patient checked in at reception/telehealth room |
| 25 | `consultation_type` | `VARCHAR(20)` | Yes | IDX (V26) | DEFAULT 'IN_PERSON' | `IN_PERSON` \| `ONLINE` (V26 hybrid telehealth) |
| 26 | `meeting_room_code` | `VARCHAR(100)` | No | IDX (V26) | Partial index (WHERE NOT NULL) | Unique telehealth room code for `ONLINE` visits |
| 27 | `meeting_url` | `VARCHAR(500)` | No | - | (V26) | Direct telehealth consultation room URL (`/consultation/{id}`) |
| 28 | `version` | `BIGINT` | Yes | - | DEFAULT 0 | JPA @Version optimistic lock preventing concurrent status races |
| 29 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Record creation timestamp |
| 30 | `updated_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Last update timestamp |

#### 2.8. triage_sessions Table

Multi-turn AI symptom assessment history capturing urgency classification, 115 emergency red-flag flags, structured SBAR clinical handover summary, and recommended specialty. (Entity: `TriageSession.java`; Flyway: `V1, V11, V12, V15`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Triage session primary key |
| 2 | `user_id` | `UUID` | No | FK, IDX | REFERENCES users(id) ON DELETE SET NULL | Authenticated patient owner (nullable for simulator) |
| 3 | `patient_name` | `VARCHAR(255)` | No | - | - | Optional patient name label for multi-patient segregation |
| 4 | `symptoms_text` | `TEXT` | Yes | - | NOT NULL | Normalized patient symptom narrative |
| 5 | `is_emergency` | `BOOLEAN` | Yes | IDX | DEFAULT FALSE | 115 Red-Flag interception indicator (partial index V12) |
| 6 | `urgency_level` | `VARCHAR(20)` | Yes | IDX | CHECK ('ROUTINE','URGENT','EMERGENCY') | TriageUrgencyLevel classification |
| 7 | `primary_specialty` | `VARCHAR(100)` | No | - | - | AI-recommended medical specialty |
| 8 | `sbar_summary` | `TEXT` | No | - | - | Structured Situation-Background-Assessment-Recommendation summary |
| 9 | `ai_advice` | `TEXT` | No | - | - | Safe pre-visit guidance with mandatory medical disclaimer |
| 10 | `conversation_history` | `TEXT` | No | - | - | Serialized multi-turn Q&A context |
| 11 | `created_at` | `TIMESTAMPTZ` | Yes | IDX | DEFAULT CURRENT_TIMESTAMP | Assessment timestamp |

#### 2.9. medical_documents Table

Uploaded diagnostic PDF and lab image metadata with SHA-256 deduplication hash and private Supabase S3 bucket object key (V20 storage_path). (Entity: `MedicalDocument.java`; Flyway: `V1, V4, V11, V20`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Medical document primary key |
| 2 | `user_id` | `UUID` | No | FK, IDX | REFERENCES users(id) ON DELETE SET NULL | Uploading patient user ID |
| 3 | `file_name` | `VARCHAR(255)` | Yes | - | NOT NULL | Sanitized original filename |
| 4 | `file_size_bytes` | `BIGINT` | Yes | - | NOT NULL | Validated file size (max 10 MB) |
| 5 | `content_type` | `VARCHAR(100)` | Yes | - | NOT NULL | Validated MIME type (PDF, PNG, JPEG) |
| 6 | `storage_path` | `TEXT` | No | - | (Renamed from storage_url in V20) | Private Supabase S3 object key or local dev path; never raw public URL |
| 7 | `file_hash` | `VARCHAR(64)` | No | IDX (V4) | - | SHA-256 checksum enabling deduplication across uploads |
| 8 | `is_valid_medical` | `BOOLEAN` | Yes | - | DEFAULT TRUE (V4) | Flag indicating document passed clinical content guard |
| 9 | `status` | `VARCHAR(50)` | Yes | - | DEFAULT 'PROCESSED' | OCR processing lifecycle status |
| 10 | `created_at` | `TIMESTAMPTZ` | Yes | IDX | DEFAULT CURRENT_TIMESTAMP | Upload timestamp |

#### 2.10. document_analyses Table

Multimodal AI Vision OCR output linked 1-to-1 with medical_documents, storing extracted biomarkers, LOINC reference alignment, layperson explanations, and specialty suggestions. (Entity: `DocumentAnalysis.java`; Flyway: `V1, V5, V12`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Analysis record primary key |
| 2 | `document_id` | `UUID` | Yes | FK, UK | REFERENCES medical_documents(id) ON DELETE CASCADE | 1-to-1 link to medical_documents |
| 3 | `clinical_summary` | `TEXT` | Yes | - | NOT NULL | Clinician-oriented summary of lab findings |
| 4 | `plain_language_explanation` | `TEXT` | Yes | - | NOT NULL | Patient-friendly Vietnamese explanation avoiding alarmism |
| 5 | `abnormal_indicators_json` | `TEXT` | Yes | - | NOT NULL | Structured JSON array of extracted biomarkers, values, flags & LOINC codes |
| 6 | `recommended_specialty_slug` | `VARCHAR(100)` | No | - | - | Target specialty slug derived from abnormal biomarkers |
| 7 | `recommended_specialty_name` | `VARCHAR(255)` | No | - | - | Display name of recommended specialty |
| 8 | `suggested_questions_json` | `TEXT` | No | - | - | Suggested patient follow-up questions for doctor visit |
| 9 | `metadata_json` | `TEXT` | No | - | (V5) | Extracted patient segregation metadata, model latency & OCR confidence |
| 10 | `created_at` | `TIMESTAMPTZ` | Yes | IDX | DEFAULT CURRENT_TIMESTAMP | Analysis completion timestamp |

#### 2.11. payment_transactions Table

Immutable financial transaction ledger tracking Stripe Checkout Sandbox, VietQR, MoMo, and Local Mock orders for both appointment fees and document analysis quotas. (Entity: `PaymentTransaction.java`; Flyway: `V13`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Transaction record primary key |
| 2 | `transaction_code` | `VARCHAR(64)` | Yes | UK, IDX | UNIQUE NOT NULL | Unique system order/transaction code (e.g., TXN-...) |
| 3 | `user_id` | `UUID` | Yes | FK, IDX | REFERENCES users(id) ON DELETE CASCADE | Paying patient user ID |
| 4 | `order_type` | `VARCHAR(40)` | Yes | - | OrderType: QUOTA_PURCHASE, APPOINTMENT_FEE | Commercial fulfillment category |
| 5 | `reference_id` | `VARCHAR(100)` | No | - | - | Target appointment ID or package SKU (BASIC_5 / VIP_MONTHLY) |
| 6 | `amount` | `DECIMAL(12,2)` | Yes | - | NOT NULL | Transaction amount |
| 7 | `currency` | `VARCHAR(10)` | Yes | - | DEFAULT 'VND' | ISO currency code |
| 8 | `payment_method` | `VARCHAR(40)` | Yes | - | NOT NULL | Selected method (STRIPE, VIETQR, MOMO, LOCAL_MOCK) |
| 9 | `payment_gateway` | `VARCHAR(40)` | Yes | - | NOT NULL | Resolved gateway adapter (STRIPE / LOCAL_MOCK) |
| 10 | `status` | `VARCHAR(30)` | Yes | IDX | DEFAULT 'PENDING' | TransactionStatus: PENDING, COMPLETED, FAILED, CANCELLED, REFUNDED |
| 11 | `gateway_reference` | `VARCHAR(255)` | No | IDX | - | External Stripe Checkout Session ID or mock gateway reference |
| 12 | `metadata_json` | `TEXT` | No | - | - | Serialized webhook/verification payload snapshot |
| 13 | `created_at` | `TIMESTAMPTZ` | Yes | IDX | DEFAULT CURRENT_TIMESTAMP | Transaction initiation timestamp |
| 14 | `updated_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Last state transition timestamp |
| 15 | `version` | `BIGINT` | Yes | - | DEFAULT 0 | JPA @Version optimistic concurrency lock |

#### 2.12. password_reset_tokens Table

Zero-Trust single-use password reset token store persisting only the 64-character SHA-256 hex digest (V21) rather than raw secret tokens. (Entity: `PasswordResetToken.java`; Flyway: `V16, V21`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Token record primary key |
| 2 | `user_id` | `UUID` | Yes | FK, IDX | REFERENCES users(id) ON DELETE CASCADE | Target user account |
| 3 | `token_hash` | `VARCHAR(64)` | Yes | UK | UNIQUE NOT NULL (V21) | SHA-256 hex digest of SecureRandom raw token |
| 4 | `expires_at` | `TIMESTAMPTZ` | Yes | - | NOT NULL | Short expiration timestamp (30 min) |
| 5 | `used` | `BOOLEAN` | Yes | - | DEFAULT FALSE | Single-use consumption flag preventing replay attacks |
| 6 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Token issuance timestamp |

#### 2.13. email_verification_tokens Table

SHA-256 hashed 24-hour verification tokens proving mailbox ownership for newly registered accounts. (Entity: `EmailVerificationToken.java`; Flyway: `V22`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Verification token primary key |
| 2 | `user_id` | `UUID` | Yes | FK, IDX | REFERENCES users(id) ON DELETE CASCADE | Target newly registered user |
| 3 | `token_hash` | `VARCHAR(64)` | Yes | UK | UNIQUE NOT NULL | SHA-256 hex digest of email verification token |
| 4 | `expires_at` | `TIMESTAMPTZ` | Yes | - | NOT NULL | Token expiration timestamp (24 hours) |
| 5 | `used_at` | `TIMESTAMPTZ` | No | - | - | UTC timestamp when token was redeemed |
| 6 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Token issuance timestamp |

#### 2.14. notifications Table

In-app notification inbox indexed by unread state for booking, reschedule, check-in, call-next, refund, and credential vetting alerts. (Entity: `Notification.java`; Flyway: `V16`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Notification primary key |
| 2 | `user_id` | `UUID` | Yes | FK, IDX | REFERENCES users(id) ON DELETE CASCADE | Recipient user ID |
| 3 | `type` | `VARCHAR(50)` | Yes | - | NOT NULL | Domain notification category (BOOKING, REFUND, VETTING, QUEUE) |
| 4 | `title` | `VARCHAR(255)` | Yes | - | NOT NULL | Concise alert headline |
| 5 | `message` | `TEXT` | Yes | - | NOT NULL | Privacy-safe notification body without sensitive clinical PHI |
| 6 | `is_read` | `BOOLEAN` | Yes | IDX | DEFAULT FALSE | Unread status flag indexed for fast bell badge counts |
| 7 | `metadata_json` | `TEXT` | No | - | - | Optional deep-link navigation target JSON |
| 8 | `created_at` | `TIMESTAMPTZ` | Yes | IDX | DEFAULT CURRENT_TIMESTAMP | Dispatch timestamp |

#### 2.15. doctor_reviews Table

Verified 1-to-5 star post-consultation patient ratings (strictly 1 review per COMPLETED appointment) dynamically updating WHRF doctor ranking. (Entity: `DoctorReview.java`; Flyway: `V17`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Review primary key |
| 2 | `appointment_id` | `UUID` | Yes | FK, UK | REFERENCES appointments(id) ON DELETE CASCADE | Unique 1-to-1 link guaranteeing one review per completed visit |
| 3 | `doctor_id` | `UUID` | Yes | FK, IDX | REFERENCES users(id) ON DELETE CASCADE | Reviewed attending doctor user ID |
| 4 | `patient_id` | `UUID` | Yes | FK, IDX | REFERENCES users(id) ON DELETE CASCADE | Reviewing patient user ID |
| 5 | `rating` | `INT` | Yes | - | CHECK (rating BETWEEN 1 AND 5) | Integer satisfaction score from 1 to 5 |
| 6 | `comment` | `TEXT` | No | - | - | Qualitative patient feedback text |
| 7 | `tags` | `VARCHAR(255)` | No | - | - | Comma-separated satisfaction badges |
| 8 | `created_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Submission timestamp |
| 9 | `updated_at` | `TIMESTAMPTZ` | Yes | - | DEFAULT CURRENT_TIMESTAMP | Last edit timestamp |

#### 2.16. audit_logs Table

Immutable HIPAA & Circular 46/2018/TT-BYT compliance audit ledger capturing login attempts, CCHN vetting, signed-URL access, and VIEW_PATIENT_RECORD BOLA/IDOR traces. (Entity: `AuditLog.java`; Flyway: `V1, V6`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Audit event primary key |
| 2 | `action` | `VARCHAR(100)` | Yes | IDX | NOT NULL | Audited event type (VIEW_PATIENT_RECORD, VET_DOCTOR, LOCK_USER, SIGNED_URL) |
| 3 | `actor` | `VARCHAR(100)` | No | - | - | Actor email or service identity string |
| 4 | `user_id` | `UUID` | No | FK, IDX | REFERENCES users(id) ON DELETE SET NULL | Actor UUID (added V6) |
| 5 | `resource` | `VARCHAR(255)` | Yes | - | NOT NULL | Target resource URI or entity identifier |
| 6 | `details` | `TEXT` | No | - | - | Human-readable action outcome summary |
| 7 | `metadata` | `TEXT` | No | - | (V6) | Extended structured audit context |
| 8 | `ip_address` | `VARCHAR(50)` | No | - | - | Client IPv4/IPv6 origin |
| 9 | `user_agent` | `VARCHAR(255)` | No | - | (V6) | HTTP User-Agent fingerprint |
| 10 | `created_at` | `TIMESTAMPTZ` | Yes | IDX | DEFAULT CURRENT_TIMESTAMP | Immutable UTC event timestamp |

#### 2.17. ai_token_usage Table

AI FinOps telemetry tracking model usage, prompt/completion tokens, USD cost, request status (REQUIRES_NEW isolated transaction), and linked appointment. (Entity: `AiTokenUsage.java`; Flyway: `V1, V18`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Telemetry entry primary key |
| 2 | `user_id` | `UUID` | No | FK | REFERENCES users(id) ON DELETE SET NULL | Initiating user ID |
| 3 | `appointment_id` | `UUID` | No | FK | REFERENCES appointments(id) ON DELETE SET NULL (V18) | Optional associated clinical appointment |
| 4 | `service_type` | `VARCHAR(50)` | No | IDX | DEFAULT 'TRIAGE' (V18) | ServiceType enum: TRIAGE or DOCUMENT_ANALYSIS |
| 5 | `model_name` | `VARCHAR(100)` | Yes | - | NOT NULL | Invoked LLM/Embedding identifier (e.g., gemini-1.5-flash) |
| 6 | `prompt_tokens` | `INT` | Yes | - | NOT NULL | Input prompt token count |
| 7 | `completion_tokens` | `INT` | Yes | - | NOT NULL | Generated output token count |
| 8 | `total_tokens` | `INT` | Yes | - | NOT NULL | Sum of prompt and completion tokens |
| 9 | `cost_usd` | `NUMERIC(10,6)` | No | - | DEFAULT 0.000000 (V18) | Computed API spend in USD aligned with Gemini pricing |
| 10 | `request_status` | `VARCHAR(30)` | No | IDX | DEFAULT 'SUCCESS' (V18) | RequestStatus enum: SUCCESS, ERROR, TIMEOUT |
| 11 | `created_at` | `TIMESTAMPTZ` | Yes | IDX | DEFAULT CURRENT_TIMESTAMP | Telemetry timestamp |

#### 2.18. consultation_messages Table

Persistent telehealth chat & prescription note messages exchanged during `ONLINE` consultations via STOMP WebSocket or REST fallback. (Entity: `ConsultationMessage.java`; Flyway: `V26__telehealth_online_and_chat.sql`).

| No | Column Name | Data Type | Not Null | Key | Constraints / Default | Functional Description |
| :---: | :--- | :--- | :---: | :---: | :--- | :--- |
| 1 | `id` | `UUID` | Yes | PK | DEFAULT gen_random_uuid() | Message primary key |
| 2 | `appointment_id` | `UUID` | Yes | FK, IDX | REFERENCES appointments(id) ON DELETE CASCADE | Parent telehealth appointment |
| 3 | `sender_id` | `UUID` | Yes | FK | REFERENCES users(id) ON DELETE RESTRICT | Sender user ID |
| 4 | `sender_role` | `VARCHAR(30)` | Yes | - | CHECK ('PATIENT','DOCTOR','ADMIN') | Sender RBAC role |
| 5 | `sender_name` | `VARCHAR(150)` | Yes | - | NOT NULL | Display name at send time |
| 6 | `message_type` | `VARCHAR(30)` | Yes | - | DEFAULT 'TEXT' CHECK ('TEXT','IMAGE','PRESCRIPTION_NOTE') | `ConsultationMessageType` enum |
| 7 | `content` | `TEXT` | No | - | - | Chat text or prescription note body |
| 8 | `attachment_url` | `TEXT` | No | - | - | Optional uploaded image attachment URL |
| 9 | `created_at` | `TIMESTAMPTZ` | Yes | IDX | DEFAULT CURRENT_TIMESTAMP | Indexed `(appointment_id, created_at ASC)` |

### 3. Detailed Design

This section specifies all **28 core object-oriented & runtime interaction designs** across Authentication, Clinical AI Triage, Semantic Discovery, O2O Scheduling, Private Document OCR, BOLA Guards, Stripe/Mock Billing, Admin Governance, and Async Email Outbox (`3.1` through `3.28`).

#### 3.1. Authentication with Stateless Dual-Transport JWT (Login)

##### 3.1.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.1.1: Authentication with Stateless Dual-Transport JWT (Login) - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.1.1: Authentication with Stateless Dual-Transport JWT (Login) - Class Diagram*

##### 3.1.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.1.2: Authentication with Stateless Dual-Transport JWT (Login) - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.1.2: Authentication with Stateless Dual-Transport JWT (Login) - Sequence Diagram*

#### 3.2. Patient Registration with Email Verification Gate

##### 3.2.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.2.1: Patient Registration with Email Verification Gate - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.2.1: Patient Registration with Email Verification Gate - Class Diagram*

##### 3.2.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.2.2: Patient Registration with Email Verification Gate - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.2.2: Patient Registration with Email Verification Gate - Sequence Diagram*

#### 3.3. Google OAuth2 Single Sign-On (SSO) Flow

##### 3.3.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.3.1: Google OAuth2 Single Sign-On (SSO) Flow - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.3.1: Google OAuth2 Single Sign-On (SSO) Flow - Class Diagram*

##### 3.3.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.3.2: Google OAuth2 Single Sign-On (SSO) Flow - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.3.2: Google OAuth2 Single Sign-On (SSO) Flow - Sequence Diagram*

#### 3.4. Forgot Password with SHA-256 Token Hash

##### 3.4.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.4.1: Forgot Password with SHA-256 Token Hash - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.4.1: Forgot Password with SHA-256 Token Hash - Class Diagram*

##### 3.4.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.4.2: Forgot Password with SHA-256 Token Hash - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.4.2: Forgot Password with SHA-256 Token Hash - Sequence Diagram*

#### 3.5. Reset Password with Cryptographic Token Verification

##### 3.5.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.5.1: Reset Password with Cryptographic Token Verification - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.5.1: Reset Password with Cryptographic Token Verification - Class Diagram*

##### 3.5.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.5.2: Reset Password with Cryptographic Token Verification - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.5.2: Reset Password with Cryptographic Token Verification - Sequence Diagram*

#### 3.6. Token Refresh & Sliding Session Rotation

##### 3.6.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.6.1: Token Refresh & Sliding Session Rotation - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.6.1: Token Refresh & Sliding Session Rotation - Class Diagram*

##### 3.6.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.6.2: Token Refresh & Sliding Session Rotation - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.6.2: Token Refresh & Sliding Session Rotation - Sequence Diagram*

#### 3.7. Secure Logout & Refresh Cookie Invalidation

##### 3.7.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.7.1: Secure Logout & Refresh Cookie Invalidation - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.7.1: Secure Logout & Refresh Cookie Invalidation - Class Diagram*

##### 3.7.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.7.2: Secure Logout & Refresh Cookie Invalidation - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.7.2: Secure Logout & Refresh Cookie Invalidation - Sequence Diagram*

#### 3.8. Update User Profile & Notification Preferences

##### 3.8.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.8.1: Update User Profile & Notification Preferences - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.8.1: Update User Profile & Notification Preferences - Class Diagram*

##### 3.8.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.8.2: Update User Profile & Notification Preferences - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.8.2: Update User Profile & Notification Preferences - Sequence Diagram*

#### 3.9. AI Symptom Triage Analysis & 5-Stage Clinical Defense

##### 3.9.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.9.1: AI Symptom Triage Analysis & 5-Stage Clinical Defense - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.9.1: AI Symptom Triage Analysis & 5-Stage Clinical Defense - Class Diagram*

##### 3.9.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.9.2: AI Symptom Triage Analysis & 5-Stage Clinical Defense - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.9.2: AI Symptom Triage Analysis & 5-Stage Clinical Defense - Sequence Diagram*

#### 3.10. Doctor Semantic Vector Search & Hybrid Re-ranking (pgvector + WHRF)

##### 3.10.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.10.1: Doctor Semantic Vector Search & Hybrid Re-ranking (pgvector + WHRF) - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.10.1: Doctor Semantic Vector Search & Hybrid Re-ranking (pgvector + WHRF) - Class Diagram*

##### 3.10.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.10.2: Doctor Semantic Vector Search & Hybrid Re-ranking (pgvector + WHRF) - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.10.2: Doctor Semantic Vector Search & Hybrid Re-ranking (pgvector + WHRF) - Sequence Diagram*

#### 3.11. Telehealth Appointment Booking & Slot Concurrency Locking

##### 3.11.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.11.1: Telehealth Appointment Booking & Slot Concurrency Locking - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.11.1: Telehealth Appointment Booking & Slot Concurrency Locking - Class Diagram*

##### 3.11.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.11.2: Telehealth Appointment Booking & Slot Concurrency Locking - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.11.2: Telehealth Appointment Booking & Slot Concurrency Locking - Sequence Diagram*

#### 3.12. Appointment Rescheduling & Operating Hours Validation

##### 3.12.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.12.1: Appointment Rescheduling & Operating Hours Validation - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.12.1: Appointment Rescheduling & Operating Hours Validation - Class Diagram*

##### 3.12.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.12.2: Appointment Rescheduling & Operating Hours Validation - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.12.2: Appointment Rescheduling & Operating Hours Validation - Sequence Diagram*

#### 3.13. Appointment Cancellation & Tiered Automated Refund Calculation

##### 3.13.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.13.1: Appointment Cancellation & Tiered Automated Refund Calculation - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.13.1: Appointment Cancellation & Tiered Automated Refund Calculation - Class Diagram*

##### 3.13.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.13.2: Appointment Cancellation & Tiered Automated Refund Calculation - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.13.2: Appointment Cancellation & Tiered Automated Refund Calculation - Sequence Diagram*

#### 3.14. Patient Clinic Check-In & Queue Management

##### 3.14.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.14.1: Patient Clinic Check-In & Queue Management - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.14.1: Patient Clinic Check-In & Queue Management - Class Diagram*

##### 3.14.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.14.2: Patient Clinic Check-In & Queue Management - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.14.2: Patient Clinic Check-In & Queue Management - Sequence Diagram*

#### 3.15. Doctor Clinical Encounter & EMR Documentation

##### 3.15.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.15.1: Doctor Clinical Encounter & EMR Documentation - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.15.1: Doctor Clinical Encounter & EMR Documentation - Class Diagram*

##### 3.15.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.15.2: Doctor Clinical Encounter & EMR Documentation - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.15.2: Doctor Clinical Encounter & EMR Documentation - Sequence Diagram*

#### 3.16. Doctor Workstation Queue Supervision

##### 3.16.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.16.1: Doctor Workstation Queue Supervision - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.16.1: Doctor Workstation Queue Supervision - Class Diagram*

##### 3.16.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.16.2: Doctor Workstation Queue Supervision - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.16.2: Doctor Workstation Queue Supervision - Sequence Diagram*

#### 3.17. Patient Review & Doctor Rating Submission

##### 3.17.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.17.1: Patient Review & Doctor Rating Submission - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.17.1: Patient Review & Doctor Rating Submission - Class Diagram*

##### 3.17.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.17.2: Patient Review & Doctor Rating Submission - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.17.2: Patient Review & Doctor Rating Submission - Sequence Diagram*

#### 3.18. Medical Document Upload & Private Supabase S3 Storage

##### 3.18.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.18.1: Medical Document Upload & Private Supabase S3 Storage - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.18.1: Medical Document Upload & Private Supabase S3 Storage - Class Diagram*

##### 3.18.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.18.2: Medical Document Upload & Private Supabase S3 Storage - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.18.2: Medical Document Upload & Private Supabase S3 Storage - Sequence Diagram*

#### 3.19. Document AI OCR & Clinical Summarization

##### 3.19.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.19.1: Document AI OCR & Clinical Summarization - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.19.1: Document AI OCR & Clinical Summarization - Class Diagram*

##### 3.19.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.19.2: Document AI OCR & Clinical Summarization - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.19.2: Document AI OCR & Clinical Summarization - Sequence Diagram*

#### 3.20. Broken Object Level Authorization (BOLA/IDOR) Defense

##### 3.20.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.20.1: Broken Object Level Authorization (BOLA/IDOR) Defense - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.20.1: Broken Object Level Authorization (BOLA/IDOR) Defense - Class Diagram*

##### 3.20.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.20.2: Broken Object Level Authorization (BOLA/IDOR) Defense - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.20.2: Broken Object Level Authorization (BOLA/IDOR) Defense - Sequence Diagram*

#### 3.21. Multi-Gateway Payment Checkout Initialization (Stripe & Mock VietQR)

##### 3.21.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.21.1: Multi-Gateway Payment Checkout Initialization (Stripe & Mock VietQR) - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.21.1: Multi-Gateway Payment Checkout Initialization (Stripe & Mock VietQR) - Class Diagram*

##### 3.21.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.21.2: Multi-Gateway Payment Checkout Initialization (Stripe & Mock VietQR) - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.21.2: Multi-Gateway Payment Checkout Initialization (Stripe & Mock VietQR) - Sequence Diagram*

#### 3.22. Stripe Webhook Signature Verification & Idempotent Fulfillment

##### 3.22.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.22.1: Stripe Webhook Signature Verification & Idempotent Fulfillment - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.22.1: Stripe Webhook Signature Verification & Idempotent Fulfillment - Class Diagram*

##### 3.22.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.22.2: Stripe Webhook Signature Verification & Idempotent Fulfillment - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.22.2: Stripe Webhook Signature Verification & Idempotent Fulfillment - Sequence Diagram*

#### 3.23. Automated Refund Processing & Payment Reconciliation

##### 3.23.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.23.1: Automated Refund Processing & Payment Reconciliation - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.23.1: Automated Refund Processing & Payment Reconciliation - Class Diagram*

##### 3.23.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.23.2: Automated Refund Processing & Payment Reconciliation - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.23.2: Automated Refund Processing & Payment Reconciliation - Sequence Diagram*

#### 3.24. Doctor License Verification & Credential Approval (Admin)

##### 3.24.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.24.1: Doctor License Verification & Credential Approval (Admin) - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.24.1: Doctor License Verification & Credential Approval (Admin) - Class Diagram*

##### 3.24.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.24.2: Doctor License Verification & Credential Approval (Admin) - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.24.2: Doctor License Verification & Credential Approval (Admin) - Sequence Diagram*

#### 3.25. Specialty Taxonomy & Clinical Catalog Management (Admin)

##### 3.25.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.25.1: Specialty Taxonomy & Clinical Catalog Management (Admin) - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.25.1: Specialty Taxonomy & Clinical Catalog Management (Admin) - Class Diagram*

##### 3.25.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.25.2: Specialty Taxonomy & Clinical Catalog Management (Admin) - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.25.2: Specialty Taxonomy & Clinical Catalog Management (Admin) - Sequence Diagram*

#### 3.26. User Account State Management & Security Lockout (Admin)

##### 3.26.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.26.1: User Account State Management & Security Lockout (Admin) - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.26.1: User Account State Management & Security Lockout (Admin) - Class Diagram*

##### 3.26.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.26.2: User Account State Management & Security Lockout (Admin) - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.26.2: User Account State Management & Security Lockout (Admin) - Sequence Diagram*

#### 3.27. Clinical Audit Trail & Access Supervision (Admin)

##### 3.27.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.27.1: Clinical Audit Trail & Access Supervision (Admin) - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.27.1: Clinical Audit Trail & Access Supervision (Admin) - Class Diagram*

##### 3.27.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.27.2: Clinical Audit Trail & Access Supervision (Admin) - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.27.2: Clinical Audit Trail & Access Supervision (Admin) - Sequence Diagram*

#### 3.28. Transactional Email Dispatch & Post-Commit Event Listener

##### 3.28.1. Class Diagram

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.28.1: Transactional Email Dispatch & Post-Commit Event Listener - Class Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.28.1: Transactional Email Dispatch & Post-Commit Event Listener - Class Diagram*

##### 3.28.2. Sequence Diagram: Primary & Exception Flow

> **[Embedded Visual Diagram in Live Google Doc: Figure 3.28.2: Transactional Email Dispatch & Post-Commit Event Listener - Sequence Diagram]** — Full Mermaid source & high-res PNG published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) and [SDD Master](../docs/SDD_MediAssist_AI.md).

*Figure 3.28.2: Transactional Email Dispatch & Post-Commit Event Listener - Sequence Diagram*

## V. Software Testing Documentation

### 1. Scope of Testing

Verification encompasses functional correctness, clinical AI safety boundaries, Zero-Trust authorization (BOLA/IDOR, SHA-256 tokens, signed S3 URLs), strict TypeScript bundling, end-to-end browser flows, and high-concurrency stress resilience.

| Feature Domain | Scope & Key Functions Verified | Target Roles | Primary Test Artifact |
| :--- | :--- | :--- | :--- |
| **Auth, SSO & Email Gate** | Dual-Transport JWT, Google OAuth2 link/suspend blocks, 5-attempt lockout, SHA-256 reset/verify tokens | Guest, Patient, Doctor, Admin | `AuthServiceEmailVerificationTest`, `OAuth2SecurityTest`, `SecurityHardeningTest` |
| **AI Triage & Clinical Defense** | Stage 1 115 Red-Flag Regex, Stage 2 slang normalization, Stage 3 NegEx, Stage 4 OOD suppression, SBAR generation | Patient | `ClinicalQueryDefenseEngineTest`, `RedFlagServiceTest`, `TriageServiceTest`, `ClinicalRagServiceTest` |
| **Semantic Search & AI Mode** | 1536-d OpenAI embedding vs FNV-1a local hashing fallback, HNSW lookup, WHRF-SOTA ranking, AI toggle API | Patient, Admin | `DoctorSemanticSearchServiceTest`, `EmbeddingServiceTest`, `AiModelRouterTest`, `SystemConfigControllerTest` |
| **Vision OCR & Private S3** | MIME & 10MB validation, SHA-256 dedup, LOINC biomarker parsing, private S3 keys (V20), 15m signed URLs, Meddies PDF | Patient, Doctor | `MedicalDocumentAnalysisServiceTest`, `MedicalDocumentFileAccessServiceTest`, `SupabaseStorageServiceTest`, `MeddiesPdfGeneratorServiceTest` |
| **Booking, Queue & EMR ICD-10** | Slot collision lock, 08:00-17:00 window, STT queue, check-in/call-next, V23 `icd_code`/`icd_version`, ICD-10/LOINC autocomplete | Patient, Doctor, Admin | `AppointmentServiceTest`, `DoctorServiceTest`, `ClinicalOntologyServiceTest` |
| **BOLA/IDOR & PII Shield** | `PatientAccessGuard` `CARE_RELATIONSHIP` enforcement, immutable `VIEW_PATIENT_RECORD` audit, Decree 13 PII masking | Doctor, Admin | `PatientAccessGuardTest`, `PatientRecordAccessControllerTest`, `MedicalPiiServiceTest` |
| **Billing, Refunds & FinOps** | `PaymentGatewayRouter` (`StripePaymentGateway`, `MockPaymentGateway`), webhook signature/idempotency, 100/80/0 refunds, token costs | Patient, Admin | `PaymentServiceTest`, `StripePaymentGatewayTest`, `AppointmentServiceTest`, `AiUsageAnalyticsServiceTest` |
| **Caching, Mail & Vetting** | L1 Caffeine + L2 Redis XFetch cache, `AFTER_COMMIT` mail privacy (`AppointmentMailInfo`), CCHN vetting & notifications | All Roles | `TwoLayerCacheServiceTest`, `MailTransactionPhaseTest`, `AppointmentMailPrivacyTest`, `AdminVettingServiceTest` |

### 2. Test Strategy

#### 2.1 Testing Types

| Type | Objective | Technique & Tooling | Acceptance Criteria |
| :--- | :--- | :--- | :--- |
| **Unit & Algorithm Testing** | Verify isolated service rules, WHRF math, NegEx/Red-Flag parsing, refund tiers & BOLA checks | JUnit 5 + Mockito + AssertJ (`mvn test`) | 100% pass rate (368/368 across 43 classes), 0 skipped |
| **API Slice & Security Testing** | Verify Spring Security filters, HTTP status codes (401/403/409), Multipart uploads & webhooks | MockMvc / Spring Security Test (`*ControllerTest`, `*EndpointTest`) | 0 unauthorized data leaks |
| **Frontend Build & E2E** | Verify TypeScript strict typing, bundle integrity, routing & multi-role user flows | `tsc && vite build` + Playwright `1.50.0` (`test:e2e`) | 0 TS errors across 2,338 modules |
| **Load, Stress & Cache Benchmark** | Validate P95/P99 latency, Two-Layer Cache hit ratio, HNSW retrieval & zero OOM under load | k6 Stress Suite (`500 VUs`), Docker Postgres/Redis | 0.00% HTTP errors at > 6,000 req/s |

#### 2.2 Test Levels

Figure 5.1 illustrates the 4-layer MediAssist-AI verification pyramid enforcing quality from pure algorithmic unit checks up to browser E2E.

> **[Embedded Visual Diagram in Live Google Doc: Figure 5.1: MediAssist-AI Multi-Layered Testing & Verification Pyramid]** — High-DPI rendered diagram published in [Google Doc](https://docs.google.com/document/d/1sZxs1r7XFnhywWyzqbxglDNRL6ir-MVx4Ic3n225qRI/edit) & [Interactive Diagrams](../docs/diagrams/interactive_viewer.html).

*Figure 5.1: MediAssist-AI Multi-Layered Testing & Verification Pyramid*

| Testing Type | Unit | Integration | System | Acceptance |
| :--- | :---: | :---: | :---: | :---: |
| Unit & Algorithm Testing (JUnit 5 + Mockito) | X | | | |
| API Slice & BOLA Security Testing (MockMvc) | | X | | |
| k6 Load, HNSW & Two-Layer Cache Benchmarking | | X | X | |
| Frontend Strict Build & Playwright E2E | | | X | X |

#### 2.3 Supporting Tools

| Purpose | Tool | Version / Spec |
| :--- | :--- | :--- |
| Backend Test Runner & Mocking | Apache Maven Surefire, JUnit 5, Mockito | Maven `3.9.11`, Surefire `3.5.2`, Java 21 |
| Frontend Compiler & Bundler | TypeScript + Vite | TypeScript `5.8.2`, Vite `6.4.3` / `6.2.0` |
| Browser E2E Automation | Playwright Test | `@playwright/test 1.50.0` |
| Load & Cache Telemetry | Grafana k6 + Redis CLI + pgvector EXPLAIN | k6 `500 VUs` stress profile |

### 3. Test Plan

#### 3.1 Human Resources

All engineering tracks execute unit suites locally prior to pull requests, while the QA Lead curates Playwright regression scripts and consolidates empirical stress benchmarks into Report 5 & Report 7.

#### 3.2 Test Environment

Dockerized integration environment replicates production topology: `pgvector/pgvector:pg16` on port `5433`, `redis:7-alpine` on port `6379`, `axllent/mailpit` SMTP on `1025`/`8025`, JVM `-XX:+EnableDynamicAgentLoading`, and headless Chrome for Playwright & Mermaid verification.

#### 3.3 Test Milestones

Test gates aligned strictly with M1–M7: M1–M2 Auth & AI Defense suites; M3–M4 Vision OCR, Storage & Stripe/Mock billing suites; M5–M6 Clinical ICD-10, `PatientAccessGuard`, Email Gate & After-Commit mail privacy tests; M7 full regression (**368/368 PASS** across 43 classes + Payment/Refund Playwright E2E + k6 `500 VUs` + Vite strict build).

### 4. Test Cases

#### 4.1 Complete Backend Unit & Slice Integration Execution Results (43 Test Classes / 368 Tests PASS 100%)

Running `mvn -f backend/pom.xml test` executed **all 43 test classes (368 total tests, 0 failures, 0 errors, 0 skipped)** cleanly in **26.497s** wall-clock time (`Tests run: 368, Failures: 0, Errors: 0, Skipped: 0`). Table 5.4.1 lists every single executed class, while Section 4.4 provides copy-paste verification commands and stamped screenshot evidence (`EV-01` to `EV-12b`) mapping every screenshot directly to its Test Case IDs (`UTC-*` / `TC-*`). Full FPT-template Excel matrices are maintained in [`report_5/Report5_Unit_Test.xlsx`](../report_5/Report5_Unit_Test.xlsx) and [`report_5/Report5_Test_Report.xlsx`](../report_5/Report5_Test_Report.xlsx).

| # | Test Class | Package | Tests Run | Elapsed (s) | Status | Verified Behavior & Security/Clinical Invariants |
| :---: | :--- | :--- | :---: | :---: | :---: | :--- |
| 1 | `AiUsageAnalyticsServiceTest` | `com.mediassist` | **3** | 0.292s | **PASS 100%** | FinOps AI token accounting, cost calculation in USD/VND, and isolated REQUIRES_NEW persistence. |
| 2 | `AppointmentServiceTest` | `com.mediassist` | **36** | 1.007s | **PASS 100%** | Slot collision locking, 08:00-17:00 business hours guard, STT queuing, reschedule, cancel (incl. auto-refund), check-in, online telehealth room fields (V26), and EMR completion (icd_code + icd_version V23). |
| 3 | `DoctorReviewServiceTest` | `com.mediassist` | **7** | 0.139s | **PASS 100%** | Post-COMPLETED consultation 1-5 star reviews, duplicate prevention, and real-time rating aggregation. |
| 4 | `DoctorSemanticSearchServiceTest` | `com.mediassist` | **12** | 0.287s | **PASS 100%** | 1536-d pgvector HNSW similarity search, 12-domain `SpecialtyDomain` allied synergy, calibrated WHRF ranking, and contrastive specialty divergence penalty. |
| 5 | `DoctorServiceTest` | `com.mediassist` | **12** | 0.274s | **PASS 100%** | Verified doctor directory listing, weekly slot generation, schedule configuration, and STT call-next advancement. |
| 6 | `EmbeddingServiceTest` | `com.mediassist` | **7** | 0.392s | **PASS 100%** | OpenAI text-embedding-3-small 1536-d vector generation and FNV-1a local hashing offline fallback. |
| 7 | `MeddiesPdfGeneratorServiceTest` | `com.mediassist` | **3** | 7.584s | **PASS 100%** | Synthetic PDF lab test generator drawing from 150k Meddies Persona VIE anonymized profiles. |
| 8 | `MedicalDocumentAnalysisServiceTest` | `com.mediassist` | **28** | 0.820s | **PASS 100%** | Multimodal Gemini Vision OCR extraction, LOINC biomarker mapping, quota decrement, and SHA-256 deduplication. |
| 9 | `MedicalDocumentFileEndpointTest` | `com.mediassist` | **7** | 0.171s | **PASS 100%** | Multipart upload validation, MIME allow-list, and Supabase 302 redirect / local stream file serving. |
| 10 | `MedicalDocumentValidatorTest` | `com.mediassist` | **5** | 0.008s | **PASS 100%** | Strict PDF/PNG/JPEG magic-byte & extension checks and 10 MB size limit enforcement. |
| 11 | `MedicalPiiServiceTest` | `com.mediassist` | **4** | 0.052s | **PASS 100%** | Medical PII redaction (names, 12-digit CCCD, BHYT, phones) under Decree 13/2023/ND-CP & HIPAA. |
| 12 | `NotificationServiceTest` | `com.mediassist` | **4** | 0.058s | **PASS 100%** | In-app notification creation, unread counter queries, and mark-as-read operations. |
| 13 | `OAuth2SecurityTest` | `com.mediassist` | **15** | 0.454s | **PASS 100%** | Google OAuth2/OIDC linking, suspended-user rejection, and automatic email_verified=true provisioning. |
| 14 | `PatientProfileServiceTest` | `com.mediassist` | **4** | 0.007s | **PASS 100%** | Patient medical profile initialization, update validation, allergy handling & uniqueness checks. |
| 15 | `PatientRecordAccessControllerTest` | `com.mediassist` | **8** | 0.372s | **PASS 100%** | Controller-level HTTP 403 FORBIDDEN_CARE_RELATIONSHIP enforcement across records, triage, and docs. |
| 16 | `RedFlagServiceTest` | `com.mediassist` | **5** | 0.018s | **PASS 100%** | Stage 1 instant regex interception for critical emergencies (FAST stroke, chest pain, anaphylaxis) raising 115 alerts. |
| 17 | `SecurityHardeningTest` | `com.mediassist` | **10** | 0.343s | **PASS 100%** | 5-attempt brute-force 15-minute account lockout, JWT signature validation, and RBAC boundary hardening. |
| 18 | `TriageServiceTest` | `com.mediassist` | **6** | 0.081s | **PASS 100%** | Multi-turn triage assessment, SBAR extraction, `ClinicalSafetyGuardrailService` zero-prescription sanitization, OOD doctor-matching suppression, and history persistence. |
| 19 | `TwoLayerCacheServiceTest` | `com.mediassist` | **4** | 0.062s | **PASS 100%** | L1 Caffeine (<1ms) + L2 Redis (1-3ms) XFetch stampede protection and cache eviction correctness. |
| 20 | `AiModelRouterTest` | `com.mediassist.ai` | **5** | 1.112s | **PASS 100%** | Hedged multi-LLM routing across Gemini Flash (`gemini-3.8-flash`), OpenRouter fallback pool, and Deterministic Offline Engine. |
| 21 | `AuthControllerPasswordResetTest` | `com.mediassist.controller` | **5** | 0.230s | **PASS 100%** | Anti-User Enumeration HTTP responses and SHA-256 reset token endpoint validation. |
| 22 | `ConsultationControllerTest` | `com.mediassist.controller` | **4** | 0.098s | **PASS 100%** | Telehealth room join/leave/start, message pagination, and WebRTC signaling REST endpoints. |
| 23 | `StorageControllerTest` | `com.mediassist.controller` | **8** | 0.057s | **PASS 100%** | Multipart avatar, doctor license, and general upload validation + local fallback file serving. |
| 24 | `SystemConfigControllerTest` | `com.mediassist.controller` | **3** | 0.114s | **PASS 100%** | Runtime toggle between Online Neural AI and Offline Feature Hashing simulation + vector re-sync. |
| 25 | `AppointmentMailPrivacyTest` | `com.mediassist.mail` | **4** | 0.681s | **PASS 100%** | Privacy-by-Design guarantee verifying zero PHI/clinical notes appear in booked/cancelled emails. |
| 26 | `EmailServiceTest` | `com.mediassist.mail` | **6** | 0.084s | **PASS 100%** | Project Loom Virtual Thread @Async('mailExecutor') HTML email rendering and SMTP delivery. |
| 27 | `MailNotificationListenerTest` | `com.mediassist.mail` | **10** | 0.244s | **PASS 100%** | Domain event listeners for password reset, password change, verification, booking, cancellation, and payment. |
| 28 | `MailTransactionPhaseTest` | `com.mediassist.mail` | **3** | 0.513s | **PASS 100%** | Strict AFTER_COMMIT transactional boundary test ensuring rolled-back DB work never dispatches phantom emails. |
| 29 | `StripePaymentGatewayTest` | `com.mediassist.payment` | **8** | 0.443s | **PASS 100%** | Stripe multi-mode (`REAL`/`MOCK`/Sandbox), VND zero-decimal handling, webhook signature & refund verification. |
| 30 | `AdminVettingServiceTest` | `com.mediassist.service` | **19** | 0.169s | **PASS 100%** | Doctor CCHN credential vetting approval/rejection (`V25` fields), audit trail logging, and user status lock guards. |
| 31 | `AuthServiceDoctorRegistrationTest` | `com.mediassist.service` | **2** | 0.012s | **PASS 100%** | Multipart doctor registration with CCHN license document upload & `PENDING_VERIFICATION` initialization. |
| 32 | `AuthServiceEmailVerificationTest` | `com.mediassist.service` | **19** | 0.050s | **PASS 100%** | 24-hour email token verification, idempotent confirmation, 60s/5-per-hr rate limits, and PATIENT gate enforcement. |
| 33 | `AuthServicePasswordResetTest` | `com.mediassist.service` | **10** | 0.015s | **PASS 100%** | SHA-256 token hashing (V21), single-use redemption, 30-min expiration, and BCrypt password update. |
| 34 | `ClinicalOntologyServiceTest` | `com.mediassist.service` | **8** | 0.064s | **PASS 100%** | Sub-30ms L1 Caffeine cached lookup of WHO ICD-10 (7603/QD-BYT) and LOINC lab indicators (3280/QD-BYT). |
| 35 | `ClinicalQueryDefenseEngineTest` | `com.mediassist.service` | **5** | 0.007s | **PASS 100%** | 5-Stage Query Defense: `Pattern.UNICODE_CHARACTER_CLASS` Vietnamese teen-code normalization, NegEx negation splitting, and OOD filtering. |
| 36 | `ClinicalRagServiceTest` | `com.mediassist.service` | **3** | 0.044s | **PASS 100%** | Clinical Retrieval-Augmented Generation prompt grounding, zero-prescription guardrail, and structured SBAR synthesis. |
| 37 | `ClinicalSafetyGuardrailServiceTest` | `com.mediassist.service` | **6** | 0.017s | **PASS 100%** | Layer 2 zero-prescription & dosage sanitization across patient triage advice and clarifying questions. |
| 38 | `ConsultationServiceTest` | `com.mediassist.service` | **8** | 0.125s | **PASS 100%** | Hybrid telehealth room authorization, session lifecycle, STOMP/REST chat persistence, and WebRTC signaling. |
| 39 | `MedicalDocumentFileAccessServiceTest` | `com.mediassist.service` | **11** | 0.022s | **PASS 100%** | Care-relationship authorization check and 15-minute HMAC signed Supabase URL generation. |
| 40 | `PatientAccessGuardTest` | `com.mediassist.service` | **6** | 0.011s | **PASS 100%** | BOLA/IDOR prevention requiring active patient-doctor CARE_RELATIONSHIP plus VIEW_PATIENT_RECORD audit logging. |
| 41 | `PaymentServiceTest` | `com.mediassist.service` | **17** | 0.149s | **PASS 100%** | PaymentGatewayRouter routing to StripePaymentGateway & MockPaymentGateway, Stripe webhook signature check, idempotency, transaction cancel, and EmailVerificationGuard. |
| 42 | `SecurityRateLimiterEmailFlowTest` | `com.mediassist.service` | **3** | 0.008s | **PASS 100%** | Redis & bounded in-memory sliding window rate limiter for password reset & verification emails. |
| 43 | `SupabaseStorageServiceTest` | `com.mediassist.service` | **15** | 0.022s | **PASS 100%** | Private S3 bucket uploads, `FileUploadResult`, `sb_secret_` vs `service_role` auth headers, V20 object-key paths, signed URL TTL, and local fallback. |
| — | **TOTAL BACKEND SUITE (43 Test Classes)** | `com.mediassist.*` | **368** | **26.497s** | **100% PASS** | **0 Failures, 0 Errors, 0 Skipped (`mvn -f backend/pom.xml test` BUILD SUCCESS)** |

#### 4.2 Frontend Strict TypeScript Build, Playwright E2E & k6 Performance Benchmarks

- **Frontend Production Build (`cd frontend && npm run build`):** `tsc && vite build` transformed **2,338 modules** cleanly in **7.05s** with **0 TypeScript errors** (stamped verification evidence `EV-04` in Section 4.4).

| Benchmark Metric / Verification Suite | Measured Result | Architectural Target | Status |
| :--- | :---: | :---: | :---: |
| **k6 500-VU Sustained Throughput** | **6,447 req/s** (`196,532` requests) | > 2,000 req/s | **PASS** |
| **k6 HTTP Failure Rate Under 500 VUs** | **0.00% Error** (`330 MB` JVM RSS) | < 0.50% | **PASS** |
| **Two-Layer Cache Hit Ratio** | **95.03%** (`L1 Caffeine 1.80ms` vs `L2 Redis 7.50ms`) | > 85% | **PASS** |
| **pgvector HNSW Semantic Search** (`m=24, ef=128`) | **< 45ms P95** across 1536-d verified profiles | < 150ms | **PASS** |
| **Playwright E2E Patient -> Doctor -> Admin -> Payment Suite** | **63 Passed**, 2 Strict Locator Failures (`admin-actions.spec.ts:70`, `auth.spec.ts:50`), 32 UX-Audit Skipped (`1.0m`) | Core Suites Pass | **63/65 Executed** |
| **Dedicated Payment & Auto-Refund E2E (`payment-refund.spec.ts`)** | **5/5 Passed** (`TC-PAY-01..04`, `TC-REFUND-01` in `11.4s`) + **52/52** Backend Payment/Refund/Booking PASS | 100% Payment/Refund | **PASS (100%)** |

#### 4.3 Complete 49-Use-Case Requirements Traceability Matrix (RTM 1-to-1)

| Use Case ID | Name | Controller & Primary Endpoint | Frontend Route & Page | Database Table & Flyway | Test Class |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **UC-COMM-01** | Sign In | `AuthController` `POST /api/v1/auth/login` | `/login` (`LoginPage.tsx`) | `users` (V1) | `AuthServiceTest.java` |
| **UC-COMM-02** | Sign Out | `AuthController` `POST /api/v1/auth/logout` | `Tất cả layouts (AdminLayout` (`Navbar / Sidebar Logout Button`) | `users` (V1) | `AuthServiceTest.java` |
| **UC-COMM-03** | Change Password | `AuthController` `POST /api/v1/auth/reset-password` | `/reset-password` (`ResetPasswordPage.tsx`) | `users` (V1) | `AuthServicePasswordResetTest.java` |
| **UC-COMM-04** | View & Update Patient Profile | `PatientProfileController` `GET /api/v1/patient/profile` | `/patient` (`PatientDashboard.tsx (Tab Hồ sơ bệnh án)`) | `patient_profiles` (V1) | `PatientProfileServiceTest.java` |
| **UC-COMM-05** | Forgot Password & Token Hash Reset | `AuthController` `POST /api/v1/auth/forgot-password` | `/forgot-password` (`ForgotPasswordPage.tsx`) | `password_reset_tokens` (V16) | `AuthServicePasswordResetTest.java` |
| **UC-COMM-06** | Email Verification Gate | `AuthController` `POST /api/v1/auth/verify-email` | `/verify-email` (`VerifyEmailPage.tsx`) | `email_verification_tokens` (V22) | `AuthServiceEmailVerificationTest.java` |
| **UC-PAT-01** | Conversational AI Symptom Triage | `TriageController` `POST /api/v1/triage/assess` | `/patient/triage` (`SymptomTriagePage.tsx`) | `triage_sessions` (V1) | `TriageServiceTest.java` |
| **UC-PAT-02** | 5-Stage Clinical Query Defense Screening | `TriageController, MedicalDocumentController` `POST /api/v1/triage/assess (Interception Layer)` | `/patient/triage` (`SymptomTriagePage.tsx`) | `specialties` (V1) | `ClinicalQueryDefenseEngineTest.java` |
| **UC-PAT-03** | Semantic Doctor Search via pgvector HNSW | `TriageController, DoctorController` `GET /api/v1/triage/search/semantic` | `/patient/doctors` (`DoctorSearchPage.tsx`) | `doctor_profiles` (V1) | `DoctorSemanticSearchServiceTest.java` |
| **UC-PAT-04** | View Doctor Details & Available Slots | `DoctorController` `GET /api/v1/doctors/{id}` | `/patient/doctors` (`DoctorSearchPage.tsx`) | `doctor_profiles` (V1) | `DoctorServiceTest.java` |
| **UC-PAT-05** | Upload Medical Document & Vision OCR | `MedicalDocumentController` `POST /api/v1/documents/analyze` | `/patient/documents` (`DocumentSummarizerPage.tsx`) | `medical_documents` (V4) | `MedicalDocumentAnalysisServiceTest.java` |
| **UC-PAT-06** | Inspect Extracted Biomarkers & LOINC Codes | `MedicalDocumentController` `GET /api/v1/documents/{id}/analysis` | `/patient/documents` (`DocumentSummarizerPage.tsx`) | `medical_documents` (V4) | `MedicalDocumentAnalysisServiceTest.java` |
| **UC-PAT-07** | Download Document File via 15-Minute Signed URL | `MedicalDocumentController` `GET /api/v1/documents/{id}/signed-url` | `/patient/documents` (`DocumentSummarizerPage.tsx`) | `medical_documents` (V20) | `MedicalDocumentFileAccessServiceTest.java` |
| **UC-PAT-08** | Purchase AI Analysis Quota | `MedicalDocumentController, PaymentController` `GET /api/v1/documents/quota` | `/patient/documents` (`DocumentSummarizerPage.tsx (Nạp lượt phân tích)`) | `users` (V4) | `MedicalDocumentAnalysisServiceTest.java` |
| **UC-PAT-09** | Book In-Clinic Appointment & Slot Reservation | `AppointmentController` `POST /api/v1/appointments` | `/patient/doctors` (`DoctorSearchPage.tsx`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-PAT-10** | Process Payment via Stripe Sandbox / Mock VietQR | `PaymentController` `POST /api/v1/payments/checkout` | `/payment/success` (`PaymentSuccessPage.tsx`) | `payment_transactions` (V13) | `PaymentServiceTest.java` |
| **UC-PAT-11** | View Electronic Encounter Slip & Admission STT | `AppointmentController` `GET /api/v1/appointments/{id}/ticket` | `/patient` (`PatientDashboard.tsx`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-PAT-12** | View Patient Appointment History | `AppointmentController` `GET /api/v1/appointments/my` | `/patient` (`PatientDashboard.tsx (Tab Lịch hẹn)`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-PAT-13** | Patient Check-In for In-Clinic Appointment | `AppointmentController` `PATCH /api/v1/appointments/{id}/check-in` | `/doctor` (`DoctorDashboard.tsx`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-PAT-14** | Reschedule Active Appointment | `AppointmentController` `PATCH /api/v1/appointments/{id}/reschedule` | `/patient` (`PatientDashboard.tsx (Action Đổi lịch)`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-PAT-15** | Cancel Appointment with Automated Policy Refund | `AppointmentController` `PATCH /api/v1/appointments/{id}/status` | `/patient` (`PatientDashboard.tsx (Action Hủy lịch)`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-PAT-16** | Submit Doctor Review and Rating | `DoctorReviewController` `POST /api/v1/appointments/{id}/review` | `/patient` (`PatientDashboard.tsx`) | `doctor_reviews` (V17) | `DoctorReviewServiceTest.java` |
| **UC-PAT-17** | View Patient Triage History | `TriageController` `GET /api/v1/triage/history` | `/patient/triage` (`SymptomTriagePage.tsx (Tab Lịch sử tư vấn)`) | `triage_sessions` (V1) | `TriageServiceTest.java` |
| **UC-PAT-18** | De-identify Medical PII in Text | `MedicalPiiController` `POST /api/v1/pii/deidentify` | `/patient/documents` (`DocumentSummarizerPage.tsx (Bảo vệ PII trước khi gửi AI)`) | `N/A (Stateless Memory)` (N/A) | `MedicalPiiServiceTest.java` |
| **UC-DOC-01** | View Doctor Workstation Dashboard & Stats | `DoctorController` `GET /api/v1/doctors/me/stats` | `/doctor` (`DoctorDashboard.tsx`) | `doctor_profiles` (V1) | `DoctorServiceTest.java` |
| **UC-DOC-02** | Configure Doctor Schedule Slots | `DoctorController` `GET /api/v1/doctors/me/schedules` | `/doctor/profile` (`DoctorProfilePage.tsx`) | `doctor_schedule_slots` (V1) | `DoctorServiceTest.java` |
| **UC-DOC-03** | View Daily Patient Queue & Call Next Patient | `DoctorController` `GET /api/v1/doctors/me/patients` | `/doctor` (`DoctorDashboard.tsx`) | `doctor_profiles` (V1) | `DoctorServiceTest.java` |
| **UC-DOC-04** | Pre-Encounter Split-Screen Clinical Inspection | `MedicalDocumentController, TriageController` `GET /api/v1/documents/{id}/file` | `/doctor` (`DoctorDashboard.tsx (Split View)`) | `medical_documents` (V20) | `MedicalDocumentFileAccessServiceTest.java` |
| **UC-DOC-05** | Access Patient Records via PatientAccessGuard | `AppointmentController, PatientProfileController, MedicalDocumentController` `GET /api/v1/appointments/patient/{patientId}` | `/doctor/patients` (`DoctorPatientRecordsPage.tsx`) | `appointments` (V1) | `PatientAccessGuardTest.java` |
| **UC-DOC-06** | Autocomplete Diagnosis with WHO ICD-10 | `ClinicalOntologyController` `GET /api/v1/clinical/ontology/icd10` | `/doctor` (`DoctorDashboard.tsx (Modal Kết thúc ca khám)`) | `N/A (In-Memory Caffeine L1 + QĐ 7603/QĐ-BYT)` (V23) | `ClinicalOntologyServiceTest.java` |
| **UC-DOC-07** | Autocomplete Lab Indicators with LOINC | `ClinicalOntologyController` `GET /api/v1/clinical/ontology/lab-indicators` | `/doctor` (`DoctorDashboard.tsx`) | `N/A (In-Memory Caffeine L1)` (N/A) | `ClinicalOntologyServiceTest.java` |
| **UC-DOC-08** | Complete Clinical Encounter & Record EMR | `AppointmentController` `POST /api/v1/appointments/{id}/complete-clinical` | `/doctor` (`DoctorDashboard.tsx (Modal Khám lâm sàng)`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-DOC-09** | Schedule In-Clinic Follow-up Visit | `AppointmentController` `POST /api/v1/appointments/follow-up` | `/doctor` (`DoctorDashboard.tsx (Form Hẹn tái khám)`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-DOC-10** | Doctor Cancel Appointment with 100% Refund | `AppointmentController` `PATCH /api/v1/appointments/{id}/status` | `/doctor` (`DoctorDashboard.tsx (Action Hủy ca khám)`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-DOC-11** | View Patient Reviews & Ratings | `DoctorReviewController` `GET /api/v1/doctors/{doctorId}/reviews` | `/doctor/profile` (`DoctorProfilePage.tsx`) | `doctor_reviews` (V17) | `DoctorReviewServiceTest.java` |
| **UC-DOC-12** | Update Doctor Profile & Biography | `DoctorController` `PUT /api/v1/doctors/me/profile` | `/doctor/profile` (`DoctorProfilePage.tsx`) | `doctor_profiles` (V1) | `DoctorServiceTest.java` |
| **UC-DOC-13** | Export Medical Record & Prescription PDF | `MedicalDocumentController, AppointmentController` `GET /api/v1/documents/sample-random-pdf` | `/doctor` (`DoctorDashboard.tsx`) | `appointments` (V1) | `MeddiesPdfGeneratorServiceTest.java` |
| **UC-DOC-14** | Manage Assigned Clinical Specialties | `SpecialtyController, DoctorController` `GET /api/v1/specialties` | `/doctor/profile` (`DoctorProfilePage.tsx`) | `specialties` (V1) | `DoctorServiceTest.java` |
| **UC-ADM-01** | View Executive Statistics & Overview | `AdminController, HealthController` `GET /api/v1/admin/stats` | `/admin` (`AdminDashboard.tsx`) | `users` (V1) | `AdminVettingServiceTest.java` |
| **UC-ADM-02** | Monitor AI Token Usage & FinOps | `AdminController` `GET /api/v1/admin/ai-usage` | `/admin` (`AdminDashboard.tsx (Card FinOps AI Analytics)`) | `ai_token_usage` (V18) | `AiUsageAnalyticsServiceTest.java` |
| **UC-ADM-03** | Toggle System-wide AI Provider & Fallback Mode | `SystemConfigController` `GET /api/v1/system/ai-mode` | `/admin` (`AdminDashboard.tsx (Công tắc AI Engine Switcher)`) | `doctor_profiles` (V10) | `SystemConfigControllerTest.java` |
| **UC-ADM-04** | Sync Doctor Vector Embeddings | `AdminController, SystemConfigController` `POST /api/v1/admin/doctors/sync-vectors` | `/admin/doctors` (`DoctorManagementPage.tsx (Nút Đồng bộ Vector)`) | `doctor_profiles` (V10) | `EmbeddingServiceTest.java` |
| **UC-ADM-05** | Vet & Approve Doctor CCHN License | `AdminController` `GET /api/v1/admin/doctors/pending` | `/admin/doctors` (`DoctorManagementPage.tsx`) | `doctor_profiles` (V1) | `AdminVettingServiceTest.java` |
| **UC-ADM-06** | Manage Doctor Directory | `AdminController` `GET /api/v1/admin/doctors` | `/admin/doctors` (`DoctorManagementPage.tsx`) | `doctor_profiles` (V1) | `DoctorServiceTest.java` |
| **UC-ADM-07** | User Access Control & Account Locking | `AdminController` `GET /api/v1/admin/users` | `/admin/users` (`UserManagementPage.tsx`) | `users` (V1) | `SecurityHardeningTest.java` |
| **UC-ADM-08** | Manage Clinical Specialties & Taxonomy | `AdminController, SpecialtyController` `GET /api/v1/specialties` | `/admin/specialties` (`SpecialtyManagementPage.tsx`) | `specialties` (V1) | `DoctorServiceTest.java` |
| **UC-ADM-09** | Supervise Appointments & Force Cancel | `AdminController` `GET /api/v1/admin/appointments` | `/admin/appointments` (`AppointmentSupervisionPage.tsx`) | `appointments` (V1) | `AppointmentServiceTest.java` |
| **UC-ADM-10** | Supervise AI Triage Sessions | `AdminController` `GET /api/v1/admin/triage-sessions` | `/admin/triage` (`TriageSupervisionPage.tsx`) | `triage_sessions` (V1) | `TriageServiceTest.java` |
| **UC-ADM-11** | View Security Audit Logs & IDOR Records | `AdminController` `GET /api/v1/admin/audit-logs` | `/admin/audit-logs` (`AuditLogPage.tsx`) | `audit_logs` (V1) | `PatientAccessGuardTest.java` |
| **UC-TELE-01** | Hybrid Telehealth Video & Chat Room | `ConsultationController` `GET/POST /api/v1/consultations/{id}/(room\|join\|leave\|start\|messages\|signal)` + STOMP | `/consultation/:id` (`ConsultationPage.tsx`, `TelehealthRoomModal.tsx`, `ConsultationChatPanel.tsx`) | `appointments`, `consultation_messages` (V26) | `ConsultationServiceTest.java`, `ConsultationControllerTest.java` |
| **UC-STOR-01** | Multipart Avatar & CCHN License Storage | `StorageController` `POST /api/v1/storage/(upload\|avatar\|doctor/license)` | `/doctor/profile`, `/login` (`DoctorProfilePage.tsx`, `DoctorRegisterForm.tsx`) | `doctor_profiles` (V25) | `StorageControllerTest.java`, `SupabaseStorageServiceTest.java` |
| **UC-PAY-02** | Stripe Checkout Sandbox & Cancel Flow | `PaymentController` `GET /api/v1/payments/config`, `POST /transactions/{code}/cancel` | `/payment/stripe-checkout` (`StripeCheckoutPage.tsx`) | `payment_transactions` (V13) | `StripePaymentGatewayTest.java`, `PaymentServiceTest.java` |
| **UC-SAFE-01** | Zero-Prescription AI Safety Guardrail | `TriageService` -> `ClinicalSafetyGuardrailService` | `/patient/triage` (`SymptomTriagePage.tsx`) | `triage_sessions` (V1) | `ClinicalSafetyGuardrailServiceTest.java`, `TriageServiceTest.java` |
| **UC-DOC-15** | Multipart Doctor Registration & V25 Vetting | `AuthController` `POST /api/v1/auth/register/doctor` (Multipart) | `/login`, `/admin/doctors` (`DoctorRegisterForm.tsx`, `DoctorManagementPage.tsx`) | `doctor_profiles` (V25) | `AuthServiceDoctorRegistrationTest.java`, `AdminVettingServiceTest.java` |

#### 4.4 Empirical Test Execution Playbook & Captured Evidence Mapped to Test Case IDs (EV-01 to EV-12b)

Every verification screenshot below is permanently stamped with a dark-navy header badge linking its **Evidence ID (`EV-01` → `EV-12b`)** directly to the corresponding **Test Case IDs (`UTC-*` / `TC-*`)** in `Report5_Unit_Test.xlsx` and `Report5_Test_Report.xlsx`. Live runs executed on this workstation (`2026-11-22`: `EV-01`, `EV-02`, `EV-06`, `EV-11`, `EV-12a`, `EV-12b`; `2026-11-20`: `EV-03`, `EV-09`, `EV-10a/b`) are paired with verified Docker/k6 integration baselines (`EV-04`, `EV-05`, `EV-07`, `EV-08`).

| Evidence ID | Mapped Test Case IDs (`UTC / TC`) | Verification Suite & Command | Verified Empirical Outcome | Status |
| :---: | :--- | :--- | :--- | :---: |
| **EV-01** | `UTC-ALL` (`43` Classes / `368` Unit Tests) | Full Backend Suite: `mvn -f backend/pom.xml test` | Live Win11 (`2026-11-28`): `Tests run: 368, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (`26.497s`) | **Captured (Live)** |
| **EV-02** | `UTC-REPORT` (`UTC-AUTH..UTC-REF` 5 Packages) | Surefire HTML Matrix: `mvn -f backend/pom.xml surefire-report:report-only` | Live Chromium capture of `backend/target/reports/surefire.html`: `368` tests, `100%` success rate | **Captured (Live)** |
| **EV-03** | `TC-SEC-01..03`, `TC-AI-01..04`, `UTC-PAY-01..14` | Targeted Clinical Defense & BOLA/IDOR Subset (`-Dtest=Clinical...`) | Live Win11 PowerShell (`2026-11-20T11:54:19+07:00`): `Tests run: 49, Failures: 0, Errors: 0, Skipped: 0`, `BUILD SUCCESS` (`4.599s`) | **Captured (Live)** |
| **EV-04** | `TC-FE-BUILD` (TypeScript Strict + Vite) | Frontend Build: `cd frontend && npm run build` | Verified baseline (`frontend_build_success.png`) + Win11 re-run (`2026-11-28`, `7.05s`): `2,338` modules, `0` TS errors | **Captured (Re-verified)** |
| **EV-05** | `TC-INFRA-01..03` (`/health/ready`, PG16, Redis) | Docker Stack & Swagger UI `:5001` | Docker baseline (`backend_health_ready.png`): `/api/v1/health/ready` `READY`, PG/Redis/TwoLayerCache `UP`, `330.06 MB` RAM | **Captured (Baseline)** |
| **EV-06** | `TC-AUTH-01..05`, `TC-DOC-02..03`, `TC-CLIN-01`, `TC-ADM-02..03` | Playwright E2E Suite (`13` Specs / `97` Definitions): `npx playwright test --project=chromium` | Live Chromium HTML report (`2026-11-22` mocked E2E baseline via `installMockApi`): `63 passed`, `2 failed` (`admin-actions.spec.ts:70`, `auth.spec.ts:50`), `32` skipped (`1.0m`) | **Captured (Live)** |
| **EV-07** | `TC-PERF-01` (500-VU Sustained Throughput) | k6 Stress Test: `k6 run tests/k6/high_load_test.js` | Docker/k6 baseline (`k6_500vu_high_load_test.png`): `196,532` reqs (`6,447.14 req/s`), `0.00%` err, `P95=2.25ms` | **Captured (Baseline)** |
| **EV-08** | `TC-PERF-02` (Two-Layer L1/L2 Cache Hit) | k6 Cache Benchmark: `k6 run tests/k6/cache_benchmark.js` | Docker/k6 baseline (`k6_cache_benchmark.png`): `95.03%` hit rate, `L1=1.80ms` vs `L2=7.50ms` (`83,737` reqs) | **Captured (Baseline)** |
| **EV-09** | `TC-AI-05` (PII), `TC-AI-06` (pgvector HNSW) | `eval_pii_guardrail.py` & `benchmark_hnsw.py` | Live PII eval (`Precision 82.72%`, `Phone 86.7%`) + pure-vector HNSW baseline (`Recall@5=41.8%`, `P95=0.88ms` prior to 12-domain WHRF + `pg_trgm` GIN fusion) | **Captured (Live + Artifact)** |
| **EV-10a** | `TC-AI-01..04` (Patient Symptom Triage & 115) | Live Clinical UI Capture (`ux-capture.spec.ts`) | Live Chromium `1440x900` render of `/patient/triage` showing disclaimer & 115 Red-Flag Shield | **Captured (Live UI)** |
| **EV-10b** | `TC-DOC-01`, `TC-ADM-01` (Doctor Desk & FinOps) | Live Clinical UI Capture (`ux-capture.spec.ts`) | Live Chromium `1440x900` renders of `/doctor` workstation & `/admin` FinOps observatory | **Captured (Live UI)** |
| **EV-11** | `UTC-PAY-01..17`, `UTC-APT-01..36` | Payment & Auto-Refund Suite: `mvn -f backend/pom.xml test "-Dtest=PaymentServiceTest,AppointmentServiceTest"` | Current branch: `53/53 PASS` (`PaymentServiceTest` 17 + `AppointmentServiceTest` 36, `AppointmentRefundService` active; `2026-11-22` baseline was `52/52` in `4.603s`) | **Captured (Live New)** |
| **EV-12a** | `TC-PAY-01` (Stripe VIP), `TC-PAY-02` (VietQR Fee) | Playwright E2E Payment Verification: `npx playwright test e2e/payment-refund.spec.ts` | Live Chromium E2E (`5/5 PASS`, `11.4s`): Digital receipt renders `99.000 ₫`, `TX-20261122-VIP01`, `STRIPE`, `COMPLETED` | **Captured (Live New)** |
| **EV-12b** | `TC-PAY-03..04` (Errors), `TC-REFUND-01` (Cancel -> Refund) | Playwright E2E Cancel/Refund Flow: `npx playwright test e2e/payment-refund.spec.ts` | Live Chromium E2E: Cancelling `PAID` booking `AP-2026-PAID1` transitions `status=CANCELLED`, `paymentStatus=REFUNDED` | **Captured (Live New)** |

##### EV-01: Full Backend Unit & Slice Test Suite (43 Classes / 368 Tests) — Maps to: UTC-ALL

```powershell
mvn -f backend/pom.xml test
```

![Figure 5.4.1 (EV-01 — Maps to: UTC-ALL): Live Windows PowerShell Verification — 368/368 Backend Unit & Slice Tests PASS (26.497s)](../docs/images/test_evidence/stamped/ev_01_mvn_328_pass.png)

*Figure 5.4.1 (EV-01 — Maps to: UTC-ALL): Live Windows PowerShell Verification — 368/368 Backend Unit & Slice Tests PASS (26.497s)*

##### EV-02: Maven Surefire HTML Report Overview — Maps to: UTC-REPORT

```powershell
mvn -f backend/pom.xml surefire-report:report-only
Start-Process (Get-ChildItem -Path backend\target -Filter "*surefire*.html" -Recurse | Select-Object -First 1).FullName
```

![Figure 5.4.2 (EV-02 — Maps to: UTC-REPORT): Rendered Maven Surefire HTML Report (`backend/target/reports/surefire.html`) — 368 Tests, 100% Success Rate](../docs/images/test_evidence/stamped/ev_02_surefire_html.png)

*Figure 5.4.2 (EV-02 — Maps to: UTC-REPORT): Rendered Maven Surefire HTML Report (`backend/target/reports/surefire.html`) — 368 Tests, 100% Success Rate*

##### EV-03: Clinical Safety & OWASP BOLA/IDOR Targeted Security Suite — Maps to: TC-SEC-01..03, TC-AI-01..04, UTC-PAY-01..14

```powershell
mvn -f backend/pom.xml test "-Dtest=ClinicalQueryDefenseEngineTest,RedFlagServiceTest,MedicalPiiServiceTest,PatientAccessGuardTest,PatientRecordAccessControllerTest,MedicalDocumentFileEndpointTest,PaymentServiceTest"
```

![Figure 5.4.3 (EV-03 — Maps to: TC-SEC-01..03, TC-AI-01..04, UTC-PAY-01..14): Live Security & Clinical Defense Subset — 49/49 Targeted Assertions PASS (4.599s)](../docs/images/test_evidence/stamped/ev_03_security_49_pass.png)

*Figure 5.4.3 (EV-03 — Maps to: TC-SEC-01..03, TC-AI-01..04, UTC-PAY-01..14): Live Security & Clinical Defense Subset — 49/49 Targeted Assertions PASS (4.599s)*

##### EV-04: Frontend Strict TypeScript Build & Vite Production Bundle — Maps to: TC-FE-BUILD

```powershell
Set-Location frontend; npm run build; Set-Location ..
```

![Figure 5.4.4 (EV-04 — Maps to: TC-FE-BUILD): Frontend Production Build (`tsc && vite build`) — 2,338 Modules Transformed, 0 TypeScript Strict Errors](../docs/images/test_evidence/stamped/ev_04_frontend_build.png)

*Figure 5.4.4 (EV-04 — Maps to: TC-FE-BUILD): Frontend Production Build (`tsc && vite build`) — 2,338 Modules Transformed, 0 TypeScript Strict Errors*

##### EV-05: Docker Infrastructure Stack, Live Backend Readiness & Swagger UI — Maps to: TC-INFRA-01..03

```powershell
docker compose up -d; docker compose ps
Invoke-RestMethod http://localhost:5001/api/v1/health/ready | ConvertTo-Json -Depth 4
Start-Process "http://localhost:5001/swagger-ui.html"
```

![Figure 5.4.5 (EV-05 — Maps to: TC-INFRA-01..03): Verified Docker Baseline Health Probe (`/api/v1/health/ready`) Showing Database/Redis/TwoLayerCache UP & 330.06 MB Loom RSS](../docs/images/test_evidence/stamped/ev_05_backend_health.png)

*Figure 5.4.5 (EV-05 — Maps to: TC-INFRA-01..03): Verified Docker Baseline Health Probe (`/api/v1/health/ready`) Showing Database/Redis/TwoLayerCache UP & 330.06 MB Loom RSS*

##### EV-06: Playwright End-to-End Automated Browser Suite (`13 Spec Files` / `97 Test Definitions`) — Maps to: TC-AUTH-01..05, TC-DOC-02..03, TC-CLIN-01, TC-ADM-02..03

```powershell
Set-Location frontend; npx playwright test --project=chromium; npx playwright show-report; Set-Location ..
```

![Figure 5.4.6 (EV-06 — Maps to: TC-E2E-01..65): Live Playwright Chromium HTML Report — 63 Passed, 2 Strict-Locator Failures (`admin-actions.spec.ts:70`, `auth.spec.ts:50`), 32 Skipped (1.0m)](../docs/images/test_evidence/stamped/ev_06_playwright_e2e.png)

*Figure 5.4.6 (EV-06 — Maps to: TC-E2E-01..65): Live Playwright Chromium HTML Report — 63 Passed, 2 Strict-Locator Failures (`admin-actions.spec.ts:70`, `auth.spec.ts:50`), 32 Skipped (1.0m)*

##### EV-07: k6 High-Load Stress Test (`500 VUs`) — Maps to: TC-PERF-01

```powershell
k6 run --env BASE_URL=http://localhost:5001 --summary-export=tests\k6\results\high_load_summary.json tests\k6\high_load_test.js
```

![Figure 5.4.7 (EV-07 — Maps to: TC-PERF-01): k6 500-VU Sustained Stress Baseline — 196,532 Requests at 6,447.14 req/s, 0.00% Failure Rate, P95 2.25 ms](../docs/images/test_evidence/stamped/ev_07_k6_500vu.png)

*Figure 5.4.7 (EV-07 — Maps to: TC-PERF-01): k6 500-VU Sustained Stress Baseline — 196,532 Requests at 6,447.14 req/s, 0.00% Failure Rate, P95 2.25 ms*

##### EV-08: k6 Two-Layer Cache Benchmark (L1 Caffeine vs L2 Redis vs Cold DB) — Maps to: TC-PERF-02

```powershell
k6 run --env BASE_URL=http://localhost:5001 --summary-export=tests\k6\results\cache_benchmark_summary.json tests\k6\cache_benchmark.js
```

![Figure 5.4.8 (EV-08 — Maps to: TC-PERF-02): k6 Two-Layer Cache Baseline — 95.03% Cache Hit Rate Across 83,737 Queries (`L1 1.80ms` vs `L2 7.50ms` vs `Cold DB 7.30ms`)](../docs/images/test_evidence/stamped/ev_08_k6_cache.png)

*Figure 5.4.8 (EV-08 — Maps to: TC-PERF-02): k6 Two-Layer Cache Baseline — 95.03% Cache Hit Rate Across 83,737 Queries (`L1 1.80ms` vs `L2 7.50ms` vs `Cold DB 7.30ms`)*

##### EV-09: pgvector HNSW Clinical Retrieval & Vietnamese PII Guardrail Benchmarks — Maps to: TC-AI-05, TC-AI-06

```powershell
python -X utf8 scripts\meddies_pipeline\eval_pii_guardrail.py
python -X utf8 scripts\meddies_pipeline\benchmark_hnsw.py --ef_search 100
```

![Figure 5.4.9 (EV-09 — Maps to: TC-AI-05, TC-AI-06): Live `eval_pii_guardrail.py` Execution Output (`Precision 82.72%`) & Saved HNSW Summary (`P95 = 0.88 ms`)](../docs/images/test_evidence/stamped/ev_09_pii_hnsw_benchmark.png)

*Figure 5.4.9 (EV-09 — Maps to: TC-AI-05, TC-AI-06): Live `eval_pii_guardrail.py` Execution Output (`Precision 82.72%`) & Saved HNSW Summary (`P95 = 0.88 ms`)*

##### EV-10: Live Clinical End-to-End UI Captures — Maps to: TC-AI-01..04, TC-DOC-01, TC-ADM-01

```powershell
Set-Location frontend; $env:UX_CAPTURE = "report7"; npx playwright test e2e/ux-capture.spec.ts --project=chromium -g "desktop PATIENT triage|desktop DOCTOR dashboard|desktop ADMIN dashboard"; Set-Location ..
```

![Figure 5.4.10a (EV-10a — Maps to: TC-AI-01..04): Live Chromium Render of Patient Symptom Triage Portal (`/patient/triage`) with Clinical Disclaimer & 115 Red-Flag Shield](../docs/images/test_evidence/stamped/ev_10a_ui_patient_triage.png)

*Figure 5.4.10a (EV-10a — Maps to: TC-AI-01..04): Live Chromium Render of Patient Symptom Triage Portal (`/patient/triage`) with Clinical Disclaimer & 115 Red-Flag Shield*

![Figure 5.4.10b (EV-10b — Maps to: TC-DOC-01, TC-ADM-01): Live Chromium Renders of Doctor Clinical Workstation (`/doctor`) & Admin FinOps Observatory (`/admin`)](../docs/images/test_evidence/stamped/ev_10b_ui_doctor_admin.png)

*Figure 5.4.10b (EV-10b — Maps to: TC-DOC-01, TC-ADM-01): Live Chromium Renders of Doctor Clinical Workstation (`/doctor`) & Admin FinOps Observatory (`/admin`)*

##### EV-11: Payment Gateway & Automated Cancellation Refund Backend Suite (`53/53 PASS`) — Maps to: UTC-PAY-01..17, UTC-APT-01..36

Prerequisite: Covers Stripe/Mock VietQR checkout initialization, webhook signature & idempotency (`PaymentServiceTest` 17/17), and appointment booking/cancellation auto-refund triggers (`AppointmentServiceTest` 36/36; `AppointmentRefundService` remains active and tested via `AppointmentServiceTest` & `AdminVettingServiceTest`):

```powershell
mvn -f backend/pom.xml test "-Dtest=PaymentServiceTest,AppointmentServiceTest"
```

![Figure 5.4.11 (EV-11 — Maps to: UTC-PAY-01..17, UTC-APT-01..36): Live Payment, Webhook Idempotency & Cancellation Auto-Refund Suite — 53/53 Assertions PASS](../docs/images/test_evidence/stamped/ev_11_payment_refund_backend.png)

*Figure 5.4.11 (EV-11 — Maps to: UTC-PAY-01..17, UTC-APT-01..36): Live Payment, Webhook Idempotency & Cancellation Auto-Refund Suite — 53/53 Assertions PASS*

##### EV-12: Playwright Payment Verification & Cancellation Auto-Refund E2E (`5/5 PASS`) — Maps to: TC-PAY-01..04, TC-REFUND-01

Prerequisite: Verifies frontend Stripe Sandbox VIP checkout receipt (`TC-PAY-01`), VietQR appointment fee receipt (`TC-PAY-02`), missing `tx` & gateway 400 error guards (`TC-PAY-03..04`), and Patient Dashboard PAID appointment cancellation transitioning to `CANCELLED` + `REFUNDED` (`TC-REFUND-01`):

```powershell
Set-Location frontend; npx playwright test e2e/payment-refund.spec.ts --project=chromium; Set-Location ..
```

![Figure 5.4.12a (EV-12a — Maps to: TC-PAY-01, TC-PAY-02): Live Chromium E2E Receipt Render at `/payment/success` Confirming Stripe VIP_MONTHLY (`99,000 VND`, `COMPLETED`)](../docs/images/test_evidence/stamped/ev_12a_payment_success.png)

*Figure 5.4.12a (EV-12a — Maps to: TC-PAY-01, TC-PAY-02): Live Chromium E2E Receipt Render at `/payment/success` Confirming Stripe VIP_MONTHLY (`99,000 VND`, `COMPLETED`)*

![Figure 5.4.12b (EV-12b — Maps to: TC-PAY-03..04, TC-REFUND-01): Live Chromium E2E Verification of Paid Appointment Cancellation & Auto-Refund Transition (`AP-2026-PAID1` -> `CANCELLED` / `REFUNDED`)](../docs/images/test_evidence/stamped/ev_12b_payment_refund_flow.png)

*Figure 5.4.12b (EV-12b — Maps to: TC-PAY-03..04, TC-REFUND-01): Live Chromium E2E Verification of Paid Appointment Cancellation & Auto-Refund Transition (`AP-2026-PAID1` -> `CANCELLED` / `REFUNDED`)*


## VI. Release Package & User Guides

### 1. Deliverable Package

All Capstone artifacts are separated cleanly into the official **7-Document FPT Capstone Template Structure** alongside executable Excel test workbooks on GitHub (`https://github.com/vinhhotff/KLTN-medical-assistant`, `develop` / `master` GitFlow tags).

| No | FPT Standard Report / Artifact | Location & Packaging Mechanism |
| :---: | :--- | :--- |
| 1 | **Report 1 – Project Charter & Plan** | [`report_1/REPORT_1_PROJECT_CHARTER_AND_PLAN.md`](../report_1/REPORT_1_PROJECT_CHARTER_AND_PLAN.md) (+ Executive Summary & Viewer) |
| 2 | **Report 2 – Requirements Analysis & Domain Model** | [`report_2/REPORT_2_REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md`](../report_2/REPORT_2_REQUIREMENTS_ANALYSIS_AND_DOMAIN_MODEL.md) |
| 3 | **Report 3 – Software Requirements Specification (SRS)** | [`report_3/REPORT_3_SRS_SOFTWARE_REQUIREMENTS_SPECIFICATION.md`](../report_3/REPORT_3_SRS_SOFTWARE_REQUIREMENTS_SPECIFICATION.md) |
| 4 | **Report 4 – Software Design Description (SDD) & DB** | [`report_4/REPORT_4_SDD_SOFTWARE_DESIGN_DOCUMENT.md`](../report_4/REPORT_4_SDD_SOFTWARE_DESIGN_DOCUMENT.md) & `DATABASE_DESIGN.md` |
| 5 | **Report 5 – Software Test Documentation + Excel Matrices** | [`report_5/REPORT_5_SOFTWARE_TEST_DOCUMENTATION.md`](../report_5/REPORT_5_SOFTWARE_TEST_DOCUMENTATION.md), `Report5_Unit_Test.xlsx` (368 tests) & `Report5_Test_Report.xlsx` (EV-01..EV-12b) |
| 6 | **Report 6 – Release Package & User Guides** | [`report_6/REPORT_6_RELEASE_PACKAGE_AND_USER_GUIDES.md`](../report_6/REPORT_6_RELEASE_PACKAGE_AND_USER_GUIDES.md) |
| 7 | **Report 7 – Final Capstone Project Report** | [`report_7/REPORT_7_FINAL_PROJECT_REPORT.md`](../report_7/REPORT_7_FINAL_PROJECT_REPORT.md) & [`docs/REPORT_7_FINAL_PROJECT_REPORT.md`](./REPORT_7_FINAL_PROJECT_REPORT.md) |
| 8 | Complete Source Code & Flyway Migrations (`V1–V26`) | `backend/` (Java 21 / Spring Boot 3.4.3), `frontend/` (React 18 / Vite 6), `backend/src/main/resources/db/migration/V1..V26` |
| 9 | Automated Test Suites & Stamped Evidence | **43** JUnit/Mockito Test Classes (`368` tests), **13** Playwright E2E specs (`97` defs), stamped PNGs in `docs/images/test_evidence/stamped/` |
| 10 | Interactive Vector Studio, Review 2 Hub & Work Log | `docs/diagrams/interactive_viewer.html`, `review_2/index.html`, `docs/WORK_LOG.md` |

### 2. Installation Guides

#### 2.1 System Requirements

##### 2.1.1 Hardware requirements

| Component | Minimum | Recommended |
| :--- | :--- | :--- |
| **Processor** | 2 vCPU (x86_64 / ARM64) | 4+ Core Modern CPU |
| **Memory (RAM)** | 4 GB | 8 GB - 16 GB |
| **Disk Space** | 10 GB free SSD | 20 GB+ SSD (for Docker images & Maven cache) |
| **Network** | Broadband Internet (4 Mbps+) | Low-latency Fiber (for external AI/Supabase/Stripe APIs) |

##### 2.1.2 Software requirements

| Tool / Runtime | Required Version | Purpose |
| :--- | :--- | :--- |
| Operating System | Windows 11, macOS 13+, or Ubuntu 22.04+ LTS | Host development / container runtime |
| Java Development Kit | JDK 21 LTS (configured in `JAVA_HOME`) | Compiles and runs Spring Boot 3.4.3 with Virtual Threads |
| Apache Maven | Maven 3.9+ | Builds backend & runs 368 Surefire tests |
| Node.js & npm | Node.js v20+ LTS & npm 10+ | Builds Vite + React 18 SPA & Playwright tests |
| Docker Desktop / Engine | Docker 24+ & Docker Compose v2 | Runs `pgvector:pg16`, Redis 7, pgweb, and Mailpit |

#### 2.2 Installation Instruction

##### 2.2.1 Infrastructure & Database (Docker Compose)

Clone the repository, copy `.env.example` to `.env`, and launch PostgreSQL `pgvector` (host port `5433`), Redis (`6379`), pgweb (`8081`), and Mailpit SMTP (`1025`/`8025`):

```bash
git clone https://github.com/vinhhotff/KLTN-medical-assistant.git
cd KLTN-medical-assistant
cp .env.example .env
docker compose up -d
```

##### 2.2.2 Back-end (Spring Boot 3.4.3 / Java 21)

Flyway (`V1` through `V26`) automatically creates all 18 3NF tables, HNSW/GIN vector indexes, telehealth `consultation_messages`, and hospital sample accounts/doctors on startup.

```bash
cd backend
mvn test              # Verify all 43 test classes (368/368 PASS)
mvn spring-boot:run   # Starts backend API & Swagger UI at http://localhost:5001/swagger-ui.html
```

##### 2.2.3 Front-end (React 18 / Vite 6)

Install npm dependencies, validate strict TypeScript compilation, and launch the Vite development server:

```bash
cd frontend
npm install
npm run build         # Verifies 2,338 modules with 0 TypeScript errors
npm run dev           # Launches React SPA at http://localhost:5173
```

### 3. User Manual

#### 3.1 Overview

MediAssist-AI organizes end-to-end healthcare delivery across four integrated operational workflows spanning Guests/Patients, Licensed Doctors, and Clinic Administrators.

#### 3.2 Workflow 1: Patient AI Symptom Triage, Red-Flag Defense & Semantic Doctor Discovery

- **Step 1 — Account Access & Verification:** Sign in at `/login` via Email/Password or one-click Google OAuth2 SSO (`/oauth2/callback`). Newly registered `PATIENT` accounts verify their email via the Mailpit/inbox link (`/verify-email`) to unlock appointment bookings and payments.

- **Step 2 — Multi-Turn Symptom Assessment (`/patient/triage`):** Enter natural Vietnamese symptoms. `ClinicalQueryDefenseEngine` immediately screens for 115 emergency red flags (`RedFlagService`), normalizes slang, isolates NegEx negations, and returns structured **SBAR summaries** alongside non-diagnostic specialist advice.

- **Step 3 — Semantic Doctor Matching & Booking (`/patient/doctors`):** Click recommended specialists or search manually via 1536-d `pgvector` HNSW + WHRF ranking. Pick a 30-minute clinic slot (`08:00-17:00`, Mon-Sat), optionally attach a lab document or triage session, confirm booking, settle via Stripe Checkout Sandbox / Mock VietQR (`/payment/success`), and download the **QR E-Admission Ticket** (`STT xx`) on `/patient`.

#### 3.3 Workflow 2: Multimodal Medical Document OCR, LOINC Interpretation & Quota Management

- **Step 1 — Document Ingestion & PII Safety (`/patient/documents`):** Upload up to 5 PDF/PNG/JPEG lab panels (`<= 10MB` each) or download an anonymized synthetic test slip via **Sample Random PDF** (`MeddiesPdfGeneratorService`). Optional PII redaction (`/api/v1/pii/deidentify`) strips CCCD/phone identifiers before AI inference.

- **Step 2 — Biomarker & LOINC Analysis:** Inspect color-coded abnormal indicators aligned to LOINC (`3280/QD-BYT`), read plain-language clinical explanations, and retrieve private S3 originals securely via temporary 15-minute signed URLs.

- **Step 3 — Quota & MediPass VIP Fulfillment:** Check remaining `scan_quota` (`GET /api/v1/documents/quota`), compare packages (`BASIC_5`, `VIP_MONTHLY`), and complete checkout seamlessly via Stripe Sandbox or Mock VietQR.

#### 3.4 Workflow 3: Doctor Clinical Workstation, Split-Screen Inspection & EMR ICD-10 Prescription

- **Step 1 — Daily Queue & Call-Next (`/doctor`):** Review live daily KPI cards and advance waiting patients via **Call Next Patient** (automatically prioritizing `CHECKED_IN` patients ahead of `SCHEDULED`).

- **Step 2 — Split-Screen Pre-Check & Guarded History (`/doctor/patients`):** Inspect attached patient SBAR summaries and signed lab scans side-by-side. Every historical lookup enforces `PatientAccessGuard` (`CARE_RELATIONSHIP`) and logs an immutable `VIEW_PATIENT_RECORD` entry.

- **Step 3 — Structured Encounter Completion:** Enter vital signs (`BP`, `HR`, `SpO2`, `Temp`, `BMI`), select standardized **WHO ICD-10** diagnoses via `< 30ms` autocomplete (`icd_code`, `icd_version`), add medications to `prescription_json` (with patient allergy warnings visible), lock the EMR, and schedule follow-up appointments directly.

#### 3.5 Workflow 4: Admin Enterprise Governance, CCHN Vetting, AI FinOps & Security Audit

- **Step 1 — Observability & AI Engine Toggle (`/admin`):** Monitor platform KPIs, inspect Recharts token consumption & USD/VND FinOps spend charts (`ai_token_usage`), and toggle **Online Neural AI** vs **Simulated Offline Feature Hashing** (`/api/v1/system/ai-mode/toggle`) with batch vector re-sync.

- **Step 2 — CCHN Vetting & Directory Control (`/admin/doctors`, `/admin/users`, `/admin/specialties`):** Review pending doctor credentials (`/pending`), approve/reject licenses (`/vet`), manage user lock status/RBAC roles, and curate hospital specialties with automatic L1/L2 cache eviction.

- **Step 3 — Clinical Supervision & Security Audit (`/admin/appointments`, `/admin/triage`, `/admin/audit-logs`):** Intervene in conflicted bookings with automated refund, review anonymized `EMERGENCY` triage alerts, and audit all sensitive access traces in `audit_logs`.

---

*End of Report 7 — MediAssist-AI Capstone Final Project Report (`FPTU-KLTN-2026-MEDIASSIST`).*
