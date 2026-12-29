# ĐỀ BÀI ĐỒ ÁN CHÍNH THỨC (AWS FCAJ CAPSTONE PROJECT)

**Đơn vị đặt hàng:** Ban Giám đốc Bệnh viện Đa khoa MedBooking  
**Tên đề tài:** *Số hóa Toàn diện Dịch vụ Khám chữa bệnh MedBooking: Tích hợp Thanh toán Trực tuyến, CI/CD Tự động, Quản trị Dữ liệu Y tế & Trợ lý AI Điều hướng Bệnh nhân trên AWS*  
**Nền tảng kế thừa:** `Nhom1_MedicalBookingApp` (Vue 3 + Spring Boot 4 / Java 21 + MySQL 8)  
**Môi trường triển khai mục tiêu:** AWS Region `ap-southeast-1` (Singapore) kết hợp hệ sinh thái DevOps/SaaS ngoài AWS  

---

## PHẦN I. BỐI CẢNH BỆNH VIỆN & BÀI TOÁN ĐẶT HÀNG

### 1.1. Hiện trạng Bệnh viện
Bệnh viện Đa khoa MedBooking hiện đang vận hành **6 chuyên khoa mũi nhọn** (Tim Mạch, Nhi Khoa, Da Liễu, Răng Hàm Mặt, Thần Kinh, Cơ Xương Khớp) với đội ngũ **12+ bác sĩ chuyên khoa** (CKI, CKII, TS.BS, PGS.TS; mức phí khám từ `350.000đ` đến `600.000đ`/lượt).

Trước đây, bệnh viện đã có một **phần mềm thử nghiệm cục bộ (`Nhom1_MedicalBookingApp`)** chạy bằng Docker Compose gồm web đặt lịch (Vue 3), máy chủ nghiệp vụ (Spring Boot 4 / Java 21) và cơ sở dữ liệu (MySQL 8). Tuy nhiên, phần mềm này **chưa thể đưa vào phục vụ bệnh nhân thật** vì 4 điểm nghẽn thực tế sau:

1. **Chưa có quy trình vận hành & triển khai sản phẩm thật:** Việc kiểm thử và phát hành code còn thủ công, chưa có pipeline CI/CD tự động; chưa có hạ tầng đám mây HTTPS chịu tải; cơ chế xác thực hiện tại mới dừng ở mã token giả lập (`mock-jwt-token`, `admin-token`); thanh toán thẻ Stripe chưa có cơ chế xác thực webhook phía máy chủ.
2. **Nghẽn tổng đài & Thất thoát suất khám:** Bệnh nhân chưa tự tra được chuyên khoa phù hợp với triệu chứng; nhiều người đặt giữ chỗ trên web rồi bỏ ngang không thanh toán gây mất suất của người bệnh thật; khi bác sĩ có ca mổ đột xuất cần hủy ca làm việc thì khâu thông báo và tính hoàn tiền dễ phát sinh khiếu nại.
3. **Ban Giám đốc thiếu số liệu điều hành:** Chủ bệnh viện chưa có hệ thống báo cáo phân tích theo ngày/tháng để theo dõi khoa nào quá tải, bác sĩ nào có tỷ lệ lấp đầy thấp, tỷ trọng doanh thu tiền mặt so với thanh toán thẻ, hay mỗi tuần mất bao nhiêu lượt đặt do khách bỏ ngang quá 15 phút.
4. **Rủi ro pháp lý & An toàn Y tế:** Hồ sơ bệnh nhân chứa dữ liệu định danh và thông tin sức khỏe nhạy cảm (`phone`, `email`, `dob`, `address`, `blood_type`, `symptoms`). Bệnh viện yêu cầu tuyệt đối không để lộ thông tin này sang tầng báo cáo hoặc mô hình AI; đồng thời mọi công cụ AI hỗ trợ bệnh nhân **tuyệt đối không được tự ý chẩn đoán bệnh hay kê đơn thuốc**.

