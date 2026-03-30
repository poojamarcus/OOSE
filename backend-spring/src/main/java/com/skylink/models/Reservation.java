package com.skylink.models;

import jakarta.persistence.*;
import lombok.Data;

@Data
@Entity
@Table(name = "\"Reservation\"")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reservation_id")
    private Long reservationId;

    @Column(name = "passenger_id")
    private String passengerId; // From Supabase Auth UUID potentially

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "flight_id")
    private Flight flight;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id")
    private Seat seat;

    private String status; // "confirmed"
}
