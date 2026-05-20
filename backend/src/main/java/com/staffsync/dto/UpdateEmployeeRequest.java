package com.staffsync.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class UpdateEmployeeRequest {
    private String    firstName;
    private String    lastName;
    private String    phone;
    private String    designation;
    private LocalDate joinDate;
    private Long      departmentId;
    private String     role;
    private BigDecimal salary;
}