### 1.2. Mục tiêu đầu tư & Ràng buộc từ Chủ Bệnh viện
- **Chạy thật toàn trình:** Kết hợp đồng bộ giữa hạ tầng đám mây AWS (`ap-southeast-1` Singapore), quy trình CI/CD tự động (**GitHub Actions**), cổng thanh toán trực tuyến (**Stripe**), môi trường dev **Docker** và bộ kiểm thử tự động (**JUnit 5 + Vitest**).
- **Chiến lược B (Tối ưu chi phí tối đa):** Bệnh viện có ngân sách công nghệ vừa phải, ưu tiên dịch vụ serverless/pay-per-use và loại bỏ hoàn toàn các tài nguyên tốn phí nền cao 24/7 (không `NAT Gateway`, không `OpenSearch Serverless`; các tác vụ **AWS DMS** dùng cho di trú On-Premise/CDC chỉ khởi chạy khi thực hiện migration/demo và tắt/xóa Replication Instance ngay sau khi hoàn tất).
- **Chuyển giao chuẩn Workshop FCAJ:** Hạ tầng AWS thao tác trực quan qua **AWS Console**, kèm tài liệu hướng dẫn từng bước cả phần Cloud lẫn phần CI/CD – kiểm thử ngoài AWS để đội IT nội bộ của bệnh viện tiếp quản lâu dài.

---

## PHẦN II. ĐẶC TẢ LOGIC NGHIỆP VỤ BẮT BUỘC CỦA BỆNH VIỆN

### 2.1. Định danh, Tài khoản & Phân quyền (Identity & RBAC)
1. **3 vai trò độc lập:** `patient` (Bệnh nhân), `doctor` (Bác sĩ), `admin` (Quản trị viên bệnh viện).
2. **Đăng ký & Xác minh chính chủ:**
   - Bệnh nhân tự đăng ký bằng Email và bắt buộc xác thực qua mã **OTP gửi về Email** trước khi được phép đăng nhập và đặt lịch (giới hạn thời gian hiệu lực và chống spam gửi lại OTP).
   - Toàn bộ phiên đăng nhập phải dùng **định danh & JWT chuẩn công nghiệp (`Amazon Cognito`)**, ánh xạ chặt chẽ với hồ sơ người dùng trong MySQL; loại bỏ hoàn toàn cơ chế token giả lập.
3. **Phân quyền nghiệp vụ nghiêm ngặt:**
   - *Bệnh nhân:* Chỉ được xem/đặt/đổi/hủy/thanh toán cho các lịch hẹn của **chính mình**.
   - *Bác sĩ:* Chỉ được tạo/sửa/hủy **ca làm việc của chính mình** và xem danh sách lịch hẹn thuộc mình phụ trách.
   - *Admin:* Quản trị toàn bộ tài khoản, chuyên khoa, bác sĩ, bệnh nhân và lịch hẹn; được phép khóa/mở khóa tài khoản tức thì (khi nâng cấp một tài khoản thành Bác sĩ bắt buộc phải khởi tạo/đồng bộ đầy đủ hồ sơ chuyên môn).

### 2.2. Quản lý Ca khám & Chống quá tải (Schedule & Concurrency)
1. **Quy tắc tạo/sửa ca làm việc** (`ScheduleServiceImpl`):
   - Không được phép tạo hoặc sửa ca khám về **ngày trong quá khứ**.
   - Giờ kết thúc phải lớn hơn giờ bắt đầu (`end_time > start_time`).
   - Một bác sĩ không được phép tạo 2 ca làm việc có **khung giờ chồng chéo (overlapping)** trong cùng một ngày.
   - Mỗi ca quy định số bệnh nhân tối đa (`max_patients > 0`, mặc định `5` nếu không chỉ định).
2. **Chống đặt trùng & Vượt suất (Anti-Overbooking):**
   - Khóa giao dịch (`FOR UPDATE` qua `sp_BookAppointment`) đảm bảo **tổng số lịch `pending` + `confirmed` không bao giờ vượt quá `max_patients`**.
   - Một bệnh nhân không được đặt trùng 2 lịch còn hiệu lực (`pending`/`confirmed`) vào cùng 1 ca khám.
3. **Xử lý khi Bác sĩ bận đột xuất (Hủy ca làm việc):**
   - Khi bác sĩ hủy ca (`sp_CancelSchedule`), toàn bộ lịch hẹn `pending`/`confirmed` thuộc ca đó tự động chuyển `cancelled` và hóa đơn chưa thanh toán chuyển `failed` (kèm ghi nhận đối soát nếu đã thanh toán).

