package com.jobtrack.service;

import com.jobtrack.model.PasswordResetToken;
import com.jobtrack.model.User;
import com.jobtrack.repository.PasswordResetTokenRepository;
import com.jobtrack.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final EmailService emailService;
    private final BCryptPasswordEncoder passwordEncoder;

    public static class PasswordResetResult {
        private final PasswordResetToken token;
        private final boolean emailSent;

        public PasswordResetResult(PasswordResetToken token, boolean emailSent) {
            this.token = token;
            this.emailSent = emailSent;
        }

        public PasswordResetToken getToken() { return token; }
        public boolean isEmailSent() { return emailSent; }
    }

    @Autowired
    public AuthService(UserRepository userRepository,
                        PasswordResetTokenRepository tokenRepository,
                        EmailService emailService) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.emailService = emailService;
        this.passwordEncoder = new BCryptPasswordEncoder();
    }

    public static final String EMAIL_REGEX = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$";

    public User signup(String name, String email, String plainPassword) {
        if (email == null || email.trim().isEmpty() || plainPassword == null || plainPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Email and password are required.");
        }

        String cleanedEmail = email.trim().toLowerCase();
        if (!cleanedEmail.matches(EMAIL_REGEX)) {
            throw new IllegalArgumentException("Please enter a valid email address.");
        }

        if (plainPassword.trim().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }

        if (userRepository.existsByEmail(cleanedEmail)) {
            throw new IllegalArgumentException("An account with email '" + cleanedEmail + "' already exists.");
        }

        String hashedPassword = passwordEncoder.encode(plainPassword.trim());
        User newUser = new User(null, name != null ? name.trim() : "User", cleanedEmail, hashedPassword);
        return userRepository.save(newUser);
    }

    public Optional<User> login(String email, String plainPassword) {
        if (email == null || plainPassword == null) return Optional.empty();

        String cleanedEmail = email.trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(cleanedEmail);

        if (userOpt.isPresent()) {
            User user = userOpt.get();
            if (passwordEncoder.matches(plainPassword.trim(), user.getPassword())) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    public Optional<User> getUserById(Long id) {
        if (id == null) return Optional.empty();
        return userRepository.findById(id);
    }

    // --- FORGOT PASSWORD & RESET PASSWORD ---

    public PasswordResetResult createPasswordResetToken(String email) {
        if (email == null || email.trim().isEmpty()) {
            return new PasswordResetResult(null, false);
        }

        String cleanedEmail = email.trim().toLowerCase();
        Optional<User> userOpt = userRepository.findByEmail(cleanedEmail);

        if (userOpt.isEmpty()) {
            logger.info("Password reset requested for email, but no account exists.");
            return new PasswordResetResult(null, false);
        }

        User user = userOpt.get();
        String tokenStr = UUID.randomUUID().toString();
        LocalDateTime expiry = LocalDateTime.now().plusHours(1); // 1-hour expiry

        PasswordResetToken token = new PasswordResetToken(tokenStr, user, expiry);
        PasswordResetToken savedToken = tokenRepository.save(token);

        boolean emailSent = emailService.sendPasswordResetEmail(user.getEmail(), user.getName(), tokenStr);
        return new PasswordResetResult(savedToken, emailSent);
    }

    public boolean resetPassword(String tokenStr, String newPlainPassword) {
        if (tokenStr == null || tokenStr.trim().isEmpty() || newPlainPassword == null || newPlainPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("Token and new password are required.");
        }

        if (newPlainPassword.trim().length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters long.");
        }

        Optional<PasswordResetToken> tokenOpt = tokenRepository.findByToken(tokenStr.trim());
        if (tokenOpt.isEmpty()) {
            logger.warn("Password reset attempt with invalid token.");
            return false;
        }

        PasswordResetToken resetToken = tokenOpt.get();
        if (resetToken.isUsed() || resetToken.isExpired()) {
            logger.warn("Password reset attempt with expired or already used token.");
            return false;
        }

        User user = resetToken.getUser();
        String newHashedPassword = passwordEncoder.encode(newPlainPassword.trim());
        user.setPassword(newHashedPassword);
        userRepository.save(user);

        resetToken.setUsed(true);
        tokenRepository.save(resetToken);

        logger.info("Password successfully updated and token invalidated for user ID [{}]", user.getId());
        return true;
    }
}
