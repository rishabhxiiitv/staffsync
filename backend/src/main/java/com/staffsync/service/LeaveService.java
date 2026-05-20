package com.staffsync.service;

import com.staffsync.dto.*;
import com.staffsync.model.*;
import com.staffsync.repository.LeaveBalanceRepository;
import com.staffsync.repository.LeaveRequestRepository;
import com.staffsync.security.SecurityUtils;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final SecurityUtils          securityUtils;
    private final EmailService           emailService;
    private final AuditService           auditService;

    @Transactional("oracleTransactionManager")
    public LeaveRequestResponse applyLeave(LeaveRequestDTO dto) {
        User employee = securityUtils.getCurrentUser();

        if (dto.getEndDate().isBefore(dto.getStartDate())) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }

        LeaveType leaveType;
        try {
            leaveType = LeaveType.valueOf(dto.getLeaveType().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid leave type: " + dto.getLeaveType());
        }

        // Check for overlapping approved/pending requests
        List<LeaveRequest> overlaps = leaveRequestRepository.findOverlapping(
                employee.getId(), dto.getStartDate(), dto.getEndDate());
        if (!overlaps.isEmpty()) {
            throw new IllegalArgumentException("You already have a leave request overlapping these dates");
        }

        int totalDays = countWorkingDays(dto.getStartDate(), dto.getEndDate());
        if (totalDays == 0) {
            throw new IllegalArgumentException("Selected dates contain no working days");
        }

        // Check leave balance (skip for UNPAID)
        if (leaveType != LeaveType.UNPAID) {
            int year = dto.getStartDate().getYear();
            LeaveBalance balance = leaveBalanceRepository
                    .findByEmployeeIdAndLeaveTypeAndYear(employee.getId(), leaveType, year)
                    .orElseThrow(() -> new IllegalArgumentException(
                            "No " + leaveType + " leave balance found for year " + year));

            if (balance.getRemainingDays() < totalDays) {
                throw new IllegalArgumentException(
                        "Insufficient " + leaveType + " balance. Available: "
                        + balance.getRemainingDays() + ", Requested: " + totalDays);
            }
        }

        LeaveRequest request = LeaveRequest.builder()
                .employee(employee)
                .leaveType(leaveType)
                .startDate(dto.getStartDate())
                .endDate(dto.getEndDate())
                .totalDays(totalDays)
                .reason(dto.getReason())
                .build();

        LeaveRequest saved = leaveRequestRepository.save(request);
        auditService.log(employee.getId(), employee.getEmail(), "CREATE", "LEAVE_REQUEST",
                saved.getId(), "Applied for " + leaveType + " leave (" + totalDays + " days)");

        return toResponse(saved);
    }

    @Transactional("oracleTransactionManager")
    public LeaveRequestResponse processLeave(Long id, ApproveLeaveRequest dto) {
        User approver = securityUtils.getCurrentUser();
        LeaveRequest request = findById(id);

        if (request.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalArgumentException("Only PENDING requests can be approved or rejected");
        }

        // Manager can only process their department's requests
        if (approver.getRole() == Role.MANAGER) {
            Long reqDeptId  = request.getEmployee().getDepartment() != null
                    ? request.getEmployee().getDepartment().getId() : null;
            Long mgrDeptId  = approver.getDepartment() != null
                    ? approver.getDepartment().getId() : null;
            if (!reqDeptId.equals(mgrDeptId)) {
                throw new ForbiddenException("You can only process leave for your department");
            }
        }

        LeaveStatus newStatus;
        try {
            newStatus = LeaveStatus.valueOf(dto.getAction().toUpperCase());
            if (newStatus != LeaveStatus.APPROVED && newStatus != LeaveStatus.REJECTED) {
                throw new IllegalArgumentException("Action must be APPROVED or REJECTED");
            }
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid action: " + dto.getAction());
        }

        request.setStatus(newStatus);
        request.setApprovedBy(approver);
        request.setApproverRemarks(dto.getRemarks());
        request.setUpdatedAt(LocalDateTime.now());

        // Deduct balance on approval
        if (newStatus == LeaveStatus.APPROVED && request.getLeaveType() != LeaveType.UNPAID) {
            leaveBalanceRepository
                    .findByEmployeeIdAndLeaveTypeAndYear(
                            request.getEmployee().getId(),
                            request.getLeaveType(),
                            request.getStartDate().getYear())
                    .ifPresent(balance -> {
                        balance.setUsedDays(balance.getUsedDays() + request.getTotalDays());
                        leaveBalanceRepository.save(balance);
                    });
        }

        LeaveRequest saved = leaveRequestRepository.save(request);

        // Email notification to employee (async)
        emailService.sendLeaveStatusEmail(
                saved.getEmployee().getEmail(),
                saved.getEmployee().getFirstName(),
                saved.getLeaveType().name(),
                newStatus.name(),
                dto.getRemarks()
        );

        auditService.log(approver.getId(), approver.getEmail(),
                newStatus.name(), "LEAVE_REQUEST", saved.getId(),
                newStatus + " leave for " + saved.getEmployee().getFullName());

        return toResponse(saved);
    }

    @Transactional("oracleTransactionManager")
    public LeaveRequestResponse cancelLeave(Long id) {
        User employee = securityUtils.getCurrentUser();
        LeaveRequest request = findById(id);

        if (!request.getEmployee().getId().equals(employee.getId())) {
            throw new ForbiddenException("You can only cancel your own leave requests");
        }
        if (request.getStatus() != LeaveStatus.PENDING) {
            throw new IllegalArgumentException("Only PENDING requests can be cancelled");
        }

        request.setStatus(LeaveStatus.CANCELLED);
        request.setUpdatedAt(LocalDateTime.now());

        return toResponse(leaveRequestRepository.save(request));
    }

    public PageResponse<LeaveRequestResponse> getMyLeaves(int page, int size) {
        User user = securityUtils.getCurrentUser();
        Page<LeaveRequest> result = leaveRequestRepository
                .findByEmployeeIdOrderByAppliedAtDesc(user.getId(), PageRequest.of(page, size));
        return toPageResponse(result);
    }

    public PageResponse<LeaveRequestResponse> getDepartmentLeaves(int page, int size) {
        User manager = securityUtils.getCurrentUser();
        if (manager.getDepartment() == null) {
            throw new IllegalArgumentException("You are not assigned to any department");
        }
        Page<LeaveRequest> result = leaveRequestRepository
                .findByDepartmentId(manager.getDepartment().getId(), PageRequest.of(page, size));
        return toPageResponse(result);
    }

    public PageResponse<LeaveRequestResponse> getAllLeaves(String status, int page, int size) {
        Page<LeaveRequest> result;
        if (status != null && !status.isBlank()) {
            result = leaveRequestRepository.findByStatusOrderByAppliedAtDesc(
                    LeaveStatus.valueOf(status.toUpperCase()), PageRequest.of(page, size));
        } else {
            result = leaveRequestRepository.findAllByOrderByAppliedAtDesc(PageRequest.of(page, size));
        }
        return toPageResponse(result);
    }

    public List<LeaveBalanceResponse> getMyLeaveBalance() {
        User user = securityUtils.getCurrentUser();
        int year = LocalDate.now().getYear();
        return leaveBalanceRepository.findByEmployeeIdAndYear(user.getId(), year)
                .stream().map(this::toBalanceResponse).toList();
    }

    public List<LeaveBalanceResponse> getEmployeeLeaveBalance(Long employeeId) {
        int year = LocalDate.now().getYear();
        return leaveBalanceRepository.findByEmployeeIdAndYear(employeeId, year)
                .stream().map(this::toBalanceResponse).toList();
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    /** Counts Mon–Fri only (simple working days — no holiday calendar) */
    private int countWorkingDays(LocalDate start, LocalDate end) {
        int days = 0;
        LocalDate current = start;
        while (!current.isAfter(end)) {
            DayOfWeek dow = current.getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) days++;
            current = current.plusDays(1);
        }
        return days;
    }

    private LeaveRequest findById(Long id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Leave request not found: " + id));
    }

    private PageResponse<LeaveRequestResponse> toPageResponse(Page<LeaveRequest> page) {
        return PageResponse.<LeaveRequestResponse>builder()
                .content(page.getContent().stream().map(this::toResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    public LeaveRequestResponse toResponse(LeaveRequest r) {
        return LeaveRequestResponse.builder()
                .id(r.getId())
                .employeeId(r.getEmployee().getId())
                .employeeName(r.getEmployee().getFullName())
                .employeeCode(r.getEmployee().getEmployeeId())
                .departmentName(r.getEmployee().getDepartment() != null
                        ? r.getEmployee().getDepartment().getName() : null)
                .leaveType(r.getLeaveType().name())
                .startDate(r.getStartDate())
                .endDate(r.getEndDate())
                .totalDays(r.getTotalDays())
                .reason(r.getReason())
                .status(r.getStatus().name())
                .approvedByName(r.getApprovedBy() != null ? r.getApprovedBy().getFullName() : null)
                .approverRemarks(r.getApproverRemarks())
                .appliedAt(r.getAppliedAt())
                .updatedAt(r.getUpdatedAt())
                .build();
    }

    private LeaveBalanceResponse toBalanceResponse(LeaveBalance b) {
        return LeaveBalanceResponse.builder()
                .leaveType(b.getLeaveType().name())
                .year(b.getYear())
                .totalDays(b.getTotalDays())
                .usedDays(b.getUsedDays())
                .remainingDays(b.getRemainingDays())
                .build();
    }
}
