package com.staffsync.controller;

import com.staffsync.dto.PageResponse;
import com.staffsync.dto.PayrollResponse;
import com.staffsync.service.PayrollService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Component
@Path("/payroll")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class PayrollResource {

    private final PayrollService payrollService;

    // POST /api/payroll/process?year=2025&month=5 [ADMIN]
    // Generate/refresh payroll drafts for ALL active employees
    @POST
    @Path("/process")
    @RolesAllowed("ADMIN")
    public Response processMonthly(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        List<PayrollResponse> result = payrollService.processMonthlyPayroll(ym[0], ym[1]);
        return Response.status(Response.Status.CREATED).entity(result).build();
    }

    // POST /api/payroll/process/{employeeId}?year=2025&month=5 [ADMIN]
    // Generate/refresh payroll for a single employee
    @POST
    @Path("/process/{employeeId}")
    @RolesAllowed("ADMIN")
    public Response processEmployee(
            @PathParam("employeeId")  Long employeeId,
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        PayrollResponse result = payrollService.processEmployeePayroll(employeeId, ym[0], ym[1]);
        return Response.status(Response.Status.CREATED).entity(result).build();
    }

    // PUT /api/payroll/approve?year=2025&month=5 [ADMIN]
    // Bulk DRAFT → PROCESSED
    @PUT
    @Path("/approve")
    @RolesAllowed("ADMIN")
    public Response approveMonthly(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        int count = payrollService.approveMonthlyPayroll(ym[0], ym[1]);
        return Response.ok(Map.of("approved", count)).build();
    }

    // PUT /api/payroll/{id}/paid [ADMIN]
    @PUT
    @Path("/{id}/paid")
    @RolesAllowed("ADMIN")
    public Response markPaid(@PathParam("id") Long id) {
        return Response.ok(payrollService.markAsPaid(id)).build();
    }

    // GET /api/payroll/my?year=2025
    @GET
    @Path("/my")
    public Response getMyPayroll(
            @QueryParam("year") @DefaultValue("0") int year
    ) {
        int y = year > 0 ? year : LocalDate.now().getYear();
        return Response.ok(payrollService.getMyPayroll(y)).build();
    }

    // GET /api/payroll/employee/{id}?year=2025 [ADMIN | MANAGER]
    @GET
    @Path("/employee/{id}")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getEmployeePayroll(
            @PathParam("id")    Long id,
            @QueryParam("year") @DefaultValue("0") int year
    ) {
        int y = year > 0 ? year : LocalDate.now().getYear();
        return Response.ok(payrollService.getEmployeePayroll(id, y)).build();
    }

    // GET /api/payroll/department?year=2025&month=5 [ADMIN | MANAGER]
    @GET
    @Path("/department")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getDepartmentPayroll(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        return Response.ok(payrollService.getDepartmentPayroll(ym[0], ym[1])).build();
    }

    // GET /api/payroll/all?year=2025&month=5&page=0&size=20 [ADMIN]
    @GET
    @Path("/all")
    @RolesAllowed("ADMIN")
    public Response getAllPayroll(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month,
            @QueryParam("page")  @DefaultValue("0")  int page,
            @QueryParam("size")  @DefaultValue("20") int size
    ) {
        int[] ym = resolveYearMonth(year, month);
        PageResponse<PayrollResponse> result = payrollService.getAllPayroll(ym[0], ym[1], page, size);
        return Response.ok(result).build();
    }

    // Helper: default to current year/month if not provided
    private int[] resolveYearMonth(int year, int month) {
        LocalDate now = LocalDate.now();
        return new int[]{
            year  > 0 ? year  : now.getYear(),
            month > 0 ? month : now.getMonthValue()
        };
    }
}
