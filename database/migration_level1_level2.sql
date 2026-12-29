-- =========================================================
-- MIGRATION LEVEL 1 + LEVEL 2 FOR MEDBOOKING
-- An toàn chạy lại nhiều lần (idempotent) trên MySQL 8.0
-- KHÔNG xóa dữ liệu cũ, KHÔNG seed lời khen/đánh giá giả.
-- =========================================================
SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;
USE MedicalBookingDB;

-- 1. Mở rộng bảng doctors (thông tin hồ sơ + updated_at phục vụ CDC)
DROP PROCEDURE IF EXISTS sp_AddDoctorColumnIfMissing;
DELIMITER //
CREATE PROCEDURE sp_AddDoctorColumnIfMissing(IN colName VARCHAR(64), IN colDef TEXT)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE()
          AND TABLE_NAME = 'doctors'
          AND COLUMN_NAME = colName
    ) THEN
        SET @ddl = CONCAT('ALTER TABLE doctors ADD COLUMN ', colName, ' ', colDef);
        PREPARE stmt FROM @ddl;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END //
DELIMITER ;

CALL sp_AddDoctorColumnIfMissing('position', "VARCHAR(150) NULL AFTER full_name");
CALL sp_AddDoctorColumnIfMissing('room_number', "VARCHAR(60) NULL AFTER position");
CALL sp_AddDoctorColumnIfMissing('languages', "VARCHAR(120) NOT NULL DEFAULT 'Tiếng Việt' AFTER room_number");
CALL sp_AddDoctorColumnIfMissing('expertise', "TEXT NULL AFTER bio");
CALL sp_AddDoctorColumnIfMissing('education', "TEXT NULL AFTER expertise");
CALL sp_AddDoctorColumnIfMissing('work_history', "TEXT NULL AFTER education");
CALL sp_AddDoctorColumnIfMissing('avatar_url', "VARCHAR(500) NULL AFTER work_history");
CALL sp_AddDoctorColumnIfMissing('updated_at', "TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP");

DROP PROCEDURE IF EXISTS sp_AddDoctorColumnIfMissing;

-- Cập nhật thông tin hồ sơ dựa trên học vị / chuyên khoa / bio đã có sẵn trong DB
UPDATE doctors SET
  position = 'Bác sĩ điều trị · Khoa Tim Mạch',
  room_number = 'P.101 - Tầng 1',
  languages = 'Tiếng Việt',
  expertise = 'Tim mạch can thiệp;Khám tim mạch tổng quát;Theo dõi huyết áp',
  education = 'Bác sĩ Chuyên khoa I (CKI) chuyên ngành Tim mạch',
  work_history = 'Hơn 15 năm kinh nghiệm chẩn đoán và theo dõi bệnh lý tim mạch.'
WHERE user_id = 1 AND position IS NULL;

UPDATE doctors SET
  position = 'Phó Trưởng khoa Tim Mạch',
  room_number = 'P.102 - Tầng 1',
  languages = 'Tiếng Việt, Tiếng Anh',
  expertise = 'Điều trị cao huyết áp;Bệnh lý mạch máu;Tầm soát nguy cơ tim mạch',
  education = 'Tiến sĩ Y khoa — Bác sĩ chuyên khoa Tim mạch',
  work_history = 'Hơn 18 năm kinh nghiệm trong lĩnh vực nội tim mạch và điều trị cao huyết áp.'
WHERE user_id = 5 AND position IS NULL;

UPDATE doctors SET
  position = 'Trưởng khoa Nhi',
  room_number = 'P.201 - Tầng 2',
  languages = 'Tiếng Việt, Tiếng Anh',
  expertise = 'Nhi khoa tổng quát;Chăm sóc trẻ sơ sinh;Theo dõi sốt và hô hấp nhi',
  education = 'Tiến sĩ Y khoa — Bác sĩ chuyên khoa Nhi',
  work_history = 'Hơn 12 năm kinh nghiệm điều trị và chăm sóc sức khỏe trẻ em.'
WHERE user_id = 2 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ điều trị · Khoa Nhi',
  room_number = 'P.202 - Tầng 2',
  languages = 'Tiếng Việt',
  expertise = 'Nhi khoa tổng quát;Dinh dưỡng trẻ em;Tư vấn tăng trưởng',
  education = 'Bác sĩ Chuyên khoa II (CKII) chuyên ngành Nhi khoa',
  work_history = 'Hơn 14 năm kinh nghiệm khám nhi tổng quát và dinh dưỡng trẻ em.'
