package com.staffsync.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;

@Data
public class CreateEmployeeRequest {

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @Email(message = "Invalid email")
    @NotBlank(message = "Email is required")
    private String email;

    private String    phone;
    private String    designation;
    private LocalDate joinDate;
    private String    role;        // EMPLOYEE (default) | MANAGER | ADMIN

    @NotNull(message = "Department is required")
    private Long departmentId;
}
