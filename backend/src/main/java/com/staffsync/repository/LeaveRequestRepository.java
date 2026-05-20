package com.staffsync.repository;

import com.staffsync.model.LeaveRequest;
import com.staffsync.model.LeaveStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    Page<LeaveRequest> findByEmployeeIdOrderByAppliedAtDesc(Long employeeId, Pageable pageable);

    Page<LeaveRequest> findByStatusOrderByAppliedAtDesc(LeaveStatus status, Pageable pageable);

    Page<LeaveRequest> findAllByOrderByAppliedAtDesc(Pageable pageable);

    // Manager sees their department's pending requests
    @Query("""
            SELECT lr FROM LeaveRequest lr
            WHERE lr.employee.department.id = :departmentId
            ORDER BY lr.appliedAt DESC
            """)
    Page<LeaveRequest> findByDepartmentId(@Param("departmentId") Long departmentId, Pageable pageable);

    // Count approved leave days within a payroll period
    @Query("""
            SELECT COALESCE(SUM(lr.totalDays), 0) FROM LeaveRequest lr
            WHERE lr.employee.id = :employeeId
            AND lr.status = 'APPROVED'
            AND lr.startDate <= :periodEnd
            AND lr.endDate   >= :periodStart
            """)
    int countApprovedLeaveInPeriod(
            @Param("employeeId")   Long      employeeId,
            @Param("periodStart")  LocalDate periodStart,
            @Param("periodEnd")    LocalDate periodEnd
    );

    // Check for overlapping leave requests
    @Query("""
            SELECT lr FROM LeaveRequest lr
            WHERE lr.employee.id = :employeeId
            AND lr.status IN ('PENDING', 'APPROVED')
            AND lr.startDate <= :endDate
            AND lr.endDate   >= :startDate
            """)
    List<LeaveRequest> findOverlapping(
            @Param("employeeId") Long employeeId,
            @Param("startDate")  LocalDate startDate,
            @Param("endDate")    LocalDate endDate
    );

    // Count approved days used in a year for balance check
    @Query("""
            SELECT COALESCE(SUM(lr.totalDays), 0)
            FROM LeaveRequest lr
            WHERE lr.employee.id = :employeeId
            AND lr.leaveType = com.staffsync.model.LeaveType.:#{#leaveType.name()}
            AND lr.status = 'APPROVED'
            AND YEAR(lr.startDate) = :year
            """)
    Integer sumApprovedDays(
            @Param("employeeId") Long employeeId,
            @Param("leaveType")  com.staffsync.model.LeaveType leaveType,
            @Param("year")       int year
    );
}
