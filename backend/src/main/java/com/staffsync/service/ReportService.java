package com.staffsync.service;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import com.itextpdf.layout.properties.UnitValue;
import com.opencsv.CSVWriter;
import com.staffsync.dto.AttendanceSummaryResponse;
import com.staffsync.dto.PayrollSummaryResponse;
import com.staffsync.model.Attendance;
import com.staffsync.model.AttendanceStatus;
import com.staffsync.model.Payroll;
import com.staffsync.model.reporting.AttendanceSummaryReport;
import com.staffsync.model.reporting.PayrollSummary;
import com.staffsync.repository.AttendanceRepository;
import com.staffsync.repository.PayrollRepository;
import com.staffsync.repository.reporting.AttendanceSummaryReportRepository;
import com.staffsync.repository.reporting.PayrollSummaryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.io.StringWriter;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Month;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final PayrollRepository                 payrollRepository;
    private final PayrollSummaryRepository          payrollSummaryRepository;
    private final AttendanceSummaryReportRepository attendanceSummaryRepo;
    private final AttendanceRepository              attendanceRepository;

    // ——————————————————————————————————————
    //  Payroll Analytics (SQL Server reads)
    // ——————————————————————————————————————

    @Transactional(value = "sqlServerTransactionManager", readOnly = true)
    public List<PayrollSummaryResponse> getPayrollSummary(int year, int month) {
        return payrollSummaryRepository.findByYearAndMonthOrderByDepartmentName(year, month)
                .stream().map(this::toPayrollSummaryResponse).toList();
    }

    // ——————————————————————————————————————
    //  Payroll PDF Export (Oracle reads)
    // ——————————————————————————————————————

    @Transactional(value = "oracleTransactionManager", readOnly = true)
    public byte[] exportPayrollPdf(int year, int month) {
        List<Payroll> payrolls = payrollRepository.findByYearAndMonthAllEmployees(year, month);
        String monthName = Month.of(month).name();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (Document doc = new Document(new PdfDocument(new PdfWriter(bos)))) {

            doc.add(new Paragraph("StaffSync — Payroll Report")
                    .setFontSize(18).setBold().setTextAlignment(TextAlignment.CENTER));
            doc.add(new Paragraph(monthName + " " + year)
                    .setFontSize(12).setTextAlignment(TextAlignment.CENTER));
            doc.add(new Paragraph(" "));

            BigDecimal totalNet = payrolls.stream().map(Payroll::getNetPay)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            doc.add(new Paragraph(
                    "Total Employees: " + payrolls.size() + "   |   Total Net Pay: " + totalNet)
                    .setFontSize(11));
            doc.add(new Paragraph(" "));

            float[] cols = {2.5f, 1.5f, 1.5f, 1.5f, 1.5f, 1.5f, 1.2f, 1.3f};
            Table table = new Table(UnitValue.createPercentArray(cols)).useAllAvailableWidth();

            for (String h : new String[]{"Employee", "Dept", "Basic", "Allowances", "Deductions", "Net Pay", "Days", "Status"}) {
                table.addHeaderCell(new Cell()
                        .add(new Paragraph(h).setBold())
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY));
            }

            for (Payroll p : payrolls) {
                String deptName = p.getEmployee().getDepartment() != null
                        ? p.getEmployee().getDepartment().getName() : "-";
                table.addCell(p.getEmployee().getFullName());
                table.addCell(deptName);
                table.addCell(p.getBasicSalary().toPlainString());
                table.addCell(p.getAllowances().toPlainString());
                table.addCell(p.getDeductions().toPlainString());
                table.addCell(p.getNetPay().toPlainString());
                table.addCell(p.getPresentDays() + "/" + p.getWorkingDays());
                table.addCell(p.getStatus().name());
            }
            doc.add(table);
            doc.add(new Paragraph("Generated: " + LocalDateTime.now()).setFontSize(9).setItalic());

        } catch (Exception e) {
            throw new RuntimeException("PDF generation failed: " + e.getMessage(), e);
        }
        return bos.toByteArray();
    }

    // ——————————————————————————————————————
    //  Payroll CSV Export
    // ——————————————————————————————————————

    @Transactional(value = "oracleTransactionManager", readOnly = true)
    public String exportPayrollCsv(int year, int month) {
        List<Payroll> payrolls = payrollRepository.findByYearAndMonthAllEmployees(year, month);
        StringWriter sw = new StringWriter();
        try (CSVWriter writer = new CSVWriter(sw)) {
            writer.writeNext(new String[]{
                "Employee ID", "Name", "Department",
                "Basic Salary", "Allowances", "Deductions", "Net Pay",
                "Working Days", "Present Days", "Leave Days", "Status"
            });
            for (Payroll p : payrolls) {
                writer.writeNext(new String[]{
                    p.getEmployee().getEmployeeId(),
                    p.getEmployee().getFullName(),
                    p.getEmployee().getDepartment() != null ? p.getEmployee().getDepartment().getName() : "",
                    p.getBasicSalary().toPlainString(),
                    p.getAllowances().toPlainString(),
                    p.getDeductions().toPlainString(),
                    p.getNetPay().toPlainString(),
                    String.valueOf(p.getWorkingDays()),
                    String.valueOf(p.getPresentDays()),
                    String.valueOf(p.getLeaveDays()),
                    p.getStatus().name()
                });
            }
        } catch (Exception e) {
            throw new RuntimeException("CSV generation failed", e);
        }
        return sw.toString();
    }

    // ——————————————————————————————————————
    //  Attendance Analytics (SQL Server reads)
    // ——————————————————————————————————————

    @Transactional(value = "sqlServerTransactionManager", readOnly = true)
    public List<AttendanceSummaryResponse> getAttendanceSummary(int year, int month) {
        return attendanceSummaryRepo.findByYearAndMonthOrderByDepartmentName(year, month)
                .stream().map(this::toAttendanceSummaryResponse).toList();
    }

    // ——————————————————————————————————————
    //  Attendance PDF Export
    // ——————————————————————————————————————

    @Transactional(value = "sqlServerTransactionManager", readOnly = true)
    public byte[] exportAttendancePdf(int year, int month) {
        List<AttendanceSummaryReport> summaries =
                attendanceSummaryRepo.findByYearAndMonthOrderByDepartmentName(year, month);
        String monthName = Month.of(month).name();

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (Document doc = new Document(new PdfDocument(new PdfWriter(bos)))) {

            doc.add(new Paragraph("StaffSync — Attendance Summary Report")
                    .setFontSize(18).setBold().setTextAlignment(TextAlignment.CENTER));
            doc.add(new Paragraph(monthName + " " + year)
                    .setFontSize(12).setTextAlignment(TextAlignment.CENTER));
            doc.add(new Paragraph(" "));

            float[] cols = {2.5f, 1.2f, 1.2f, 1.2f, 1.5f, 1.5f, 1.8f};
            Table table = new Table(UnitValue.createPercentArray(cols)).useAllAvailableWidth();

            for (String h : new String[]{"Department", "Present", "Absent", "WFH", "Half-Day", "On Leave", "Attendance %"}) {
                table.addHeaderCell(new Cell()
                        .add(new Paragraph(h).setBold())
                        .setBackgroundColor(ColorConstants.LIGHT_GRAY));
            }

            for (AttendanceSummaryReport r : summaries) {
                table.addCell(r.getDepartmentName());
                table.addCell(String.valueOf(r.getTotalPresentCount()));
                table.addCell(String.valueOf(r.getTotalAbsentCount()));
                table.addCell(String.valueOf(r.getTotalWfhCount()));
                table.addCell(String.valueOf(r.getTotalHalfDayCount()));
                table.addCell(String.valueOf(r.getTotalOnLeaveCount()));
                table.addCell(String.format("%.1f%%", r.getAvgAttendanceRate()));
            }
            doc.add(table);
            doc.add(new Paragraph("Generated: " + LocalDateTime.now()).setFontSize(9).setItalic());

        } catch (Exception e) {
            throw new RuntimeException("PDF generation failed: " + e.getMessage(), e);
        }
        return bos.toByteArray();
    }

    // ——————————————————————————————————————
    //  Attendance CSV Export
    // ——————————————————————————————————————

    @Transactional(value = "sqlServerTransactionManager", readOnly = true)
    public String exportAttendanceCsv(int year, int month) {
        List<AttendanceSummaryReport> summaries =
                attendanceSummaryRepo.findByYearAndMonthOrderByDepartmentName(year, month);
        StringWriter sw = new StringWriter();
        try (CSVWriter writer = new CSVWriter(sw)) {
            writer.writeNext(new String[]{
                "Department", "Present", "Absent", "WFH", "Half-Day", "On Leave", "Attendance %"
            });
            for (AttendanceSummaryReport r : summaries) {
                writer.writeNext(new String[]{
                    r.getDepartmentName(),
                    String.valueOf(r.getTotalPresentCount()),
                    String.valueOf(r.getTotalAbsentCount()),
                    String.valueOf(r.getTotalWfhCount()),
                    String.valueOf(r.getTotalHalfDayCount()),
                    String.valueOf(r.getTotalOnLeaveCount()),
                    String.format("%.1f", r.getAvgAttendanceRate())
                });
            }
        } catch (Exception e) {
            throw new RuntimeException("CSV generation failed", e);
        }
        return sw.toString();
    }

    // ——————————————————————————————————————
    //  Async: compute & save attendance summaries to SQL Server
    //  Called after attendance data is written in Oracle
    // ——————————————————————————————————————

    @Async
    @Transactional("sqlServerTransactionManager")
    public void syncAttendanceSummaries(int year, int month) {
        try {
            LocalDate start = LocalDate.of(year, month, 1);
            LocalDate end   = start.withDayOfMonth(start.lengthOfMonth());

            List<Attendance> records = attendanceRepository.findAllInPeriod(start, end);

            Map<Long, List<Attendance>> byDept = records.stream()
                    .filter(a -> a.getEmployee().getDepartment() != null)
                    .collect(Collectors.groupingBy(a -> a.getEmployee().getDepartment().getId()));

            byDept.forEach((deptId, list) -> {
                String deptName = list.get(0).getEmployee().getDepartment().getName();
                int present  = (int) list.stream().filter(a -> a.getStatus() == AttendanceStatus.PRESENT).count();
                int absent   = (int) list.stream().filter(a -> a.getStatus() == AttendanceStatus.ABSENT).count();
                int wfh      = (int) list.stream().filter(a -> a.getStatus() == AttendanceStatus.WFH).count();
                int halfDay  = (int) list.stream().filter(a -> a.getStatus() == AttendanceStatus.HALF_DAY).count();
                int onLeave  = (int) list.stream().filter(a -> a.getStatus() == AttendanceStatus.ON_LEAVE).count();
                int total    = list.size();
                double rate  = total > 0 ? ((present + wfh + (halfDay * 0.5)) / total) * 100.0 : 0.0;

                AttendanceSummaryReport report = attendanceSummaryRepo
                        .findByDepartmentIdAndYearAndMonth(deptId, year, month)
                        .orElse(AttendanceSummaryReport.builder()
                                .departmentId(deptId).year(year).month(month).build());
                report.setDepartmentName(deptName);
                report.setTotalPresentCount(present);
                report.setTotalAbsentCount(absent);
                report.setTotalWfhCount(wfh);
                report.setTotalHalfDayCount(halfDay);
                report.setTotalOnLeaveCount(onLeave);
                report.setAvgAttendanceRate(Math.round(rate * 10.0) / 10.0);
                report.setGeneratedAt(LocalDateTime.now());
                attendanceSummaryRepo.save(report);
            });
        } catch (Exception ignored) {
            // async — never propagate to caller
        }
    }

    // ——————————————————————————————————————
    //  Mappers
    // ——————————————————————————————————————

    private PayrollSummaryResponse toPayrollSummaryResponse(PayrollSummary s) {
        return PayrollSummaryResponse.builder()
                .departmentId(s.getDepartmentId())
                .departmentName(s.getDepartmentName())
                .month(s.getMonth())
                .year(s.getYear())
                .totalEmployees(s.getTotalEmployees())
                .totalBasicSalary(s.getTotalBasicSalary())
                .totalAllowances(s.getTotalAllowances())
                .totalDeductions(s.getTotalDeductions())
                .totalNetPay(s.getTotalNetPay())
                .generatedAt(s.getGeneratedAt())
                .build();
    }

    private AttendanceSummaryResponse toAttendanceSummaryResponse(AttendanceSummaryReport r) {
        return AttendanceSummaryResponse.builder()
                .departmentId(r.getDepartmentId())
                .departmentName(r.getDepartmentName())
                .month(r.getMonth())
                .year(r.getYear())
                .totalPresentCount(r.getTotalPresentCount())
                .totalAbsentCount(r.getTotalAbsentCount())
                .totalWfhCount(r.getTotalWfhCount())
                .totalHalfDayCount(r.getTotalHalfDayCount())
                .totalOnLeaveCount(r.getTotalOnLeaveCount())
                .avgAttendanceRate(r.getAvgAttendanceRate())
                .generatedAt(r.getGeneratedAt())
                .build();
    }
}