WHERE user_id = 6 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ điều trị · Khoa Da Liễu',
  room_number = 'P.301 - Tầng 3',
  languages = 'Tiếng Việt',
  expertise = 'Bệnh lý da liễu mãn tính;Viêm da cơ địa;Chăm sóc da bệnh lý',
  education = 'Bác sĩ Chuyên khoa II (CKII) chuyên ngành Da liễu',
  work_history = 'Hơn 10 năm kinh nghiệm điều trị các bệnh lý da liễu mãn tính.'
WHERE user_id = 3 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ điều trị · Khoa Da Liễu',
  room_number = 'P.302 - Tầng 3',
  languages = 'Tiếng Việt',
  expertise = 'Da liễu thẩm mỹ;Mụn trứng cá mãn tính;Chăm sóc da liễu chuyên sâu',
  education = 'Bác sĩ Chuyên khoa I (CKI) chuyên ngành Da liễu',
  work_history = 'Hơn 11 năm kinh nghiệm trong lĩnh vực da liễu thẩm mỹ và điều trị mụn.'
WHERE user_id = 7 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ điều trị · Răng Hàm Mặt',
  room_number = 'P.401 - Tầng 4',
  languages = 'Tiếng Việt',
  expertise = 'Nha khoa thẩm mỹ;Niềng răng chỉnh nha;Cấy ghép Implant',
  education = 'Bác sĩ chuyên khoa Răng Hàm Mặt',
  work_history = 'Hơn 8 năm kinh nghiệm nha khoa thẩm mỹ và phục hình răng.'
WHERE user_id = 4 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ chuyên sâu · Răng Hàm Mặt',
  room_number = 'P.402 - Tầng 4',
  languages = 'Tiếng Việt, Tiếng Anh',
  expertise = 'Phẫu thuật Răng Hàm Mặt;Điều trị răng khôn;Bệnh lý hàm mặt',
  education = 'Tiến sĩ Y khoa — Bác sĩ chuyên khoa Răng Hàm Mặt',
  work_history = 'Hơn 16 năm kinh nghiệm phẫu thuật và điều trị bệnh lý Răng Hàm Mặt.'
WHERE user_id = 8 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ chuyên gia · Khoa Thần Kinh',
  room_number = 'P.501 - Tầng 5',
  languages = 'Tiếng Việt, Tiếng Anh',
  expertise = 'Nội thần kinh;Đau đầu mãn tính;Rối loạn giấc ngủ',
  education = 'Phó Giáo sư, Tiến sĩ chuyên ngành Thần kinh',
  work_history = 'Hơn 20 năm kinh nghiệm điều trị bệnh lý hệ thần kinh và đau đầu mãn tính.'
WHERE user_id = 9 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ điều trị · Khoa Thần Kinh',
  room_number = 'P.502 - Tầng 5',
  languages = 'Tiếng Việt',
  expertise = 'Khám thần kinh tổng quát;Tư vấn đau đầu và chóng mặt;Theo dõi cột sống',
  education = 'Bác sĩ Chuyên khoa I (CKI) chuyên ngành Thần kinh',
  work_history = 'Hơn 9 năm kinh nghiệm thăm khám và điều trị bệnh lý thần kinh.'
WHERE user_id = 10 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ điều trị · Cơ Xương Khớp',
  room_number = 'P.601 - Tầng 6',
  languages = 'Tiếng Việt',
  expertise = 'Thoái hóa khớp;Viêm khớp;Khám cơ xương khớp tổng quát',
  education = 'Bác sĩ Chuyên khoa II (CKII) chuyên ngành Cơ Xương Khớp',
  work_history = 'Hơn 13 năm kinh nghiệm chẩn đoán và điều trị bệnh lý cơ xương khớp.'
WHERE user_id = 11 AND position IS NULL;

UPDATE doctors SET
  position = 'Bác sĩ chuyên sâu · Chấn thương chỉnh hình',
  room_number = 'P.602 - Tầng 6',
  languages = 'Tiếng Việt, Tiếng Anh',
  expertise = 'Chấn thương chỉnh hình;Phục hồi vận động;Bệnh lý xương khớp',
  education = 'Tiến sĩ Y khoa — Bác sĩ chuyên ngành Chấn thương chỉnh hình',
  work_history = 'Hơn 17 năm kinh nghiệm trong lĩnh vực chấn thương chỉnh hình.'
WHERE user_id = 12 AND position IS NULL;

