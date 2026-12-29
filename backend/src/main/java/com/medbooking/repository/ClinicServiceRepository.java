package com.medbooking.repository;

import com.medbooking.entity.ClinicServiceItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ClinicServiceRepository extends JpaRepository<ClinicServiceItem, Integer> {
    List<ClinicServiceItem> findByIsActiveTrueOrderBySpecialtyIdAscIdAsc();
    List<ClinicServiceItem> findBySpecialtyIdAndIsActiveTrueOrderByIdAsc(Integer specialtyId);
}
