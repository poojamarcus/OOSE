package com.skylink.dto;

import lombok.Data;

@Data
public class OtpVerifyRequest {
    private String phoneNumber;
    private String otpCode;
}
