# TÀI LIỆU PHÂN CÔNG CÔNG VIỆC, VAI TRÒ VÀ TRÁCH NHIỆM NHÓM 3 THÀNH VIÊN

**Dự án:** Số hóa Dịch vụ Bệnh viện Đa khoa MedBooking trên AWS (`Nhom1_MedicalBookingApp`)  
**Tài liệu tham chiếu:** [DE_BAI_DO_AN_FCAJ.md](./DE_BAI_DO_AN_FCAJ.md)  
**Môi trường mục tiêu:** AWS Region `ap-southeast-1` (Singapore) · Chiến lược B (Tối ưu chi phí) · Triển khai qua AWS Console + CI/CD GitHub Actions  

---

## 1. CƠ CẤU TỔ CHỨC & QUY TẮC LÀM VIỆC CHUNG

### 1.1. Cơ cấu 3 vai trò chuyên trách
| Mã | Vai trò chính thức | Phạm vi sở hữu cốt lõi | Quyền quyết định kỹ thuật (Final Say) |
| :--- | :--- | :--- | :--- |
| **N1** | **Cloud Infra, Security, Cognito & DevOps Lead** *(Điều phối tích hợp chung)* | VPC, CloudFront/S3, ALB, ECR/ECS Fargate, RDS Host, Amazon Cognito, SES, Secrets Manager, CloudWatch, Budgets, Spring Security JWT, Stripe Webhook, GitHub Actions CI/CD | Kiến trúc mạng, IAM Policy, quy chuẩn repo GitHub, hợp đồng API Auth & ngân sách AWS |
| **N2** | **Data Engineering, Migration, Lakehouse Governance & BI Lead** | Di trú On-Premises → RDS (AWS DMS + SP/Events), SQL Migration & Indexes, Synthetic Data 3–6 tháng, S3 Apache Iceberg Lakehouse (Bronze/Silver/Gold), DMS CDC / EventBridge S3 Landing, Glue Studio/Spark ETL, Glue Data Catalog, AWS Lake Formation (Column/Row-Level Security), Glue Data Quality, CloudWatch, KMS, Athena, QuickSight (SPICE), Data-for-AI *(không dùng SageMaker)* | Chiến lược di trú dữ liệu On-Prem, schema Lakehouse Iceberg, quy tắc Lake Formation/PII, logic KPI báo cáo & định dạng dữ liệu S3 KB |
| **N3** | **GenAI Agentic Chatbot & Guardrails Engineer** | Bedrock Knowledge Base (S3 Vectors), Bedrock Guardrails, Bedrock Agent / Converse API, Lambda Action Groups, API Gateway `/ai/*`, DynamoDB Chat TTL, Vue 3 Chat Widget & Vitest | Thiết kế prompt/agent, quy tắc Confirm thao tác ghi, cấu hình Guardrails an toàn y khoa & giao diện Chat |

### 1.2. Quy tắc phối hợp bắt buộc (Team Rules)
1. **Quy ước đặt tên tài nguyên AWS (Naming Convention):** Để tránh xung đột khi 3 người thao tác trên cùng một AWS Account tại `ap-southeast-1`, mọi tài nguyên phải gắn prefix: `medbooking-<nhom/env>-<ten-tai-nguyen>` (ví dụ: `medbooking-prod-vpc`, `medbooking-n2-datalake`, `medbooking-n3-chat-sessions`) và gắn Tag: `Project=MedBooking`, `Owner=N1|N2|N3`.
2. **Quy tắc GitHub & CI/CD:**
   - Nhánh `main` được khóa (branch protection): không push trực tiếp; mọi thay đổi code (Backend, Frontend, Glue ETL scripts, SQL migrations, Lambda functions) phải đi qua **Pull Request** có ít nhất 1 thành viên khác review và phải **pass CI** (`mvn test`, `vitest`, `npm run build`).
   - Quy ước nhánh: `feature/n1-<ten>`, `feature/n2-<ten>`, `feature/n3-<ten>`.
3. **Kỷ luật Chiến lược B (Kiểm soát chi phí):**
   - **Tuyệt đối cấm** tự ý tạo: `NAT Gateway`, `OpenSearch Serverless`, `Amazon SageMaker` (nằm ngoài phạm vi), hoặc nâng cấp RDS lên Multi-AZ/instance lớn khi chưa có sự đồng thuận của cả nhóm và N1.
   - Các dịch vụ tính phí theo giờ như **AWS DMS Replication Instance** chỉ được phép khởi tạo lúc thực hiện di trú On-Premises / chạy demo CDC và **phải xóa/tắt ngay sau khi xong**.
   - Kết thúc phiên làm việc/demo: N1 hạ ECS `Desired Count = 0` và Stop RDS; N2 không để Glue Dev Endpoint hoặc DMS Instance chạy nhàn rỗi; N3 không dùng Provisioned Throughput trên Bedrock.