### 2.3. Vòng đời Lịch hẹn & Thu hồi Suất giữ chỗ ảo
1. **Máy trạng thái lịch hẹn (State Machine):**
   - Gồm 4 trạng thái: `pending` (Chờ thanh toán) → `confirmed` (Đã xác nhận) → `completed` (Đã khám) hoặc `cancelled` (Đã hủy).
   - **Bất biến chuyển trạng thái:** Lịch đã `cancelled` hoặc `completed` là trạng thái cuối, **tuyệt đối không thể hủy lại, đổi lịch, xác nhận thanh toán hay khôi phục**.
2. **Tự động thu hồi giữ chỗ ảo (Auto-Expiration):**
   - Đơn đặt lịch mới ở trạng thái `pending` chỉ giữ suất trong **15 phút**. Hệ thống tự động quét định kỳ mỗi **5 phút** (`evt_CleanupPendingAppointments`) để hủy các đơn `pending` quá 15 phút và trả lại suất trống.
3. **Đổi lịch khám (`sp_RescheduleAppointment`):**
   - Chỉ áp dụng cho lịch `pending` hoặc `confirmed`, chuyển sang một ca khác còn chỗ của **cùng bác sĩ**.
4. **Thông báo sau đặt lịch (`AppointmentNotificationListener`):**
   - Chỉ gửi email xác nhận (Bác sĩ, Chuyên khoa, Ngày/Giờ khám, Triệu chứng, Phí khám) **sau khi commit DB (`AFTER_COMMIT`)**. Nếu dịch vụ gửi mail lỗi tạm thời, giao dịch đặt lịch đã thành công vẫn phải giữ nguyên.

### 2.4. Thanh toán Ngoài (Stripe) & Chính sách Hủy lịch – Hoàn tiền Minh bạch
1. **Thanh toán (`cash` / `card`):**
   - Hỗ trợ thanh toán tiền mặt tại quầy (`cash`) và thẻ trực tuyến (`card` qua **Stripe PaymentIntent**).
   - Đảm bảo tính **Idempotent** (xác nhận lặp lại trên hóa đơn `success` không tạo giao dịch trùng hoặc ghi đè `payment_method`/`paid_at`); chặn thanh toán trên hóa đơn `failed`.
   - **Gia cố Stripe thực tế:** Bắt buộc xác minh qua **Stripe Webhook** (kiểm tra chữ ký `Stripe-Signature`) hoặc đối soát trực tiếp trạng thái `PaymentIntent` với Stripe API phía Backend trước khi đánh dấu thanh toán `success`.
2. **Xem trước & Quy tắc Hủy lịch (`CancellationAdvisor`):**
   - Trước khi bấm hủy, bệnh nhân phải xem được kết quả `cancellation-preview`: *có được phép hủy không, lý do chặn (nếu có), số tiền hoàn dự kiến và chi tiết từng khoản trừ*.
   - **3 điều kiện chặn hủy:**
     1. *Trạng thái:* Lịch đã `cancelled` hoặc `completed` → **Cấm hủy**.
     2. *Thời gian:* Lịch đã quá giờ bắt đầu khám → **Cấm hủy**.
     3. *Báo trước tối thiểu:* Phải hủy trước giờ khám ít nhất **2 giờ (120 phút)** → Dưới 2 giờ **Cấm hủy**.
   - **Công thức tính hoàn tiền:**
     - Hóa đơn chưa thanh toán (`pending`): Hủy lịch và đóng hóa đơn thành `failed`, tiền hoàn = `0đ`.
     - Hóa đơn đã thanh toán (`success`):
       - Hủy trước **≥ 24 giờ**: Hoàn 100% tiền khám (nếu trả `card`, trừ phí xử lý thẻ **10.000đ**).
       - Hủy trước **từ 2 giờ đến < 24 giờ**: Trừ **30% phí hủy muộn** (còn 70%); nếu trả `card`, trừ tiếp tối đa **10.000đ** phí xử lý thẻ (không âm).
       - Hóa đơn `success` giữ nguyên trạng thái lịch sử để đối soát hoàn tiền, không đánh dấu thành `failed`.

