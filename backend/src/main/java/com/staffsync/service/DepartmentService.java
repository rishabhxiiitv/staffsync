package com.staffsync.service;

import com.staffsync.dto.DepartmentRequest;
import com.staffsync.dto.DepartmentResponse;
import com.staffsync.model.Department;
import com.staffsync.model.User;
import com.staffsync.repository.DepartmentRepository;
import com.staffsync.repository.UserRepository;
import com.staffsync.security.SecurityUtils;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final UserRepository       userRepository;
    private final SecurityUtils        securityUtils;
    private final AuditService         auditService;

    public List<DepartmentResponse> getAllDepartments() {
        return departmentRepository.findByIsActiveTrue()
                .stream().map(this::toResponse).toList();
    }

    public DepartmentResponse getDepartmentById(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional("oracleTransactionManager")
    public DepartmentResponse createDepartment(DepartmentRequest request) {
        if (departmentRepository.existsByCode(request.getCode().toUpperCase())) {
            throw new IllegalArgumentException("Department code already exists: " + request.getCode());
        }

        Department dept = Department.builder()
                .name(request.getName())
                .code(request.getCode().toUpperCase())
                .description(request.getDescription())
                .managerId(request.getManagerId())
                .build();

        Department saved = departmentRepository.save(dept);
        User actor = securityUtils.getCurrentUser();
        auditService.log(actor.getId(), actor.getEmail(), "CREATE", "DEPARTMENT", saved.getId(),
                "Created department: " + saved.getName());

        return toResponse(saved);
    }

    @Transactional("oracleTransactionManager")
    public DepartmentResponse updateDepartment(Long id, DepartmentRequest request) {
        Department dept = findActive(id);

        if (!dept.getCode().equals(request.getCode().toUpperCase())
                && departmentRepository.existsByCode(request.getCode().toUpperCase())) {
            throw new IllegalArgumentException("Department code already exists: " + request.getCode());
        }

        dept.setName(request.getName());
        dept.setCode(request.getCode().toUpperCase());
        dept.setDescription(request.getDescription());
        dept.setManagerId(request.getManagerId());

        Department saved = departmentRepository.save(dept);
        User actor = securityUtils.getCurrentUser();
        auditService.log(actor.getId(), actor.getEmail(), "UPDATE", "DEPARTMENT", saved.getId(),
                "Updated department: " + saved.getName());

        return toResponse(saved);
    }

    @Transactional("oracleTransactionManager")
    public void deactivateDepartment(Long id) {
        Department dept = findActive(id);
        dept.setIsActive(false);
        departmentRepository.save(dept);

        User actor = securityUtils.getCurrentUser();
        auditService.log(actor.getId(), actor.getEmail(), "DELETE", "DEPARTMENT", id,
                "Deactivated department: " + dept.getName());
    }

    private Department findActive(Long id) {
        return departmentRepository.findById(id)
                .filter(d -> Boolean.TRUE.equals(d.getIsActive()))
                .orElseThrow(() -> new NotFoundException("Department not found: " + id));
    }

    public DepartmentResponse toResponse(Department d) {
        String managerName = null;
        if (d.getManagerId() != null) {
            managerName = userRepository.findById(d.getManagerId())
                    .map(User::getFullName).orElse(null);
        }
        int count = (int) userRepository.findByDepartmentIdAndIsActiveTrue(d.getId(),
                org.springframework.data.domain.Pageable.unpaged()).getTotalElements();

        return DepartmentResponse.builder()
                .id(d.getId())
                .name(d.getName())
                .code(d.getCode())
                .description(d.getDescription())
                .managerId(d.getManagerId())
                .managerName(managerName)
                .isActive(d.getIsActive())
                .employeeCount(count)
                .build();
    }
}