4. **Quy tắc Phát triển Song song (Không chờ nhau):** Trong tuần đầu khi hạ tầng AWS đang dựng, N2 và N3 làm việc trên **Docker Compose local** (`docker-compose.yml`) và mock dữ liệu trước; khi N1 bàn giao Checkpoint hạ tầng mới tiến hành nối thật lên AWS.

---

## 2. MA TRẬN PHÂN ĐỊNH TRÁCH NHIỆM (RACI MATRIX)

*Chú thích: **R** = Người trực tiếp thực hiện (Responsible) · **A** = Người chịu trách nhiệm cuối cùng & nghiệm thu (Accountable) · **C** = Được tham vấn/cấp thông số (Consulted) · **I** = Được thông báo kết quả (Informed)*

| STT | Hạng mục công việc | N1 (Infra/Auth) | N2 (Data/BI) | N3 (AI Chatbot) |
| :-: | :--- | :---: | :---: | :---: |
| 1 | Thiết kế & tạo VPC, Subnets, Security Groups (0đ NAT) | **R / A** | C | C |
| 2 | Khởi tạo RDS MySQL 8.0 **trống**, Parameter Group (`event_scheduler=ON`, `utf8mb4`) | **R / A** | C | I |
| 3 | Di trú CSDL On-Premises → RDS (SP/Events + **AWS DMS** + Validation) | C | **R / A** | I |
| 4 | Viết `migration.sql` (`cognito_sub`, `updated_at`), kiểm thử 6 SP & sinh Synthetic Data 3–6 tháng | C | **R / A** | I |
| 5 | Tạo Cognito User Pool, 3 Groups, seed 15 user & nối SES OTP | **R / A** | C | I |
| 6 | Nâng cấp Spring Security OAuth2 JWT & Cognito SDK trên Vue 3 | **R / A** | I | C |
| 7 | Gia cố thanh toán Stripe (Webhook / verify PaymentIntent) & Swagger | **R / A** | I | C |
| 8 | Triển khai S3 + CloudFront, ALB, ECR, ECS Fargate, Secrets Manager | **R / A** | I | C |
| 9 | Thiết lập GitHub OIDC & GitHub Actions CI/CD cho toàn dự án | **R / A** | C | C |
| 10 | Cấp IAM Role & quyền kết nối VPC/RDS/S3 cho Data & AI | **R / A** | C | C |
| 11 | Ingestion & CDC (**AWS DMS** Log-Based CDC / **EventBridge + S3 Landing**) | C | **R / A** | I |
| 12 | Xây dựng **S3 + Apache Iceberg** Medallion Lakehouse (Bronze/Silver Upsert/Gold) & KMS | C | **R / A** | I |
| 13 | **Glue Studio/Spark ETL**, **Glue Data Catalog**, **AWS Lake Formation** (Column/Row Security), **Glue Data Quality** & CloudWatch Data Obs | C | **R / A** | I |
| 14 | **Amazon Athena** (SQL & Time Travel) & **Amazon QuickSight** (SPICE Caching) | I | **R / A** | I |
| 15 | Chuẩn hóa dữ liệu sạch (0% PII) đẩy S3 Knowledge Bucket cho AI | I | **R / A** | C |
| 16 | Bedrock Knowledge Base (`S3 Vectors`) & Bedrock Guardrails | C | C | **R / A** |
| 17 | Bedrock Agent / Converse + Lambda Action Groups (Read & Write+Confirm) | C | I | **R / A** |
| 18 | DynamoDB Chat History (TTL) & API Gateway HTTP API (`/ai/*`) | C | I | **R / A** |
| 19 | Chat Widget Vue 3, Vitest & Postman kiểm thử Chatbot | C | I | **R / A** |
| 20 | CloudWatch Logs/Alarms, AWS Budgets & Giám sát chi phí | **R / A** | C | C |
| 21 | Kiểm thử E2E toàn trình, đóng gói Workshop 4 Module & Cleanup | **A** | **R** | **R** |

---

## 3. PHÂN CÔNG CHI TIẾT TỪNG THÀNH VIÊN (WBS & DELIVERABLES)

