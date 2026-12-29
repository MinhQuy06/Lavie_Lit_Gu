package com.medbooking.repository;

import com.medbooking.entity.BookingRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BookingRequestRepository extends JpaRepository<BookingRequest, Integer> {
    List<BookingRequest> findAllByOrderByCreatedAtDesc();
}
