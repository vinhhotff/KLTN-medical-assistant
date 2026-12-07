# Câu Chuyện Sản Phẩm & Bối Cảnh Thực Tế (Product Storytelling)
## MediAssist-AI: Tái Định Hình Trải Nghiệm Tiếp Cận Y Tế Thông Minh Cho Người Việt

> **Dành cho:** Báo cáo Khóa luận Tốt nghiệp, Hồ sơ Pitching Khởi nghiệp Y tế, Tài liệu Định hướng Sản phẩm (Product Requirement Narrative).  
> **Chủ đề:** Y tế số (HealthTech), Khám bệnh từ xa (Telehealth), Trí tuệ nhân tạo có trách nhiệm (Ethical & Responsible AI).

---

## 1. Điểm Chạm Cảm Xúc & Nỗi Đau Thực Tế (The Problem & The Hook)

### 1.1. Cảnh tượng quen thuộc tại các bệnh viện công tuyến cuối Việt Nam
4 giờ sáng tại Bệnh viện Bạch Mai (Hà Nội) hay Bệnh viện Chợ Rẫy (TP.HCM), sương sớm còn chưa tan nhưng sảnh đăng ký khám bệnh đã chật kín hàng nghìn con người. 
* Những người mẹ ôm con thơ đỏ hỏn, bắt chuyến xe đò lúc nửa đêm từ Cà Mau, Đắk Lắk.
* Những cụ già 70 tuổi ngồi bệt xuống bậc thềm, tay run rẩy cầm xấp hồ sơ bệnh án vàng ố.
* Bệnh nhân phải mất **6 đến 8 tiếng đồng hồ** di chuyển, chờ lấy số, xếp hàng vào phòng khám, nhưng thời gian thực tế bác sĩ có thể ngồi tư vấn trực tiếp cho họ chỉ vỏn vẹn **3 đến 5 phút**.

### 1.2. Ba nghịch lý nhức nhối trong hệ thống y tế hiện nay
1. **Nghịch lý "Quá tải ảo" tại tuyến trên:** Hơn 60% bệnh nhân đến khám tại các bệnh viện trung ương chỉ mắc các bệnh lý thông thường hoặc các triệu chứng ban đầu có thể điều trị hiệu quả tại tuyến cơ sở hoặc qua tư vấn từ xa. Tuy nhiên, vì thiếu sự tin tưởng và thiếu công cụ định hướng, bệnh nhân luôn chọn phương án "vượt tuyến" để an tâm.
2. **Nghịch lý "Tờ giấy xét nghiệm bí ẩn":** Sau khi khám, bệnh nhân cầm trên tay phiếu kết quả xét nghiệm máu, siêu âm, đơn thuốc đầy ắp các từ viết tắt chuyên môn (*AST, ALT, Triglyceride, CrCl, INR, v.v.*). Vì bác sĩ quá bận rộn không thể giải thích cặn kẽ, bệnh nhân ra về trong trạng thái hoang mang, lo sợ tột cùng.
3. **Hiểm họa "Bác sĩ Google" và Hội chứng Cyberchondria:** Khi không có ai giải thích, người bệnh lên mạng tra cứu. Thuật toán tìm kiếm thông thường lập tức trả về những kết cục tồi tệ nhất: từ một cơn đau đầu nhẹ biến thành "u não", từ vết mẩn ngứa biến thành "suy gan giai đoạn cuối". Hậu quả là người bệnh hoảng loạn tâm lý hoặc tự ý mua kháng sinh, thuốc giảm đau liều cao tại các hiệu thuốc trôi nổi, gây nguy hiểm đến tính mạng.