### 2.5. Quản trị Dữ liệu, Di trú On-Premises, Bảo mật Y tế (PII) & Báo cáo Ban Giám đốc
1. **Di trú dữ liệu On-Premises lên Cloud & Tách tải OLTP/OLAP:**
   - Bệnh viện đang có dữ liệu vận hành hiện hữu tại máy chủ nội bộ (On-Premises MySQL / Docker tại chỗ) gồm danh mục 6 chuyên khoa, 12+ bác sĩ, hồ sơ bệnh nhân, lịch khám cũ và 6 Stored Procedures + Event Scheduler. Khi chuyển lên AWS phải di trú toàn vẹn dữ liệu sang hệ thống mới, đối soát không sai lệch bản ghi/khóa ngoại/bảng mã `utf8mb4`.
   - Không chạy thống kê nặng trực tiếp trên database đặt lịch; đồng bộ CDC/batch sang kho dữ liệu **Modern Data Lakehouse (`S3 + Apache Iceberg`)** theo 3 tầng: **Bronze (Raw/Landing)** → **Silver (Cleaned/Conformed — hỗ trợ ACID Upsert/Merge, Schema Enforcement, Time Travel)** → **Gold (Curated/Serving — Star Schema Fact/Dim)**.
2. **Quản trị Dữ liệu, Bảo vệ PII & Chất lượng Dữ liệu:**
   - Áp dụng **phân quyền chi tiết tới cấp Cột và Dòng (Column & Row-Level Access Control)** và mã hóa dữ liệu; che mờ/băm (`mask/hash`) các trường `phone`, `email`, `address`, tổng quát hóa `dob` thành nhóm tuổi/năm sinh, tách riêng `blood_type`, `symptoms` ở tầng Silver/Gold trước khi đưa vào báo cáo hoặc AI.
   - Kiểm tra chất lượng dữ liệu tự động (`Data Quality`) và giám sát pipeline (`Observability`) để chặn null khóa ngoại, số tiền âm, trạng thái bất hợp lý.
3. **Bộ dữ liệu vận hành & 4 nhóm KPI Dashboard:**
   - Có dữ liệu giả lập lịch sử **3–6 tháng** phản ánh đủ kịch bản thực tế.
   - Dashboard tương tác có bộ nhớ đệm tốc độ cao (**SPICE Caching**) hiển thị đủ: (1) Doanh thu theo ngày/tháng, chuyên khoa, bác sĩ & phương thức `cash`/`card`; (2) Tỷ lệ lấp đầy ca khám (`Booked / Max Patients`) & khung giờ cao điểm; (3) Tỷ lệ hủy (bệnh nhân vs bác sĩ hủy ca) & tỷ lệ đơn treo quá 15 phút; (4) Thời gian trung bình từ lúc đặt tới lúc thanh toán thành công.

### 2.6. Trợ lý AI Chăm sóc & Điều hướng Bệnh nhân 24/7
1. **Điều hướng chuyên khoa thông minh:** Bệnh nhân mô tả triệu chứng tiếng Việt → AI gợi ý đúng chuyên khoa trong 6 khoa, đề xuất bác sĩ phù hợp kèm học vị, giá khám và **khung giờ trống thực tế**.
2. **Giải đáp chính sách chính xác (RAG):** Trả lời đúng quy trình OTP, tự hủy 15 phút, mốc 2 giờ / 24 giờ (30%), phí 10.000đ thẻ, cách thanh toán.
3. **Thao tác Đặt / Đổi / Hủy trong khung chat (Full Agentic):**
   - Hỗ trợ bệnh nhân **đã đăng nhập** xem lịch hẹn, xem trước tiền hoàn (`cancellation-preview`) và thực hiện Đặt / Đổi / Hủy lịch ngay trong chat.
   - **Quy tắc xác nhận bắt buộc:** Trước mọi thao tác ghi DB, AI phải tóm tắt đầy đủ thông tin và yêu cầu bệnh nhân **Confirm** tường minh; mọi API ghi phải chạy bằng chính JWT của bệnh nhân đó.
4. **Lằn ranh đỏ An toàn Y khoa:**
   - **Không chẩn đoán khẳng định bệnh** và **không kê đơn/liều thuốc**, luôn kèm khuyến cáo tham khảo bác sĩ.
   - **Cảnh báo cấp cứu:** Khi phát hiện triệu chứng nguy kịch (đau thắt ngực dữ dội, khó thở cấp, ngất, chảy máu nặng...), ưu tiên khuyến cáo **gọi 115 / đến khoa cấp cứu gần nhất ngay** thay vì dẫn đặt lịch chờ.
   - Chặn câu hỏi ngoài phạm vi & lọc PII; lịch sử chat tự động xóa theo TTL.

