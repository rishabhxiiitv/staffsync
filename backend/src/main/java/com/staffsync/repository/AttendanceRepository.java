package com.staffsync.repository;

import com.staffsync.model.Attendance;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndDate(Long employeeId, LocalDate date);

    List<Attendance> findByEmployeeIdAndDateBetweenOrderByDateDesc(
            Long employeeId, LocalDate from, LocalDate to
    );

    @Query("""
            SELECT a FROM Attendance a
            WHERE a.employee.department.id = :departmentId
            AND a.date = :date
            ORDER BY a.employee.lastName
            """)
    List<Attendance> findByDepartmentAndDate(
            @Param("departmentId") Long departmentId,
            @Param("date")         LocalDate date
    );

    @Query("""
            SELECT COUNT(a) FROM Attendance a
            WHERE a.employee.id = :employeeId
            AND a.status = 'PRESENT'
            AND a.date BETWEEN :from AND :to
            """)
    long countPresentDays(
            @Param("employeeId") Long employeeId,
            @Param("from")       LocalDate from,
            @Param("to")         LocalDate to
    );

    Page<Attendance> findByEmployeeIdOrderByDateDesc(Long employeeId, Pageable pageable);

    @Query("""
            SELECT COUNT(a) FROM Attendance a
            WHERE a.employee.id = :employeeId
            AND a.status = 'WFH'
            AND a.date BETWEEN :from AND :to
            """)
    long countWfhDays(
            @Param("employeeId") Long employeeId,
            @Param("from")       LocalDate from,
            @Param("to")         LocalDate to
    );

    @Query("""
            SELECT COUNT(a) FROM Attendance a
            WHERE a.employee.id = :employeeId
            AND a.status = 'HALF_DAY'
            AND a.date BETWEEN :from AND :to
            """)
    long countHalfDays(
            @Param("employeeId") Long employeeId,
            @Param("from")       LocalDate from,
            @Param("to")         LocalDate to
    );

    @Query("""
            SELECT a FROM Attendance a
            JOIN FETCH a.employee e
            LEFT JOIN FETCH e.department
            WHERE a.date BETWEEN :from AND :to
            ORDER BY e.lastName
            """)
    List<Attendance> findAllInPeriod(
            @Param("from") LocalDate from,
            @Param("to")   LocalDate to
    );
}
