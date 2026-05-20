package com.staffsync.dto;

import lombok.Data;

@Data
public class AttendanceCheckInRequest {
    private String status;   // PRESENT (default) | WFH
    private String notes;
}
