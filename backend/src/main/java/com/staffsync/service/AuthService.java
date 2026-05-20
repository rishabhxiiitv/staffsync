package com.staffsync.service;

import com.staffsync.dto.AuthResponse;
import com.staffsync.dto.LoginRequest;
import com.staffsync.dto.RegisterRequest;
import com.staffsync.model.Role;
import com.staffsync.model.User;
import com.staffsync.repository.DepartmentRepository;
import com.staffsync.repository.UserRepository;
import com.staffsync.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository        userRepository;
    private final DepartmentRepository  departmentRepository;
    private final PasswordEncoder       passwordEncoder;
    private final JwtUtil               jwtUtil;
    private final AuthenticationManager authenticationManager;
    private final UserDetailsService    userDetailsService;
    private final AuditService          auditService;

    @Transactional("oracleTransactionManager")
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already in use: " + request.getEmail());
        }

        User.UserBuilder builder = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.EMPLOYEE)
                .joinDate(LocalDate.now());

        if (request.getEmployeeId() != null && !request.getEmployeeId().isBlank()) {
            if (userRepository.existsByEmployeeId(request.getEmployeeId())) {
                throw new IllegalArgumentException("Employee ID already in use");
            }
            builder.employeeId(request.getEmployeeId());
        }

        if (request.getDesignation()  != null) builder.designation(request.getDesignation());
        if (request.getPhone()        != null) builder.phone(request.getPhone());

        if (request.getDepartmentId() != null) {
            departmentRepository.findById(request.getDepartmentId())
                    .ifPresent(builder::department);
        }

        User user = userRepository.save(builder.build());

        // Embed role in JWT claims for quick access on frontend
        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails, Map.of("role", user.getRole().name()));

        auditService.log(user.getId(), user.getEmail(), "CREATE", "USER", user.getId(), "New user registered");

        return buildResponse(token, user);
    }

    public AuthResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword())
        );

        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        UserDetails userDetails = userDetailsService.loadUserByUsername(user.getEmail());
        String token = jwtUtil.generateToken(userDetails, Map.of("role", user.getRole().name()));

        auditService.logLogin(user.getId(), user.getEmail());

        return buildResponse(token, user);
    }

    private AuthResponse buildResponse(String token, User user) {
        return AuthResponse.builder()
                .token(token)
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .role(user.getRole().name())
                .employeeId(user.getEmployeeId())
                .designation(user.getDesignation())
                .departmentName(user.getDepartment() != null ? user.getDepartment().getName() : null)
                .build();
    }
}
