package com.skylink.repositories;

import com.skylink.models.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {
    Optional<Seat> findBySeatIdAndIsBookedFalse(Long seatId);
}
