package com.staffsync.model.reporting;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Department-level payroll aggregates — stored in SQL Server for analytics.
 */
@Entity
@Table(
    name = "payroll_summary",
    uniqueConstraints = @UniqueConstraint(columnNames = {"department_id", "month", "year"})
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollSummary {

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

    @Column(name = "total_employees")
    private Integer totalEmployees;

    @Column(name = "total_basic_salary", precision = 14, scale = 2)
    private BigDecimal totalBasicSalary;

    @Column(name = "total_allowances", precision = 14, scale = 2)
    private BigDecimal totalAllowances;

    @Column(name = "total_deductions", precision = 14, scale = 2)
    private BigDecimal totalDeductions;

    @Column(name = "total_net_pay", precision = 14, scale = 2)
    private BigDecimal totalNetPay;

    @Column(name = "generated_at")
    @Builder.Default
    private LocalDateTime generatedAt = LocalDateTime.now();
}
