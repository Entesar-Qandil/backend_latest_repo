package com.entesar.catalog.auth;

import com.entesar.catalog.auth.dto.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
public class AuthController {
    private final AuthService svc;

    public AuthController(AuthService svc) {
        this.svc = svc;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse signup(@RequestBody SignupRequest r) {
        return svc.signup(r);
    }

    @PostMapping("/login")
    public AuthResponse login(@RequestBody LoginRequest r) {
        return svc.login(r);
    }

    @GetMapping("/me")
    public MeResponse me(Authentication auth) {
        return svc.me((String) auth.getPrincipal());
    }

    @GetMapping("/verify")
    public String verify(@RequestParam String token) {
        svc.verifyEmail(token);
        return "verified";
    }

    @PostMapping("/resend-verification")
    public String resend(@RequestParam String email) {
        svc.resendVerification(email);
        return "sent";
    }
}
