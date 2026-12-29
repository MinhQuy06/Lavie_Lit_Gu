package com.medbooking.controller;

import com.medbooking.dto.response.ApiResponse;
import com.medbooking.entity.BookingRequest;
import com.medbooking.entity.Specialty;
import com.medbooking.exception.BusinessException;
import com.medbooking.repository.BookingRequestRepository;
import com.medbooking.repository.SpecialtyRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Tag(name = "Booking Requests", description = "Quick booking callback requests from homepage")
@RestController
@RequestMapping("/api/booking-requests")
public class BookingRequestController {

    private static final Pattern VN_PHONE = Pattern.compile("^(0|\\+84)[0-9]{9}$");
    private final BookingRequestRepository bookingRequestRepository;
    private final SpecialtyRepository specialtyRepository;

    public BookingRequestController(BookingRequestRepository bookingRequestRepository,
                                    SpecialtyRepository specialtyRepository) {
        this.bookingRequestRepository = bookingRequestRepository;
        this.specialtyRepository = specialtyRepository;
    }

    @PostMapping
    @Transactional
    public ApiResponse<Map<String, Object>> createRequest(@RequestBody Map<String, Object> body) {
        String fullName = str(body.get("fullName"));
        String phoneRaw = str(body.get("phone")).replaceAll("[\\s.-]", "");
        String dateStr = str(body.get("preferredDate"));
        String note = str(body.get("note"));

        if (fullName.length() < 2) {
            throw new BusinessException(400, "Vui lòng nhập họ và tên hợp lệ (ít nhất 2 ký tự).");
        }
        if (!VN_PHONE.matcher(phoneRaw).matches()) {
            throw new BusinessException(400, "Số điện thoại không hợp lệ (ví dụ: 0901234567).");
        }
        if (body.get("specialtyId") == null) {
            throw new BusinessException(400, "Vui lòng chọn chuyên khoa muốn khám.");
        }

        Integer specialtyId;
        try {
            specialtyId = Integer.parseInt(String.valueOf(body.get("specialtyId")));
        } catch (NumberFormatException e) {
            throw new BusinessException(400, "Chuyên khoa không hợp lệ.");
        }

        Specialty specialty = specialtyRepository.findById(specialtyId)
                .orElseThrow(() -> new BusinessException(404, "Không tìm thấy chuyên khoa đã chọn."));

        LocalDate preferredDate;
        try {
            preferredDate = LocalDate.parse(dateStr);
        } catch (Exception e) {
            throw new BusinessException(400, "Ngày khám dự kiến không hợp lệ.");
        }

        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        if (preferredDate.isBefore(today)) {
            throw new BusinessException(400, "Ngày khám dự kiến không được ở trong quá khứ.");
        }

        BookingRequest req = new BookingRequest();
        req.setFullName(fullName);
        req.setPhone(phoneRaw);
        req.setSpecialty(specialty);
        req.setPreferredDate(preferredDate);
        req.setNote(note.isEmpty() ? null : note);
        req.setStatus("new");

        BookingRequest saved = bookingRequestRepository.save(req);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", saved.getId());
        res.put("fullName", saved.getFullName());
        res.put("phone", saved.getPhone());
        res.put("specialtyId", specialty.getId());
        res.put("specialtyName", specialty.getName());
        res.put("preferredDate", saved.getPreferredDate().toString());
        res.put("note", saved.getNote());
        res.put("status", saved.getStatus());
        return ApiResponse.success("Đã gửi yêu cầu đăng ký khám nhanh thành công!", res);
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }
}