### 1.3. Chuẩn Hóa Trải Nghiệm Bệnh Viện Thực Thụ: Hộ Chiếu Y Tế & Bệnh Án Điện Tử (Hospital HIS/EMR Standards)
Y tế không thể là một ứng dụng "sơ sài vài trường thông tin". Một hệ thống y tế chuẩn mực phải vận hành với sự minh bạch, cẩn trọng và chuẩn chỉ như một bệnh viện đa khoa tuyến trung ương:
1. **Định danh bệnh nhân chuẩn Bộ Y Tế:** Mỗi bệnh nhân sở hữu Mã bệnh nhân độc nhất (`BN-YYYY-XXXXX`), định danh qua Căn cước công dân 12 số và Thẻ Bảo Hiểm Y Tế (BHYT) 15 ký tự.
2. **Hộ chiếu Y tế & Rào chắn Dị ứng Thuốc:** Quản lý nhóm máu (`O+`, `AB+`...) và hệ thống cảnh báo đỏ dị ứng thuốc tức thời (`DỊ ỨNG PENICILLIN - NGUY CƠ SỐC PHẢN VỆ`), ngăn ngừa tuyệt đối sai sót y khoa khi kê đơn.
3. **Bàn làm việc Bác sĩ Lâm sàng (Clinical Workstation):** Bác sĩ tiếp nhận bệnh nhân theo số thứ tự (`STT 08`), đo đạc bảng chỉ số sinh hiệu đầy đủ (Huyết áp, Mạch, Thân nhiệt, Nhịp thở, SpO2, BMI tự động), chẩn đoán bệnh theo Bảng mã bệnh danh quốc tế **ICD-10** của Tổ chức Y tế Thế giới (WHO), và thiết lập toa thuốc điện tử đa hoạt chất kèm liều dùng minh bạch.

---

## 2. Giải Pháp: Sự Ra Đời Của MediAssist-AI

**MediAssist-AI ra đời không phải để thay thế bác sĩ, mà để trở thành "Cầu nối thấu cảm và định hướng y tế thông minh" giữa bệnh nhân và chuyên gia y tế.**

### 2.1. Tầm nhìn (Vision)
Xây dựng một nền tảng khám chữa bệnh từ xa chuẩn doanh nghiệp, nơi mỗi người dân Việt Nam—dù ở vùng sâu vùng xa hay trung tâm đô thị—đều có thể tiếp cận được sự định hướng y khoa chuẩn xác, kịp thời và minh bạch ngay trên chiếc điện thoại thông minh của mình.

### 2.2. Sứ mệnh (Mission)
1. **Phân luồng sơ bộ (Smart Triage):** Giúp bệnh nhân nhận biết mức độ khẩn cấp của triệu chứng và hướng dẫn đến đúng chuyên khoa, giảm bớt chi phí và thời gian đi lại vô ích.
2. **Bình dân hóa ngôn ngữ y khoa (Medical Plain Language Translation):** Sử dụng các mô hình ngôn ngữ lớn đa phương thức (Multimodal LLM) để dịch các chỉ số xét nghiệm khô khan thành ngôn ngữ mộc mạc, dễ hiểu kèm theo những câu hỏi gợi ý để bệnh nhân trao đổi hiệu quả hơn với bác sĩ.
3. **Bác sĩ xác thực (Verified Healthcare):** Mọi ca tư vấn từ xa đều do các bác sĩ có chứng chỉ hành nghề được quản trị viên thẩm định chặt chẽ đảm nhiệm.

### 2.3. Ngôn Ngữ Thiết Kế "Aether Bio-Atelier" — Swiss Clinical Precision (WORK_LOG #103)
Thiết kế trong y tế không chỉ mang tính thẩm mỹ mà là một phần cốt lõi của an toàn lâm sàng và trải nghiệm tâm lý người bệnh. Phiên bản giao diện mới cố ý rời xa hình ảnh "bệnh viện trắng - xanh lạnh" để tạo cảm giác như một **xưởng y khoa tinh tế** — chính xác như bản vẽ kỹ thuật Thuỵ Sĩ nhưng ấm áp như một cuốn sổ khám giấy:
1. **Giấy ấm & Mực Obsidian:** nền Alabaster `#F6F3EC` dịu mắt cho người cao tuổi như Bác Ba, chữ và viền màu mực `#12100E` cho độ tương phản cao, điểm nhấn Cobalt-Indigo `#4338CA`. Cảnh báo cấp cứu giữ màu đỏ son riêng biệt, không lẫn với màu thương hiệu.
2. **Bốn kiểu chữ, bốn vai trò:** Space Grotesk cho tiêu đề rõ ràng, Instrument Serif nghiêng cho điểm nhấn cảm xúc, DM Sans cho nội dung dễ đọc, JetBrains Mono cho mã bệnh nhân, chỉ số xét nghiệm, mã module — giống cách phiếu xét nghiệm in số liệu.
3. **Thanh điều hướng dọc đánh số module:** mỗi cổng (Bệnh nhân `01–04`, Bác sĩ `DR-01–03`, Quản trị `AD-01–07`) có một "bảng điều khiển" màu Obsidian bên trái, giúp người dùng luôn biết mình đang ở bước nào. Trên điện thoại vẫn là thanh điều hướng dưới đáy quen thuộc.
4. **Chuyển động có chừng mực (GSAP):** nội dung trượt vào nhẹ nhàng khi mở trang; nếu thiết bị bật "giảm chuyển động" thì tắt hoàn toàn — tôn trọng người bị chóng mặt, rối loạn tiền đình.
5. **Rào chắn không đổi:** Banner miễn trừ y khoa cố định, nút gọi 115 luôn hiển thị, Red-Flag chặn trước khi gọi LLM.

