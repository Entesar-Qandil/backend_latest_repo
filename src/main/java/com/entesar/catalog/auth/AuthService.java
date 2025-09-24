package com.entesar.catalog.auth;

import com.entesar.catalog.auth.dto.*;
import com.entesar.catalog.mail.EmailService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.UUID;

import static org.springframework.http.HttpStatus.*;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtUtil jwt;
    private final EmailService emailService;
    private final String appBaseUrl;
    private final boolean requireEmailVerification;

    public AuthService(UserRepository users,
                       PasswordEncoder encoder,
                       AuthenticationManager authManager,
                       JwtUtil jwt,
                       EmailService emailService,
                       @Value("${app.base-url:http://localhost:8080}") String appBaseUrl,
                       @Value("${app.auth.require-email-verification:true}") boolean requireEmailVerification) {
        this.users = users;
        this.encoder = encoder;
        this.authManager = authManager;
        this.jwt = jwt;
        this.emailService = emailService;
        this.appBaseUrl = appBaseUrl;
        this.requireEmailVerification = requireEmailVerification;
    }

    public AuthResponse signup(SignupRequest r) {
        if (r.email() == null || r.email().isBlank() || r.password() == null || r.password().isBlank())
            throw new ResponseStatusException(BAD_REQUEST, "email/password required");
        String email = r.email().trim().toLowerCase();
        if (users.existsByEmail(email)) throw new ResponseStatusException(CONFLICT, "email in use");

        User u = User.builder()
                .email(email)
                .password(encoder.encode(r.password()))
                .role(Role.USER)
                .build();

        if (requireEmailVerification) {
            u.setEmailVerified(false);
            u.setVerificationToken(UUID.randomUUID().toString());
            u.setVerificationExpiry(Instant.now().plusSeconds(24 * 3600));
        } else {
            u.setEmailVerified(true);
        }

        users.save(u);

        if (requireEmailVerification) {
            String link = appBaseUrl + "/auth/verify?token=" + u.getVerificationToken();
            emailService.sendVerification(email, link);
            return new AuthResponse(null);
        } else {
            return new AuthResponse(jwt.generateToken(email));
        }
    }

    public AuthResponse login(LoginRequest r) {
        String email = r.email().trim().toLowerCase();
        var u = users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED, "bad credentials"));

        if (requireEmailVerification && !u.isEmailVerified())
            throw new ResponseStatusException(FORBIDDEN, "email not verified");

        try {
            authManager.authenticate(new UsernamePasswordAuthenticationToken(email, r.password()));
        } catch (Exception e) {
            throw new ResponseStatusException(UNAUTHORIZED, "bad credentials");
        }
        return new AuthResponse(jwt.generateToken(email));
    }

    public MeResponse me(String email) {
        var u = users.findByEmail(email).orElseThrow(() -> new ResponseStatusException(UNAUTHORIZED));
        return new MeResponse(u.getId(), u.getEmail(), u.getRole().name());
    }

    public void verifyEmail(String token) {
        var u = users.findByVerificationToken(token).orElseThrow(() -> new ResponseStatusException(BAD_REQUEST, "invalid token"));
        if (u.getVerificationExpiry() == null || Instant.now().isAfter(u.getVerificationExpiry()))
            throw new ResponseStatusException(BAD_REQUEST, "token expired");
        u.setEmailVerified(true);
        u.setVerificationToken(null);
        u.setVerificationExpiry(null);
        users.save(u);
    }

    public void resendVerification(String email) {
        var u = users.findByEmail(email.trim().toLowerCase()).orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "user not found"));
        if (u.isEmailVerified()) return;
        u.setVerificationToken(UUID.randomUUID().toString());
        u.setVerificationExpiry(Instant.now().plusSeconds(24 * 3600));
        users.save(u);
        String link = appBaseUrl + "/auth/verify?token=" + u.getVerificationToken();
        emailService.sendVerification(u.getEmail(), link);
    }
}
