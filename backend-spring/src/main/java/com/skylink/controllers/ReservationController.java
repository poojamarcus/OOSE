package com.skylink.controllers;

import com.skylink.models.Reservation;
import com.skylink.repositories.ReservationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class ReservationController {

    private final ReservationRepository reservationRepository;

    @GetMapping("/{passenger_id}")
    public ResponseEntity<?> getReservations(@PathVariable("passenger_id") String passengerId) {
        try {
            List<Reservation> data = reservationRepository.findByPassengerIdOrderByReservationIdDesc(passengerId);
            return ResponseEntity.ok(Map.of("success", true, "data", data));
        } catch (Exception e) {
            System.err.println("[RESERVATIONS] Error: " + e.getMessage());
            return ResponseEntity.status(500).body(Map.of("success", false, "error", e.getMessage()));
        }
    }
}