---


### 2.4. Kiến Trúc Clinical RAG & Giải Bài Toán "Đốt Tiền Token" Bằng OpenRouter Gateway 0đ
Trong các ứng dụng y tế thông thường, nhà phát triển thường mắc phải hai sai lầm lớn:
1. **Lạm dụng API độc quyền trả phí đắt đỏ:** Sử dụng trực tiếp OpenAI GPT-4o với chi phí hàng chục đô-la mỗi ngày khiến ngân sách vận hành cạn kiệt nhanh chóng trong giai đoạn thử nghiệm và triển khai tại các bệnh viện công.
2. **Rủi ro phụ thuộc một nhà cung cấp (Vendor Lock-in):** Khi OpenAI hoặc Google gặp sự cố mạng hoặc khóa API key, toàn bộ hệ sinh thái bệnh viện bị tê liệt.

**Cách tiếp cận đột phá của MediAssist-AI:**
* **Kiến trúc RAG (Retrieval-Augmented Generation):** Không gửi toàn bộ dữ liệu thô vào LLM một cách lãng phí. Hệ thống trước hết dùng `pgvector` để truy xuất đúng top 4 bác sĩ phù hợp nhất và dùng bộ lọc sinh hóa trích xuất các chỉ số bất thường. Sau đó, một *Augmented Prompt* súc tích được tạo ra và gửi tới LLM.
* **OpenRouter Free Tier Gateway:** Tận dụng OpenRouter API để truy cập các mô hình mở tiên tiến nhất hoàn toàn miễn phí (`Gemini 2.0 Flash Free`, `Llama 3.3 70B Free`, `DeepSeek R1 Free`).
* **Cơ chế Xoay Tua Tự Động (Auto-Rotation on HTTP 429):** Mô hình miễn phí thường xuyên bị giới hạn tần suất trong giờ cao điểm. Thuật toán `AiModelRouter` tự động bắt mã `HTTP 429` và nhảy sang mô hình dự phòng kế tiếp trong chưa đầy 1 giây mà người dùng không hề hay biết.
* **Động cơ Offline Safe Fallback Engine:** Nếu toàn bộ mô hình đám mây bị ngắt, động cơ phân tích quy tắc cục bộ sẽ kích hoạt ngay lập tức, đảm bảo bệnh nhân luôn nhận được đánh giá an toàn mà không bao giờ gặp lỗi sập web.

### 2.5. Giao Diện Thiết Kế Lại Theo Google Stitch — Rõ Ràng, Bình Tĩnh, Trung Thực (WORK_LOG #133)
Bộ 14 màn hình thiết kế trên Google Stitch (thư mục `design/stitch/`) thay cho phong cách "Aether Bio-Atelier" ở mục 2.3. Mục tiêu là để người bệnh như Bác Ba hay Chị Mai đọc được ngay điều quan trọng, không phải giải mã một "bảng điều khiển kỹ thuật".

