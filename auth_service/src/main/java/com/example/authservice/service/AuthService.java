package com.example.authservice.service;

import com.example.authservice.dto.RegisterRequest;
import com.example.authservice.entity.Role;
import com.example.authservice.entity.User;
import com.example.authservice.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import com.example.authservice.dto.AuthResponse;
import com.example.authservice.dto.LoginRequest;
import com.example.authservice.security.JwtService;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;
    @Autowired
    private BCryptPasswordEncoder passwordEncoder;
    @Autowired
    JwtService jwtService;

    public String register(RegisterRequest request) {

        // 1) check email already exists
        if (userRepository.existsByEmail(request.getEmail())) {
            return "Email already registered";
        }

        // 2) hash password
        String hashedPassword = passwordEncoder.encode(request.getPassword());

        // 3) create user
        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPassword(hashedPassword);
        Role roleToSave = request.getRole() == null ? Role.USER : request.getRole();// If role is null then it is user else it is set as the input
        user.setRole(roleToSave);

        // 4) save to DB
        userRepository.save(user);

        return "User registered successfully";
    }

    public AuthResponse login(LoginRequest request) {

        User user = userRepository.findByEmail(request.getEmail())
                .orElse(null);

        if (user == null) {
            return new AuthResponse(null, "Invalid credentials");
        }

        boolean passwordMatches = passwordEncoder.matches(
                request.getPassword(),
                user.getPassword()
        );

        if (!passwordMatches) {
            return new AuthResponse(null, "Invalid credentials");
        }

        String token = jwtService.generateToken(user);
        return new AuthResponse(token, "Login successful");
    }
}