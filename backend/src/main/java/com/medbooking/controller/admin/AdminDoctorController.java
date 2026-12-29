package com.medbooking.controller.admin;

import com.medbooking.dto.response.ApiResponse;
import com.medbooking.dto.response.DoctorResponse;
import com.medbooking.entity.Doctor;
import com.medbooking.entity.Specialty;
import com.medbooking.entity.User;
import com.medbooking.exception.BusinessException;
import com.medbooking.repository.DoctorRepository;
import com.medbooking.repository.SpecialtyRepository;
import com.medbooking.repository.UserRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "Administration", description = "Admin login, dashboard and CRUD APIs")
@RestController
@RequestMapping("/api/admin/doctors")
public class AdminDoctorController {

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final SpecialtyRepository specialtyRepository;

    public AdminDoctorController(DoctorRepository doctorRepository,
                                  UserRepository userRepository,
                                  SpecialtyRepository specialtyRepository) {
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.specialtyRepository = specialtyRepository;
    }

    @GetMapping
    public ApiResponse<List<DoctorResponse>> getAllDoctors() {
        List<DoctorResponse> list = doctorRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
        return ApiResponse.success(list);
    }

    @GetMapping("/{id}")
    public ApiResponse<DoctorResponse> getDoctorById(@PathVariable Integer id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "Bác sĩ không tồn tại"));
        return ApiResponse.success(mapToResponse(doctor));
    }

    @PostMapping
    @Transactional
    public ApiResponse<DoctorResponse> createDoctor(@RequestBody Map<String, Object> body) {
        String email = str(body.get("email"));
        if (userRepository.existsByEmail(email)) {
            throw new BusinessException(400, "Email đã tồn tại");
        }

        Integer specialtyId = Integer.parseInt(str(body.get("specialtyId")));
        Specialty specialty = specialtyRepository.findById(specialtyId)
                .orElseThrow(() -> new BusinessException(404, "Chuyên khoa không tồn tại"));

        User user = new User();
        user.setEmail(email);
        String rawPass = str(body.get("password"));
        user.setPasswordHash(BCrypt.hashpw(rawPass.isEmpty() ? "password123" : rawPass, BCrypt.gensalt(10)));
        user.setRole(User.Role.doctor);
        user.setIsActive(true);
        user.setEmailVerified(true);
        User savedUser = userRepository.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(savedUser);
        doctor.setSpecialty(specialty);
        doctor.setFullName(str(body.get("fullName")));
        doctor.setPosition(emptyToNull(body.get("position")));
        doctor.setRoomNumber(emptyToNull(body.get("roomNumber")));
        String langs = str(body.get("languages"));
        doctor.setLanguages(langs.isEmpty() ? "Tiếng Việt" : langs);
        String expStr = str(body.get("experienceYears"));
        doctor.setExperienceYears(expStr.isEmpty() ? 0 : Integer.parseInt(expStr));
        String feeStr = str(body.get("consultationFee"));
        doctor.setConsultationFee(feeStr.isEmpty() ? BigDecimal.ZERO : new BigDecimal(feeStr));
        doctor.setBio(emptyToNull(body.get("bio")));
        doctor.setExpertise(emptyToNull(body.get("expertise")));
        doctor.setEducation(emptyToNull(body.get("education")));
        doctor.setWorkHistory(emptyToNull(body.get("workHistory")));
        doctor.setAvatarUrl(emptyToNull(body.get("avatarUrl")));

        doctorRepository.save(doctor);
        return ApiResponse.success("Tạo bác sĩ thành công", mapToResponse(doctor));
    }

    @PutMapping("/{id}")
    @Transactional
    public ApiResponse<DoctorResponse> updateDoctor(@PathVariable Integer id, @RequestBody Map<String, Object> body) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "Bác sĩ không tồn tại"));

        if (body.containsKey("fullName")) doctor.setFullName(str(body.get("fullName")));
        if (body.containsKey("position")) doctor.setPosition(emptyToNull(body.get("position")));
        if (body.containsKey("roomNumber")) doctor.setRoomNumber(emptyToNull(body.get("roomNumber")));
        if (body.containsKey("languages")) {
            String langs = str(body.get("languages"));
            doctor.setLanguages(langs.isEmpty() ? "Tiếng Việt" : langs);
        }
        if (body.containsKey("experienceYears")) doctor.setExperienceYears(Integer.parseInt(str(body.get("experienceYears"))));
        if (body.containsKey("consultationFee")) doctor.setConsultationFee(new BigDecimal(str(body.get("consultationFee"))));
        if (body.containsKey("bio")) doctor.setBio(emptyToNull(body.get("bio")));
        if (body.containsKey("expertise")) doctor.setExpertise(emptyToNull(body.get("expertise")));
        if (body.containsKey("education")) doctor.setEducation(emptyToNull(body.get("education")));
        if (body.containsKey("workHistory")) doctor.setWorkHistory(emptyToNull(body.get("workHistory")));
        if (body.containsKey("avatarUrl")) doctor.setAvatarUrl(emptyToNull(body.get("avatarUrl")));
        if (body.containsKey("specialtyId")) {
            Specialty specialty = specialtyRepository.findById(Integer.parseInt(str(body.get("specialtyId"))))
                    .orElseThrow(() -> new BusinessException(404, "Chuyên khoa không tồn tại"));
            doctor.setSpecialty(specialty);
        }

        doctorRepository.save(doctor);
        return ApiResponse.success("Cập nhật bác sĩ thành công", mapToResponse(doctor));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ApiResponse<Void> deleteDoctor(@PathVariable Integer id) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "Bác sĩ không tồn tại"));
        User user = doctor.getUser();
        doctorRepository.delete(doctor);
        if (user != null) userRepository.delete(user);
        return ApiResponse.success("Xóa bác sĩ thành công", null);
    }

    private DoctorResponse mapToResponse(Doctor doctor) {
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
        return res;
    }

    private String str(Object v) {
        return v == null ? "" : String.valueOf(v).trim();
    }

    private String emptyToNull(Object v) {
        String s = str(v);
        return s.isEmpty() ? null : s;
    }
}
