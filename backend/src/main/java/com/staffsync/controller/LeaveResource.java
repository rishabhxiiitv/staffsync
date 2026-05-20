package com.staffsync.controller;

import com.staffsync.dto.*;
import com.staffsync.service.LeaveService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Path("/leave")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class LeaveResource {

    private final LeaveService leaveService;

    // POST /api/leave/apply
    @POST
    @Path("/apply")
    public Response applyLeave(@Valid LeaveRequestDTO dto) {
        LeaveRequestResponse created = leaveService.applyLeave(dto);
        return Response.status(Response.Status.CREATED).entity(created).build();
    }

    // GET /api/leave/my?page=0&size=10
    @GET
    @Path("/my")
    public Response getMyLeaves(
            @QueryParam("page") @DefaultValue("0")  int page,
            @QueryParam("size") @DefaultValue("10") int size
    ) {
        return Response.ok(leaveService.getMyLeaves(page, size)).build();
    }

    // GET /api/leave/balance
    @GET
    @Path("/balance")
    public Response getMyBalance() {
        List<LeaveBalanceResponse> balance = leaveService.getMyLeaveBalance();
        return Response.ok(balance).build();
    }

    // GET /api/leave/balance/{employeeId} [ADMIN | MANAGER]
    @GET
    @Path("/balance/{employeeId}")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getEmployeeBalance(@PathParam("employeeId") Long employeeId) {
        return Response.ok(leaveService.getEmployeeLeaveBalance(employeeId)).build();
    }

    // GET /api/leave/team?page=0&size=10 [MANAGER | ADMIN]
    @GET
    @Path("/team")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getTeamLeaves(
            @QueryParam("page") @DefaultValue("0")  int page,
            @QueryParam("size") @DefaultValue("20") int size
    ) {
        return Response.ok(leaveService.getDepartmentLeaves(page, size)).build();
    }

    // GET /api/leave/all?status=PENDING&page=0&size=20 [ADMIN]
    @GET
    @Path("/all")
    @RolesAllowed("ADMIN")
    public Response getAllLeaves(
            @QueryParam("status") @DefaultValue("") String status,
            @QueryParam("page")   @DefaultValue("0")  int page,
            @QueryParam("size")   @DefaultValue("20") int size
    ) {
        return Response.ok(leaveService.getAllLeaves(status, page, size)).build();
    }

    // PUT /api/leave/{id}/process [ADMIN | MANAGER]
    @PUT
    @Path("/{id}/process")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response processLeave(@PathParam("id") Long id, @Valid ApproveLeaveRequest dto) {
        return Response.ok(leaveService.processLeave(id, dto)).build();
    }

    // PUT /api/leave/{id}/cancel
    @PUT
    @Path("/{id}/cancel")
    public Response cancelLeave(@PathParam("id") Long id) {
        return Response.ok(leaveService.cancelLeave(id)).build();
    }
}