### 3.1. Thành viên 1 (Bạn): Cloud Infra, Security, Cognito & DevOps CI/CD

**Mục tiêu cốt lõi:** Đưa ứng dụng nền từ Docker local lên chạy thật an toàn trên AWS (`ap-southeast-1`), thay thế toàn bộ xác thực giả lập bằng `Amazon Cognito`, gia cố thanh toán `Stripe`, và tự động hóa kiểm thử/triển khai bằng `GitHub Actions`.

| Mã gói | Tên gói công việc | Chi tiết nhiệm vụ thực hiện | Đầu ra / Bằng chứng hoàn thành |
| :--- | :--- | :--- | :--- |
| **WP1.1** | **Thiết lập GitHub & CI/CD OIDC** | - Chuẩn hóa cấu trúc repo, thiết lập Branch Protection trên `main`.<br>- Tạo **GitHub OIDC Provider** và IAM Deploy Role trên AWS.<br>- Viết GitHub Actions workflows:<br>  + `ci.yml`: chạy `./mvnw test` (Backend) và `npm test && npm run build` (Frontend) trên mỗi PR.<br>  + `cd-backend.yml`: build Docker image → push **ECR** → update **ECS Service**.<br>  + `cd-frontend.yml`: build Vue 3 → sync **S3** → tạo **CloudFront Invalidation**.<br>  + Hỗ trợ workflow deploy Lambda/Glue scripts cho N2 & N3. | - File `.github/workflows/*.yml` hoạt động xanh.<br>- Không lưu AWS Access Key tĩnh trên GitHub Secrets.<br>- PR fail test bị chặn merge. |
| **WP1.2** | **Mạng VPC & Bảo mật 3 tầng (0đ NAT)** | - Tạo VPC (`10.0.0.0/16`) trên 2 AZs: 2 Public Subnets + 2 Private Subnets.<br>- **Không tạo NAT Gateway.**<br>- Tạo Security Groups:<br>  + `sg-alb`: Inbound `80/443` từ Internet.<br>  + `sg-ecs`: Inbound `8082` **chỉ từ `sg-alb`**; Outbound mở đi Stripe, Cognito, SES, Bedrock.<br>  + `sg-rds`: Inbound `3306` **chỉ từ `sg-ecs`, `sg-dms`, `sg-glue`, `sg-lambda`**.<br>  + `sg-dms` & `sg-glue` (Self-referencing rule cho Glue Connection) + DMS Subnet Group. | - Sơ đồ IP/Subnet/SG rõ ràng.<br>- Kiểm tra trực tiếp RDS & ECS port `8082` không thể truy cập thẳng từ Internet. |
| **WP1.3** | **RDS Host trống, Secrets Manager & SES** | - Tạo **RDS MySQL 8.0 trống** (Single-AZ `db.t3.micro`/`db.t4g.micro`) trong Private Subnet, tắt Public IP.<br>- Tạo DB Parameter Group bật `event_scheduler = ON`, `character_set_server = utf8mb4` (và `binlog_format = ROW` nếu bật CDC).<br>- Bàn giao RDS Endpoint & Subnet/SG để **N2** thực hiện di trú dữ liệu từ On-Premises lên.<br>- Lưu DB credentials, `STRIPE_SECRET_KEY`, `STRIPE_WEBHOOK_SECRET` vào **AWS Secrets Manager**.<br>- Verify email/domain trên **Amazon SES** và đấu nối vào `AppointmentEmailService` (giữ Gmail SMTP cho profile `local`). | - RDS sẵn sàng nhận dữ liệu di trú từ N2; Event scheduler chạy đúng sau khi N2 nạp routines.<br>- Email xác nhận đặt lịch gửi thành công qua SES (`AFTER_COMMIT`).<br>- Code không chứa secret plaintext. |
| **WP1.4** | **Amazon Cognito & Nâng cấp Auth/RBAC** | - Tạo **Cognito User Pool** (đăng nhập Email, xác thực OTP qua SES) và 3 Groups (`patient`, `doctor`, `admin`).<br>- Tạo 15 tài khoản mẫu trên Cognito khớp `database.sql`.<br>- **Backend:** Thêm `spring-boot-starter-oauth2-resource-server`, thay token giả trong `AuthServiceImpl` & `AdminAuthController` bằng xác thực JWT Cognito; map `cognito_sub` ↔ `users.id`; bảo vệ API theo role & ownership (`/api/admin/**`, `/api/schedules/**`, `/api/appointments/**`); siết `CorsConfig` theo domain CloudFront.<br>- **Frontend:** Cập nhật `auth.js`, `axios.js`, `AuthView.vue`, `AdminLogin.vue` dùng Cognito SDK gửi Bearer JWT thật. | - API không có JWT trả `401`; sai role/sai chủ sở hữu trả `403`.<br>- Đăng ký mới nhận OTP thật qua SES.<br>- Đăng nhập mượt cả 3 role `patient`, `doctor`, `admin`. |
| **WP1.5** | **Gia cố Stripe & OpenAPI Spec** | - Bổ sung **Stripe Webhook** (`/api/payments/webhook` xác thực chữ ký `Stripe-Signature`) hoặc xác minh trạng thái `PaymentIntent` trực tiếp với Stripe API phía Backend trước khi cập nhật `Payment.Status.success`.<br>- Rà soát & chuẩn hóa `/v3/api-docs` (OpenAPI 3) để N3 sinh Tool Schema chính xác. | - Không thể giả mạo `POST /api/payments/confirm` từ client khi chưa trả tiền thẻ thành công.<br>- File JSON/URL OpenAPI đầy đủ cho N3. |
| **WP1.6** | **Compute, Hosting & CloudFront Routing** | - Tạo **ECR Repository** & **ECS Cluster (Fargate)** + **ALB** (Health check `/api/specialties`).<br>- Tạo **S3 Bucket** (OAC private) + **CloudFront Distribution** (HTTPS mặc định):<br>  + Default `/*` → S3 Vue 3 SPA (kèm Custom Error `403/404` → `/index.html` cho Vue Router).<br>  + Behavior `/api/*` → ALB Backend.<br>  + Behavior `/ai/*` → API Gateway Chatbot (N3). | - Truy cập `https://<cloudfront>.cloudfront.net` tải giao diện và gọi API ổn định.<br>- Không phát sinh lỗi CORS hay mất route khi F5 trình duyệt. |
| **WP1.7** | **IAM, Monitoring, Budgets & Cleanup** | - Tạo IAM Roles tối thiểu quyền cho ECS Task, Glue (N2), Lambda/Bedrock (N3).<br>- Tạo **CloudWatch Log Groups** & tối thiểu **2 CloudWatch Alarms** (ECS CPU/Memory cao, ALB `5xx` > ngưỡng).<br>- Tạo **AWS Budgets** cảnh báo chi phí.<br>- Chủ trì Module 4: điều phối test E2E & lập **Cleanup Checklist**. | - Dashboard/Alarms hoạt động.<br>- Email cảnh báo Budget kích hoạt đúng.<br>- Tài liệu Workshop Module 1 & Module 4 hoàn chỉnh. |

