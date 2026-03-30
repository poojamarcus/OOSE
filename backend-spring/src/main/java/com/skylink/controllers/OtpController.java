package com.skylink.controllers;

import com.skylink.dto.OtpRequest;
import com.skylink.dto.OtpVerifyRequest;
import com.skylink.services.OtpService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/otp")
@RequiredArgsConstructor
public class OtpController {

    private final OtpService otpService;

    @PostMapping("/send")
    public ResponseEntity<?> sendOtp(@RequestBody OtpRequest request) {
        if (request.getPhoneNumber() == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "error", "phone_number is required"));
        }

        boolean sent = otpService.sendOtp(request.getPhoneNumber());

        if (!sent) {
            return ResponseEntity.ok(Map.of("success", false, "fallback", true, "message", "SMS unavailable"));
        }

        return ResponseEntity.ok(Map.of("success", true));
    }

    @PostMapping("/verify")
    public ResponseEntity<?> verifyOtp(@RequestBody OtpVerifyRequest request) {
        if (request.getPhoneNumber() == null || request.getOtpCode() == null) {
            return ResponseEntity.badRequest().body(Map.of("valid", false, "error", "phone_number and otp_code are required"));
        }

        var result = otpService.verifyOtp(request.getPhoneNumber(), request.getOtpCode());
        
        return ResponseEntity.ok(Map.of(
            "valid", result.isValid(),
            "attemptsLeft", result.getAttemptsLeft(),
            "expired", result.isExpired()
        ));
    }
}
