package com.medbooking.controller;

import com.medbooking.dto.response.ApiResponse;
import com.medbooking.entity.Appointment;
import com.medbooking.entity.DoctorReview;
import com.medbooking.exception.BusinessException;
import com.medbooking.repository.AppointmentRepository;
import com.medbooking.repository.DoctorRepository;
import com.medbooking.repository.DoctorReviewRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Tag(name = "Reviews", description = "Verified patient reviews tied to completed appointments")
@RestController
public class DoctorReviewController {

    private final DoctorReviewRepository reviewRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;

    public DoctorReviewController(DoctorReviewRepository reviewRepository,
                                  DoctorRepository doctorRepository,
                                  AppointmentRepository appointmentRepository) {
        this.reviewRepository = reviewRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @GetMapping("/api/doctors/{doctorId}/reviews")
    public ApiResponse<Map<String, Object>> getDoctorReviews(@PathVariable Integer doctorId) {
        if (!doctorRepository.existsById(doctorId)) {
            throw new BusinessException(404, "Bác sĩ không tồn tại");
        }

        List<DoctorReview> reviews = reviewRepository.findByDoctorUserIdOrderByCreatedAtDesc(doctorId);
        Double avg = reviewRepository.findAverageRatingByDoctorId(doctorId);
        double roundedAvg = avg == null ? 0.0 : Math.round(avg * 10.0) / 10.0;

        List<Map<String, Object>> items = new ArrayList<>();
        for (DoctorReview r : reviews) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("appointmentId", r.getAppointment().getId());
            m.put("patientName", r.getPatient().getFullName());
            m.put("rating", r.getRating());
            m.put("comment", r.getComment());
            m.put("createdAt", r.getCreatedAt());
            items.add(m);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("averageRating", reviews.isEmpty() ? null : roundedAvg);
        payload.put("reviewCount", reviews.size());
        payload.put("reviews", items);
        return ApiResponse.success(payload);
    }

    @PostMapping("/api/reviews")
    @Transactional
    public ApiResponse<Map<String, Object>> submitReview(@RequestBody Map<String, Object> body) {
        Integer appointmentId = toInt(body.get("appointmentId"), "appointmentId");
        Integer patientId = toInt(body.get("patientId"), "patientId");
        Integer rating = toInt(body.get("rating"), "rating");
        String comment = body.get("comment") == null ? "" : String.valueOf(body.get("comment")).trim();

        if (rating < 1 || rating > 5) {
            throw new BusinessException(400, "Điểm đánh giá phải từ 1 đến 5 sao.");
        }

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new BusinessException(404, "Lịch hẹn không tồn tại."));

        if (!Objects.equals(appointment.getPatient().getUserId(), patientId)) {
            throw new BusinessException(403, "Bạn chỉ có thể đánh giá lịch hẹn của chính mình.");
        }

        if (appointment.getStatus() != Appointment.Status.completed) {
            throw new BusinessException(400, "Chỉ có thể đánh giá sau khi buổi khám đã hoàn thành.");
        }

        if (reviewRepository.existsByAppointmentId(appointmentId)) {
            throw new BusinessException(400, "Lịch hẹn này đã được đánh giá trước đó.");
        }

        DoctorReview review = new DoctorReview();
        review.setAppointment(appointment);
        review.setDoctor(appointment.getDoctor());
        review.setPatient(appointment.getPatient());
        review.setRating(rating);
        review.setComment(comment.isEmpty() ? null : comment);

        DoctorReview saved = reviewRepository.save(review);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("id", saved.getId());
        res.put("appointmentId", appointmentId);
        res.put("doctorId", saved.getDoctor().getUserId());
        res.put("rating", saved.getRating());
        res.put("comment", saved.getComment());
        return ApiResponse.success("Cảm ơn bạn đã gửi đánh giá xác thực!", res);
    }

    private Integer toInt(Object val, String field) {
        if (val == null) throw new BusinessException(400, "Thiếu thông tin: " + field);
        try {
            return Integer.parseInt(String.valueOf(val));
        } catch (NumberFormatException e) {
            throw new BusinessException(400, "Giá trị không hợp lệ cho: " + field);
        }
    }
}
