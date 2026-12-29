package com.medbooking.controller;

import com.medbooking.entity.BookingRequest;
import com.medbooking.entity.Specialty;
import com.medbooking.exception.BusinessException;
import com.medbooking.repository.BookingRequestRepository;
import com.medbooking.repository.SpecialtyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingRequestControllerTest {

    @Mock private BookingRequestRepository bookingRequestRepository;
    @Mock private SpecialtyRepository specialtyRepository;

    @InjectMocks private BookingRequestController controller;

    @Test
    void rejectsInvalidPhone() {
        BusinessException ex = assertThrows(BusinessException.class, () ->
                controller.createRequest(Map.of("fullName", "Lê Văn An", "phone", "123", "specialtyId", 1, "preferredDate", "2099-01-01")));
        assertEquals(400, ex.getStatus());
    }

    @Test
    void rejectsPastDate() {
        Specialty s = new Specialty();
        s.setId(1);
        s.setName("Tim Mạch");
        when(specialtyRepository.findById(1)).thenReturn(Optional.of(s));

        BusinessException ex = assertThrows(BusinessException.class, () ->
                controller.createRequest(Map.of("fullName", "Lê Văn An", "phone", "0901234567", "specialtyId", 1, "preferredDate", LocalDate.now().minusDays(2).toString())));
        assertEquals(400, ex.getStatus());
    }

    @Test
    void createsBookingRequestSuccessfully() {
        Specialty s = new Specialty();
        s.setId(1);
        s.setName("Tim Mạch");
        when(specialtyRepository.findById(1)).thenReturn(Optional.of(s));
        when(bookingRequestRepository.save(any(BookingRequest.class))).thenAnswer(inv -> {
            BookingRequest r = inv.getArgument(0);
            r.setId(42);
            return r;
        });

        var res = controller.createRequest(Map.of(
                "fullName", "Lê Văn An",
                "phone", "0901234567",
                "specialtyId", 1,
                "preferredDate", LocalDate.now().plusDays(2).toString(),
                "note", "Đau tức ngực nhẹ"
        ));
        assertEquals(200, res.getStatus());
        assertEquals(42, res.getData().get("id"));
        assertEquals("new", res.getData().get("status"));
    }
}
