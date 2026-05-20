package com.staffsync.service;

import com.staffsync.dto.AttendanceCheckInRequest;
import com.staffsync.dto.AttendanceResponse;
import com.staffsync.dto.PageResponse;
import com.staffsync.model.Attendance;
import com.staffsync.model.AttendanceStatus;
import com.staffsync.model.Role;
import com.staffsync.model.User;
import com.staffsync.repository.AttendanceRepository;
import com.staffsync.security.SecurityUtils;
import jakarta.ws.rs.ForbiddenException;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final SecurityUtils        securityUtils;
    private final AuditService         auditService;

    @Transactional("oracleTransactionManager")
    public AttendanceResponse checkIn(AttendanceCheckInRequest request) {
        User employee = securityUtils.getCurrentUser();
        LocalDate today = LocalDate.now();

        if (attendanceRepository.findByEmployeeIdAndDate(employee.getId(), today).isPresent()) {
            throw new IllegalArgumentException("You have already checked in today");
        }

        AttendanceStatus status = AttendanceStatus.PRESENT;
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            try {
                status = AttendanceStatus.valueOf(request.getStatus().toUpperCase());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Invalid status: " + request.getStatus());
            }
        }

        Attendance attendance = Attendance.builder()
                .employee(employee)
                .date(today)
                .checkInTime(LocalDateTime.now())
                .status(status)
                .notes(request.getNotes())
                .build();

        Attendance saved = attendanceRepository.save(attendance);
        auditService.log(employee.getId(), employee.getEmail(), "CREATE", "ATTENDANCE",
                saved.getId(), "Checked in at " + saved.getCheckInTime());

        return toResponse(saved);
    }

    @Transactional("oracleTransactionManager")
    public AttendanceResponse checkOut() {
        User employee = securityUtils.getCurrentUser();
        LocalDate today = LocalDate.now();

        Attendance attendance = attendanceRepository.findByEmployeeIdAndDate(employee.getId(), today)
                .orElseThrow(() -> new IllegalArgumentException("No check-in found for today"));

        if (attendance.getCheckOutTime() != null) {
            throw new IllegalArgumentException("You have already checked out today");
        }

        LocalDateTime checkOut = LocalDateTime.now();
        attendance.setCheckOutTime(checkOut);

        // Calculate work hours
        double hours = Duration.between(attendance.getCheckInTime(), checkOut).toMinutes() / 60.0;
        attendance.setWorkHours(Math.round(hours * 100.0) / 100.0);

        // Auto mark half-day if < 4 hours
        if (hours < 4.0 && attendance.getStatus() == AttendanceStatus.PRESENT) {
            attendance.setStatus(AttendanceStatus.HALF_DAY);
        }

        auditService.log(employee.getId(), employee.getEmail(), "UPDATE", "ATTENDANCE",
                attendance.getId(), "Checked out at " + checkOut + " (hours: " + attendance.getWorkHours() + ")");

        return toResponse(attendanceRepository.save(attendance));
    }

    public AttendanceResponse getTodayAttendance() {
        User employee = securityUtils.getCurrentUser();
        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndDate(employee.getId(), LocalDate.now())
                .orElseThrow(() -> new NotFoundException("No attendance record for today"));
        return toResponse(attendance);
    }

    public List<AttendanceResponse> getMyAttendance(int year, int month) {
        User user = securityUtils.getCurrentUser();
        LocalDate from = LocalDate.of(year, month, 1);
        LocalDate to   = from.withDayOfMonth(from.lengthOfMonth());
        return attendanceRepository
                .findByEmployeeIdAndDateBetweenOrderByDateDesc(user.getId(), from, to)
                .stream().map(this::toResponse).toList();
    }

    public List<AttendanceResponse> getTeamAttendance(LocalDate date) {
        User manager = securityUtils.getCurrentUser();
        if (manager.getDepartment() == null) {
            throw new IllegalArgumentException("You are not assigned to any department");
        }
        return attendanceRepository
                .findByDepartmentAndDate(manager.getDepartment().getId(), date)
                .stream().map(this::toResponse).toList();
    }

    public PageResponse<AttendanceResponse> getEmployeeAttendance(Long employeeId, int page, int size) {
        User current = securityUtils.getCurrentUser();
        // Employees can only view their own records
        if (current.getRole() == Role.EMPLOYEE && !current.getId().equals(employeeId)) {
            throw new ForbiddenException("Access denied");
        }
        Page<Attendance> result = attendanceRepository
                .findByEmployeeIdOrderByDateDesc(employeeId, PageRequest.of(page, size));
        return toPageResponse(result);
    }

    // Admin: manual attendance marking
    @Transactional("oracleTransactionManager")
    public AttendanceResponse markAttendance(Long employeeId, LocalDate date,
                                              String status, String notes) {
        AttendanceStatus attStatus;
        try {
            attStatus = AttendanceStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid status: " + status);
        }

        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndDate(employeeId, date)
                .orElseGet(() -> {
                    // Need User reference — find it via a small repo lookup
                    // (injecting UserRepository would create a circular path, so we build a proxy)
                    User emp = new User();
                    emp.setId(employeeId);
                    return Attendance.builder().employee(emp).date(date).build();
                });

        attendance.setStatus(attStatus);
        attendance.setNotes(notes);

        User actor = securityUtils.getCurrentUser();
        auditService.log(actor.getId(), actor.getEmail(), "UPDATE", "ATTENDANCE",
                attendance.getId(), "Admin marked attendance for employee " + employeeId);

        return toResponse(attendanceRepository.save(attendance));
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private PageResponse<AttendanceResponse> toPageResponse(Page<Attendance> page) {
        return PageResponse.<AttendanceResponse>builder()
                .content(page.getContent().stream().map(this::toResponse).toList())
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();
    }

    public AttendanceResponse toResponse(Attendance a) {
        return AttendanceResponse.builder()
                .id(a.getId())
                .employeeId(a.getEmployee().getId())
                .employeeName(a.getEmployee().getFullName())
                .employeeCode(a.getEmployee().getEmployeeId())
                .date(a.getDate())
                .checkInTime(a.getCheckInTime())
                .checkOutTime(a.getCheckOutTime())
                .workHours(a.getWorkHours())
                .status(a.getStatus().name())
                .notes(a.getNotes())
                .build();
    }
}
