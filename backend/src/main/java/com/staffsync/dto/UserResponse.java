package com.staffsync.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse {
    private Long   id;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String role;
    private String employeeId;
    private String phone;
    private String designation;
    private LocalDate      joinDate;
    private Long           departmentId;
    private String         departmentName;
    private BigDecimal     salary;
    private Boolean        isActive;
    private LocalDateTime  createdAt;
}
