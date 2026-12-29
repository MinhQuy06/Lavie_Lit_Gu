package com.medbooking.controller;

import com.medbooking.dto.response.ApiResponse;
import com.medbooking.entity.ClinicServiceItem;
import com.medbooking.repository.ClinicServiceRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@Tag(name = "Services", description = "Clinic consultation services by specialty")
@RestController
@RequestMapping("/api/services")
public class ClinicServiceController {

    private final ClinicServiceRepository clinicServiceRepository;

    public ClinicServiceController(ClinicServiceRepository clinicServiceRepository) {
        this.clinicServiceRepository = clinicServiceRepository;
    }

    @GetMapping
    public ApiResponse<List<Map<String, Object>>> listServices(@RequestParam(required = false) Integer specialtyId) {
        List<ClinicServiceItem> items = specialtyId != null
                ? clinicServiceRepository.findBySpecialtyIdAndIsActiveTrueOrderByIdAsc(specialtyId)
                : clinicServiceRepository.findByIsActiveTrueOrderBySpecialtyIdAscIdAsc();

        List<Map<String, Object>> result = new ArrayList<>();
        for (ClinicServiceItem item : items) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", item.getId());
            m.put("specialtyId", item.getSpecialty().getId());
            m.put("specialtyName", item.getSpecialty().getName());
            m.put("name", item.getName());
            m.put("description", item.getDescription());
            m.put("referenceFee", item.getReferenceFee());
            m.put("durationMinutes", item.getDurationMinutes());
            result.add(m);
        }
        return ApiResponse.success(result);
    }
}
