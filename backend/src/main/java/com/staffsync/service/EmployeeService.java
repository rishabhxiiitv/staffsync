package com.staffsync.service;

import com.staffsync.dto.*;
import com.staffsync.model.Department;
import com.staffsync.model.LeaveBalance;
import com.staffsync.model.LeaveType;
import com.staffsync.model.Role;
import com.staffsync.model.User;
import com.staffsync.repository.DepartmentRepository;
import com.staffsync.repository.LeaveBalanceRepository;
import com.staffsync.repository.UserRepository;
import com.staffsync.security.SecurityUtils;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final UserRepository       userRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final PasswordEncoder      passwordEncoder;
    private final EmailService         emailService;
    private final AuditService         auditService;
    private final SecurityUtils        securityUtils;

    public PageResponse<UserResponse> getAllEmployees(String search, Long departmentId,
                                                       String role, int page, int size) {
        Role roleEnum = (role != null && !role.isBlank()) ? Role.valueOf(role.toUpperCase()) : null;
        String searchParam = (search != null && !search.isBlank()) ? search : null;

        Page<User> result = userRepository.search(
                searchParam, departmentId, roleEnum,
                PageRequest.of(page, size, Sort.by("lastName").ascending())
        );
        return toPageResponse(result);
    }

    public UserResponse getEmployee(Long id) {
        return toResponse(findActive(id));
    }

    public UserResponse getMyProfile() {
        return toResponse(securityUtils.getCurrentUser());
    }

    @Transactional("oracleTransactionManager")
    public UserResponse createEmployee(CreateEmployeeRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already in use: " + request.getEmail());
        }

        Department dept = departmentRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new IllegalArgumentException("Department not found"));

        // Generate unique employee ID
        String employeeId = generateEmployeeId();

        // Generate temporary password
        String tempPassword = "Temp@" + UUID.randomUUID().toString().substring(0, 8);

        Role role = Role.EMPLOYEE;
        if (request.getRole() != null && !request.getRole().isBlank()) {
            role = Role.valueOf(request.getRole().toUpperCase());
        }

        User user = User.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(tempPassword))
                .role(role)
                .employeeId(employeeId)
                .phone(request.getPhone())
                .designation(request.getDesignation())
                .joinDate(request.getJoinDate() != null ? request.getJoinDate() : LocalDate.now())
                .department(dept)
                .build();

        User saved = userRepository.save(user);

        // Initialise leave balances for current year
        initLeaveBalances(saved);

        // Send welcome email with temp password (async — never blocks)
        emailService.sendWelcomeEmail(saved.getEmail(), saved.getFirstName(), employeeId, tempPassword);

        User actor = securityUtils.getCurrentUser();
        auditService.log(actor.getId(), actor.getEmail(), "CREATE", "USER", saved.getId(),
                "Created employee: " + saved.getFullName());

        return toResponse(saved);
    }

    @Transactional("oracleTransactionManager")
    public UserResponse updateEmployee(Long id, UpdateEmployeeRequest request) {
        User current = securityUtils.getCurrentUser();
        User target  = findActive(id);

        // Employees can only update their own profile
        boolean isSelf  = current.getId().equals(id);
        boolean isAdmin = current.getRole() == Role.ADMIN;
        if (!isSelf && !isAdmin) throw new ForbiddenException("Access denied");

        if (request.getFirstName()   != null) target.setFirstName(request.getFirstName());
        if (request.getLastName()    != null) target.setLastName(request.getLastName());
        if (request.getPhone()       != null) target.setPhone(request.getPhone());
        if (request.getDesignation() != null) target.setDesignation(request.getDesignation());
        if (request.getJoinDate()    != null) target.setJoinDate(request.getJoinDate());

        // Only admins can change department and role
        if (isAdmin) {
            if (request.getDepartmentId() != null) {
                Department dept = departmentRepository.findById(request.getDepartmentId())
                        .orElseThrow(() -> new IllegalArgumentException("Department not found"));
                target.setDepartment(dept);
            }
            if (request.getRole() != null && !request.getRole().isBlank()) {
                target.setRole(Role.valueOf(request.getRole().toUpperCase()));
            }
        }

        target.setUpdatedAt(LocalDateTime.now());
        User saved = userRepository.save(target);

        auditService.log(current.getId(), current.getEmail(), "UPDATE", "USER", saved.getId(),
                "Updated employee: " + saved.getFullName());

        return toResponse(saved);
    }

    @Transactional("oracleTransactionManager")
    public void deactivateEmployee(Long id) {
        User user = findActive(id);
        user.setIsActive(false);
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        User actor = securityUtils.getCurrentUser();
        auditService.log(actor.getId(), actor.getEmail(), "DELETE", "USER", id,
                "Deactivated employee: " + user.getFullName());
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private String generateEmployeeId() {
        long count = userRepository.count() + 1;
        String candidate;
        do {
            candidate = String.format("EMP-%04d", count++);
        } while (userRepository.existsByEmployeeId(candidate));
        return candidate;
    }

    private void initLeaveBalances(User user) {
        int year = LocalDate.now().getYear();
        int[][] defaults = {
            // {LeaveType.ordinal(), totalDays}
            {LeaveType.ANNUAL.ordinal(),   15},
            {LeaveType.SICK.ordinal(),      7},
            {LeaveType.CASUAL.ordinal(),    5},
            {LeaveType.UNPAID.ordinal(),    0},
        };
        for (int[] pair : defaults) {
            LeaveType lt = LeaveType.values()[pair[0]];
            leaveBalanceRepository.save(LeaveBalance.builder()
                    .employee(user)
                    .leaveType(lt)
                    .year(year)
                    .totalDays(pair[1])
                    .usedDays(0)
                    .build());
        }
    }

    private User findActive(Long id) {
        return userRepository.findById(id)
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .orElseThrow(() -> new NotFoundException("Employee not found: " + id));
    }

    private PageResponse<UserResponse> toPageResponse(Page<User> page) {
        return PageResponse.<UserResponse>builder()
                .content(page.getContent().stream().map(this::toResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    public UserResponse toResponse(User u) {
        return UserResponse.builder()
                .id(u.getId())
                .firstName(u.getFirstName())
                .lastName(u.getLastName())
                .fullName(u.getFullName())
                .email(u.getEmail())
                .role(u.getRole().name())
                .employeeId(u.getEmployeeId())
                .phone(u.getPhone())
                .designation(u.getDesignation())
                .joinDate(u.getJoinDate())
                .departmentId(u.getDepartment()   != null ? u.getDepartment().getId()   : null)
                .departmentName(u.getDepartment() != null ? u.getDepartment().getName() : null)
                .isActive(u.getIsActive())
                .createdAt(u.getCreatedAt())
                .build();
    }
}
