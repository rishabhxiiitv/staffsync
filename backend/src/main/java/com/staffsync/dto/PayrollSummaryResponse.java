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
public class PayrollSummaryResponse {
    private Long   departmentId;
    private String departmentName;
    private int    month;
    private int    year;
    private int    totalEmployees;
    private BigDecimal totalBasicSalary;
    private BigDecimal totalAllowances;
    private BigDecimal totalDeductions;
    private BigDecimal totalNetPay;
    private LocalDateTime generatedAt;
}
