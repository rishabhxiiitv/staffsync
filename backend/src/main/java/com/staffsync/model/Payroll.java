package com.staffsync.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "payroll",
    uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "month", "year"})
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payroll {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "payroll_seq")
    @SequenceGenerator(name = "payroll_seq", sequenceName = "payroll_sequence", allocationSize = 1)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id", nullable = false)
    private User employee;

    @Column(nullable = false)
    private Integer month;      // 1–12

    @Column(nullable = false)
    private Integer year;

    // --- Salary Breakdown ---

    @Column(name = "basic_salary", precision = 12, scale = 2)
    private BigDecimal basicSalary;     // earned basic (prorated)

    @Column(name = "allowances", precision = 12, scale = 2)
    private BigDecimal allowances;      // HRA + transport (20% of basic)

    @Column(name = "deductions", precision = 12, scale = 2)
    private BigDecimal deductions;      // PF + income tax

    @Column(name = "net_pay", precision = 12, scale = 2)
    private BigDecimal netPay;          // basicSalary + allowances - deductions

    // --- Attendance Summary ---

    @Column(name = "working_days")
    private Integer workingDays;        // total business days in the month

    @Column(name = "present_days")
    private Integer presentDays;        // days actually present (incl. WFH)

    @Column(name = "leave_days")
    private Integer leaveDays;          // approved paid leave days

    // --- Status & Audit ---

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private PayrollStatus status = PayrollStatus.DRAFT;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "processed_at")
    private LocalDateTime processedAt;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "created_at", updatable = false)
    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();
}
