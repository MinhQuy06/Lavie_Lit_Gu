package com.medbooking.controller;

import com.medbooking.entity.*;
import com.medbooking.exception.BusinessException;
import com.medbooking.repository.AppointmentRepository;
import com.medbooking.repository.DoctorRepository;
import com.medbooking.repository.DoctorReviewRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoctorReviewControllerTest {

    @Mock private DoctorReviewRepository reviewRepository;
    @Mock private DoctorRepository doctorRepository;
    @Mock private AppointmentRepository appointmentRepository;

    @InjectMocks private DoctorReviewController controller;

    private Appointment makeAppointment(int id, int patientId, Appointment.Status status) {
        Patient p = new Patient();
        p.setUserId(patientId);
        p.setFullName("Lê Văn An");
        Doctor d = new Doctor();
        d.setUserId(2);
        Appointment a = new Appointment();
        a.setId(id);
        a.setPatient(p);
        a.setDoctor(d);
        a.setStatus(status);
        return a;
    }

    @Test
    void rejectsNonCompletedAppointment() {
        when(appointmentRepository.findById(1)).thenReturn(Optional.of(makeAppointment(1, 13, Appointment.Status.confirmed)));
        BusinessException ex = assertThrows(BusinessException.class, () ->
                controller.submitReview(Map.of("appointmentId", 1, "patientId", 13, "rating", 5)));
        assertEquals(400, ex.getStatus());
    }

    @Test
    void rejectsDuplicateReview() {
        when(appointmentRepository.findById(1)).thenReturn(Optional.of(makeAppointment(1, 13, Appointment.Status.completed)));
        when(reviewRepository.existsByAppointmentId(1)).thenReturn(true);
        BusinessException ex = assertThrows(BusinessException.class, () ->
                controller.submitReview(Map.of("appointmentId", 1, "patientId", 13, "rating", 5)));
        assertEquals(400, ex.getStatus());
    }

    @Test
    void submitsReviewForCompletedAppointment() {
        Appointment a = makeAppointment(1, 13, Appointment.Status.completed);
        when(appointmentRepository.findById(1)).thenReturn(Optional.of(a));
        when(reviewRepository.existsByAppointmentId(1)).thenReturn(false);
        when(reviewRepository.save(any(DoctorReview.class))).thenAnswer(inv -> {
            DoctorReview r = inv.getArgument(0);
            r.setId(7);
            return r;
        });

        var res = controller.submitReview(Map.of("appointmentId", 1, "patientId", 13, "rating", 5, "comment", "Bác sĩ tư vấn kỹ"));
        assertEquals(200, res.getStatus());
        assertEquals(7, res.getData().get("id"));
        assertEquals(5, res.getData().get("rating"));
    }
}
