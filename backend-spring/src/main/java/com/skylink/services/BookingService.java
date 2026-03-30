package com.skylink.services;

import com.skylink.dto.BookingRequest;
import com.skylink.models.*;
import com.skylink.repositories.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Random;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BookingService {

    private final FlightRepository flightRepository;
    private final SeatRepository seatRepository;
    private final ReservationRepository reservationRepository;
    private final PaymentRepository paymentRepository;
    private final TicketRepository ticketRepository;
    private final OtpService otpService;

    @Transactional
    public BookingResult confirmBooking(BookingRequest req) {
        // Step 1: Verify seat is still available
        Seat seat = seatRepository.findById(req.getSeatId())
                .orElseThrow(() -> new RuntimeException("Seat not found"));
        
        if (seat.getIsBooked()) {
            throw new RuntimeException("Seat is already booked");
        }

        // Step 2: Book the seat
        seat.setIsBooked(true);
        seat.setLockedUntil(null);
        seatRepository.save(seat);

        Flight flight = flightRepository.findById(req.getFlightId())
                .orElseThrow(() -> new RuntimeException("Flight not found"));

        // Step 3: Create Reservation
        Reservation reservation = new Reservation();
        reservation.setPassengerId(req.getPassengerId());
        reservation.setFlight(flight);
        reservation.setSeat(seat);
        reservation.setStatus("confirmed");
        reservation = reservationRepository.save(reservation);

        // Step 4: Create Payment
        MockIds ids = generateMockIds();
        Payment payment = new Payment();
        payment.setReservation(reservation);
        payment.setAmount(req.getAmount());
        payment.setPaymentMode("card");
        payment.setPaymentStatus("captured");
        payment.setRazorpayOrderId(ids.orderId);
        payment.setRazorpayPaymentId(ids.paymentId);
        payment.setRazorpaySignature(ids.signature);
        paymentRepository.save(payment);

        // Step 5: Create Ticket
        Ticket ticket = new Ticket();
        ticket.setReservation(reservation);
        ticket.setIssueDate(LocalDateTime.now());
        ticket.setTicketStatus("issued");
        String pnr = generatePNR();
        ticket.setPnr(pnr);
        ticket = ticketRepository.save(ticket);

        // Step 6: Decrement available seats
        flight.setSeatsAvailable(Math.max(0, flight.getSeatsAvailable() - 1));
        flightRepository.save(flight);

        // Step 7: Send Booking Confirmation SMS (Outside tx typically, but simplified here)
        String dateStr = flight.getDepartureTime() != null ? flight.getDepartureTime().toString() : "";
        String smsBody = String.format("SkyLink confirmed! PNR:%s, %s-%s, %s, Seat %s (%s), Rs.%d. Have a great flight!",
                pnr, flight.getSource(), flight.getDestination(), dateStr,
                seat.getSeatNumber(), seat.getSeatClass(), req.getAmount());
        
        otpService.sendBookingConfirmation(req.getPhoneNumber(), smsBody);

        return new BookingResult(
                true,
                ticket.getTicketId(),
                reservation.getReservationId(),
                pnr,
                ids.transaction,
                req.getCardLast4() != null ? req.getCardLast4() : "****",
                req.getCardNetwork() != null ? req.getCardNetwork() : "Card"
        );
    }

    public void unlockSeat(Long seatId) {
        seatRepository.findById(seatId).ifPresent(seat -> {
            if (!seat.getIsBooked()) {
                seat.setLockedUntil(null);
                seatRepository.save(seat);
            }
        });
    }

    private MockIds generateMockIds() {
        long ts = System.currentTimeMillis() / 1000;
        Random rnd = new Random();
        int rand = 100000 + rnd.nextInt(900000);
        String hex = UUID.randomUUID().toString().replace("-", "");
        return new MockIds(
                "MOCK_ORDER_" + ts,
                "MOCK_PAY_" + ts + "_" + rand,
                "MOCK_SIG_" + hex,
                "MOCK_" + ts + "_" + rand
        );
    }

    private String generatePNR() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder("SL");
        Random rnd = new Random();
        for (int i = 0; i < 6; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }

    private record MockIds(String orderId, String paymentId, String signature, String transaction) {}

    public record BookingResult(boolean success, Long ticketId, Long reservationId, String pnr,
                                String transactionId, String cardLast4, String cardNetwork) {}
}
