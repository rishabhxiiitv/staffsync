package com.staffsync.repository.reporting;

import com.staffsync.model.reporting.AttendanceSummaryReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AttendanceSummaryReportRepository extends JpaRepository<AttendanceSummaryReport, Long> {

    Optional<AttendanceSummaryReport> findByDepartmentIdAndYearAndMonth(Long departmentId, int year, int month);

    List<AttendanceSummaryReport> findByYearAndMonthOrderByDepartmentName(int year, int month);

    List<AttendanceSummaryReport> findByYearOrderByMonthAscDepartmentNameAsc(int year);
}
