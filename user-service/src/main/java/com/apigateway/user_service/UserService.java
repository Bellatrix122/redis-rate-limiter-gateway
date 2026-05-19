package com.apigateway.user_service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service                  // tells Spring this is a service layer class
@RequiredArgsConstructor  // Lombok: generates constructor for final fields
public class UserService {

    private final UserRepository userRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    // ─────────────────────────────────────────
    // REGISTER — create a new user
    // ─────────────────────────────────────────
    public Map<String, String> register(RegisterRequest request) {

        // Step 1: check if username already exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new RuntimeException("Username already taken");
        }

        // Step 2: check if email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        // Step 3: create new user object
        User user = new User();
        user.setUsername(request.getUsername());
        user.setEmail(request.getEmail());

        // Step 4: hash the password before saving
        // NEVER store plain text passwords
        // BCrypt turns "pass123" into "$2a$10$xyzxyz..."
        user.setPassword(passwordEncoder.encode(request.getPassword()));

        // Step 5: save to database
        userRepository.save(user);

        // Step 6: return success message
        Map<String, String> response = new HashMap<>();
        response.put("message", "User registered successfully");
        return response;
    }

    // ─────────────────────────────────────────
    // LOGIN — verify credentials and return JWT
    // ─────────────────────────────────────────
    public Map<String, String> login(LoginRequest request) {

        // Step 1: find user by username
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Step 2: verify password
        // BCrypt compares "pass123" with stored hash
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new RuntimeException("Invalid password");
        }

        // Step 3: generate JWT token
        String token = jwtUtil.generateToken(user.getUsername());

        // Step 4: return token
        Map<String, String> response = new HashMap<>();
        response.put("token", token);
        response.put("username", user.getUsername());
        return response;
    }

    // ─────────────────────────────────────────
    // GET USER — fetch user profile by ID
    // ─────────────────────────────────────────
    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }
}