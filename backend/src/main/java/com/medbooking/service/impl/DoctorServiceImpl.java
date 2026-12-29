package com.medbooking.service.impl;

import com.medbooking.dto.request.RegisterDoctorRequest;
import com.medbooking.dto.response.DoctorResponse;
import com.medbooking.entity.Doctor;
import com.medbooking.exception.BusinessException;
import com.medbooking.repository.DoctorRepository;
import com.medbooking.repository.DoctorReviewRepository;
import com.medbooking.service.DoctorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Service quản lý thông tin và hồ sơ bác sĩ.
 */
@Service
public class DoctorServiceImpl implements DoctorService {

    private final DoctorRepository doctorRepository;
    private final DoctorReviewRepository doctorReviewRepository;

    public DoctorServiceImpl(DoctorRepository doctorRepository) {
        this(doctorRepository, null);
    }

    @Autowired
    public DoctorServiceImpl(DoctorRepository doctorRepository, DoctorReviewRepository doctorReviewRepository) {
        this.doctorRepository = doctorRepository;
        this.doctorReviewRepository = doctorReviewRepository;
    }

    @Override
    public List<DoctorResponse> getAllDoctors() {
        Map<Integer, RatingSummary> summaries = loadRatingSummaries();
        return doctorRepository.findAll().stream()
                .map(d -> mapToResponse(d, summaries.get(d.getUserId())))
                .collect(Collectors.toList());
    }

    @Override
    public DoctorResponse getDoctorById(Integer id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "Bác sĩ không tồn tại"));
        RatingSummary summary = null;
        if (doctorReviewRepository != null) {
            long count = doctorReviewRepository.countByDoctorUserId(id);
            if (count > 0) {
                Double avg = doctorReviewRepository.findAverageRatingByDoctorId(id);
                summary = new RatingSummary(avg == null ? null : Math.round(avg * 10.0) / 10.0, count);
            }
        }
        return mapToResponse(doctor, summary);
    }

    @Override
    public List<DoctorResponse> getDoctorsBySpecialty(Integer specialtyId) {
        Map<Integer, RatingSummary> summaries = loadRatingSummaries();
        return doctorRepository.findBySpecialtyId(specialtyId).stream()
                .map(d -> mapToResponse(d, summaries.get(d.getUserId())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DoctorResponse registerDoctor(RegisterDoctorRequest request) {
        Map<String, Object> resultMap = doctorRepository.spRegisterDoctor(
                request.getEmail(),
                request.getPassword(),
                request.getSpecialtyId(),
                request.getFullName(),
                request.getExperienceYears(),
                request.getConsultationFee(),
                request.getBio()
        );

        Integer doctorId = (Integer) resultMap.get("p_doctor_id");
        String message = (String) resultMap.get("p_message");

        if (doctorId == null) {
            throw new BusinessException(400, message != null ? message : "Đăng ký bác sĩ thất bại");
        }

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessException(404, "Không tìm thấy hồ sơ bác sĩ sau khi tạo"));

        return mapToResponse(doctor, null);
    }

    private Map<Integer, RatingSummary> loadRatingSummaries() {
        Map<Integer, RatingSummary> map = new HashMap<>();
        if (doctorReviewRepository == null) return map;
        List<Object[]> rows = doctorReviewRepository.findDoctorRatingSummaries();
        for (Object[] row : rows) {
            Integer docId = (Integer) row[0];
            Double avg = row[1] == null ? null : Math.round(((Number) row[1]).doubleValue() * 10.0) / 10.0;
            Long count = row[2] == null ? 0L : ((Number) row[2]).longValue();
            map.put(docId, new RatingSummary(avg, count));
        }
        return map;
    }

    private DoctorResponse mapToResponse(Doctor doctor, RatingSummary summary) {
        DoctorResponse res = new DoctorResponse();
        res.setUserId(doctor.getUserId());
        res.setFullName(doctor.getFullName());
        res.setPosition(doctor.getPosition());
        res.setRoomNumber(doctor.getRoomNumber());
        res.setLanguages(doctor.getLanguages());
        res.setSpecialtyId(doctor.getSpecialty().getId());
        res.setSpecialtyName(doctor.getSpecialty().getName());
        res.setExperienceYears(doctor.getExperienceYears());
        res.setConsultationFee(doctor.getConsultationFee());
        res.setBio(doctor.getBio());
        res.setExpertise(doctor.getExpertise());
        res.setEducation(doctor.getEducation());
        res.setWorkHistory(doctor.getWorkHistory());
        res.setAvatarUrl(doctor.getAvatarUrl());
        if (summary != null && summary.count() > 0) {
            res.setAverageRating(summary.average());
            res.setReviewCount(summary.count());
        } else {
            res.setAverageRating(null);
            res.setReviewCount(0L);
        }
        return res;
    }

    private record RatingSummary(Double average, long count) {}
}
