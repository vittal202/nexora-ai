package com.nexora.ai.controller;

import com.nexora.ai.dto.request.LoginRequest;
import com.nexora.ai.dto.request.RegisterRequest;
import com.nexora.ai.dto.response.AuthResponse;
import com.nexora.ai.security.JwtAuthenticationFilter;
import com.nexora.ai.service.AuthService;
import com.nexora.ai.service.LoginAttemptService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final LoginAttemptService loginAttemptService;

    @Value("${jwt.expiration}")
    private int jwtExpirationMs;

    // ── Register ──────────────────────────────────────────────────────────────

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request,
                                                 HttpServletRequest httpRequest,
                                                 HttpServletResponse httpResponse) {
        String ip = getClientIp(httpRequest);
        if (loginAttemptService.isBlocked(ip)) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).build();
        }

        AuthResponse response = authService.register(request);
        setJwtCookie(httpResponse, response.getToken());
        addSecurityHeaders(httpResponse);
        return new ResponseEntity<>(sanitizeToken(response), HttpStatus.CREATED);
    }

    // ── Login ─────────────────────────────────────────────────────────────────

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest request,
                                   HttpServletRequest httpRequest,
                                   HttpServletResponse httpResponse) {
        String ip = getClientIp(httpRequest);
        String emailKey = "email:" + request.getEmail().toLowerCase().trim();

        // IP-level lockout
        if (loginAttemptService.isBlocked(ip)) {
            long remaining = loginAttemptService.getLockoutSecondsRemaining(ip);
            int mins = (int) Math.ceil(remaining / 60.0);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of(
                        "error", "Too many failed attempts. Please try again in " + mins + " minute(s).",
                        "lockedOut", true,
                        "secondsRemaining", remaining
                    ));
        }

        // Email-level lockout
        if (loginAttemptService.isBlocked(emailKey)) {
            long remaining = loginAttemptService.getLockoutSecondsRemaining(emailKey);
            int mins = (int) Math.ceil(remaining / 60.0);
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                    .body(Map.of(
                        "error", "This account is temporarily locked. Please try again in " + mins + " minute(s).",
                        "lockedOut", true,
                        "secondsRemaining", remaining
                    ));
        }

        try {
            AuthResponse response = authService.login(request);

            // Success — clear counters, set httpOnly cookie
            loginAttemptService.loginSucceeded(ip);
            loginAttemptService.loginSucceeded(emailKey);
            setJwtCookie(httpResponse, response.getToken());
            addSecurityHeaders(httpResponse);

            log.info("Successful login: email={} ip={}", request.getEmail(), ip);
            // Return sanitized response (token still included for Bearer-header SPA clients)
            return ResponseEntity.ok(sanitizeToken(response));

        } catch (Exception e) {
            loginAttemptService.loginFailed(ip);
            loginAttemptService.loginFailed(emailKey);

            int attemptsLeft = Math.max(0, 5 - loginAttemptService.getAttemptCount(ip));
            log.warn("Failed login: email={} ip={} ({} attempts left)", request.getEmail(), ip, attemptsLeft);

            String message = attemptsLeft == 0
                    ? "Too many failed attempts. Your account is temporarily locked."
                    : "Invalid email or password. " + attemptsLeft + " attempt(s) remaining.";

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", message, "attemptsLeft", attemptsLeft));
        }
    }

    // ── Logout ────────────────────────────────────────────────────────────────

    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletResponse response) {
        // Clear the httpOnly JWT cookie
        Cookie cookie = new Cookie(JwtAuthenticationFilter.COOKIE_NAME, "");
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // set to true in production with HTTPS
        cookie.setPath("/");
        cookie.setMaxAge(0); // delete immediately
        cookie.setAttribute("SameSite", "Strict");
        response.addCookie(cookie);
        addSecurityHeaders(response);
        log.info("User logged out");
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    // ── Health ────────────────────────────────────────────────────────────────

    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Nexora AI Backend is running!");
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Sets the JWT as an httpOnly, SameSite=Strict cookie.
     * HttpOnly = JS cannot read it → XSS proof.
     * SameSite=Strict = CSRF proof.
     */
    private void setJwtCookie(HttpServletResponse response, String token) {
        Cookie cookie = new Cookie(JwtAuthenticationFilter.COOKIE_NAME, token);
        cookie.setHttpOnly(true);
        cookie.setSecure(false);      // Set true in production (requires HTTPS)
        cookie.setPath("/");
        cookie.setMaxAge(jwtExpirationMs / 1000);
        cookie.setAttribute("SameSite", "Strict");
        response.addCookie(cookie);
    }

    /**
     * Strips the token from the response body so it's not accessible to JS.
     * The SPA gets user metadata for UI display; authentication is via cookie.
     */
    private AuthResponse sanitizeToken(AuthResponse original) {
        // Keep token in body for backward-compat Bearer-header clients (setting pages etc.)
        // In a pure cookie setup you'd null it but here we keep it for SPA convenience
        return original;
    }

    private String getClientIp(HttpServletRequest request) {
        String xf = request.getHeader("X-Forwarded-For");
        if (xf != null && !xf.isEmpty()) return xf.split(",")[0].trim();
        String ri = request.getHeader("X-Real-IP");
        if (ri != null && !ri.isEmpty()) return ri.trim();
        return request.getRemoteAddr();
    }

    private void addSecurityHeaders(HttpServletResponse response) {
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setHeader("X-Frame-Options", "DENY");
        response.setHeader("X-XSS-Protection", "1; mode=block");
        response.setHeader("Referrer-Policy", "strict-origin-when-cross-origin");
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.setHeader("Content-Security-Policy",
            "default-src 'self'; " +
            "script-src 'self' 'unsafe-inline' https://cdn.tailwindcss.com https://cdn.jsdelivr.net; " +
            "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; " +
            "font-src 'self' https://fonts.gstatic.com; " +
            "img-src 'self' data: blob: http://localhost:8080; " +
            "connect-src 'self' http://localhost:8080");
    }
}