---

## PHẦN III. HỆ SINH THÁI CÔNG NGHỆ & QUY ĐỊNH VAI TRÒ CHẶT CHẼ CỦA 3 THÀNH VIÊN

### 3.1. Bảng tổng hợp Dịch vụ AWS & Dịch vụ ngoài AWS
| Mảng | Dịch vụ trên AWS (`ap-southeast-1`) | Dịch vụ / Công cụ ngoài AWS |
| :--- | :--- | :--- |
| **Thành viên 1 (Infra, Auth & CI/CD)** | VPC (0đ NAT), S3 + CloudFront, ALB, ECR, ECS Fargate, RDS MySQL 8.0, Amazon Cognito, Amazon SES, Secrets Manager, CloudWatch, AWS Budgets | **GitHub & GitHub Actions** (CI/CD qua OIDC), **Docker / Docker Compose** (dev local), **Stripe** (Payment API + Webhook), **Gmail SMTP** (fallback dev), **JUnit 5 / Vitest**, **Swagger / OpenAPI 3** |
| **Thành viên 2 (Data & BI)** | **Source & Ingestion:** On-Premises MySQL, **AWS DMS** (Migration & Log-Based CDC), **Amazon EventBridge / S3 Landing** · **Lakehouse & Transform:** **Amazon S3 + Apache Iceberg** (Bronze/Silver/Gold), **AWS Glue Studio / Spark ETL** (Iceberg Upserts), **AWS Glue Data Catalog** · **Governance & Quality:** **AWS Lake Formation** (Column/Row-Level Access Control), **AWS KMS**, **IAM**, **AWS Glue Data Quality**, **Amazon CloudWatch** · **Analytics & BI:** **Amazon Athena**, **Amazon QuickSight** (SPICE Caching) *(không dùng SageMaker)* | **Python (`Faker`/`Pandas`)** sinh dữ liệu giả lập 3–6 tháng, **DBeaver / MySQL CLI / `mysqldump`** (tách schema/Stored Procedures & test SQL), **GitHub** (quản lý PySpark ETL & SQL migration qua PR) |
| **Thành viên 3 (AI Chatbot)** | Amazon Bedrock (FM + Converse API / Agents), Bedrock Knowledge Bases, **Amazon S3 Vectors**, Bedrock Guardrails, AWS Lambda, API Gateway HTTP API, Amazon DynamoDB (TTL) | **Vue 3 / Axios / EventBus** (Chat Widget UI), **OpenAPI 3 Spec** (từ Swagger Backend), **Postman / Hoppscotch** (test API & Guardrail), **GitHub** (PR & deploy Lambda/UI qua Actions) |

---

### 3.2. Nhiệm vụ & Quyền sở hữu của Thành viên 1 (Bạn): Cloud Infra, Security, Cognito & DevOps CI/CD
1. **Môi trường Dev & Quy trình GitHub (`Ngoài AWS`):**
   - Chuẩn hóa **Docker Compose** chạy cục bộ (`local` dùng Gmail SMTP / Stripe Test; `prod` dùng SES / Secrets Manager).
   - Thiết lập **GitHub Repository**, bảo vệ nhánh `main`, quy định Pull Request review cho cả 3 thành viên.
2. **CI/CD Tự động với `GitHub Actions`:**
   - **CI (PR / Push):** Tự động chạy `./mvnw test` (JUnit 5/Mockito) cho Backend và `npm test` (Vitest) + `npm run build` cho Frontend.
   - **CD (Merge `main`):** Xác thực sang AWS qua **GitHub OIDC Provider + IAM Role** (không lưu AWS Access Key tĩnh) → build Docker image đẩy lên **ECR** & cập nhật **ECS Fargate**; build Vue 3 đẩy lên **S3** & tạo **CloudFront Invalidation**.
