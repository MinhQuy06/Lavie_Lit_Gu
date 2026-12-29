package com.medbooking.repository;

import com.medbooking.entity.DoctorReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DoctorReviewRepository extends JpaRepository<DoctorReview, Integer> {
    List<DoctorReview> findByDoctorUserIdOrderByCreatedAtDesc(Integer doctorId);
    boolean existsByAppointmentId(Integer appointmentId);

    @Query("select avg(r.rating) from DoctorReview r where r.doctor.userId = :doctorId")
    Double findAverageRatingByDoctorId(@Param("doctorId") Integer doctorId);

    long countByDoctorUserId(Integer doctorId);

    @Query("select r.doctor.userId, avg(r.rating), count(r.id) from DoctorReview r group by r.doctor.userId")
    List<Object[]> findDoctorRatingSummaries();
}
