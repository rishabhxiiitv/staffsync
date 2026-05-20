package com.staffsync.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PayrollResponse {
    private Long   id;
    private Long   employeeId;
    private String employeeCode;        // EMP-001
    private String employeeName;
    private String departmentName;
    private int    year;
    private int    month;

    // Salary breakdown
    private BigDecimal basicSalary;
    private BigDecimal allowances;
    private BigDecimal deductions;
    private BigDecimal netPay;

    // Attendance summary
    private int workingDays;
    private int presentDays;
    private int leaveDays;

    private String        status;
    private LocalDateTime processedAt;
    private LocalDateTime paidAt;
}
