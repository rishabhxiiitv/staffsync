package com.staffsync.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentResponse {
    private Long   id;
    private String name;
    private String code;
    private String description;
    private Long   managerId;
    private String managerName;
    private Boolean isActive;
    private int    employeeCount;
}