3. **Hạ tầng Mạng, Compute, RDS & Secrets trên `AWS Console` (`ap-southeast-1`):**
   - Tạo VPC 2 AZs (2 Public Subnets cho ALB & ECS; 2 Private Subnets cho RDS), **0đ NAT Gateway**: SG của ECS chỉ mở cổng `8082` từ SG của ALB; SG của RDS chỉ mở `3306` từ SG của ECS, **DMS**, Glue và Lambda (tắt Public IP).
   - Tạo **RDS MySQL 8.0 trống** (Single-AZ `t3.micro`/`t4g.micro`), Parameter Group bật `event_scheduler = ON` và `utf8mb4`, rồi bàn giao endpoint cho Thành viên 2 thực hiện di trú dữ liệu từ On-Premises lên RDS.
   - Cấu hình **S3 + CloudFront** (HTTPS, Behavior `/api/*` → ALB và `/ai/*` → API Gateway Chatbot), **Secrets Manager** (`STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET`, DB credentials), **Amazon SES**, **IAM Least Privilege**, **CloudWatch Logs/Alarms** và **AWS Budgets**.
4. **Nâng cấp Bảo mật Code & Thanh toán:**
   - Tạo **Amazon Cognito User Pool** (3 Groups `patient`, `doctor`, `admin`, OTP qua SES, seed 15 tài khoản mẫu); tích hợp **Spring Security OAuth2 Resource Server** (map `cognito_sub` ↔ `users.id`, phân quyền từng API, siết `CorsConfig`) và **Cognito SDK** vào Frontend (`auth.js`, `axios.js`, `AuthView.vue`, `AdminLogin.vue`).
   - Bổ sung **Stripe Webhook** (hoặc xác thực `PaymentIntent` phía Backend với Stripe API) và cung cấp **OpenAPI / Swagger** (`/v3/api-docs`) chuẩn cho Thành viên 3.
   - *Ranh giới:* Không viết Glue ETL hay logic Chatbot; chịu trách nhiệm mở quyền IAM/mạng theo Hợp đồng Tích hợp cho Thành viên 2 và 3.

---

### 3.3. Nhiệm vụ & Quyền sở hữu của Thành viên 2: Data Engineering, Migration, Lakehouse Governance & BI
*(Triển khai trọn vẹn 6 bước kiến trúc Modern Data Lakehouse trên AWS, loại bỏ hoàn toàn phần Amazon SageMaker)*
1. **Source On-Premises → RDS Migration & OLTP Enrichment (`AWS DMS` + `Ngoài AWS`):**
   - Thực hiện **di trú toàn bộ dữ liệu từ On-Premises MySQL (Docker nội bộ) lên AWS RDS MySQL trống** do Thành viên 1 cấp:
     - Tách export/import phần cấu trúc bảng, 6 Stored Procedures và Event Scheduler `evt_CleanupPendingAppointments` (`mysqldump --no-data --routines --events`).
     - Dùng **AWS DMS** (`Full Load` + `Data Validation`) kéo dữ liệu bảng từ On-Premises sang RDS (kết hợp đối soát số dòng, khóa ngoại, bảng mã `utf8mb4`), sau đó tắt/xóa DMS Replication Instance nếu chuyển sang chế độ tiết kiệm chi phí.
   - Chạy `migration.sql` (thêm `cognito_sub` cho `users` và `updated_at` cho các bảng giao dịch), kiểm thử 6 Stored Procedures bằng **DBeaver / MySQL CLI**, và nạp bộ **Synthetic Data 3–6 tháng** bằng **Python (`Faker`/`Pandas`)**; tối ưu Index & cấu hình Backup/Snapshot.
2. **Ingestion & CDC (`AWS DMS` / `Amazon EventBridge` + `S3 Landing`):**
   - Thiết lập luồng **Log-Based CDC** bằng **AWS DMS** (khi chạy CDC) **HOẶC** luồng batch qua **Amazon EventBridge / S3 Landing** đẩy dữ liệu thay đổi từ OLTP Database (On-Premises / RDS) vào **Bronze Layer** trên S3.
3. **Storage & Medallion Lakehouse (`Amazon S3 + Apache Iceberg`):**
   - Xây dựng **Amazon S3 Lakehouse** dùng định dạng bảng **Apache Iceberg** (hỗ trợ ACID Transactions, Upsert/Merge & Time Travel):
     - **Bronze Layer (Raw / Landing):** Lưu CDC Records & Append-only History (JSON/Parquet).
     - **Silver Layer (Cleaned / Conformed):** Bảng **Iceberg** chuẩn hóa, loại trùng (De-duplicated), ép schema (Schema Enforced), cập nhật bằng **Incremental UPSERT / MERGE** và thực thi **Mask/Hash PII** (`phone`, `email`, `address`, tổng quát hóa `dob`, tách `blood_type`/`symptoms`).
     - **Gold Layer (Curated / Serving):** Mô hình Star Schema gồm bảng Fact/Dim & Aggregates (`fact_appointments`, `fact_payments`, `dim_doctors`, `dim_specialties`, `daily_clinic_kpi`).
