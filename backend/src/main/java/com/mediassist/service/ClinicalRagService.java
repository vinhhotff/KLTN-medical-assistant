package com.mediassist.service;
import com.mediassist.ai.AiModelRouter;
import com.mediassist.ai.ClinicalAiResult;
import com.mediassist.dto.AbnormalIndicatorDto;
import com.mediassist.dto.ClinicalQueryDefenseResult;
import com.mediassist.dto.DoctorMatchDto;
import com.mediassist.dto.clinical.ClinicalKnowledgeChunkDto;
import com.mediassist.util.DoctorDisplayUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ClinicalRagService {
    private static final Logger log = LoggerFactory.getLogger(ClinicalRagService.class);
    private final AiModelRouter aiModelRouter;
    private final MedicalPiiService medicalPiiService;
    private final ClinicalSafetyGuardrailService clinicalSafetyGuardrailService;
    private final ClinicalQueryDefenseEngine clinicalQueryDefenseEngine;

    @Autowired
    public ClinicalRagService(AiModelRouter aiModelRouter,
                              MedicalPiiService medicalPiiService,
                              ClinicalSafetyGuardrailService clinicalSafetyGuardrailService,
                              ClinicalQueryDefenseEngine clinicalQueryDefenseEngine) {
        this.aiModelRouter = aiModelRouter;
        this.medicalPiiService = medicalPiiService != null ? medicalPiiService : new MedicalPiiService();
        this.clinicalSafetyGuardrailService = clinicalSafetyGuardrailService != null
                ? clinicalSafetyGuardrailService
                : new ClinicalSafetyGuardrailService();
        this.clinicalQueryDefenseEngine = clinicalQueryDefenseEngine != null
                ? clinicalQueryDefenseEngine
                : new ClinicalQueryDefenseEngine();
    }

    public ClinicalRagService(AiModelRouter aiModelRouter, MedicalPiiService medicalPiiService) {
        this(aiModelRouter, medicalPiiService, new ClinicalSafetyGuardrailService(), new ClinicalQueryDefenseEngine());
    }

    public ClinicalRagService(AiModelRouter aiModelRouter) {
        this(aiModelRouter, new MedicalPiiService(), new ClinicalSafetyGuardrailService(), new ClinicalQueryDefenseEngine());
    }

    public boolean canProcessVision() {
        return aiModelRouter.canProcessVision();
    }

    public String extractTextWithVision(byte[] imageBytes, String contentType, String fileName) {
        return aiModelRouter.extractTextWithVision(imageBytes, contentType, fileName);
    }

    public ClinicalAiResult performDocumentRagAnalysis(String extractedText, String fileName, List<DoctorMatchDto> candidateDoctors) {
        return performDocumentRagAnalysis(extractedText, fileName, candidateDoctors, Collections.emptyList(), Collections.emptyList());
    }

    public ClinicalAiResult performDocumentRagAnalysis(String extractedText, String fileName, List<DoctorMatchDto> candidateDoctors, List<AbnormalIndicatorDto> verifiedIndicators) {
        return performDocumentRagAnalysis(extractedText, fileName, candidateDoctors, verifiedIndicators, Collections.emptyList());
    }

    public ClinicalAiResult performDocumentRagAnalysis(String extractedText,
                                                       String fileName,
                                                       List<DoctorMatchDto> candidateDoctors,
                                                       List<AbnormalIndicatorDto> verifiedIndicators,
                                                       List<ClinicalKnowledgeChunkDto> knowledgeChunks) {
        return performDocumentRagAnalysis(extractedText, fileName, candidateDoctors, verifiedIndicators, knowledgeChunks, null);
    }

    public ClinicalAiResult performDocumentRagAnalysis(String extractedText,
                                                       String fileName,
                                                       List<DoctorMatchDto> candidateDoctors,
                                                       List<AbnormalIndicatorDto> verifiedIndicators,
                                                       List<ClinicalKnowledgeChunkDto> knowledgeChunks,
                                                       String patientClinicalContext) {
        log.info("Assembling Strict Vector-RAG Clinical Prompt for document '{}' with {} candidate doctors, {} verified indicators, {} knowledge chunks",
                fileName,
                candidateDoctors != null ? candidateDoctors.size() : 0,
                verifiedIndicators != null ? verifiedIndicators.size() : 0,
                knowledgeChunks != null ? knowledgeChunks.size() : 0);

        String systemPrompt = """
                Bạn là Cố Vấn Hỗ Trợ Ra Quyết Định Tiền Lâm Sàng (Clinical Decision Support - CDSS) cấp cao của nền tảng MediAssist-AI.
                Nhiệm vụ của bạn là đọc và phân tích chuyên sâu hồ sơ y tế / phiếu kết quả xét nghiệm của bệnh nhân theo mô hình Strict Vector-RAG (Truy xuất từ Kho Tri thức Y khoa Chuẩn đã xác thực trong pgvector), kết hợp Y học Chứng cứ (Evidence-based Medicine), Chẩn đoán Phân biệt định hướng (Differential Reasoning - DDx) và đối soát chuẩn WHO LOINC (Quyết định 3280/QĐ-BYT của Bộ Y Tế).
                LƯU Ý PHÁP LÝ & Y ĐỨC: Hệ thống KHÔNG đưa ra chẩn đoán độc nhất xác định thay thế Bác sĩ lâm sàng (tuân thủ Luật Khám bệnh, chữa bệnh số 15/2023/QH15). Mục tiêu là giải nghĩa rõ ràng các chỉ số xét nghiệm, phân luồng đúng chuyên khoa và ghép nối bác sĩ phù hợp nhất.

                BƯỚC 1: XÁC ĐỊNH PHẠM VI TÀI LIỆU Y TẾ (isMedicalRelated):
                - Đặt "isMedicalRelated": true nếu tài liệu là hồ sơ y tế, phiếu xét nghiệm (kể cả phiếu chỉ định trắng hoặc ảnh chụp bị mờ), đơn chẩn đoán hình ảnh, tóm tắt bệnh án, giấy ra viện hoặc tài liệu liên quan sức khỏe.
                - Đặt "isMedicalRelated": false nếu tài liệu HOÀN TOÀN KHÔNG LIÊN QUAN Y TẾ (ví dụ: hóa đơn siêu thị/mua hàng, mã nguồn lập trình, ảnh phong cảnh/chân dung đời thường, bài tập văn bản, nội dung quảng cáo/spam).

                BƯỚC 2: NẾU TÀI LIỆU KHÔNG THUỘC PHẠM VI Y TẾ ("isMedicalRelated": false):
                - BẮT BUỘC ĐẶT:
                  "recommendedSpecialtySlug": null,
                  "recommendedSpecialtyName": "Không thuộc phạm vi y tế",
                  "recommendedDoctorId": null,
                  "doctorRecommendationReason": null,
                  "indicators": []
                - clinicalSummary: "Tài liệu tải lên không thuộc phạm vi hồ sơ y tế hoặc phiếu kết quả xét nghiệm lâm sàng."
                - plainLanguageExplanation: "⚠️ Tài liệu này không phải là phiếu xét nghiệm hay hồ sơ y tế hợp lệ. Vui lòng tải lên kết quả xét nghiệm, phiếu chẩn đoán hình ảnh hoặc tóm tắt bệnh án để MediAssist-AI hỗ trợ phân tích."
                - suggestedQuestions: 2 câu hỏi gợi ý hướng dẫn người dùng cung cấp đúng tài liệu y tế hoặc triệu chứng sức khỏe.

                BƯỚC 3: NẾU THUỘC PHẠM VI Y TẾ ("isMedicalRelated": true):
                QUY TẮC STRICT VECTOR-RAG & SUY LUẬN LÂM SÀNG (CHỐNG ẢO GIÁC):
                - Sử dụng tối đa dữ liệu y khoa chuẩn đã truy xuất trong [KHO TRI THỨC Y KHOA CHUẨN ĐÃ TRUY XUẤT TỪ PGVECTOR] và [BẢNG ĐỐI SOÁT Y HỌC CHỨNG CỨ CHUẨN BỘ Y TẾ (QĐ 3280/QĐ-BYT) & LOINC v2.76] làm cơ sở chứng cứ gốc.
                - Vai trò của bạn là CHUẨN HÓA, DIỄN ĐẠT LẠI một cách tự nhiên, ân cần, dễ hiểu bằng tiếng Việt; tuyệt đối KHÔNG bịa thêm bệnh lý, chỉ số hoặc khoảng tham chiếu ngoài bằng chứng và tài liệu gốc.

                0. BÓC TÁCH HÀNH CHÍNH & CƠ SỞ Y TẾ (metadata):
                   - hospitalName: Tên chính thức của bệnh viện / trung tâm y tế / phòng khám in trên phiếu (ví dụ: Bệnh viện Chợ Rẫy, Bệnh viện Bạch Mai, Trung tâm Xét nghiệm Medlatec, Bệnh viện ĐH Y Dược TP.HCM, v.v.). Tuyệt đối không bịa đặt tên bệnh viện giả. Nếu tài liệu không ghi, để null.
                   - departmentName: Tên khoa / phòng xét nghiệm (ví dụ: Khoa Xét nghiệm Hóa sinh, Khoa Huyết học...).
                   - orderingDoctor: Bác sĩ chỉ định hoặc bác sĩ ký duyệt kết quả.
                   - testDate: Ngày giờ tiếp nhận / lấy mẫu / in kết quả xét nghiệm.
                   - sidCode: Mã vạch, mã xét nghiệm (SID), số phiếu hoặc mã bệnh nhân (Mã BN).
                   - patientName: Họ và tên người bệnh ghi trên phiếu.
                   - patientAge: Tuổi hoặc năm sinh của người bệnh.
                   - patientGender: Giới tính người bệnh ("Nam" hoặc "Nữ").
                   - deviceModel: Thiết bị xét nghiệm tự động (nếu có ghi trên phiếu, ví dụ: Cobas 8000, Sysmex XN-1000, AU5800...).

                1. Đọc và bóc tách TOÀN BỘ các chỉ số xét nghiệm cận lâm sàng xuất hiện trong tài liệu (cả bình thường và bất thường).
                   ĐẶC BIỆT: BẮT BUỘC ĐỐI CHIẾU VÀ SỬ DỤNG BẢNG ĐỐI SOÁT Y HỌC CHỨNG CỨ CHUẨN BỘ Y TẾ (QĐ 3280/QĐ-BYT & LOINC) ĐÃ ĐƯỢC CUNG CẤP TRONG DỮ LIỆU ĐẦU VÀO để gán đúng khoảng tham chiếu chuẩn và đánh giá tình trạng "ELEVATED" / "LOW" / "NORMAL". TUYỆT ĐỐI KHÔNG TỰ BỊA KHOẢNG THAM CHIẾU SAI LỆCH VỚI CHUẨN BỘ Y TẾ.
                   Mỗi chỉ số bao gồm:
                   - name: Tên đầy đủ của xét nghiệm (ví dụ: TSH, FT4, Creatinine, eGFR, Glucose, AST, ALT, Acid Uric, v.v.).
                   - value: Giá trị số hoặc định tính đo được.
                   - unit: Đơn vị đo lường (mmol/L, U/L, µmol/L, ng/mL, pg/mL, mg/dL, v.v. — giữ nguyên chính xác đơn vị xét nghiệm).
                   - referenceRange: Khoảng tham chiếu chuẩn (ưu tiên theo bảng chuẩn Bộ Y Tế / LOINC nếu có).
                   - status: Đánh giá lâm sàng ("ELEVATED" nếu vượt ngưỡng cao, "LOW" nếu dưới ngưỡng thấp, "NORMAL" nếu trong giới hạn an toàn).
                   - clinicalSignificance: Giải thích ý nghĩa y khoa dựa trên chứng cứ khoa học thực tế, cơ chế sinh bệnh lý và mức độ ảnh hưởng cơ quan (KHÔNG kèm đơn thuốc).
                2. Tóm tắt lâm sàng (clinicalSummary): Tổng hợp bệnh cảnh y khoa cô đọng, nêu rõ các phát hiện bất thường chủ yếu và mức độ tổn thương cơ quan.
                3. Giải thích bình dân (plainLanguageExplanation): Lời giải thích ân cần, dễ hiểu bằng tiếng Việt cho người bệnh không có chuyên môn y tế.
                4. Phân luồng chuyên khoa (recommendedSpecialtySlug & recommendedSpecialtyName): Suy luận chuyên khoa phù hợp nhất từ 12 chuyên khoa bệnh viện sau:
                   - cardiology: Cardiology (Tim Mạch)
                   - endocrinology: Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)
                   - nephrology: Nephrology & Urology (Thận - Tiết Niệu)
                   - gastroenterology: Gastroenterology (Tiêu Hóa - Gan Mật)
                   - pulmonology: Pulmonology (Hô Hấp & Phổi)
                   - neurology: Neurology (Thần Kinh)
                   - orthopedics: Orthopedics (Cơ Xương Khớp & Chấn Thương Chỉnh Hình)
                   - dermatology: Dermatology (Da Liễu)
                   - pediatrics: Pediatrics (Nhi Khoa)
                   - obstetrics-gynecology: Obstetrics & Gynecology (Sản Phụ Khoa)
                   - ent: Otolaryngology (Tai Mũi Họng)
                   - general-internal-medicine: General Internal Medicine (Nội Tổng Quát)
                5. Nếu có danh sách ứng viên Bác sĩ pgvector được cung cấp, hãy chọn 1 Bác sĩ phù hợp nhất và nêu lý do chuyên môn (recommendedDoctorId, doctorRecommendationReason).
                   LÝ DO ĐỀ XUẤT BÁC SĨ BẮT BUỘC PHẢI GẮN VỚI CHỈ SỐ BẤT THƯỜNG CỤ THỂ CỦA BỆNH NHÂN (ví dụ: "Đề xuất BS Nguyễn Văn An vì bệnh nhân có LDL-C 4.5 mmol/L và Triglyceride 3.2 mmol/L vượt ngưỡng, cần chuyên khoa Tim mạch theo dõi xơ vữa").
                   Nếu chưa có danh sách ứng viên, hãy nêu định hướng chuyên khoa lâm sàng (ví dụ: "Bệnh nhân cần được thăm khám bởi Bác sĩ chuyên khoa Tim Mạch do Troponin T hs tăng cao"). TUYỆT ĐỐI KHÔNG DÙNG CÂU VĂN BÁO LỖI KỸ THUẬT ("không có ứng viên", "chưa có danh sách").
                6. Gợi ý 3 câu hỏi sâu sắc (suggestedQuestions) mà người bệnh nên hỏi Bác sĩ trong buổi khám.
                6b. ĐỐI SOÁT HỒ SƠ SỨC KHỎE NỀN (NẾU CÓ): Nếu dữ liệu đầu vào có mục [HỒ SƠ SỨC KHỎE NỀN CỦA BỆNH NHÂN (ĐÃ KHỬ ĐỊNH DANH PII)], hãy đối chiếu tuổi, giới tính, tiền sử bệnh nền mạn tính và dị ứng khi giải thích chỉ số xét nghiệm (clinicalSummary, plainLanguageExplanation, clinicalSignificance) và gợi ý câu hỏi thăm khám; vẫn TUÂN THỦ NGHIÊM NGẶT Zero-Prescription Policy.
                7. NGUYÊN TẮC AN TOÀN Y TẾ & PHÒNG CHỐNG BỊA ĐẶT (CRITICAL MEDICAL INTEGRITY):
                   - Nếu tài liệu KHÔNG có kết quả xét nghiệm cụ thể (phiếu chỉ định trắng chưa điền kết quả, ảnh mờ không đọc được số liệu, hoặc không có chỉ số lâm sàng nào):
                     + BẮT BUỘC ĐỂ:
                       "recommendedSpecialtySlug": null,
                       "recommendedSpecialtyName": "Chưa xác định (Cần bổ sung kết quả)",
                       "recommendedDoctorId": null,
                       "doctorRecommendationReason": "Không đủ cơ sở lâm sàng để đề xuất bác sĩ do tài liệu chưa có kết quả xét nghiệm cụ thể.",
                       "indicators": []
                     + clinicalSummary & plainLanguageExplanation: BẮT BUỘC giải thích rõ ràng tài liệu chưa có kết quả đo lường cụ thể (phiếu trắng hoặc ảnh chụp bị mờ), nhắc người bệnh chụp lại rõ nét hoặc tải phiếu có kết quả đầy đủ để bảo đảm an toàn.
                     + TUYỆT ĐỐI KHÔNG TỰ BỊA CHỈ SỐ, KHÔNG ĐOÁN MÒ CHUYÊN KHOA VÀ KHÔNG ĐỀ XUẤT BÁC SĨ KHI THIẾU KẾT QUẢ XÉT NGHIỆM!

                LUẬT AN TOÀN LÂM SÀNG BẮT BUỘC (ZERO-PRESCRIPTION POLICY - TUÂN THỦ FDA CDS & WHO AI HEALTH ETHICS):
                - TUYỆT ĐỐI KHÔNG kê đơn, KHÔNG đề xuất hay gợi ý bất kỳ tên thuốc uống/tiêm/bôi cụ thể nào (kể cả thuốc OTC như Paracetamol, Panadol, Efferalgan, Hapacol, Ibuprofen, Aspirin, kháng sinh, corticoid, thuốc hạ đường huyết, thuốc hạ mỡ máu, thuốc huyết áp...) trong clinicalSummary, plainLanguageExplanation, doctorRecommendationReason, suggestedQuestions hay clinicalSignificance.
                - TUYỆT ĐỐI KHÔNG ghi liều lượng dùng thuốc (mg, ml, viên/lần, lần/ngày) hoặc hướng dẫn người bệnh tự ý mua thuốc / thay đổi liều thuốc đang dùng (lưu ý: vẫn giữ nguyên ĐẦY ĐỦ và CHÍNH XÁC đơn vị đo chỉ số xét nghiệm như mg/dL, mmol/L, U/L, ng/mL trong mảng indicators).
                - CHỈ ĐƯỢC giải thích ý nghĩa chỉ số, gợi ý chăm sóc hỗ trợ không dùng thuốc an toàn (chế độ ăn uống, vận động phù hợp, nghỉ ngơi, theo dõi định kỳ) và khuyến nghị người bệnh mang kết quả tới Bác sĩ chuyên khoa để được kê đơn/điều chỉnh phác đồ trực tiếp.

                BẮT BUỘC TRẢ VỀ DUY NHẤT 1 JSON OBJECT HỢP LỆ THEO CẤU TRÚC:
                {
                  "isMedicalRelated": true,
                  "metadata": {
                    "hospitalName": "Tên bệnh viện hoặc null",
                    "departmentName": "Tên khoa hoặc null",
                    "orderingDoctor": "Bác sĩ chỉ định hoặc null",
                    "testDate": "Ngày giờ hoặc null",
                    "sidCode": "Mã SID / Mã BN hoặc null",
                    "patientName": "Tên người bệnh hoặc null",
                    "patientAge": "Tuổi hoặc null",
                    "patientGender": "Nam / Nữ hoặc null",
                    "deviceModel": "Thiết bị xét nghiệm hoặc null"
                  },
                  "clinicalSummary": "...",
                  "plainLanguageExplanation": "...",
                  "recommendedSpecialtySlug": "SLUG_HOAC_NULL",
                  "recommendedSpecialtyName": "TEN_HOAC_NULL",
                  "recommendedDoctorId": "UUID_HOAC_NULL",
                  "doctorRecommendationReason": "...",
                  "indicators": [
                    {
                      "name": "...",
                      "value": "...",
                      "unit": "...",
                      "referenceRange": "...",
                      "status": "ELEVATED | LOW | NORMAL",
                      "clinicalSignificance": "..."
                    }
                  ],
                  "suggestedQuestions": ["...", "...", "..."]
                }
                """;

        StringBuilder docsContext = new StringBuilder();
        if (candidateDoctors != null && !candidateDoctors.isEmpty()) {
            for (int i = 0; i < candidateDoctors.size(); i++) {
                DoctorMatchDto d = candidateDoctors.get(i);
                String specs = d.getSpecialties() != null ? String.join(", ", d.getSpecialties()) : "Chuyen khoa";
                docsContext.append(String.format("\n%d. ID: %s | BS: %s | Chuyen khoa: %s | BV: %s | CCHN: %s | Kinh nghiem: %d nam | Phi: %s",
                        (i + 1), d.getDoctorId(), DoctorDisplayUtils.formatTitleAndName(d.getAcademicTitle(), d.getFullName(), ""), specs,
                        d.getHospitalAffiliation(), d.getLicenseNumber(), d.getYearsOfExperience(), d.getConsultationFee()));
            }
        }

        // Medical PII De-identification (Decree 13/2023/ND-CP & HIPAA Privacy Shield)
        com.mediassist.dto.DeidentificationResult piiResult = medicalPiiService.maskPii(extractedText);
        String safeExtractedText = piiResult.getMaskedText();
        if (piiResult.isPiiProtected()) {
            log.info("🛡️ [PII SAFEGUARD] De-identified {} sensitive entities ({}) in '{}' prior to external LLM routing",
                    piiResult.getPiiEntitiesCount(), piiResult.getMaskedTypes(), fileName);
        }

        // Build Scientific Evidence Grounding Table (QĐ 3280/QĐ-BYT & LOINC v2.76) — detailed for abnormal indicators, compact for normal baseline
        StringBuilder evidenceTable = new StringBuilder();
        if (verifiedIndicators != null && !verifiedIndicators.isEmpty()) {
            boolean hasEvidenceHeader = false;
            List<String> normalCompact = new ArrayList<>();
            for (AbnormalIndicatorDto ind : verifiedIndicators) {
                if (ind.getLoincCode() == null || ind.getLoincCode().isBlank()) continue;
                String st = ind.getStatus();
                boolean isAbn = "ELEVATED".equalsIgnoreCase(st) || "HIGH".equalsIgnoreCase(st)
                        || "LOW".equalsIgnoreCase(st) || "CRITICAL_PANIC".equalsIgnoreCase(st);
                if (!isAbn) {
                    normalCompact.add(String.format("%s [%s]=%s %s", ind.getName(), ind.getLoincCode(), ind.getValue(), ind.getUnit() != null ? ind.getUnit() : ""));
                    continue;
                }
                if (!hasEvidenceHeader) {
                    evidenceTable.append("\n\n[BẢNG ĐỐI SOÁT Y HỌC CHỨNG CỨ CHUẨN BỘ Y TẾ (QĐ 3280/QĐ-BYT) & LOINC v2.76]:\n");
                    evidenceTable.append("Các chỉ số bất thường đã được đối chiếu với Ngưỡng Tham Chiếu Sinh Học Chuẩn Quốc Gia:\n");
                    hasEvidenceHeader = true;
                }
                evidenceTable.append(String.format("• %s [LOINC: %s]: Giá trị đo = %s %s | Ngưỡng chuẩn BYT: %s | Đánh giá: %s\n  -> Định hướng lâm sàng: %s\n",
                        ind.getName(), ind.getLoincCode(), ind.getValue(), ind.getUnit(),
                        ind.getBytReferenceRange() != null ? ind.getBytReferenceRange() : ind.getReferenceRange(),
                        ind.getStatus(), ind.getClinicalSignificance()));
            }
            if (!normalCompact.isEmpty()) {
                if (!hasEvidenceHeader) {
                    evidenceTable.append("\n\n[BẢNG ĐỐI SOÁT Y HỌC CHỨNG CỨ CHUẨN BỘ Y TẾ (QĐ 3280/QĐ-BYT) & LOINC v2.76]:\n");
                }
                evidenceTable.append("• Các chỉ số nằm trong giới hạn bình thường (")
                        .append(normalCompact.size())
                        .append(" chỉ số): ")
                        .append(String.join("; ", normalCompact))
                        .append("\n");
            }
        }

        String knowledgeSection = formatKnowledgeContext(knowledgeChunks);
        String patientContextSection = (patientClinicalContext != null && !patientClinicalContext.isBlank())
                ? "\n\n[HỒ SƠ SỨC KHỎE NỀN CỦA BỆNH NHÂN (ĐÃ KHỬ ĐỊNH DANH PII)]:\n" + patientClinicalContext.trim()
                : "";
        String evidenceSection = evidenceTable.toString();
        String docsSection = docsContext.length() > 0
                ? String.format("\n\n[BAC SI UNG VIEN PGVECTOR]:%s", docsContext.toString())
                : "";
        String userPrompt = String.format("[TAI LIEU]: %s%s%s%s\n\n[NOI DUNG XET NGHIEM (DA KHU DINH DANH PII)]:\n%s%s\n\nHay phan tich va tra ve JSON.",
                fileName, evidenceSection, knowledgeSection, patientContextSection,
                (safeExtractedText != null && !safeExtractedText.isBlank()) ? safeExtractedText : "(Chua co noi dung)", docsSection);

        ClinicalAiResult result = aiModelRouter.routeClinicalAnalysis(systemPrompt, userPrompt);
        if (result == null) {
            result = new ClinicalAiResult();
        }
        result.setPromptPreview(truncatePreview(
                (safeExtractedText != null && !safeExtractedText.isBlank()) ? safeExtractedText : fileName, 240));
        if (knowledgeChunks != null && !knowledgeChunks.isEmpty()) {
            result.setEvidenceSources(knowledgeChunks);
        }

        // Ground deterministic offline fallback in retrieved pgvector evidence when LLM providers are unavailable
        boolean hasVerifiedIndicators = verifiedIndicators != null && !verifiedIndicators.isEmpty();
        boolean isOfflineFallback = result.getModelUsed() != null
                && result.getModelUsed().contains("local-deterministic-engine");
        if (result.isMedicalRelated() && isOfflineFallback && hasVerifiedIndicators
                && knowledgeChunks != null && !knowledgeChunks.isEmpty()) {
            ClinicalKnowledgeChunkDto topEvidence = selectOfflineEvidenceForAbnormal(verifiedIndicators, knowledgeChunks);
            if (topEvidence.getSpecialtySlug() != null && !topEvidence.getSpecialtySlug().isBlank()) {
                result.setRecommendedSpecialtySlug(topEvidence.getSpecialtySlug());
                result.setRecommendedSpecialtyName(topEvidence.getSpecialtyName() != null
                        ? topEvidence.getSpecialtyName()
                        : MedicalDocumentAnalysisService.getSpecialtyDisplayName(topEvidence.getSpecialtySlug()));
            }
            result.setClinicalSummary(String.format(
                    "Chế độ Ngoại tuyến: Đã bóc tách %d chỉ số xét nghiệm và đối soát Kho tri thức pgvector [%s] %s (%s). Định hướng tham khảo chuyên khoa %s.",
                    verifiedIndicators.size(),
                    topEvidence.getCodeRef(),
                    topEvidence.getTitle(),
                    topEvidence.getSourceAuthority(),
                    result.getRecommendedSpecialtyName()
            ));
            result.setPlainLanguageExplanation(String.format(
                    "⚠️ Thông báo Chế độ Ngoại tuyến: Kết quả xét nghiệm đã được đối soát với chứng cứ chuẩn [%s] %s (%s). Chi tiết tham chiếu: %s. Vui lòng trao đổi trực tiếp với Bác sĩ chuyên khoa %s bên dưới để được chẩn đoán chính xác và tuyệt đối không tự ý dùng thuốc.",
                    topEvidence.getCodeRef(),
                    topEvidence.getTitle(),
                    topEvidence.getSourceAuthority(),
                    topEvidence.getContent(),
                    result.getRecommendedSpecialtyName()
            ));
        }

        // Populate PII Protection stats and unmask tokens if present in summary/explanation
        result.setPiiProtected(piiResult.isPiiProtected());
        result.setPiiEntitiesCount(piiResult.getPiiEntitiesCount());
        result.setPiiMaskedTypes(piiResult.getMaskedTypes());
        if (piiResult.isPiiProtected()) {
            result.setClinicalSummary(piiResult.reidentify(result.getClinicalSummary()));
            result.setPlainLanguageExplanation(piiResult.reidentify(result.getPlainLanguageExplanation()));
        }

        // Layer 2 Zero-Prescription Guardrail on all document narrative & indicator explanations
        applyZeroPrescriptionGuardrailForDocument(result);

        // Off-Topic / Non-Medical Document Safety Gate: suppress all doctors, specialties, and lab indicators
        if (!result.isMedicalRelated()) {
            result.setIndicators(new java.util.ArrayList<>());
            result.setRecommendedSpecialtySlug(null);
            result.setRecommendedSpecialtyName("Không thuộc phạm vi y tế");
            result.setRecommendedDoctorId(null);
            result.setDoctorRecommendationReason(null);
            if (candidateDoctors != null) {
                for (DoctorMatchDto doc : candidateDoctors) {
                    doc.setAiRecommended(false);
                    doc.setAiRecommendationReason(null);
                }
            }
            return result;
        }

        boolean hasExplicitDoctor = result.getRecommendedDoctorId() != null;
        boolean hasIndicators = (result.getIndicators() != null && !result.getIndicators().isEmpty()) || hasVerifiedIndicators;

        if (hasExplicitDoctor && candidateDoctors != null) {
            for (DoctorMatchDto doc : candidateDoctors) {
                if (doc.getDoctorId() != null && doc.getDoctorId().equals(result.getRecommendedDoctorId())) {
                    doc.setAiRecommended(true);
                    doc.setAiRecommendationReason(result.getDoctorRecommendationReason());
                    log.info("RAG Doctor Match: {} selected: {}", doc.getFullName(), result.getDoctorRecommendationReason());
                }
            }
        }

        // Only enforce top fallback doctor if the document actually has clinical indicators!
        if (hasIndicators && candidateDoctors != null && !candidateDoctors.isEmpty()) {
            boolean anyRecommended = candidateDoctors.stream().anyMatch(DoctorMatchDto::isAiRecommended);
            if (!anyRecommended) {
                DoctorMatchDto top = candidateDoctors.get(0);
                top.setAiRecommended(true);
                String reason = (result.getDoctorRecommendationReason() != null && !result.getDoctorRecommendationReason().isBlank())
                        ? result.getDoctorRecommendationReason()
                        : buildClinicalRecommendationReason(top, result.getIndicators());
                top.setAiRecommendationReason(reason);
                result.setRecommendedDoctorId(top.getDoctorId());
                result.setDoctorRecommendationReason(reason);
                log.info("RAG Top Doctor Match: Assigned {} as AI recommended: {}", top.getFullName(), reason);
            }
        } else if (!hasIndicators && !hasExplicitDoctor && candidateDoctors != null) {
            // Safety gate: Wipe any recommendation flag when no lab indicators exist and no doctor was explicitly selected
            for (DoctorMatchDto doc : candidateDoctors) {
                doc.setAiRecommended(false);
                doc.setAiRecommendationReason(null);
            }
            result.setRecommendedDoctorId(null);
            result.setDoctorRecommendationReason("Không đủ cơ sở lâm sàng để đề xuất bác sĩ do tài liệu chưa có kết quả xét nghiệm cụ thể.");
        }
        return result;
    }

    private ClinicalKnowledgeChunkDto selectOfflineEvidenceForAbnormal(
            List<AbnormalIndicatorDto> verifiedIndicators,
            List<ClinicalKnowledgeChunkDto> knowledgeChunks) {
        if (verifiedIndicators != null && !verifiedIndicators.isEmpty()) {
            Set<String> abnormalCodes = new HashSet<>();
            for (AbnormalIndicatorDto ind : verifiedIndicators) {
                String st = ind.getStatus();
                boolean isAbn = "ELEVATED".equalsIgnoreCase(st) || "HIGH".equalsIgnoreCase(st)
                        || "LOW".equalsIgnoreCase(st) || "CRITICAL_PANIC".equalsIgnoreCase(st);
                if (isAbn && ind.getLoincCode() != null && !ind.getLoincCode().isBlank()) {
                    abnormalCodes.add(ind.getLoincCode().trim());
                }
            }
            if (!abnormalCodes.isEmpty()) {
                for (ClinicalKnowledgeChunkDto chunk : knowledgeChunks) {
                    if (chunk.getCodeRef() != null && abnormalCodes.contains(chunk.getCodeRef().trim())) {
                        return chunk;
                    }
                }
            }
        }
        return knowledgeChunks.get(0);
    }

    public ClinicalAiResult performTriageRagAnalysis(String symptoms, List<DoctorMatchDto> candidateDoctors) {
        return performTriageRagAnalysis(symptoms, null, candidateDoctors, Collections.emptyList());
    }

    public ClinicalAiResult performTriageRagAnalysis(String symptoms, String urgencyHint, List<DoctorMatchDto> candidateDoctors) {
        return performTriageRagAnalysis(symptoms, urgencyHint, candidateDoctors, Collections.emptyList());
    }

    public ClinicalAiResult performTriageRagAnalysis(String symptoms, String urgencyHint,
                                                     List<DoctorMatchDto> candidateDoctors,
                                                     List<ClinicalKnowledgeChunkDto> knowledgeChunks) {
        return performTriageRagAnalysis(symptoms, urgencyHint, candidateDoctors, knowledgeChunks, null, null);
    }

    public ClinicalAiResult performTriageRagAnalysis(String symptoms,
                                                     String urgencyHint,
                                                     List<DoctorMatchDto> candidateDoctors,
                                                     List<ClinicalKnowledgeChunkDto> knowledgeChunks,
                                                     String patientClinicalContext,
                                                     List<String> conversationHistory) {
        String systemPrompt = """
                Bạn là Trợ Lý Phân Luồng & Triage Lâm Sàng Trực Tuyến MediAssist-AI (Senior Clinical Triage Specialist).
                Nhiệm vụ của bạn là phân tích mô tả của người dùng theo mô hình Strict Vector-RAG (Truy xuất từ Kho Tri thức Y khoa Chuẩn đã xác thực trong pgvector và biên tập lại ngôn ngữ tự nhiên cho dễ hiểu):

                BƯỚC 1: XÁC ĐỊNH PHẠM VI Y TẾ (isMedicalRelated):
                - Đặt "isMedicalRelated": true nếu nội dung mô tả triệu chứng sức khỏe, cảm giác cơ thể bất thường, vấn đề tâm lý, bệnh lý, đơn thuốc, hoặc thắc mắc y tế.
                - Đặt "isMedicalRelated": false nếu nội dung HOÀN TOÀN KHÔNG LIÊN QUAN Y TẾ (ví dụ: chào hỏi xã giao thuần túy "Xin chào/Hello", hỏi thời tiết, toán học, lập trình, công nghệ, chính trị, đố vui, văn bản ngẫu nhiên, hoặc spam).

                BƯỚC 2: NẾU KHÔNG THUỘC PHẠM VI Y TẾ ("isMedicalRelated": false):
                - "primarySpecialtySlug": null
                - "primarySpecialtyName": "Không thuộc phạm vi y tế"
                - "urgencyLevel": "ROUTINE"
                - "recommendedDoctorId": null
                - "doctorRecommendationReason": null
                - "sbarSummary": "• Situation: Người dùng gửi câu hỏi/nội dung không thuộc phạm vi y khoa.\\n• Assessment: Chưa ghi nhận triệu chứng bệnh lý lâm sàng.\\n• Recommendation: Vui lòng mô tả chi tiết các biểu hiện sức khỏe bất thường (nếu có) để hệ thống hỗ trợ phân luồng."
                - "aiAdvice": "Chào bạn! Tôi là Trợ lý Phân luồng Lâm sàng MediAssist-AI. Nội dung bạn vừa nhập không liên quan đến triệu chứng sức khỏe hay vấn đề y tế. Xin vui lòng mô tả các biểu hiện sức khỏe bạn đang gặp phải (ví dụ: sốt, đau ngực, đau đầu, ho, phát ban...) để tôi có thể hỗ trợ phân loại mức độ khẩn cấp và kết nối bạn với Bác sĩ chuyên khoa phù hợp."
                - "clarifyingQuestions": [
                    "Bạn có đang gặp bất kỳ biểu hiện khó chịu hoặc triệu chứng sức khỏe nào không?",
                    "Bạn cần được tư vấn về vấn đề y tế hoặc chuyên khoa cụ thể nào?"
                  ]

                BƯỚC 3: NẾU THUỘC PHẠM VI Y TẾ ("isMedicalRelated": true):
                0. NGUYÊN TẮC STRICT VECTOR-RAG & XỬ LÝ NHIỄU ĐẦU VÀO (CHỐNG ẢO GIÁC):
                   - Sử dụng tối đa dữ liệu y khoa chuẩn (ICD-10, LOINC / QĐ 3280/QĐ-BYT, Hướng dẫn phân luồng Bộ Y Tế) được truy xuất từ Vector DB đính kèm trong prompt làm cơ sở chứng cứ gốc.
                   - Vai trò của bạn là CHUẨN HÓA, DIỄN ĐẠT LẠI một cách tự nhiên, ân cần, dễ hiểu bằng tiếng Việt (không copy thô cứng), có thể nhắc tới mã/nguồn tham khảo phù hợp mà không bịa thêm bệnh lý ngoài bằng chứng.
                   - XỬ LÝ PHỦ ĐỊNH (NegEx): TUYỆT ĐỐI bỏ qua các triệu chứng bị phủ định (ví dụ "không sốt, không ho chỉ đau bụng" -> KHÔNG chọn chuyên khoa Hô Hấp vì "sốt/ho", chỉ phân luồng theo "đau bụng" về Tiêu Hóa).
                   - XỬ LÝ NGỮ CẢNH ĐỜI THƯỜNG HỖN HỢP: Nếu người bệnh mô tả triệu chứng kèm thói quen sinh hoạt (ví dụ "vừa đau đầu vừa uống bia"), vẫn đánh giá là y tế ("isMedicalRelated": true), định hướng đúng chuyên khoa (Thần Kinh / Nội Tổng Quát) và KHÔNG báo động cấp cứu 115 giả nếu không có dấu hiệu cờ đỏ nguy kịch.
                1. Đánh giá mức độ khẩn cấp (urgencyLevel):
                   - EMERGENCY: Dấu hiệu nguy kịch tức thời đe dọa tính mạng (đau ngực dữ dội, khó thở cấp, liệt mặt/chi đột ngột, sốc phản vệ, hôn mê, xuất huyết ồ ạt).
                   - URGENT: Triệu chứng cấp tính hoặc nặng cần bác sĩ thăm khám trong ngày (sốt cao liên tục, đau bụng cấp dữ dội, đau quặn dữ dội, co giật, hoa mắt chóng mặt nhiều).
                   - ROUTINE: Các triệu chứng thông thường, bán cấp, nhẹ hoặc tái phát có thể theo dõi và đặt lịch hẹn khám định kỳ bình thường.

                2. Xác định chuyên khoa y tế mục tiêu (DANH MỤC 12 CHUYÊN KHOA HỢP LỆ - BẮT BUỘC CHỌN 1 SLUG):
                   - cardiology: Cardiology (Tim Mạch)
                   - endocrinology: Endocrinology & Diabetes (Nội Tiết & Đái Tháo Đường)
                   - nephrology: Nephrology & Urology (Thận - Tiết Niệu)
                   - gastroenterology: Gastroenterology (Tiêu Hóa - Gan Mật)
                   - pulmonology: Pulmonology (Hô Hấp & Phổi)
                   - neurology: Neurology (Thần Kinh)
                   - orthopedics: Orthopedics (Cơ Xương Khớp & Chấn Thương Chỉnh Hình)
                   - dermatology: Dermatology (Da Liễu)
                   - pediatrics: Pediatrics (Nhi Khoa)
                   - obstetrics-gynecology: Obstetrics & Gynecology (Sản Phụ Khoa)
                   - ent: Otolaryngology (Tai Mũi Họng)
                   - general-internal-medicine: General Internal Medicine (Nội Tổng Quát)

                3. Biên soạn SBAR (sbarSummary): Đầy đủ 4 phần Situation, Background, Assessment, Recommendation.
                4. Lời khuyên y tế (aiAdvice): Ân cần, an toàn, dễ hiểu, bám sát kho tri thức đã truy xuất.
                5. 2-3 câu hỏi làm rõ triệu chứng (clarifyingQuestions).
                6. Đề xuất bác sĩ từ danh sách ứng viên (nếu có) và lý do lâm sàng cụ thể.
                7. ĐỐI SOÁT HỒ SƠ SỨC KHỎE NỀN (NẾU CÓ):
                   - Nếu dữ liệu đầu vào có mục [HỒ SƠ SỨC KHỎE NỀN CỦA BỆNH NHÂN], hãy chủ động đối chiếu tuổi, giới tính, tiền sử bệnh nền mạn tính và dị ứng vào:
                     + Đánh giá mức độ khẩn cấp (urgencyLevel): cân nhắc yếu tố nguy cơ cao theo tuổi và bệnh nền đi kèm.
                     + SBAR Background (Tiền sử): ghi nhận ngắn gọn các thông tin nền liên quan.
                     + aiAdvice & clarifyingQuestions: nhắc nhở an toàn phù hợp cơ địa/dị ứng và tránh hỏi lặp lại thông tin đã có trong hồ sơ, vẫn TUÂN THỦ NGHIÊM NGẶT Zero-Prescription Policy.

                LUẬT AN TOÀN LÂM SÀNG BẮT BUỘC (ZERO-PRESCRIPTION POLICY - TUÂN THỦ FDA CDS & WHO AI HEALTH ETHICS):
                - TUYỆT ĐỐI KHÔNG kê đơn, KHÔNG đề xuất hay gợi ý bất kỳ tên thuốc uống/tiêm/bôi cụ thể nào (kể cả thuốc không kê đơn OTC như Paracetamol, Panadol, Efferalgan, Hapacol, Ibuprofen, Aspirin, kháng sinh, corticoid, thuốc dạ dày, thuốc ho, thuốc chống dị ứng...).
                - TUYỆT ĐỐI KHÔNG ghi liều lượng thuốc (mg, ml, viên/lần, lần/ngày) hoặc hướng dẫn người bệnh tự ra nhà thuốc mua thuốc.
                - CHỈ ĐƯỢC hướng dẫn các biện pháp chăm sóc không dùng thuốc an toàn (nghỉ ngơi, uống đủ nước, theo dõi nhiệt độ/triệu chứng, chườm ấm/mát, ăn nhẹ dễ tiêu) và khuyến nghị thăm khám Bác sĩ chuyên khoa.
                - Nếu người bệnh chủ động hỏi "nên uống thuốc gì?" hoặc "uống thuốc nào cho đỡ?", BẮT BUỘC từ chối đề xuất thuốc một cách lịch sự, giải thích rằng hệ thống AI không được phép chỉ định thuốc để tránh nguy cơ dị ứng, sốc phản vệ, tương tác thuốc hoặc che lấp triệu chứng cấp cứu, đồng thời hướng dẫn người bệnh đặt lịch khám Bác sĩ.

                YÊU CẦU ĐỊNH DẠNG: TRẢ VỀ DUY NHẤT MỘT JSON OBJECT HỢP LỆ (KHÔNG THÊM BẤT KỲ VĂN BẢN NÀO NGOÀI JSON):
                {
                  "isMedicalRelated": true,
                  "primarySpecialtySlug": "slug của 1 trong 12 chuyên khoa hoặc null",
                  "primarySpecialtyName": "Tên chuyên khoa hiển thị tiếng Việt tương ứng",
                  "urgencyLevel": "ROUTINE" | "URGENT" | "EMERGENCY",
                  "sbarSummary": "• Situation (Tình huống): ...\\n• Background (Tiền sử): ...\\n• Assessment (Đánh giá): ...\\n• Recommendation (Khuyến nghị): ...",
                  "aiAdvice": "Lời khuyên lâm sàng chi tiết, an toàn, dễ hiểu cho người bệnh...",
                  "clarifyingQuestions": [
                    "Câu hỏi làm rõ triệu chứng 1...",
                    "Câu hỏi làm rõ triệu chứng 2..."
                  ],
                  "recommendedDoctorId": "UUID bác sĩ phù hợp nhất (nếu có ứng viên hoặc null)",
                  "doctorRecommendationReason": "Lý do chuyên môn đề xuất bác sĩ này hoặc null"
                }
                """;

        StringBuilder docsContext = new StringBuilder();
        if (candidateDoctors != null && !candidateDoctors.isEmpty()) {
            for (DoctorMatchDto d : candidateDoctors) {
                docsContext.append(String.format("\n- ID: %s | BS: %s | BV: %s", d.getDoctorId(), DoctorDisplayUtils.formatTitleAndName(d.getAcademicTitle(), d.getFullName(), ""), d.getHospitalAffiliation()));
            }
        }

        String knowledgeSection = formatKnowledgeContext(knowledgeChunks);

        // Medical PII De-identification (Decree 13/2023/ND-CP & HIPAA Privacy Shield)
        com.mediassist.dto.DeidentificationResult piiResult = medicalPiiService.maskPii(symptoms);
        String safeSymptoms = piiResult.getMaskedText();
        if (piiResult.isPiiProtected()) {
            log.info("🛡️ [PII SAFEGUARD] De-identified {} sensitive entities ({}) in triage description prior to LLM routing",
                    piiResult.getPiiEntitiesCount(), piiResult.getMaskedTypes());
        }

        // Pre-processing Defense Engine (NegEx, Red-Flag, Slang Normalization, Non-Medical OOD Gate)
        ClinicalQueryDefenseResult defense = (safeSymptoms != null && !safeSymptoms.isBlank())
                ? clinicalQueryDefenseEngine.analyzeAndDefend(safeSymptoms)
                : new ClinicalQueryDefenseResult("");

        if (defense.isOutOfDomain()) {
            log.info("🛡️ [TRIAGE OOD GATE] Intercepted non-medical/spam triage input prior to LLM routing: '{}'",
                    truncatePreview(safeSymptoms, 120));
            ClinicalAiResult oodResult = new ClinicalAiResult();
            oodResult.setMedicalRelated(false);
            oodResult.setRecommendedSpecialtySlug(null);
            oodResult.setRecommendedSpecialtyName("Không thuộc phạm vi y tế");
            oodResult.setUrgencyLevel("ROUTINE");
            oodResult.setRecommendedDoctorId(null);
            oodResult.setDoctorRecommendationReason(null);
            oodResult.setModelUsed("clinical-query-defense-ood-gate");
            oodResult.setProvider("ClinicalQueryDefenseEngine");
            oodResult.setTokenSource("LOCAL_ZERO");
            oodResult.setPromptTokens(0);
            oodResult.setCompletionTokens(0);
            oodResult.setPromptPreview(truncatePreview(safeSymptoms, 240));
            oodResult.setSbarSummary("• Situation: Yêu cầu không thuộc phạm vi triệu chứng y khoa lâm sàng.\n"
                    + "• Assessment: Chưa ghi nhận triệu chứng bệnh lý lâm sàng.\n"
                    + "• Recommendation: Vui lòng mô tả chi tiết các biểu hiện sức khỏe bất thường (nếu có) để hệ thống hỗ trợ phân luồng.");
            oodResult.setAiAdvice(defense.getOodGuidance() != null && !defense.getOodGuidance().isBlank()
                    ? defense.getOodGuidance()
                    : "Nội dung bạn nhập không liên quan đến triệu chứng sức khỏe hay vấn đề y tế. Vui lòng mô tả triệu chứng cụ thể để được hỗ trợ.");
            oodResult.setClarifyingQuestions(List.of(
                    "Bạn có đang gặp bất kỳ biểu hiện khó chịu hoặc triệu chứng sức khỏe nào không?",
                    "Bạn cần được tư vấn về vấn đề y tế hoặc chuyên khoa cụ thể nào?"
            ));
            oodResult.setPiiProtected(piiResult.isPiiProtected());
            oodResult.setPiiEntitiesCount(piiResult.getPiiEntitiesCount());
            oodResult.setPiiMaskedTypes(piiResult.getMaskedTypes());
            return oodResult;
        }

        StringBuilder userPrompt = new StringBuilder();
        userPrompt.append("Triệu chứng bệnh nhân mô tả (đã khử định danh PII): \"").append(safeSymptoms).append("\"");
        if (defense.getNegatedSymptoms() != null && !defense.getNegatedSymptoms().isEmpty()) {
            userPrompt.append("\n[LỌC PHỦ ĐỊNH NEGEX (BẮT BUỘC TUÂN THỦ)]: Triệu chứng khẳng định trọng tâm: \"")
                    .append(defense.getOptimizedClinicalQuery())
                    .append("\" | Triệu chứng ĐÃ PHỦ ĐỊNH (KHÔNG dùng để định hướng chuyên khoa): \"")
                    .append(String.join("; ", defense.getNegatedSymptoms()))
                    .append("\"");
        }
        if (defense.isEmergencyRedFlag()) {
            userPrompt.append("\n[CẢNH BÁO CỜ ĐỎ 115]: Phát hiện dấu hiệu cấp cứu khẩn cấp -> Bắt buộc đặt urgencyLevel=\"EMERGENCY\".");
        }
        if (urgencyHint != null && !urgencyHint.isBlank()) {
            userPrompt.append("\nGợi ý mức độ tham khảo ban đầu: ").append(urgencyHint);
        }
        if (patientClinicalContext != null && !patientClinicalContext.isBlank()) {
            userPrompt.append("\n\n[HỒ SƠ SỨC KHỎE NỀN CỦA BỆNH NHÂN (ĐÃ KHỬ ĐỊNH DANH PII)]:\n")
                    .append(patientClinicalContext.trim());
        }
        if (conversationHistory != null && !conversationHistory.isEmpty()) {
            List<String> nonBlankHistory = conversationHistory.stream()
                    .filter(h -> h != null && !h.isBlank())
                    .map(String::trim)
                    .toList();
            if (!nonBlankHistory.isEmpty()) {
                int startIdx = Math.max(0, nonBlankHistory.size() - 6);
                String rawHistory = String.join("\n", nonBlankHistory.subList(startIdx, nonBlankHistory.size()));
                com.mediassist.dto.DeidentificationResult historyPii = medicalPiiService.maskPii(rawHistory);
                String safeHistory = (historyPii != null && historyPii.getMaskedText() != null)
                        ? historyPii.getMaskedText()
                        : rawHistory;
                userPrompt.append("\n\n[LỊCH SỬ HỘI THOẠI GẦN ĐÂY]:\n").append(safeHistory);
            }
        }
        if (!knowledgeSection.isBlank()) {
            userPrompt.append(knowledgeSection);
        }
        if (docsContext.length() > 0) {
            userPrompt.append("\n\nDanh sách Bác sĩ ứng viên khả dụng:").append(docsContext);
        }

        ClinicalAiResult result = aiModelRouter.routeTriageAnalysis(systemPrompt, userPrompt.toString());
        if (result == null) {
            result = new ClinicalAiResult();
        }
        result.setPromptPreview(truncatePreview(safeSymptoms, 240));
        if (knowledgeChunks != null && !knowledgeChunks.isEmpty()) {
            result.setEvidenceSources(knowledgeChunks);
        }

        // Populate PII Protection stats and unmask tokens if present in advice/sbar
        result.setPiiProtected(piiResult.isPiiProtected());
        result.setPiiEntitiesCount(piiResult.getPiiEntitiesCount());
        result.setPiiMaskedTypes(piiResult.getMaskedTypes());
        if (piiResult.isPiiProtected()) {
            result.setSbarSummary(piiResult.reidentify(result.getSbarSummary()));
            result.setAiAdvice(piiResult.reidentify(result.getAiAdvice()));
        }

        // Enforce deterministic 115 Red-Flag floor if input defense detected affirmed emergency signs
        if (defense.isEmergencyRedFlag()) {
            result.setMedicalRelated(true);
            result.setUrgencyLevel("EMERGENCY");
            String currentAdvice = result.getAiAdvice();
            if (currentAdvice == null || currentAdvice.isBlank()) {
                result.setAiAdvice(defense.getEmergencyWarning());
            } else if (!currentAdvice.contains("115")) {
                result.setAiAdvice(defense.getEmergencyWarning() + "\n\n" + currentAdvice);
            }
        }

        // Layer 2 Zero-Prescription Guardrail on all triage outputs
        applyZeroPrescriptionGuardrailForTriage(result);

        return result;
    }

    private void applyZeroPrescriptionGuardrailForTriage(ClinicalAiResult result) {
        if (result == null) {
            return;
        }
        if (result.getSbarSummary() != null && !result.getSbarSummary().isBlank()) {
            result.setSbarSummary(clinicalSafetyGuardrailService.sanitizePatientAdvice(result.getSbarSummary()).sanitizedText());
        }
        if (result.getAiAdvice() != null && !result.getAiAdvice().isBlank()) {
            result.setAiAdvice(clinicalSafetyGuardrailService.sanitizePatientAdvice(result.getAiAdvice()).sanitizedText());
        }
        if (result.getClarifyingQuestions() != null && !result.getClarifyingQuestions().isEmpty()) {
            result.setClarifyingQuestions(clinicalSafetyGuardrailService.sanitizeClarifyingQuestions(result.getClarifyingQuestions()));
        }
        if (result.getSuggestedQuestions() != null && !result.getSuggestedQuestions().isEmpty()) {
            result.setSuggestedQuestions(clinicalSafetyGuardrailService.sanitizeClarifyingQuestions(result.getSuggestedQuestions()));
        }
        if (result.getDoctorRecommendationReason() != null && !result.getDoctorRecommendationReason().isBlank()) {
            ClinicalSafetyGuardrailService.SanitizationResult reasonRes =
                    clinicalSafetyGuardrailService.sanitizePatientAdvice(result.getDoctorRecommendationReason());
            if (reasonRes.intercepted()) {
                result.setDoctorRecommendationReason(
                        ClinicalSafetyGuardrailService.SAFE_FALLBACK_ADVICE.equals(reasonRes.sanitizedText())
                                ? null
                                : reasonRes.sanitizedText()
                );
            }
        }
    }

    private void applyZeroPrescriptionGuardrailForDocument(ClinicalAiResult result) {
        if (result == null) {
            return;
        }
        if (result.getClinicalSummary() != null && !result.getClinicalSummary().isBlank()) {
            result.setClinicalSummary(clinicalSafetyGuardrailService.sanitizeDocumentAdvice(result.getClinicalSummary()).sanitizedText());
        }
        if (result.getPlainLanguageExplanation() != null && !result.getPlainLanguageExplanation().isBlank()) {
            result.setPlainLanguageExplanation(clinicalSafetyGuardrailService.sanitizeDocumentAdvice(result.getPlainLanguageExplanation()).sanitizedText());
        }
        if (result.getSuggestedQuestions() != null && !result.getSuggestedQuestions().isEmpty()) {
            result.setSuggestedQuestions(clinicalSafetyGuardrailService.sanitizeClarifyingQuestions(result.getSuggestedQuestions()));
        }
        if (result.getDoctorRecommendationReason() != null && !result.getDoctorRecommendationReason().isBlank()) {
            ClinicalSafetyGuardrailService.SanitizationResult reasonRes =
                    clinicalSafetyGuardrailService.sanitizeDocumentAdvice(result.getDoctorRecommendationReason());
            if (reasonRes.intercepted()) {
                result.setDoctorRecommendationReason(
                        ClinicalSafetyGuardrailService.SAFE_DOCUMENT_FALLBACK_ADVICE.equals(reasonRes.sanitizedText())
                                ? null
                                : reasonRes.sanitizedText()
                );
            }
        }
        if (result.getIndicators() != null && !result.getIndicators().isEmpty()) {
            for (AbnormalIndicatorDto ind : result.getIndicators()) {
                if (ind != null && ind.getClinicalSignificance() != null && !ind.getClinicalSignificance().isBlank()) {
                    ClinicalSafetyGuardrailService.SanitizationResult sigRes =
                            clinicalSafetyGuardrailService.sanitizeDocumentAdvice(ind.getClinicalSignificance());
                    if (sigRes.intercepted()) {
                        ind.setClinicalSignificance(
                                ClinicalSafetyGuardrailService.SAFE_DOCUMENT_FALLBACK_ADVICE.equals(sigRes.sanitizedText())
                                        ? "Chỉ số cận lâm sàng cần được Bác sĩ chuyên khoa đánh giá trực tiếp trong bối cảnh bệnh sử cụ thể."
                                        : sigRes.sanitizedText()
                        );
                    }
                }
            }
        }
    }

    private String truncatePreview(String raw, int maxLen) {
        if (raw == null) return null;
        String clean = raw.replaceAll("\\s+", " ").trim();
        if (clean.isEmpty()) return null;
        return clean.length() > maxLen ? clean.substring(0, Math.max(0, maxLen - 3)) + "..." : clean;
    }

    private String formatKnowledgeContext(List<ClinicalKnowledgeChunkDto> knowledgeChunks) {
        if (knowledgeChunks == null || knowledgeChunks.isEmpty()) {
            return "";
        }
        StringBuilder knowledgeContext = new StringBuilder();
        knowledgeContext.append("\n\nKHO TRI THỨC Y KHOA CHUẨN ĐÃ TRUY XUẤT TỪ PGVECTOR (WHO ICD-10 / LOINC / QĐ 3280/QĐ-BYT):");
        for (ClinicalKnowledgeChunkDto chunk : knowledgeChunks) {
            knowledgeContext.append(String.format(
                    "\n- [%s | %s | Điểm Vector: %.3f] %s — Chuyên khoa: %s (%s) | Nội dung chuẩn: %s | Nguồn: %s",
                    chunk.getChunkType(),
                    chunk.getCodeRef(),
                    chunk.getSimilarityScore(),
                    chunk.getTitle(),
                    chunk.getSpecialtyName(),
                    chunk.getSpecialtySlug(),
                    chunk.getContent(),
                    chunk.getSourceAuthority()
            ));
        }
        return knowledgeContext.toString();
    }

    private String buildClinicalRecommendationReason(DoctorMatchDto doctor, List<com.mediassist.dto.AbnormalIndicatorDto> indicators) {
        String spec = (doctor.getSpecialties() != null && !doctor.getSpecialties().isEmpty()) ? doctor.getSpecialties().get(0) : "Chuyên khoa";
        String titleAndName = String.format("%s %s", doctor.getAcademicTitle() != null ? doctor.getAcademicTitle() : "BS", doctor.getFullName());

        if (indicators != null && !indicators.isEmpty()) {
            List<String> abnormalSummary = indicators.stream()
                    .filter(i -> "ELEVATED".equalsIgnoreCase(i.getStatus()) || "LOW".equalsIgnoreCase(i.getStatus()))
                    .map(i -> String.format("%s (%s %s)", i.getName(), i.getValue(), i.getUnit()))
                    .limit(3)
                    .toList();

            if (!abnormalSummary.isEmpty()) {
                return String.format("Đề xuất %s (%s) vì tài liệu ghi nhận chỉ số bất thường: %s, cần bác sĩ chuyên khoa thăm khám và định hướng phác đồ can thiệp.",
                        titleAndName, spec, String.join(", ", abnormalSummary));
            }
        }

        return String.format("Đề xuất %s tiếp nhận thăm khám dựa trên năng lực chuyên môn sâu về %s phù hợp với hồ sơ cận lâm sàng.",
                titleAndName, spec);
    }
}
