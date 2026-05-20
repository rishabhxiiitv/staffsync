package com.staffsync.repository;

import com.staffsync.model.Payroll;
import com.staffsync.model.PayrollStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PayrollRepository extends JpaRepository<Payroll, Long> {

    Optional<Payroll> findByEmployeeIdAndMonthAndYear(Long employeeId, int month, int year);

    List<Payroll> findByEmployeeIdAndYearOrderByMonthDesc(Long employeeId, int year);

    List<Payroll> findByYearAndMonthAndStatus(int year, int month, PayrollStatus status);

    @Query("""
            SELECT p FROM Payroll p
            JOIN FETCH p.employee e
            LEFT JOIN FETCH e.department
            WHERE p.year = :year AND p.month = :month
            ORDER BY e.lastName
            """)
    List<Payroll> findByYearAndMonthAllEmployees(
            @Param("year")  int year,
            @Param("month") int month
    );

    @Query("""
            SELECT p FROM Payroll p
            JOIN FETCH p.employee e
            LEFT JOIN FETCH e.department
            WHERE p.year = :year AND p.month = :month
            ORDER BY e.lastName
            """)
    Page<Payroll> findByYearAndMonth(
            @Param("year")  int year,
            @Param("month") int month,
            Pageable pageable
    );

    @Query("""
            SELECT p FROM Payroll p
            JOIN FETCH p.employee e
            JOIN FETCH e.department d
            WHERE d.id = :deptId AND p.year = :year AND p.month = :month
            ORDER BY e.lastName
            """)
    List<Payroll> findByDepartmentAndYearAndMonth(
            @Param("deptId") Long deptId,
            @Param("year")   int year,
            @Param("month")  int month
    );
}