1. **Nền xám lạnh, mỗi vai trò một màu nhấn:** nền `slate-50`, thẻ trắng viền mảnh. Bệnh nhân dùng tím **indigo** (trợ lý triệu chứng, đặt lịch, hồ sơ), phần bệnh án và cổng bác sĩ dùng **teal**, cổng quản trị dùng sidebar xanh navy đậm. Đỏ `rose` chỉ dành cho cấp cứu, vàng `amber` cho cảnh báo y tế.
2. **Điều hướng ngang cho bệnh nhân:** bỏ sidebar đánh số module; thanh trên cùng gồm Lịch hẹn · Trợ lý triệu chứng AI · Tóm tắt bệnh án · Tìm & đặt bác sĩ · Lịch sử sức khỏe, cùng ảnh đại diện dẫn tới "Hồ sơ của tôi". Trên điện thoại là thanh 5 mục ở đáy màn hình.
3. **Ngôn ngữ đời thường:** "Theo dõi tại nhà / Khám trong 1–3 ngày / Cấp cứu ngay" thay cho ROUTINE/URGENT/EMERGENCY; bảng chỉ số xét nghiệm có thanh "So với ngưỡng" và nhãn ↑ Cao / ↓ Thấp / ✓ Bình thường.
4. **Màn hình cấp cứu riêng:** khi Red-Flag kích hoạt, toàn bộ khung chat được thay bằng màn hình đỏ với nút "Gọi cấp cứu 115" cỡ lớn, nút gọi người thân (lấy từ hồ sơ), 4 việc cần làm trong lúc chờ xe, và khóa trò chuyện với AI.
5. **Chỉ hiển thị dữ liệu thật:** phần nào của thiết kế mà backend chưa có dữ liệu (bản đồ bệnh viện gần nhất, giờ trống gần nhất của bác sĩ, chiều cao/cân nặng/thuốc đang dùng, khám qua video…) được ẩn đi thay vì điền số liệu giả. Màn "Chi tiết lịch hẹn" giữ đúng mô hình khám trực tiếp (O2O): phòng khám, số thứ tự, phiếu QR check-in.
6. **Cổng bác sĩ (WORK_LOG #134):** điều hướng ngang màu teal; "Chi tiết ca khám" đặt tóm tắt SBAR từ AI, xét nghiệm đính kèm và hồ sơ bệnh nhân trên cùng một trang trước khi mở bàn khám; "Lịch làm việc" cho bác sĩ mở khung giờ theo buổi và chọn thời lượng ca thay vì bật từng ô 30 phút.
7. **Cổng quản trị (WORK_LOG #135):** sidebar navy tách "Vận hành" và "AI & An toàn"; Thống kê AI, Chi phí AI và Nhật ký kiểm toán dùng ngôn ngữ đời thường (nhãn tiếng Việt cho mã hành động, số tiền nhỏ không bị làm tròn về 0) và chỉ hiển thị số liệu backend thật sự có.
8. **Rào chắn không đổi:** banner "Cảnh báo y tế" cố định trên mọi trang bệnh nhân (không tắt được), số 115 luôn bấm được, Red-Flag chạy trước khi gọi LLM.
9. **Đồng bộ Hồ sơ Sức khỏe & Vị trí Địa phương (PII-Free Health Passport):** Bệnh nhân không cần nhập lại tiền sử bệnh nền, dị ứng, nhóm máu hay khu vực sinh sống (ví dụ: Quy Nhơn, Bình Định) mỗi lần hỏi AI Triage, tóm tắt xét nghiệm hay tìm bác sĩ. Hệ thống tự động trích xuất ngữ cảnh lâm sàng đã khử hoàn toàn định danh cá nhân (không gửi họ tên, SĐT, email, CCCD, BHYT hay địa chỉ nhà) vào prompt AI và ưu tiên gợi ý bác sĩ gần khu vực của người bệnh.

---

## 3. Chân Dung Người Dùng & Bản Đồ Đồng Cảm (User Personas & Empathy Map)

### Persona 1: Bác Ba (63 tuổi, nông dân tại Vĩnh Long)
* **Bối cảnh:** Bác có tiền sử tăng huyết áp và đái tháo đường type 2. Mới đây bác nhận kết quả xét nghiệm định kỳ nhưng chữ in mờ, nhiều chỉ số viết tắt. Con cái đi làm ăn xa tại TP.HCM.
* **Suy nghĩ & Cảm xúc:** *"Tôi không biết chỉ số đường huyết 7.8 này có nguy hiểm không? Có phải sắp biến chứng mù mắt không? Muốn lên Sài Gòn khám lại nhưng xa quá, tốn tiền triệu tiền xe ôm, tàu đò."*
* **Điểm chạm MediAssist-AI:** Cháu nội của Bác chụp hình tờ xét nghiệm tải lên MediAssist-AI. AI tóm tắt bằng tiếng Việt giản dị: *"Chỉ số đường huyết lúc đói hơi cao so với mức chuẩn, bác cần duy trì uống thuốc đều đặn và hạn chế ăn đồ ngọt, chưa có dấu hiệu nguy kịch ngay nhưng cần tái khám bác sĩ Nội tổng quát."* Sau đó hệ thống gợi ý Bác sĩ An chuyên khoa Tim Mạch & Đái Tháo Đường để đặt lịch tư vấn video trực tuyến trong 15 phút.

### Persona 2: Chị Mai (31 tuổi, Trưởng phòng Marketing tại Hà Nội)
* **Bối cảnh:** Làm việc 12 tiếng/ngày, thường xuyên áp lực deadline. Gần đây chị bị hồi hộp, tim đập nhanh từng cơn, mất ngủ.
* **Suy nghĩ & Cảm xúc:** *"Mình rất bận, không thể xin nghỉ cả buổi sáng để đi bốc số ở viện tim được. Lên mạng tra thì bảo có thể bị hở van tim hoặc rối loạn lo âu. Cực kỳ stress."*
* **Điểm chạm MediAssist-AI:** Chị mở trợ lý AI lúc 23h đêm. Trợ lý trò chuyện nhẹ nhàng, khai thác các triệu chứng đi kèm (không khó thở nặng, không đau thắt ngực lan vai) và phân loại nguy cơ ở mức *ROUTINE*. AI gợi ý chị nên gặp bác sĩ Tâm lý hoặc Tim mạch, đồng thời sắp xếp lịch tư vấn video vào tối thứ Bảy thuận tiện.
* **Hộp thư là "trợ lý hành chính" (WORK_LOG #083):** Ngay sau khi đặt lịch, chị nhận email xác nhận chỉ gồm mã lịch hẹn, giờ khám, tên bác sĩ, chuyên khoa và phòng khám. Email **không nhắc gì đến triệu chứng**, nên chị yên tâm dù hộp thư công ty có trợ lý đọc giúp. Thanh toán xong có biên nhận để gửi phòng kế toán; nếu bác sĩ phải hủy lịch, email báo rõ ai hủy và khoản tiền đã được ghi nhận hoàn, còn lý do chi tiết chị xem khi đăng nhập. Quên mật khẩu lúc nửa đêm, chị tự đặt lại qua liên kết trong email trong 1 phút, không cần gọi tổng đài.

### Persona 3: TS. BS. Nguyễn Văn An (Bác sĩ Tim Mạch, BV Đại học Y Dược TP.HCM)
* **Bối cảnh:** Thăm khám trung bình 60 - 80 bệnh nhân mỗi ngày tại phòng khám công. Bác sĩ luôn mong muốn có thêm thời gian lắng nghe bệnh nhân nhưng quá tải.
* **Suy nghĩ & Cảm xúc:** *"Nhiều bệnh nhân đến khám không mang theo giấy tờ cũ hoặc không nhớ mình đã uống thuốc gì. Tôi mất quá nhiều thời gian chỉ để hỏi lại tiền sử bệnh."*
* **Điểm chạm MediAssist-AI:** Khi nhận ca khám từ xa qua MediAssist-AI, Bác sĩ An đã có sẵn **Bản Tóm Tắt Lâm Sàng (SBAR Clinical Summary)** được chuẩn bị sẵn bởi AI: tiền sử triệu chứng, bảng đối chiếu chỉ số xét nghiệm bất thường kèm hình ảnh phiếu khám gốc. Buổi tư vấn diễn ra trọn vẹn, tập trung đúng vào chuyên môn điều trị.

---

## 4. Nguyên Tắc Cốt Lõi: AI Có Trách Nhiệm & Giới Hạn Pháp Lý (Responsible AI)

> [!IMPORTANT]
> **Tuyên Bố Y Tế Bắt Buộc (Legal Medical Disclaimer):**  
> *"MediAssist-AI là công cụ hỗ trợ thông tin và giải thích thuật ngữ y tế, KHÔNG đưa ra chẩn đoán xác định và KHÔNG thay thế chỉ định điều trị của bác sĩ chuyên khoa. Trong các trường hợp cấp cứu (ngất xỉu, đau ngực dữ dội, khó thở cấp, co giật), vui lòng gọi 115 hoặc đến cơ sở y tế gần nhất ngay lập tức."*

### Bốn Trụ Cột Đạo Đức Y Tế Số (Digital Medical Ethics):
1. **Quy tắc Red-Flag Cứng (Hard Rule-Based Safety Filter):** Trước khi gọi mô hình ngôn ngữ lớn (LLM), hệ thống luôn kiểm tra danh sách từ khóa cấp cứu (*đau ngực lan tay trái, méo miệng liệt nửa người, sốt co giật ở trẻ nhỏ, nôn ra máu*). Nếu phát hiện, hệ thống **chặn luồng chat thông thường** và hiển thị cảnh báo đỏ toàn màn hình kèm hotline cấp cứu 115.
2. **Con người kiểm soát tối cao (Human-in-the-loop):** Mọi kết luận tư vấn chính thức, đơn thuốc hoặc lời khuyên điều trị bắt buộc phải do Bác sĩ thật ký duyệt. AI chỉ đóng vai trò thư ký y khoa (Medical Scribe) và trợ lý hỗ trợ phân loại.
3. **Bảo mật dữ liệu sức khỏe (Nghị định 13/2023/NĐ-CP & HIPAA Safe Harbor Privacy Rule):**
   - Tích hợp động cơ **Medical PII De-identification** tương thích 100% chuẩn gán nhãn tập dữ liệu nghiên cứu y tế Việt Nam `Meddies/meddies-pii` (Hugging Face).
   - Tự động khử định danh toàn bộ 6 nhóm thực thể nhạy cảm (`human_name`, `id_number` CCCD/CMND/BHYT/Mã BN, `phone_number`, `address`, `date` ngày sinh, `email`) trước khi gửi dữ liệu sang các mô hình AI đám mây (Gemini / OpenRouter).
   - Đảm bảo LLM bên ngoài chỉ tiếp nhận các token ẩn danh (`[BỆNH_NHÂN_1]`, `[SỐ_ĐỊNH_DANH_1]`, `[SĐT_1]`), triệt tiêu 100% nguy cơ rò rỉ dữ liệu cá nhân y tế qua mạng.
   - Khi nhận phản hồi từ LLM, hệ thống tự động hoàn nguyên (Re-identification) trên bộ nhớ RAM của client để mang lại trải nghiệm thân thiện cho người bệnh mà không lưu vết danh tính lên các dịch vụ đám mây bên thứ ba.
   - Ảnh chụp hồ sơ bệnh án được lưu trữ trên vùng nhớ mã hóa MinIO S3 Private EMR Storage và URL truy cập tệp chỉ có hiệu lực tạm thời (Pre-signed URL).
4. **Không Hallucination (Kiểm soát suy đoán vô căn cứ):** Sử dụng kỹ thuật Prompt Engineering chặt chẽ, bắt buộc mô hình trích dẫn trực tiếp từ văn bản hình ảnh được tải lên, nghiêm cấm việc suy đoán phỏng đoán chỉ số xét nghiệm nếu hình ảnh mờ không đọc được.

---

## 5. Kịch Bản Trình Bày (Elevator Pitch cho Khóa Luận Tốt Nghiệp)

> *"Kính thưa Thầy Cô trong Hội đồng và các bạn!  
> Hãy thử tưởng tượng một buổi sáng, người thân của chúng ta thức dậy với một cơn đau bất thường, hoặc cầm trên tay một tờ kết quả xét nghiệm đầy những chữ viết tắt khó hiểu. Nỗi sợ hãi lớn nhất lúc đó không chỉ là bệnh tật, mà là **sự mù mờ thông tin** và **sự bất lực khi nghĩ đến cảnh chen chúc xếp hàng từ 4 giờ sáng tại bệnh viện**.  
> 
> Đề tài **MediAssist-AI** của nhóm chúng em ra đời để trả lời câu hỏi: *Làm thế nào để công nghệ AI hiện đại và nền tảng Web hiệu năng cao có thể giải quyết được nghịch lý quá tải y tế và trao quyền hiểu biết cho người bệnh một cách an toàn nhất?*  
> 
> Bằng việc kết hợp kiến trúc backend doanh nghiệp **Java Spring Boot 3** vững chắc, cơ chế **Cache 2 lớp L1/L2 chịu tải cao**, cơ sở dữ liệu **PostgreSQL với pgvector** tìm kiếm bác sĩ theo ngữ nghĩa triệu chứng, và đặc biệt là hệ thống **AI Triage & Document Summarizer có rào chắn đạo đức nghiêm ngặt**, MediAssist-AI không chỉ là một bài toán kỹ thuật phần mềm xuất sắc, mà còn là một sản phẩm mang đậm tính nhân văn sâu sắc vì cộng đồng y tế Việt Nam."*

---

## 6. Lòng Tin Qua Hộp Thư: Email An Toàn Cho Bệnh Nhân Việt (WORK_LOG #083)

Ở Việt Nam, nhiều bệnh nhân dùng chung email với người thân hoặc dùng email công ty; thư "nhắc lịch khám chuyên khoa X vì triệu chứng Y" có thể làm lộ bệnh tình ngoài ý muốn. MediAssist-AI chọn nguyên tắc: **email lo việc hành chính, ứng dụng lo việc lâm sàng.**

* **Xác thực email khi đăng ký:** bệnh nhân vẫn dùng thử ngay (trợ lý triệu chứng, xem bác sĩ), nhưng phải xác thực email trước khi đặt lịch hoặc thanh toán, vì đây là kênh duy nhất nhận xác nhận lịch, thông báo hủy, biên nhận và liên kết khôi phục tài khoản. Bác Ba (Persona 1) dùng email của cháu nội: cháu chỉ cần bấm một liên kết, sau đó mọi email lịch khám của bác đều tới đúng người.
* **Quên mật khẩu không cần tổng đài:** liên kết đặt lại có hiệu lực 30 phút, dùng một lần; hệ thống không tiết lộ email có tồn tại hay không.
* **Không bao giờ có dữ liệu y tế trong email:** không lý do khám, không triệu chứng, không kết quả xét nghiệm, không lý do hủy. Bệnh nhân đăng nhập để xem chi tiết, nơi mọi lượt xem đều được kiểm soát quyền và ghi nhật ký.
* **Bác sĩ An (Persona 3)** nhận email "Lịch hẹn mới" để chủ động sắp xếp thời gian, nhưng thông tin lâm sàng của bệnh nhân chỉ mở được trong hệ thống, đúng quan hệ điều trị (UC-27).

---

## 7. Chuẩn Hóa Kiểu Chữ Lâm Sàng Tiếng Việt (Vietnamese Clinical Typography Standard - WORK_LOG #115)

Đối với bệnh nhân cao tuổi (như Bác Ba - Persona 1) và bác sĩ làm việc cường độ cao (Bác sĩ An - Persona 3), việc giao diện hiển thị quá nhiều phông chữ khác nhau hoặc bị lỗi dấu tiếng Việt (nhảy phông chữ giữa chừng trên các ký tự `ă, â, đ, ê, ô, ơ, ư, ệ, ẫ...`) gây mỏi mắt và giảm sự tin cậy y khoa. MediAssist-AI áp dụng hệ thống kiểu chữ đồng nhất:

* **Phông chữ chủ đạo duy nhất (`Be Vietnam Pro` & `Inter`)**: Được thiết kế chuyên biệt cho hệ thống dấu thanh và dấu mũ tiếng Việt, giúp 100% tiêu đề, nhãn điều hướng, chỉ số xét nghiệm và nội dung tư vấn hiển thị đồng nhất, tròn trịa và dễ đọc ở mọi kích cỡ màn hình.
* **Loại bỏ sự pha trộn phông chữ rối mắt**: Bỏ kiểu chữ Serif nghiêng (`Instrument Serif`) không hỗ trợ tiếng Việt giữa câu tiêu đề và thu gọn việc lạm dụng chữ đơn cách (`Monospace`) trên văn bản tiếng Việt thông thường.
* **Căn chỉnh số học chính xác (`tabular-nums`)**: Mọi chỉ số sinh tồn (Huyết áp, SpO2, Nhịp tim), kết quả xét nghiệm LOINC và chi phí khám đều bật chế độ `font-variant-numeric: tabular-nums` để các chữ số thẳng hàng tuyệt đối theo cột dọc mà vẫn giữ nguyên nét chữ mềm mại, dễ nhìn.

