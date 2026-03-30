package com.skylink.services;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class OtpService {

    @Value("${twilio.account-sid:}")
    private String accountSid;

    @Value("${twilio.auth-token:}")
    private String authToken;

    @Value("${twilio.phone-number:}")
    private String fromPhoneNumber;

    private boolean twilioEnabled = false;

    private static final String FALLBACK_OTP = "1111";
    private static final long OTP_TTL_MS = 5 * 60 * 1000;
    private static final int MAX_ATTEMPTS = 3;

    private final Map<String, OtpData> otpStore = new ConcurrentHashMap<>();

    @Data
    public static class OtpData {
        private String code;
        private long expiresAt;
        private int attempts;

        public OtpData(String code, long expiresAt, int attempts) {
            this.code = code;
            this.expiresAt = expiresAt;
            this.attempts = attempts;
        }
    }

    @PostConstruct
    public void init() {
        if (accountSid != null && accountSid.startsWith("AC") && authToken != null && !authToken.isEmpty()) {
            Twilio.init(accountSid, authToken);
            twilioEnabled = true;
            System.out.println("✅ Twilio SMS enabled in Spring Boot");
        } else {
            System.out.println("⚠️ Twilio not configured — SMS disabled. OTP fallback 1111 will work.");
        }
    }

    public boolean isTwilioEnabled() {
        return twilioEnabled;
    }

    private String generateOTP() {
        return String.valueOf((int) (1000 + Math.random() * 9000));
    }

    public boolean sendOtp(String phoneNumber) {
        String code = generateOTP();
        otpStore.put(phoneNumber, new OtpData(code, System.currentTimeMillis() + OTP_TTL_MS, 0));

        if (!twilioEnabled) {
            System.out.println("[OTP] " + phoneNumber + " -> " + code + " (Twilio disabled, use fallback " + FALLBACK_OTP + ")");
            return false;
        }

        try {
            String e164 = phoneNumber.startsWith("+") ? phoneNumber : "+91" + phoneNumber;
            Message message = Message.creator(
                    new PhoneNumber(e164),
                    new PhoneNumber(fromPhoneNumber),
                    "Your SkyLink OTP is: " + code + ". Valid for 5 mins. Do not share. -SkyLink Airlines"
            ).create();
            System.out.println("[OTP] Sent to " + e164 + ", SID: " + message.getSid());
            return true;
        } catch (Exception e) {
            System.err.println("[OTP] Twilio send failed: " + e.getMessage());
            return false;
        }
    }

    public void sendBookingConfirmation(String phoneNumber, String messageBody) {
        if (!twilioEnabled || phoneNumber == null || phoneNumber.isEmpty()) return;
        try {
            String e164 = phoneNumber.startsWith("+") ? phoneNumber : "+91" + phoneNumber;
            Message.creator(
                    new PhoneNumber(e164),
                    new PhoneNumber(fromPhoneNumber),
                    messageBody
            ).create();
        } catch (Exception e) {
            System.err.println("[SMS] Confirmation SMS failed: " + e.getMessage());
        }
    }

    public OtpVerifyResult verifyOtp(String phoneNumber, String code) {
        if (FALLBACK_OTP.equals(code)) {
            otpStore.remove(phoneNumber);
            return new OtpVerifyResult(true, 0, false);
        }

        if (!otpStore.containsKey(phoneNumber)) {
            return new OtpVerifyResult(false, 0, true);
        }

        OtpData stored = otpStore.get(phoneNumber);

        if (System.currentTimeMillis() > stored.getExpiresAt()) {
            otpStore.remove(phoneNumber);
            return new OtpVerifyResult(false, 0, true);
        }

        if (code.equals(stored.getCode())) {
            otpStore.remove(phoneNumber);
            return new OtpVerifyResult(true, 0, false);
        }

        stored.setAttempts(stored.getAttempts() + 1);
        int attemptsLeft = MAX_ATTEMPTS - stored.getAttempts();

        if (attemptsLeft <= 0) {
            otpStore.remove(phoneNumber);
            return new OtpVerifyResult(false, 0, false);
        }

        return new OtpVerifyResult(false, attemptsLeft, false);
    }

    @Data
    public static class OtpVerifyResult {
        private boolean valid;
        private int attemptsLeft;
        private boolean expired;

        public OtpVerifyResult(boolean valid, int attemptsLeft, boolean expired) {
            this.valid = valid;
            this.attemptsLeft = attemptsLeft;
            this.expired = expired;
        }
    }
}
