package com.staffsync.controller;

import com.staffsync.service.ReportService;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
@Path("/reports")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class ReportResource {

    private final ReportService reportService;

    // ——— Payroll Reports ———

    // GET /api/reports/payroll/summary?year=2025&month=5 [ADMIN]
    @GET
    @Path("/payroll/summary")
    @RolesAllowed("ADMIN")
    public Response getPayrollSummary(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        return Response.ok(reportService.getPayrollSummary(ym[0], ym[1])).build();
    }

    // GET /api/reports/payroll/pdf?year=2025&month=5 [ADMIN]
    @GET
    @Path("/payroll/pdf")
    @Produces("application/pdf")
    @RolesAllowed("ADMIN")
    public Response exportPayrollPdf(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        byte[] pdf = reportService.exportPayrollPdf(ym[0], ym[1]);
        return Response.ok(pdf)
                .type("application/pdf")
                .header("Content-Disposition",
                        "attachment; filename=\"payroll-" + ym[0] + "-" + String.format("%02d", ym[1]) + ".pdf\"")
                .build();
    }

    // GET /api/reports/payroll/csv?year=2025&month=5 [ADMIN]
    @GET
    @Path("/payroll/csv")
    @Produces("text/csv")
    @RolesAllowed("ADMIN")
    public Response exportPayrollCsv(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        String csv = reportService.exportPayrollCsv(ym[0], ym[1]);
        return Response.ok(csv)
                .type("text/csv")
                .header("Content-Disposition",
                        "attachment; filename=\"payroll-" + ym[0] + "-" + String.format("%02d", ym[1]) + ".csv\"")
                .build();
    }

    // ——— Attendance Reports ———

    // GET /api/reports/attendance/summary?year=2025&month=5 [ADMIN | MANAGER]
    @GET
    @Path("/attendance/summary")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response getAttendanceSummary(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        return Response.ok(reportService.getAttendanceSummary(ym[0], ym[1])).build();
    }

    // GET /api/reports/attendance/pdf?year=2025&month=5 [ADMIN | MANAGER]
    @GET
    @Path("/attendance/pdf")
    @Produces("application/pdf")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response exportAttendancePdf(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        byte[] pdf = reportService.exportAttendancePdf(ym[0], ym[1]);
        return Response.ok(pdf)
                .type("application/pdf")
                .header("Content-Disposition",
                        "attachment; filename=\"attendance-" + ym[0] + "-" + String.format("%02d", ym[1]) + ".pdf\"")
                .build();
    }

    // GET /api/reports/attendance/csv?year=2025&month=5 [ADMIN | MANAGER]
    @GET
    @Path("/attendance/csv")
    @Produces("text/csv")
    @RolesAllowed({"ADMIN", "MANAGER"})
    public Response exportAttendanceCsv(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        String csv = reportService.exportAttendanceCsv(ym[0], ym[1]);
        return Response.ok(csv)
                .type("text/csv")
                .header("Content-Disposition",
                        "attachment; filename=\"attendance-" + ym[0] + "-" + String.format("%02d", ym[1]) + ".csv\"")
                .build();
    }

    // ——— Trigger manual sync ———

    // POST /api/reports/attendance/sync?year=2025&month=5 [ADMIN]
    // Manually compute and push attendance summaries to SQL Server
    @POST
    @Path("/attendance/sync")
    @RolesAllowed("ADMIN")
    public Response syncAttendanceSummaries(
            @QueryParam("year")  @DefaultValue("0") int year,
            @QueryParam("month") @DefaultValue("0") int month
    ) {
        int[] ym = resolveYearMonth(year, month);
        reportService.syncAttendanceSummaries(ym[0], ym[1]);
        return Response.accepted().entity(
                java.util.Map.of("message", "Attendance sync triggered for " + ym[0] + "-" + ym[1])
        ).build();
    }

    private int[] resolveYearMonth(int year, int month) {
        LocalDate now = LocalDate.now();
        return new int[]{
            year  > 0 ? year  : now.getYear(),
            month > 0 ? month : now.getMonthValue()
        };
    }
}