---

### 3.2. Thành viên 2: Data Engineering, Migration, Lakehouse Governance & BI Lead

**Mục tiêu cốt lõi:** Triển khai trọn vẹn 6 bước kiến trúc **Modern Data Lakehouse trên AWS** (loại bỏ hoàn toàn SageMaker): di trú dữ liệu từ On-Premises MySQL lên AWS RDS, thu thập CDC/Batch, lưu trữ & xử lý Medallion Lakehouse với **Amazon S3 + Apache Iceberg**, quản trị & phân quyền cột/dòng bằng **AWS Lake Formation + KMS + Glue Data Catalog**, đảm bảo chất lượng với **Glue Data Quality + CloudWatch**, phục vụ phân tích qua **Athena + QuickSight (SPICE)** và cung cấp kho tri thức sạch cho AI.

| Mã gói | Tên gói công việc | Chi tiết nhiệm vụ thực hiện | Đầu ra / Bằng chứng hoàn thành |
| :--- | :--- | :--- | :--- |
| **WP2.1** | **Di trú On-Premises → RDS & Synthetic Data** | - **Di trú On-Premises MySQL (Docker nội bộ) → AWS RDS MySQL trống (N1 cấp):**<br>  + Tách riêng cấu trúc bảng, 6 Stored Procedures & `evt_CleanupPendingAppointments` bằng `mysqldump --no-data --routines --events` nạp lên RDS (vì DMS không tự chuyển SP/Events).<br>  + Tạo **AWS DMS** (`Full Load` + `Data Validation`) kéo dữ liệu 7 bảng từ On-Premises sang RDS; đối soát số dòng, khóa ngoại và bảng mã `utf8mb4`.<br>- Chạy `migration.sql` (thêm `cognito_sub` cho `users` và `updated_at` cho các bảng giao dịch) & kiểm thử hồi quy 6 Stored Procedures bằng **DBeaver / MySQL CLI**.<br>- Viết script Python (`Faker` + `Pandas` trên GitHub) sinh **Synthetic Data 3–6 tháng** (đủ kịch bản hủy <2h, 2–24h trừ 30%, >24h, card trừ 10.000đ, bỏ ngang 15p), nạp RDS, tối ưu Index & cấu hình Backup/Snapshot. | - RDS nhận đủ dữ liệu On-Premises + 500+ lịch hẹn lịch sử 3–6 tháng, pass 6 Stored Procedures.<br>- Báo cáo DMS Data Validation (`Validated` 100%).<br>- Script Python & `migration.sql` trên GitHub. |
| **WP2.2** | **Ingestion & CDC (`AWS DMS` / `EventBridge`)** | - Cấu hình luồng **Log-Based CDC** bằng **AWS DMS** (Source: On-Premises / OLTP MySQL → Target: **S3 Bronze Layer** ở JSON/Parquet) **HOẶC** luồng batch theo lịch qua **Amazon EventBridge + S3 Landing**.<br>- **Tuân thủ Chiến lược B:** Chỉ giữ DMS Replication Instance chạy trong lúc thực hiện di trú/demo CDC; tắt/xóa Replication Instance khi nghỉ để tránh tốn phí theo giờ, dùng EventBridge Batch cho lịch định kỳ. | - Dữ liệu CDC / Batch đổ vào `bronze/` đầy đủ lịch sử thay đổi (append-only).<br>- Có tài liệu hướng dẫn bật/tắt DMS tiết kiệm chi phí. |
| **WP2.3** | **Storage & Medallion Lakehouse (`S3 + Apache Iceberg`)** | - Tạo **KMS Key** và **Amazon S3 Lakehouse Bucket** chia 3 tầng theo định dạng **Apache Iceberg** (ACID Transactions, Schema Enforcement, Time Travel) + `athena-results/` & `scripts/`:<br>  + **Bronze (`bronze/`):** Raw CDC Records & Append-only History (JSON/Parquet).<br>  + **Silver (`silver/`):** Bảng **Apache Iceberg** chuẩn hóa, loại trùng (De-duplicated), cập nhật bằng **Incremental UPSERT / MERGE** và thực thi **Mask/Hash PII** (`phone`, `email`, `address`, tổng quát hóa `dob` → `birth_year`/`age_group`, tách riêng `blood_type`, `symptoms`).<br>  + **Gold (`gold/`):** Star Schema Iceberg Tables gồm `fact_appointments`, `fact_payments`, `dim_doctors`, `dim_specialties`, `daily_clinic_kpi`. | - S3 Bucket bật KMS & Block Public Access.<br>- Các bảng Silver/Gold ở định dạng Apache Iceberg hoạt động `MERGE INTO` và `Time Travel` thành công. |
| **WP2.4** | **Transform, Catalog, Lake Formation & Data Quality** | - Tạo **AWS Glue Connection** tới RDS qua Private Subnet (lấy credentials từ Secrets Manager).<br>- Dùng **AWS Glue Studio / Spark ETL** (Apache Spark Iceberg Upserts, code trên GitHub) thực hiện Business Rules, Gold Aggregation & đồng bộ **AWS Glue Data Catalog**.<br>- Cấu hình **AWS Lake Formation** quản trị tập trung & phân quyền **Column-Level** (chặn role phân tích thường xem cột nhạy cảm) và **Row-Level Access Control** (ví dụ lọc dữ liệu theo chuyên khoa/chi nhánh).<br>- Thiết lập **AWS Glue Data Quality** (kiểm tra null khóa ngoại, `amount >= 0`, `status` hợp lệ) và đẩy log/metrics về **Amazon CloudWatch**. | - Code Spark Iceberg trên GitHub.<br>- Glue Data Quality ruleset pass; CloudWatch ghi nhận metric chạy Job.<br>- Demo kiểm chứng Lake Formation chặn truy cập cột/dòng theo IAM Role. |
| **WP2.5** | **Analytics & BI (`Athena` + `QuickSight SPICE`)** | *(Loại bỏ hoàn toàn Amazon SageMaker theo yêu cầu dự án)*<br>- Dùng **Amazon Athena** truy vấn Ad-hoc SQL & kiểm chứng truy vấn lịch sử (**Iceberg Time Travel**) trên tầng Gold/Silver qua Glue Data Catalog + Lake Formation.<br>- Kết nối Athena vào **Amazon QuickSight** với **SPICE Caching**, dựng Interactive Dashboard hiển thị đủ **4 nhóm KPI của Ban Giám đốc** (Doanh thu `cash`/`card` theo khoa/bác sĩ; Tỷ lệ lấp đầy ca & giờ cao điểm; Tỷ lệ hủy & bỏ ngang 15p; Thời gian trung bình tới lúc thanh toán). | - Bộ query SQL Athena (gồm cả Time Travel query).<br>- QuickSight Dashboard dùng SPICE hiển thị đủ 4 nhóm KPI & bộ lọc tương tác. |
| **WP2.6** | **Data-for-AI & Log Analytics (`S3 KB Bucket`)** | - Xuất dữ liệu sạch (`0% PII`) dạng Markdown/JSON lên **S3 Knowledge Bucket (`kb-source/`)** cho N3 (Users & Apps / Bedrock KB): 6 chuyên khoa & triệu chứng tham khảo, danh sách bác sĩ/giá khám, bộ quy định (OTP 5p, 15p tự hủy, mốc 2h/24h trừ 30%, 10.000đ thẻ).<br>- Tạo bảng Athena đọc log câu hỏi ẩn danh từ Chatbot của N3. | - Thư mục `s3://.../kb-source/` sạch, đồng bộ được vào Bedrock KB.<br>- Tài liệu Workshop Module 2 hoàn chỉnh. |