4. **Transform, Catalog, Data Governance & Quality (`AWS Glue` + `Lake Formation` + `KMS` + `CloudWatch`):**
   - Dùng **AWS Glue Studio / Spark ETL** (Apache Spark Iceberg Upserts, quản lý script trên GitHub) xử lý Business Rules, Gold Aggregation và đồng bộ **AWS Glue Data Catalog**.
   - Cấu hình **AWS Lake Formation** thiết lập **Column & Row-Level Access Control** và Data Governance kết hợp **AWS KMS** & **IAM**.
   - Bật **AWS Glue Data Quality** và giám sát log/alert pipeline bằng **Amazon CloudWatch**.
5. **Analytics, BI Consumption & Data-for-AI (`Athena` + `QuickSight SPICE` — Không dùng SageMaker):**
   - Dùng **Amazon Athena** (Serverless SQL Query Engine) truy vấn Ad-hoc SQL & kiểm chứng Time Travel trên các bảng Iceberg thông qua Glue Data Catalog & Lake Formation.
   - Kết nối **Amazon QuickSight** (bật **SPICE Caching**) dựng Interactive BI Dashboard đáp ứng đủ 4 nhóm KPI Ban Giám đốc.
   - Xuất bộ tri thức sạch (`0% PII`: chuyên khoa, bác sĩ, quy định hủy/hoàn tiền, ánh xạ triệu chứng tham khảo) sang **S3 Knowledge Bucket** cho Thành viên 3 (Users & Apps / AI).
   - *Ranh giới:* Không sửa code Java/Vue 3 hay tự tạo VPC/ECS; mọi kết nối tới RDS đi qua thông số/SG do Thành viên 1 cấp.

---

### 3.4. Nhiệm vụ & Quyền sở hữu của Thành viên 3: GenAI Agentic Chatbot Engineer
1. **RAG & An toàn Y khoa (`Amazon Bedrock`):**
   - Tạo **Knowledge Base for Amazon Bedrock** đọc từ S3 Knowledge Bucket (của Thành viên 2), sử dụng **Amazon S3 Vectors** làm Vector Store (**cấm OpenSearch Serverless**).
   - Cấu hình **Amazon Bedrock Guardrails** chặn chẩn đoán bệnh/kê đơn, kích hoạt cảnh báo cấp cứu 115, chống Prompt Injection và lọc PII.
2. **Agentic Orchestrator & Bộ nhớ (`Lambda` + `API Gateway` + `DynamoDB`):**
   - Dựa vào **OpenAPI / Swagger spec** Backend (Thành viên 1), xây dựng **Bedrock Agent** (hoặc Lambda Converse API + Tool Use) + **AWS Lambda Action Groups** gọi Backend qua ALB.
   - Cài đặt Tool **Read** (gợi ý khoa, bác sĩ, ca trống, lịch cá nhân, `cancellation-preview`) và **Write** (`bookAppointment`, `rescheduleAppointment`, `cancelAppointment`) với cơ chế truyền tiếp **Cognito JWT** của người dùng và bắt buộc **Confirm 2 bước** trước khi ghi DB.
   - Lưu lịch sử chat trên **Amazon DynamoDB** có bật **TTL**; mở **API Gateway HTTP API** (Cognito JWT Authorizer) nối vào CloudFront `/ai/*`.
3. **Frontend Chat Widget & Kiểm thử (`Ngoài AWS`):**
   - Xây dựng **Chat Widget Component** trong Vue 3 (theo `container.js` / `BookingFacade.js` / `EventBus`), viết unit test bằng **Vitest**.
   - Quản lý code Lambda & Widget trên **GitHub**, deploy qua **GitHub Actions**; viết bộ test case **Postman / Hoppscotch** kiểm chứng RAG, Write+Confirm và Guardrails.
   - *Ranh giới:* Không truy vấn trực tiếp RDS MySQL; không sửa logic nghiệp vụ Java cốt lõi trừ khi thống nhất qua Contract với Thành viên 1.

