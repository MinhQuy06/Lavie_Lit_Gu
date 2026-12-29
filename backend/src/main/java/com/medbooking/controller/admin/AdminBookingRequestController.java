package com.medbooking.controller.admin;

import com.medbooking.dto.response.ApiResponse;
import com.medbooking.entity.BookingRequest;
import com.medbooking.exception.BusinessException;
import com.medbooking.repository.BookingRequestRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Tag(name = "Administration", description = "Admin management of quick booking requests")
@RestController
@RequestMapping("/api/admin/booking-requests")
public class AdminBookingRequestController {

    private static final Set<String> ALLOWED_STATUS = Set.of("new", "contacted", "completed", "cancelled");
    private final BookingRequestRepository bookingRequestRepository;

    public AdminBookingRequestController(BookingRequestRepository bookingRequestRepository) {
        this.bookingRequestRepository = bookingRequestRepository;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> listAll() {
        List<BookingRequest> list = bookingRequestRepository.findAllByOrderByCreatedAtDesc();
        List<Map<String, Object>> result = new ArrayList<>();
        for (BookingRequest r : list) {
            result.add(toMap(r));
        }
        return ApiResponse.success(result);
    }

    @PutMapping("/{id}/status")
    @Transactional
    public ApiResponse<Map<String, Object>> updateStatus(@PathVariable Integer id, @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null || !ALLOWED_STATUS.contains(status)) {
            throw new BusinessException(400, "Trạng thái không hợp lệ. Chỉ chấp nhận: new, contacted, completed, cancelled.");
        }

        BookingRequest req = bookingRequestRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "Không tìm thấy yêu cầu đặt khám."));

        req.setStatus(status);
        BookingRequest saved = bookingRequestRepository.save(req);
        return ApiResponse.success("Đã cập nhật trạng thái yêu cầu.", toMap(saved));
    }

    private Map<String, Object> toMap(BookingRequest r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("fullName", r.getFullName());
        m.put("phone", r.getPhone());
        m.put("specialtyId", r.getSpecialty().getId());
        m.put("specialtyName", r.getSpecialty().getName());
        m.put("preferredDate", r.getPreferredDate() != null ? r.getPreferredDate().toString() : null);
        m.put("note", r.getNote());
        m.put("status", r.getStatus());
        m.put("createdAt", r.getCreatedAt());
        return m;
    }
}