---

### 3.3. Thành viên 3: GenAI Agentic Chatbot & Guardrails Engineer

**Mục tiêu cốt lõi:** Xây dựng Trợ lý AI Y tế 24/7 trên nền `Amazon Bedrock`, dùng `Amazon S3 Vectors` tiết kiệm chi phí cho RAG, bảo vệ an toàn y khoa tuyệt đối bằng `Bedrock Guardrails`, thực hiện thao tác đặt/đổi/hủy thật qua API Backend kèm xác nhận 2 bước và nhúng mượt mà vào Frontend Vue 3.

| Mã gói | Tên gói công việc | Chi tiết nhiệm vụ thực hiện | Đầu ra / Bằng chứng hoàn thành |
| :--- | :--- | :--- | :--- |
| **WP3.1** | **RAG Knowledge Base (`S3 Vectors`)** | - Tạo **Knowledge Base for Amazon Bedrock** trỏ tới `s3://.../kb-source/` của N2.<br>- Chọn **Amazon S3 Vectors** làm Vector Store (**tuyệt đối không dùng OpenSearch Serverless**).<br>- Chọn Embedding Model & Foundation Model phù hợp trên Bedrock (hỗ trợ tiếng Việt tốt), cấu hình Chunking Strategy & Sync dữ liệu. | - Bedrock Knowledge Base sync `100%` không lỗi.<br>- Test Retrieve trả đúng các đoạn quy định 2h, 24h (30%), 10.000đ, 15 phút & gợi ý chuyên khoa. |
| **WP3.2** | **An toàn Y khoa (`Bedrock Guardrails`)** | - Tạo & gắn **Amazon Bedrock Guardrail** với các chính sách bắt buộc:<br>  + *Denied Topics:* Chẩn đoán khẳng định bệnh lý, kê đơn thuốc/liều lượng thuốc, tư vấn ngoài phạm vi bệnh viện.<br>  + *Emergency Handling:* Phát hiện triệu chứng nguy kịch (đau ngực dữ dội, khó thở cấp, ngất, xuất huyết nặng...) → ưu tiên cảnh báo gọi **115** / cấp cứu ngay.<br>  + *Prompt Attack & PII Filter:* Chặn Prompt Injection, che/chặn PII nhạy cảm.<br>- Luôn chèn disclaimer khuyến cáo thăm khám bác sĩ trực tiếp. | - Bằng chứng test Guardrail chặn thành công: yêu cầu kê đơn thuốc, câu hỏi ngoài lề, prompt injection, và phản hồi đúng tình huống cấp cứu. |
| **WP3.3** | **Bedrock Agent / Lambda Action Groups** | - Dựa vào OpenAPI spec (`/v3/api-docs` của N1), xây dựng **Bedrock Agent** (hoặc Lambda Orchestrator dùng Bedrock Converse API + Tool Use) và **AWS Lambda Action Groups** gọi tới ALB Backend.<br>- Cài đặt đầy đủ 2 nhóm Tools:<br>  + **Read:** `listSpecialties`, `findDoctorsBySpecialty`, `getAvailableSchedules`, `getMyAppointments`, `previewCancellation` (`GET /api/appointments/{id}/cancellation-preview`).<br>  + **Write có xác nhận:** `bookAppointment`, `rescheduleAppointment`, `cancelAppointment`.<br>- **Cơ chế bắt buộc:** Truyền tiếp `Authorization: Bearer <Cognito_JWT>` của chính user xuống Backend; thực thi **Confirm 2 bước** (tóm tắt thông tin/phí hoàn → user xác nhận → mới gọi API ghi). | - Code Lambda (Python/Node.js) quản lý trên GitHub & deploy tự động qua Actions.<br>- Gọi API ghi khi chưa đăng nhập hoặc chưa Confirm bị từ chối rõ ràng. |
| **WP3.4** | **DynamoDB Chat Memory & API Gateway** | - Tạo bảng **Amazon DynamoDB** (`MedBookingChatSessions`) khóa phân vùng `sessionId` / `userSub`, bật **TTL** (tự xóa sau 7–30 ngày).<br>- Tạo **API Gateway HTTP API** có **Cognito JWT Authorizer** (cho luồng xác thực) hoặc route công khai cho hỏi đáp chung + kiểm tra JWT khi thực hiện thao tác cá nhân.<br>- Phối hợp N1 nối CloudFront Behavior `/ai/*` về API Gateway.<br>- Đẩy log tương tác (đã loại bỏ PII) lên S3 cho N2 phân tích. | - Lịch sử hội thoại giữ được ngữ cảnh nhiều lượt và có thuộc tính `ttl` hợp lệ.<br>- Gọi qua `https://<cloudfront>/ai/...` thông suốt. |
| **WP3.5** | **Tích hợp Chat Widget trên Vue 3** | - Thiết kế `ChatWidget.vue` trong `frontend/src/components/` tuân theo kiến trúc DI hiện có (`container.js`, `BookingFacade.js`, `EventBus`).<br>- Hiển thị trực quan: thẻ gợi ý bác sĩ/ca trống, nút bấm **"Xác nhận đặt lịch / Xác nhận hủy"** cho thao tác Write, cảnh báo y khoa nổi bật.<br>- Phát sự kiện qua `EventBus` khi đặt/đổi/hủy thành công qua chat để các màn hình (`PatientProfileView`) tự cập nhật.<br>- Viết Unit Test cho Chat state/service bằng **Vitest**. | - Chat Widget hoạt động mượt trên cả Desktop & Mobile.<br>- `npm test` (Vitest) pass 100% bao gồm test mới của Chat. |
| **WP3.6** | **Kiểm thử Chatbot (Postman / Hoppscotch)** | - Xây dựng bộ Collection test trên **Postman / Hoppscotch** phủ đủ 5 kịch bản: (1) Hỏi đáp RAG chính sách; (2) Tư vấn triệu chứng + tra ca trống; (3) Đặt lịch có Confirm + JWT; (4) Xem trước hoàn tiền & Hủy/Đổi lịch; (5) Guardrail chặn kê đơn & báo cấp cứu. | - Export Postman Collection + báo cáo kết quả chạy.<br>- Tài liệu Workshop Module 3 hoàn chỉnh. |

