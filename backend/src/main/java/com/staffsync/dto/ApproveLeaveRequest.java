package com.staffsync.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ApproveLeaveRequest {

    @NotBlank(message = "Action is required (APPROVED or REJECTED)")
    private String action;   // APPROVED | REJECTED

    private String remarks;
}
