package com.jobtrack.controller;

import com.jobtrack.model.User;
import com.jobtrack.service.AuthService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    @Autowired
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    public ResponseEntity<?> signup(@RequestBody Map<String, String> request, HttpSession session) {
        try {
            String name = request.get("name");
            String email = request.get("email");
            String password = request.get("password");

            User user = authService.signup(name, email, password);
            session.setAttribute("user", user);

            return ResponseEntity.status(HttpStatus.CREATED).body(sanitizeUser(user));
        } catch (IllegalArgumentException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(err);
        } catch (Exception e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Registration failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(err);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request, HttpSession session) {
        String email = request.get("email");
        String password = request.get("password");

        Optional<User> userOpt = authService.login(email, password);
        if (userOpt.isPresent()) {
            User user = userOpt.get();
            session.setAttribute("user", user);
            return ResponseEntity.ok(sanitizeUser(user));
        } else {
            Map<String, String> err = new HashMap<>();
            err.put("error", "Invalid email or password.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpSession session) {
        session.invalidate();
        Map<String, String> msg = new HashMap<>();
        msg.put("message", "Logged out successfully.");
        return ResponseEntity.ok(msg);
    }

    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(HttpSession session) {
        User user = (User) session.getAttribute("user");
        if (user != null) {
            Optional<User> freshUser = authService.getUserById(user.getId());
            if (freshUser.isPresent()) {
                return ResponseEntity.ok(sanitizeUser(freshUser.get()));
            }
        }
        Map<String, String> err = new HashMap<>();
        err.put("error", "Not authenticated.");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(err);
    }

    // --- FORGOT PASSWORD & RESET PASSWORD ---

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> request) {
        String email = request.get("email");
        AuthService.PasswordResetResult result = authService.createPasswordResetToken(email);

        Map<String, Object> response = new HashMap<>();
        if (result.isEmailSent()) {
            response.put("message", "If an account with that email exists, password reset instructions have been sent to your email inbox.");
            response.put("emailSent", true);
        } else {
            response.put("message", "If an account with that email exists, password reset link has been generated. (Brevo API key required to deliver email directly to inbox).");
            response.put("emailSent", false);
        }

        return ResponseEntity.ok(response);
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> request) {
        String token = request.get("token");
        String newPassword = request.get("newPassword");

        try {
            boolean success = authService.resetPassword(token, newPassword);
            if (success) {
                Map<String, String> res = new HashMap<>();
                res.put("message", "Password updated successfully. You can now login with your new password.");
                return ResponseEntity.ok(res);
            } else {
                Map<String, String> err = new HashMap<>();
                err.put("error", "Invalid, expired, or already used password reset token.");
                return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(err);
            }
        } catch (IllegalArgumentException e) {
            Map<String, String> err = new HashMap<>();
            err.put("error", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(err);
        }
    }

    private Map<String, Object> sanitizeUser(User user) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", user.getId());
        map.put("name", user.getName());
        map.put("email", user.getEmail());
        map.put("createdAt", user.getCreatedAt());
        return map;
    }
}
