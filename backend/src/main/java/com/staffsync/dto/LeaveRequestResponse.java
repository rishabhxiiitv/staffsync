package com.staffsync.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LeaveRequestResponse {
    private Long   id;
    private Long   employeeId;
    private String employeeName;
    private String employeeCode;
    private String departmentName;
    private String leaveType;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer   totalDays;
    private String    reason;
    private String    status;
    private String    approvedByName;
    private String    approverRemarks;
    private LocalDateTime appliedAt;
    private LocalDateTime updatedAt;
}