---

### 3.5. Hợp đồng Tích hợp (Integration Contracts)
| Tuyến phối hợp | Bên cung cấp | Nội dung bàn giao chính xác |
| :--- | :--- | :--- |
| **N1 ↔ Cả nhóm** | N1 | GitHub repo, branch protection, GitHub OIDC Role, CI/CD workflow chuẩn cho Backend, Frontend, ETL & Lambda. |
| **N1 ↔ N2** | N1 → N2 | RDS Endpoint (trống), Secrets Manager ARN, Private Subnets, DMS/Glue Security Group, S3 Data Lake & KMS Key ARN. |
| **N1 ↔ N2** | N2 → N1 | Kết quả di trú On-Premises → RDS (đủ 7 bảng, 6 SP, Event Scheduler) + file `migration.sql` (`cognito_sub`, `updated_at`) & `seed_synthetic.sql` đã test pass trên Docker local. |
| **N1 ↔ N3** | N1 → N3 | ALB Backend URL, Swagger `/v3/api-docs`, Cognito Pool/Issuer URL, CloudFront Behavior `/ai/*`, Lambda IAM/SG. |
| **N2 ↔ N3** | N2 ↔ N3 | N2 cung cấp S3 KB sạch (`0% PII`, `.md`/`.json`); N3 sync vào Bedrock KB & xuất log câu hỏi ẩn danh để N2 phân tích nhu cầu. |

---

## PHẦN IV. LỘ TRÌNH WORKSHOP 4 MODULE & TIÊU CHÍ NGHIỆM THU

1. **Module 1 (N1 chủ trì): Hạ tầng AWS Console, Cognito, Stripe & CI/CD GitHub Actions**
   - *Nghiệm thu:* Merge PR lên `main` tự động chạy `mvn test` + `vitest` và deploy lên ECS/S3/CloudFront qua OIDC; web chạy HTTPS; đăng ký nhận OTP qua Cognito/SES; đăng nhập đủ 3 role; API không có JWT trả `401/403`; Stripe Webhook/API xác thực thanh toán thẻ; RDS ở Private Subnet, 0đ NAT Gateway.
2. **Module 2 (N2 chủ trì): On-Premises Migration, Apache Iceberg Lakehouse, Lake Formation & QuickSight**
   - *Nghiệm thu:* Di trú thành công CSDL từ On-Premises sang RDS (đủ 7 bảng, 6 SP, Event Scheduler, bộ dữ liệu 3–6 tháng); luồng DMS CDC / EventBridge + Glue Spark ETL chạy thành công qua Bronze → Silver (Apache Iceberg Upsert/Merge, mask/hash PII, pass Glue Data Quality, CloudWatch logging) → Gold; Lake Formation phân quyền cột/dòng hoạt động; Athena (SQL & Time Travel) + QuickSight (SPICE) hiển thị đủ 4 nhóm KPI; S3 KB sạch sẵn sàng cho AI.
3. **Module 3 (N3 chủ trì): Trợ lý AI Agentic với Amazon Bedrock, S3 Vectors & Guardrails**
   - *Nghiệm thu:* Chat Widget hoạt động trên Vue 3 (qua CloudFront `/ai/*`); RAG trả lời đúng mốc `2h`, `24h (30%)`, `10.000đ`, `15p`; Guardrail chặn kê đơn & ưu tiên cảnh báo cấp cứu; đặt/đổi/hủy qua chat yêu cầu Confirm + JWT thật và cập nhật RDS; DynamoDB lưu hội thoại có TTL; pass Postman & Vitest.
4. **Module 4 (Cả nhóm, N1 điều phối): Kiểm thử Toàn trình E2E, Giám sát & Cleanup Chi phí**
   - *Nghiệm thu:* Chạy thông luồng E2E khép kín (*Merge PR GitHub Actions → Đăng ký Cognito → Chat AI gợi ý khoa & đặt lịch có Confirm → Thanh toán Stripe Test → Glue ETL cập nhật số liệu lên QuickSight → Kiểm tra CloudWatch Logs/Alarms*) và hoàn tất **Cleanup Checklist** (scale ECS = `0`, Stop RDS, xóa tài nguyên phát sinh phí ngoài giờ demo).
