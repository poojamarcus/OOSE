package com.skylink.controllers;

import com.skylink.dto.BookingRequest;
import com.skylink.services.BookingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    @PostMapping("/bookings/confirm")
    public ResponseEntity<?> confirmBooking(@RequestBody BookingRequest req) {
        if (req.getFlightId() == null || req.getSeatId() == null || req.getAmount() == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "flight_id, seat_id, amount are required"));
        }

        try {
            BookingService.BookingResult result = bookingService.confirmBooking(req);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "ticket_id", result.ticketId(),
                    "reservation_id", result.reservationId(),
                    "pnr", result.pnr(),
                    "transaction_id", result.transactionId(),
                    "card_last4", result.cardLast4(),
                    "card_network", result.cardNetwork()
            ));
        } catch (Exception e) {
            System.err.println("[CONFIRM] Error: " + e.getMessage());
            // Attempt to unlock seat
            bookingService.unlockSeat(req.getSeatId());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "error", e.getMessage()));
        }
    }

    @PostMapping("/seats/unlock")
    public ResponseEntity<?> unlockSeat(@RequestBody Map<String, Long> payload) {
        Long seatId = payload.get("seat_id");
        if (seatId == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false));
        }
        bookingService.unlockSeat(seatId);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
