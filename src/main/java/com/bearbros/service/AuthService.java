package com.bearbros.service;

import com.bearbros.dto.AuthResponse;
import com.bearbros.dto.LoginRequest;
import com.bearbros.dto.RegisterRequest;
import com.bearbros.dto.TokenValidationResponse;
import com.bearbros.model.User;
import com.bearbros.repository.UserRepository;
import com.bearbros.config.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {
    
    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @Autowired
    private JwtUtil jwtUtil;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByPhoneNumber(request.getPhoneNumber())) {
            throw new RuntimeException("Phone number already registered");
        }

        User user = new User();
        user.setName(request.getName());
        user.setPhoneNumber(request.getPhoneNumber());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole("USER");

        User savedUser = userRepository.save(user);
        String token = jwtUtil.generateToken(savedUser.getPhoneNumber(), savedUser.getRole());

        return new AuthResponse(token, savedUser.getRole(), savedUser.getName(), 
                              savedUser.getPhoneNumber(), "Registration successful");
    }

    public AuthResponse login(LoginRequest request) {
        User user = userRepository.findByPhoneNumber(request.getPhoneNumber())
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid credentials");
        }

        String token = jwtUtil.generateToken(user.getPhoneNumber(), user.getRole());

        return new AuthResponse(token, user.getRole(), user.getName(), 
                              user.getPhoneNumber(), "Login successful");
    }

    public TokenValidationResponse validateToken(String token) {
        try {
            if (jwtUtil.validateToken(token)) {
                String phoneNumber = jwtUtil.extractUsername(token);
                String role = jwtUtil.extractRole(token);
                
                Optional<User> user = userRepository.findByPhoneNumber(phoneNumber);
                if (user.isPresent()) {
                    return new TokenValidationResponse(true, phoneNumber, role, "Token is valid");
                } else {
                    return new TokenValidationResponse(false, null, null, "User not found");
                }
            } else {
                return new TokenValidationResponse(false, null, null, "Invalid token");
            }
        } catch (Exception e) {
            return new TokenValidationResponse(false, null, null, "Token validation failed");
        }
    }
} 