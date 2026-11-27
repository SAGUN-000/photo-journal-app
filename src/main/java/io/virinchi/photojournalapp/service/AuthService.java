package io.virinchi.photojournalapp.service;

import io.virinchi.photojournalapp.dto.LoginRequest;
import io.virinchi.photojournalapp.dto.LoginResponse;
import io.virinchi.photojournalapp.dto.SignupRequest;
import io.virinchi.photojournalapp.entity.User;
import io.virinchi.photojournalapp.enums.Role;
import io.virinchi.photojournalapp.repository.AuthRepo;
import io.virinchi.photojournalapp.utils.AuthUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthRepo authRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final AuthUtil authUtil;

    @Transactional
    public String signup(SignupRequest request) {
        if (request == null || blank(request.getUsername()) || blank(request.getEmail()) || blank(request.getPassword()))
            throw new IllegalArgumentException("Username, email, and password are required");
        if (request.getUsername().trim().length() > 50 || request.getEmail().trim().length() > 150)
            throw new IllegalArgumentException("Username or email exceeds the allowed length");
        if (request.getPassword().length() < 8)
            throw new IllegalArgumentException("Password must contain at least 8 characters");
        if (authRepo.existsByEmailIgnoreCase(request.getEmail().trim()))
            throw new IllegalArgumentException("Email is already registered");
        if (authRepo.existsByUsernameIgnoreCase(request.getUsername().trim()))
            throw new IllegalArgumentException("Username is already taken");
        User user = new User(request.getUsername().trim(), request.getEmail().trim().toLowerCase(),
                passwordEncoder.encode(request.getPassword()), Role.USER);
        authRepo.save(user);
        return "Account created successfully";
    }

    public LoginResponse login(LoginRequest request) {
        if (request == null || blank(request.getEmail()) || blank(request.getPassword()))
            throw new IllegalArgumentException("Email and password are required");
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail().trim(), request.getPassword()));
        User user = (User) authentication.getPrincipal();
        return new LoginResponse(authUtil.generateAccessToken(user), user.getId());
    }

    private boolean blank(String value) { return value == null || value.isBlank(); }
}
