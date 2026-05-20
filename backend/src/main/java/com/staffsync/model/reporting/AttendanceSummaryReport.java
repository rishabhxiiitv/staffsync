package com.staffsync.model.reporting;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Department-level attendance aggregates — stored in SQL Server for analytics.
 */
@Entity
@Table(
    name = "attendance_summary_report",
    uniqueConstraints = @UniqueConstraint(columnNames = {"department_id", "month", "year"})
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "department_id", nullable = false)
    private Long departmentId;

    @Column(name = "department_name", length = 100)
    private String departmentName;

    @Column(nullable = false)
    private Integer month;

    @Column(nullable = false)
    private Integer year;

    @Column(name = "total_present_count")
    private Integer totalPresentCount;

    @Column(name = "total_absent_count")
    private Integer totalAbsentCount;

    @Column(name = "total_wfh_count")
    private Integer totalWfhCount;

    @Column(name = "total_half_day_count")
    private Integer totalHalfDayCount;

    @Column(name = "total_on_leave_count")
    private Integer totalOnLeaveCount;

    @Column(name = "avg_attendance_rate")
    private Double avgAttendanceRate;   // percentage (0–100)

    @Column(name = "generated_at")
    @Builder.Default
    private LocalDateTime generatedAt = LocalDateTime.now();
}
