package com.agriculture.authentication;

import org.mockito.ArgumentCaptor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AuthenticationServiceApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private JavaMailSender mailSender;

	@Test
	void contextLoads() {
	}

	@Test
	void invalidLoginReturnsUnauthorizedJsonInsteadOfForbidden() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"missingUser\",\"password\":\"password123\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid username or password"));
	}

	@Test
	void registeredUserCanResetPasswordWithEmailOtpAndLoginWithNewPassword() throws Exception {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		String email = "farmer-" + suffix + "@example.com";
		String username = "farmer-" + suffix;

		mockMvc.perform(post("/api/auth/register")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"username\":\"" + username
								+ "\",\"password\":\"password123\",\"email\":\"" + email + "\"}"))
				.andExpect(status().isCreated());

		mockMvc.perform(post("/api/auth/forgot-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\"}"))
				.andExpect(status().isOk());

		ArgumentCaptor<SimpleMailMessage> mailCaptor = ArgumentCaptor.forClass(SimpleMailMessage.class);
		verify(mailSender).send(mailCaptor.capture());
		Matcher otpMatcher = Pattern.compile("\\b(\\d{6})\\b")
				.matcher(mailCaptor.getValue().getText());
		assertTrue(otpMatcher.find(), "Reset email should contain a six-digit OTP");
		String otp = otpMatcher.group(1);

		mockMvc.perform(post("/api/auth/reset-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"otp\":\"" + otp
								+ "\",\"newPassword\":\"changedPassword123\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Password reset successfully"));

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"changedPassword123\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty());

		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\",\"password\":\"password123\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void forgotPasswordForUnknownEmailReturnsGenericResponse() throws Exception {
		mockMvc.perform(post("/api/auth/forgot-password")
						.contentType(MediaType.APPLICATION_JSON)
						.content("{\"email\":\"unknown@example.com\"}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value(
						"If an account exists for that email, a password reset code has been sent."));
	}

}