-- 2. Bảng dịch vụ khám theo chuyên khoa (clinic_services)
CREATE TABLE IF NOT EXISTS clinic_services (
    id INT AUTO_INCREMENT PRIMARY KEY,
    specialty_id INT NOT NULL,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    reference_fee DECIMAL(12, 2) NOT NULL DEFAULT 0,
    duration_minutes INT NOT NULL DEFAULT 30,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_service_specialty_name (specialty_id, name),
    CONSTRAINT fk_services_specialty FOREIGN KEY (specialty_id)
        REFERENCES specialties(id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

INSERT IGNORE INTO clinic_services (specialty_id, name, description, reference_fee, duration_minutes) VALUES
(1, 'Khám Tim mạch tổng quát', 'Đánh giá triệu chứng tim mạch, huyết áp và tư vấn hướng theo dõi.', 500000.00, 30),
(1, 'Tư vấn kiểm soát cao huyết áp', 'Rà soát chỉ số huyết áp định kỳ và điều chỉnh thói quen sinh hoạt.', 450000.00, 25),
(1, 'Theo dõi tái khám tim mạch', 'Đánh giá diễn tiến sau điều trị và hẹn lịch kiểm tra tiếp theo.', 400000.00, 20),

(2, 'Khám Nhi khoa tổng quát', 'Thăm khám triệu chứng sốt, ho, tiêu hóa và sức khỏe chung cho trẻ.', 450000.00, 30),
(2, 'Tư vấn dinh dưỡng trẻ em', 'Đánh giá tăng trưởng cân nặng, chiều cao và chế độ ăn phù hợp.', 480000.00, 30),
(2, 'Chăm sóc & tư vấn trẻ sơ sinh', 'Hướng dẫn theo dõi dấu hiệu sức khỏe thường gặp ở trẻ nhỏ.', 450000.00, 25),

(3, 'Khám Da liễu tổng quát', 'Chẩn đoán các vấn đề về da, tóc, móng và hướng dẫn chăm sóc.', 400000.00, 25),
(3, 'Tư vấn điều trị mụn trứng cá', 'Phân loại tình trạng da mụn và xây dựng lộ trình chăm sóc.', 420000.00, 30),
(3, 'Theo dõi bệnh lý da liễu mãn tính', 'Tái khám kiểm soát viêm da cơ địa và tình trạng kích ứng kéo dài.', 400000.00, 20),

(4, 'Khám & tư vấn răng miệng tổng quát', 'Kiểm tra răng, nướu và tư vấn kế hoạch chăm sóc nha khoa.', 350000.00, 25),
(4, 'Tư vấn chỉnh nha & thẩm mỹ răng', 'Đánh giá khớp cắn và hướng dẫn các giải pháp nha khoa thẩm mỹ.', 450000.00, 30),
(4, 'Khám chuyên sâu phẫu thuật hàm mặt', 'Đánh giá răng khôn và các chỉ định tiểu phẫu Răng Hàm Mặt.', 500000.00, 30),

(5, 'Khám Nội thần kinh tổng quát', 'Thăm khám các triệu chứng đau đầu, tê bì, chóng mặt và mất ngủ.', 550000.00, 35),
(5, 'Tư vấn đau đầu mãn tính', 'Đánh giá tần suất, yếu tố khởi phát và kế hoạch theo dõi lâu dài.', 600000.00, 35),
(5, 'Tái khám theo dõi thần kinh', 'Cập nhật đáp ứng điều trị và điều chỉnh lịch tái khám.', 380000.00, 20),

(6, 'Khám Cơ xương khớp tổng quát', 'Đánh giá đau nhức khớp, cứng khớp và giới hạn vận động.', 450000.00, 30),
(6, 'Tư vấn thoái hóa & viêm khớp', 'Hướng dẫn chăm sóc khớp và phòng ngừa tái phát.', 480000.00, 30),
(6, 'Khám chấn thương chỉnh hình', 'Kiểm tra sau chấn thương thể thao hoặc sinh hoạt hằng ngày.', 520000.00, 30);

-- 3. Bảng đánh giá xác thực của bệnh nhân (doctor_reviews) — CHỈ ghi nhận từ lịch đã completed, KHÔNG seed dữ liệu giả
CREATE TABLE IF NOT EXISTS doctor_reviews (
    id INT AUTO_INCREMENT PRIMARY KEY,
    appointment_id INT NOT NULL UNIQUE,
    doctor_id INT NOT NULL,
    patient_id INT NOT NULL,
    rating TINYINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_reviews_appointment FOREIGN KEY (appointment_id)
        REFERENCES appointments(id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_reviews_doctor FOREIGN KEY (doctor_id)
        REFERENCES doctors(user_id) ON DELETE CASCADE ON UPDATE CASCADE,
    CONSTRAINT fk_reviews_patient FOREIGN KEY (patient_id)
        REFERENCES patients(user_id) ON DELETE CASCADE ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_reviews_doctor ON doctor_reviews(doctor_id);

-- 4. Bảng yêu cầu đăng ký khám nhanh từ trang chủ (booking_requests)
CREATE TABLE IF NOT EXISTS booking_requests (
    id INT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    specialty_id INT NOT NULL,
    preferred_date DATE NOT NULL,
    note TEXT,
    status ENUM('new', 'contacted', 'completed', 'cancelled') NOT NULL DEFAULT 'new',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_booking_req_specialty FOREIGN KEY (specialty_id)
        REFERENCES specialties(id) ON DELETE RESTRICT ON UPDATE CASCADE
) ENGINE=InnoDB;

CREATE INDEX idx_booking_req_status ON booking_requests(status);
CREATE INDEX idx_booking_req_date ON booking_requests(preferred_date);

-- 5. Seed ca khám sắp tới 14 ngày cho cả 12 bác sĩ (từ CURDATE() đến CURDATE() + 13)
-- Chỉ thêm nếu bác sĩ chưa có ca cùng ngày + cùng giờ (chạy lại không bị trùng).
DROP PROCEDURE IF EXISTS sp_SeedUpcomingSchedules;
DELIMITER //
CREATE PROCEDURE sp_SeedUpcomingSchedules()
BEGIN
    DECLARE v_day INT DEFAULT 0;
    DECLARE v_date DATE;
    DECLARE v_doc INT;
    DECLARE v_cap INT;
    DECLARE done INT DEFAULT FALSE;

    DECLARE doc_cursor CURSOR FOR SELECT user_id FROM doctors ORDER BY user_id;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;

    WHILE v_day < 14 DO
        SET v_date = DATE_ADD(CURDATE(), INTERVAL v_day DAY);
        SET done = FALSE;
        OPEN doc_cursor;
        doc_loop: LOOP
            FETCH doc_cursor INTO v_doc;
            IF done THEN LEAVE doc_loop; END IF;

            SET v_cap = CASE
                WHEN v_doc IN (4) THEN 3
                WHEN v_doc IN (2, 6, 8, 11) THEN 4
                ELSE 5
            END;

            IF NOT EXISTS (
                SELECT 1 FROM schedules
                WHERE doctor_id = v_doc AND work_date = v_date AND start_time = '08:00:00'
            ) THEN
                INSERT INTO schedules (doctor_id, work_date, start_time, end_time, max_patients)
                VALUES (v_doc, v_date, '08:00:00', '09:30:00', v_cap);
            END IF;

            IF NOT EXISTS (
                SELECT 1 FROM schedules
                WHERE doctor_id = v_doc AND work_date = v_date AND start_time = '09:30:00'
            ) THEN
                INSERT INTO schedules (doctor_id, work_date, start_time, end_time, max_patients)
                VALUES (v_doc, v_date, '09:30:00', '11:00:00', v_cap);
            END IF;

            IF MOD(v_day + v_doc, 2) = 0 THEN
                IF NOT EXISTS (
                    SELECT 1 FROM schedules
                    WHERE doctor_id = v_doc AND work_date = v_date AND start_time = '13:30:00'
                ) THEN
                    INSERT INTO schedules (doctor_id, work_date, start_time, end_time, max_patients)
                    VALUES (v_doc, v_date, '13:30:00', '15:00:00', v_cap);
                END IF;
            ELSE
                IF NOT EXISTS (
                    SELECT 1 FROM schedules
                    WHERE doctor_id = v_doc AND work_date = v_date AND start_time = '14:00:00'
                ) THEN
                    INSERT INTO schedules (doctor_id, work_date, start_time, end_time, max_patients)
                    VALUES (v_doc, v_date, '14:00:00', '16:00:00', v_cap);
                END IF;
            END IF;
        END LOOP;
        CLOSE doc_cursor;
        SET v_day = v_day + 1;
    END WHILE;
END //
DELIMITER ;

CALL sp_SeedUpcomingSchedules();
DROP PROCEDURE IF EXISTS sp_SeedUpcomingSchedules;
