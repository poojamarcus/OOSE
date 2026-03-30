package com.skylink.dto;

import lombok.Data;

@Data
public class BookingRequest {
    private Long flightId;
    private Long seatId;
    private String passengerId;
    private Integer amount;
    private String cardLast4;
    private String cardNetwork;
    private String phoneNumber;
}
