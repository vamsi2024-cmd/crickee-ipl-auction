package com.crickee.service;

import com.crickee.dto.AuthDtos.*;
import com.crickee.exception.AuctionException;
import com.crickee.exception.ResourceNotFoundException;
import com.crickee.model.User;
import com.crickee.model.enums.Role;
import com.crickee.repository.UserRepository;
import com.crickee.security.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuthenticationManager authenticationManager) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.authenticationManager = authenticationManager;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedUsername = request.username().trim().toLowerCase();
        String normalizedEmail = request.email().trim().toLowerCase();

        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new AuctionException("Username is already taken: " + normalizedUsername);
        }
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new AuctionException("Email is already registered: " + normalizedEmail);
        }

        Role role = request.role() != null ? request.role() : Role.USER;
        User user = new User(
                normalizedUsername,
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.displayName().trim(),
                role
        );
        user = userRepository.save(user);

        String token = jwtService.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return new AuthResponse(token, toSummary(user));
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedUsername = request.username().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedUsername, request.password())
        );

        User user = userRepository.findByUsername(normalizedUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String token = jwtService.generateToken(user.getUsername(), user.getRole().name(), user.getId());
        return new AuthResponse(token, toSummary(user));
    }

    public UserSummary getCurrentUser(String username) {
        User user = getUserEntity(username);
        return toSummary(user);
    }

    public User getUserEntity(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + username));
    }

    private UserSummary toSummary(User user) {
        return new UserSummary(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getDisplayName(),
                user.getRole()
        );
    }
}
