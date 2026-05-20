package com.staffsync.repository.reporting;

import com.staffsync.model.reporting.PayrollSummary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PayrollSummaryRepository extends JpaRepository<PayrollSummary, Long> {

    Optional<PayrollSummary> findByDepartmentIdAndYearAndMonth(Long departmentId, int year, int month);

    List<PayrollSummary> findByYearAndMonthOrderByDepartmentName(int year, int month);

    List<PayrollSummary> findByYearOrderByMonthAscDepartmentNameAsc(int year);
}