---

## 4. LỘ TRÌNH THỰC HIỆN & CÁC ĐIỂM ĐỒNG BỘ (SYNC CHECKPOINTS)

### Lộ trình 5 Tuần (Phối hợp song song)

| Giai đoạn | Thành viên 1 (Infra & CI/CD) | Thành viên 2 (Data & BI) | Thành viên 3 (AI Chatbot) | Điểm đồng bộ (Checkpoint) |
| :--- | :--- | :--- | :--- | :--- |
| **Tuần 1: Nền tảng & Local** | Dựng GitHub CI, VPC, **RDS trống**, Secrets, SES; bắt đầu tích hợp Cognito | Chuẩn bị script tách SP/Events On-Premises, viết `migration.sql` & Python sinh Synthetic Data trên Docker local | Thiết kế Prompt, OpenAPI Tool spec, tạo tài liệu KB nháp & test Bedrock local/Sandbox | **CP1 (Cuối Tuần 1):** Chốt `migration.sql`, OpenAPI spec & GitHub CI chạy xanh trên PR |
| **Tuần 2: Core Cloud Live** | Hoàn tất Cognito + Stripe Webhook + ECS/ALB/CloudFront; cấp quyền VPC/IAM cho N2 & N3 | **Di trú On-Premises → RDS** (DMS + SP/Events + Validation) + nạp `migration.sql` & Synthetic Data; tạo S3 Iceberg Lakehouse + DMS/Glue Connection | Dựng Bedrock KB (`S3 Vectors`), Guardrails & Lambda Action Groups (nối ALB) | **CP2 (Cuối Tuần 2):** RDS có đủ dữ liệu di trú; Web chạy HTTPS + Cognito login thật; DMS/Glue kết nối được RDS; Bedrock KB query được |
| **Tuần 3: Data & AI Pipeline** | Hoàn thiện GitHub Actions CD (OIDC), CloudWatch Alarms & Budgets | Chạy DMS CDC / EventBridge + **Glue Spark ETL (Iceberg Upserts Bronze/Silver PII/Gold)**, **Lake Formation**, Glue Data Quality, Athena & QuickSight (**SPICE**) | Hoàn thiện DynamoDB TTL, API Gateway `/ai/*` & tích hợp Chat Widget vào Vue 3 | **CP3 (Cuối Tuần 3):** Lake Formation phân quyền cột/dòng; QuickSight SPICE lên đủ 4 KPI; Chat Widget đặt/hủy lịch thật có Confirm qua CloudFront |
| **Tuần 4: Tích hợp & Hardening** | Rà soát bảo mật SG/IAM/CORS, test chịu tải cơ bản, sửa lỗi tích hợp | Kiểm tra Glue Data Quality, đối chiếu số liệu Athena vs RDS, tối ưu S3 KB cho AI | Test toàn bộ kịch bản Postman & Vitest cho Chat, tinh chỉnh Guardrails & log ẩn danh | **CP4 (Cuối Tuần 4):** Đóng băng tính năng (Code Freeze), pass toàn bộ test tự động & E2E |
| **Tuần 5: Workshop & Nghiệm thu** | Viết Lab Module 1 & 4, kiểm tra Cleanup Checklist & chi phí AWS Billing | Viết Lab Module 2, hoàn thiện Dashboard demo | Viết Lab Module 3, chuẩn bị kịch bản demo AI trực tiếp | **Nghiệm thu:** Chạy demo E2E khép kín, rà soát tài liệu Workshop 4 Module & Cleanup tài nguyên |

