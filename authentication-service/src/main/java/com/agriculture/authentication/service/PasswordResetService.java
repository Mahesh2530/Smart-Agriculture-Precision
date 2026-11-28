package com.agriculture.authentication.service;

import com.agriculture.authentication.entity.PasswordResetOtp;
import com.agriculture.authentication.entity.User;
import com.agriculture.authentication.repository.PasswordResetOtpRepository;
import com.agriculture.authentication.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

@Service
public class PasswordResetService {

    private static final int OTP_MAX_ATTEMPTS = 5;
    private static final String GENERIC_REQUEST_MESSAGE =
            "If an account exists for that email, a password reset code has been sent.";
    private static final String INVALID_OTP_MESSAGE = "Invalid or expired reset code.";

    private final UserRepository userRepository;
    private final PasswordResetOtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final JavaMailSender mailSender;
    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${auth.mail.from:no-reply@smart-agriculture.local}")
    private String fromAddress;

    @Value("${auth.password-reset.otp-expiration-minutes:10}")
    private long otpExpirationMinutes;

    public PasswordResetService(
            UserRepository userRepository,
            PasswordResetOtpRepository otpRepository,
            PasswordEncoder passwordEncoder,
            JavaMailSender mailSender) {
        this.userRepository = userRepository;
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailSender = mailSender;
    }

    @Transactional
    public String requestPasswordReset(String email) {
        String normalizedEmail = normalizeEmail(email);
        Optional<User> user = userRepository.findByEmail(normalizedEmail);
        if (user.isEmpty()) {
            return GENERIC_REQUEST_MESSAGE;
        }

        String otp = String.format(Locale.ROOT, "%06d", secureRandom.nextInt(1_000_000));
        PasswordResetOtp resetOtp = otpRepository.findByEmail(normalizedEmail)
                .orElseGet(PasswordResetOtp::new);
        resetOtp.setEmail(normalizedEmail);
        resetOtp.setOtpHash(passwordEncoder.encode(otp));
        resetOtp.setExpiresAt(LocalDateTime.now().plusMinutes(otpExpirationMinutes));
        resetOtp.setAttempts(0);
        otpRepository.save(resetOtp);

        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(fromAddress);
        message.setTo(normalizedEmail);
        message.setSubject("Smart Agriculture password reset code");
        message.setText("Your password reset code is " + otp + ". It expires in "
                + otpExpirationMinutes + " minutes. If you did not request this, ignore this email.");
        mailSender.send(message);

        return GENERIC_REQUEST_MESSAGE;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public String resetPassword(String email, String otp, String newPassword) {
        String normalizedEmail = normalizeEmail(email);
        PasswordResetOtp resetOtp = otpRepository.findByEmail(normalizedEmail)
                .orElseThrow(this::invalidOtp);

        if (!LocalDateTime.now().isBefore(resetOtp.getExpiresAt())
                || resetOtp.getAttempts() >= OTP_MAX_ATTEMPTS) {
            otpRepository.delete(resetOtp);
            throw invalidOtp();
        }

        resetOtp.setAttempts(resetOtp.getAttempts() + 1);
        if (!passwordEncoder.matches(otp, resetOtp.getOtpHash())) {
            if (resetOtp.getAttempts() >= OTP_MAX_ATTEMPTS) {
                otpRepository.delete(resetOtp);
            } else {
                otpRepository.save(resetOtp);
            }
            throw invalidOtp();
        }

        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> {
                    otpRepository.delete(resetOtp);
                    return invalidOtp();
                });
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        otpRepository.delete(resetOtp);

        return "Password reset successfully";
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private ResponseStatusException invalidOtp() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, INVALID_OTP_MESSAGE);
    }
}
