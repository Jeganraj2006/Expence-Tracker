package com.smartexpense.service;

import com.smartexpense.dto.AuthDtos.AuthResponse;
import com.smartexpense.dto.AuthDtos.LoginRequest;
import com.smartexpense.dto.AuthDtos.RegisterRequest;
import com.smartexpense.dto.AuthDtos.UserResponse;
import com.smartexpense.entity.User;
import com.smartexpense.exception.ConflictException;
import com.smartexpense.repository.UserRepository;
import com.smartexpense.security.JwtService;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final CategoryService categoryService;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwtService,
                       CategoryService categoryService) {
        this.users = users;
        this.encoder = encoder;
        this.jwtService = jwtService;
        this.categoryService = categoryService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ConflictException("This email is already registered");
        }
        User user = new User();
        user.setName(req.name().trim());
        user.setEmail(email);
        user.setPasswordHash(encoder.encode(req.password()));
        users.save(user);
        categoryService.createDefaults(user);
        return new AuthResponse(jwtService.generateToken(email), UserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = users.findByEmail(email).orElseThrow(() -> new BadCredentialsException("Bad credentials"));
        if (!encoder.matches(req.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Bad credentials");
        }
        return new AuthResponse(jwtService.generateToken(email), UserResponse.from(user));
    }
}
