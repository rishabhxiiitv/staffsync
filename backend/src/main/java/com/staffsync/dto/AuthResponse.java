package com.staffsync.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private String token;
    private Long   id;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    private String employeeId;
    private String designation;
    private String departmentName;
}
