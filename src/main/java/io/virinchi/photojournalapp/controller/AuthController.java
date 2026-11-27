package io.virinchi.photojournalapp.controller;

import io.virinchi.photojournalapp.dto.LoginRequest;
import io.virinchi.photojournalapp.dto.LoginResponse;
import io.virinchi.photojournalapp.dto.SignupRequest;
import io.virinchi.photojournalapp.service.AuthService;
import io.virinchi.photojournalapp.service.PhotoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    private final PhotoService photoService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/signup")
    public ResponseEntity<String> signup(@RequestBody SignupRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.signup(request));
    }

    @DeleteMapping("/me")
    public ResponseEntity<Void> deleteMyAccount(Authentication authentication) {
        photoService.deleteAccount(authentication.getName());
        return ResponseEntity.noContent().build();
    }
}