---

## 5. QUY TRÌNH XỬ LÝ VƯỚNG MẮC & TIÊU CHUẨN TÀI LIỆU WORKSHOP

### 5.1. Cơ chế gỡ nghẽn khi phụ thuộc nhau
- **Nếu RDS / ALB chưa xong ở Tuần 1:** N2 chạy `migration.sql` và script Python sinh dữ liệu trên container MySQL của `docker-compose.yml`; N3 trỏ Lambda/Postman về Backend chạy local (hoặc qua tunnel tạm) dựa trên OpenAPI spec đã thống nhất.
- **Nếu thiếu Endpoint API cho Chatbot:** N3 không tự ý sửa Backend Java khi chưa trao đổi với N1; N3 gửi yêu cầu thay đổi API qua GitHub Issue gắn tag `contract-change` để N1 duyệt và cập nhật Swagger.
- **Nếu gặp giới hạn Region `ap-southeast-1` trên Bedrock:** N3 thông báo ngay cho N1 để mở quyền IAM Cross-Region Inference hoặc gọi Bedrock model ở region hỗ trợ (như `us-east-1`), giữ nguyên toàn bộ hạ tầng web/DB tại Singapore.

### 5.2. Chuẩn tài liệu Workshop bắt buộc cho mỗi Thành viên
Mỗi thành viên chịu trách nhiệm hoàn thiện phần hướng dẫn thực hành của mình theo đúng 6 mục thống nhất để ghép thành bộ **Workshop FCAJ** hoàn chỉnh:
1. **Kiến trúc & Mục tiêu Module** (giải thích lý do chọn dịch vụ theo Chiến lược B).
2. **Điều kiện tiên quyết & Tài nguyên cần nhận từ Checkpoint trước**.
3. **Hướng dẫn từng bước trên AWS Console** (ghi rõ từng click-path, thông số cấu hình, ảnh minh họa).
4. **Quy trình GitHub / Kiểm thử ngoài AWS** (test code, Postman, DBeaver, CI/CD).
5. **Kiểm chứng kết quả (Verification)** — bằng chứng lệnh/API/Dashboard chạy thật.
6. **Xử lý lỗi thường gặp & Hướng dẫn Dọn dẹp (Cleanup)** để không phát sinh chi phí ngoài ý muốn.
