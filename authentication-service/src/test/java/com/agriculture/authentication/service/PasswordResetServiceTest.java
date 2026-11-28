package com.agriculture.authentication.service;

import com.agriculture.authentication.entity.PasswordResetOtp;
import com.agriculture.authentication.entity.User;
import com.agriculture.authentication.repository.PasswordResetOtpRepository;
import com.agriculture.authentication.repository.UserRepository;
import com.agriculture.authentication.service.PasswordResetService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private PasswordResetOtpRepository otpRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JavaMailSender mailSender;

    @InjectMocks
    private PasswordResetService passwordResetService;

    @BeforeEach
    void configureService() {
        ReflectionTestUtils.setField(passwordResetService, "fromAddress", "no-reply@example.com");
        ReflectionTestUtils.setField(passwordResetService, "otpExpirationMinutes", 10L);
    }

    @Test
    void sendsSixDigitOtpAndStoresOnlyItsHash() {
        when(userRepository.findByEmail("farmer@example.com"))
                .thenReturn(Optional.of(farmer()));
        when(otpRepository.findByEmail("farmer@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString()))
                .thenAnswer(invocation -> "hashed:" + invocation.getArgument(0));

        String response = passwordResetService.requestPasswordReset(" FARMER@EXAMPLE.COM ");

        assertEquals("If an account exists for that email, a password reset code has been sent.", response);
        ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(mailCaptor.capture());
        SimpleMailMessage mail = mailCaptor.getValue();
        assertArrayEquals(new String[]{"farmer@example.com"}, mail.getTo());

        Matcher matcher = Pattern.compile("\\b(\\d{6})\\b").matcher(mail.getText());
        assertTrue(matcher.find(), "Email should contain a six-digit OTP");
        String otp = matcher.group(1);

        ArgumentCaptor<PasswordResetOtp> otpCaptor = ArgumentCaptor.forClass(PasswordResetOtp.class);
        verify(otpRepository).save(otpCaptor.capture());
        PasswordResetOtp savedOtp = otpCaptor.getValue();
        assertEquals("farmer@example.com", savedOtp.getEmail());
        assertEquals("hashed:" + otp, savedOtp.getOtpHash());
        assertTrue(savedOtp.getExpiresAt().isAfter(LocalDateTime.now()));
        assertEquals(0, savedOtp.getAttempts());
    }

    @Test
    void forgotPasswordResponseDoesNotRevealUnknownEmail() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());

        String response = passwordResetService.requestPasswordReset("unknown@example.com");

        assertEquals("If an account exists for that email, a password reset code has been sent.", response);
        verifyNoInteractions(mailSender, otpRepository);
    }

    @Test
    void validOtpChangesPasswordAndInvalidatesOtp() {
        PasswordResetOtp otp = resetOtp("farmer@example.com", "hashed-otp");
        User user = farmer();
        when(otpRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(otp));
        when(passwordEncoder.matches("123456", "hashed-otp")).thenReturn(true);
        when(userRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.encode("newPassword123")).thenReturn("new-password-hash");

        assertEquals("Password reset successfully",
                passwordResetService.resetPassword("FARMER@example.com", "123456", "newPassword123"));

        assertEquals("new-password-hash", user.getPassword());
        verify(userRepository).save(user);
        verify(otpRepository).delete(otp);
    }

    @Test
    void wrongOtpIsRejectedAndCountsAttempt() {
        PasswordResetOtp otp = resetOtp("farmer@example.com", "hashed-otp");
        when(otpRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(otp));
        when(passwordEncoder.matches("000000", "hashed-otp")).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword(
                        "farmer@example.com", "000000", "newPassword123"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals(1, otp.getAttempts());
        verify(otpRepository).save(otp);
        verifyNoInteractions(userRepository);
    }

    @Test
    void fifthWrongAttemptDeletesOtp() {
        PasswordResetOtp otp = resetOtp("farmer@example.com", "hashed-otp");
        otp.setAttempts(4);
        when(otpRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(otp));
        when(passwordEncoder.matches("000000", "hashed-otp")).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> passwordResetService.resetPassword(
                "farmer@example.com", "000000", "newPassword123"));

        assertEquals(5, otp.getAttempts());
        verify(otpRepository).delete(otp);
        verify(otpRepository, never()).save(otp);
    }

    @Test
    void expiredOtpIsDeletedAndRejected() {
        PasswordResetOtp otp = resetOtp("farmer@example.com", "hashed-otp");
        otp.setExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(otpRepository.findByEmail("farmer@example.com")).thenReturn(Optional.of(otp));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> passwordResetService.resetPassword(
                        "farmer@example.com", "123456", "newPassword123"));

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(otpRepository).delete(otp);
        verifyNoInteractions(userRepository, passwordEncoder);
    }

    private User farmer() {
        return new User(1L, "farmer", "old-password-hash", "farmer@example.com", "FARMER");
    }

    private PasswordResetOtp resetOtp(String email, String hash) {
        PasswordResetOtp otp = new PasswordResetOtp();
        otp.setEmail(email);
        otp.setOtpHash(hash);
        otp.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        return otp;
    }
}
