package com.staffsync.controller;

import com.staffsync.dto.AttendanceCheckInRequest;
import com.staffsync.dto.AttendanceResponse;
import com.staffsync.dto.PageResponse;
import com.staffsync.service.AttendanceService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

@Component
@Path("/attendance")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class AttendanceResource {

    private final AttendanceService attendanceService;

    // POST /api/attendance/checkin
    @POST
    @Path("/checkin")
    public Response checkIn(AttendanceCheckInRequest request) {
        AttendanceResponse response = attendanceService.checkIn(
                request != null ? request : new AttendanceCheckInRequest()
        );
        return Response.status(Response.Status.CREATED).entity(response).build();
    }

    // PUT /api/attendance/checkout
    @PUT
    @Path("/checkout")
    public Response checkOut() {
        return Response.ok(attendanceService.checkOut()).build();
    }

    // GET /api/attendance/today
    @GET
    @Path("/today")
    public Response getTodayAttendance() {
        return Response.ok(attendanceService.getTodayAttendance()).build();
    }

    // GET /api/attendance/my?year=2025&month=5
    @GET
    @Path("/my")
    public Response getMyAttendance(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        LocalDate now = LocalDate.now();
        int y = year  > 0 ? year  : now.getYear();
        int m = month > 0 ? month : now.getMonthValue();
        List<AttendanceResponse> records = attendanceService.getMyAttendance(y, m);
        return Response.ok(records).build();
    }

    // GET /api/attendance/team?date=2025-05-20 [ADMIN | MANAGER]
    @GET
    @Path("/team")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getTeamAttendance(@QueryParam("date") String dateStr) {
        LocalDate date = (dateStr != null && !dateStr.isBlank())
                ? LocalDate.parse(dateStr)
                : LocalDate.now();
        List<AttendanceResponse> records = attendanceService.getTeamAttendance(date);
        return Response.ok(records).build();
    }

    // GET /api/attendance/employee/{id}?page=0&size=30 [ADMIN | MANAGER]
    @GET
    @Path("/employee/{id}")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getEmployeeAttendance(
            @PathParam("id")    Long id,
            @QueryParam("page") @DefaultValue("0")  int page,
            @QueryParam("size") @DefaultValue("30") int size
    ) {
        PageResponse<AttendanceResponse> result = attendanceService.getEmployeeAttendance(id, page, size);
        return Response.ok(result).build();
    }

    // PUT /api/attendance/mark [ADMIN] — manual marking
    @PUT
    @Path("/mark")
    @RolesAllowed("ADMIN")
    public Response markAttendance(
            @QueryParam("employeeId") Long   employeeId,
            @QueryParam("date")       String dateStr,
            @QueryParam("status")     String status,
            @QueryParam("notes")      @DefaultValue("") String notes
    ) {
        LocalDate date = LocalDate.parse(dateStr);
        return Response.ok(attendanceService.markAttendance(employeeId, date, status, notes)).build();
    }
}
