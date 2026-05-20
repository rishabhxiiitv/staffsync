package com.staffsync.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryResponse {
    private Long   departmentId;
    private String departmentName;
    private int    month;
    private int    year;
    private int    totalPresentCount;
    private int    totalAbsentCount;
    private int    totalWfhCount;
    private int    totalHalfDayCount;
    private int    totalOnLeaveCount;
    private Double avgAttendanceRate;   // percentage
    private LocalDateTime generatedAt;
}
