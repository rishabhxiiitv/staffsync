package com.staffsync.service;

import com.staffsync.dto.PageResponse;
import com.staffsync.dto.PayrollResponse;
import com.staffsync.model.Payroll;
import com.staffsync.model.PayrollStatus;
import com.staffsync.model.User;
import com.staffsync.model.reporting.PayrollSummary;
import com.staffsync.repository.AttendanceRepository;
import com.staffsync.repository.LeaveRequestRepository;
import com.staffsync.repository.PayrollRepository;
import com.staffsync.repository.UserRepository;
import com.staffsync.repository.reporting.PayrollSummaryRepository;
import com.staffsync.security.SecurityUtils;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PayrollService {

    private final PayrollRepository          payrollRepository;
    private final UserRepository             userRepository;
    private final AttendanceRepository       attendanceRepository;
    private final LeaveRequestRepository     leaveRequestRepository;
    private final PayrollSummaryRepository   payrollSummaryRepository;

    // ADMIN — generate/refresh payroll drafts for all active employees in a month
    @Transactional("oracleTransactionManager")
    public List<PayrollResponse> processMonthlyPayroll(int year, int month) {
        List<User> employees = userRepository.findAll().stream()
                .filter(u -> Boolean.TRUE.equals(u.getIsActive()))
                .toList();

        List<Payroll> payrolls = employees.stream()
                .map(emp -> {
                    Payroll p = payrollRepository
                            .findByEmployeeIdAndMonthAndYear(emp.getId(), month, year)
                            .orElse(new Payroll());
                    computePayrollValues(p, emp, year, month);
                    return p;
                })
                .collect(Collectors.toList());

        List<Payroll> saved = payrollRepository.saveAll(payrolls);
        syncSummariesToSqlServer(year, month, saved);
        return saved.stream().map(this::toResponse).toList();
    }

    // ADMIN — process single employee
    @Transactional("oracleTransactionManager")
    public PayrollResponse processEmployeePayroll(Long employeeId, int year, int month) {
        User employee = userRepository.findById(employeeId)
                .orElseThrow(() -> new NotFoundException("Employee not found: " + employeeId));
        Payroll p = payrollRepository
                .findByEmployeeIdAndMonthAndYear(employeeId, month, year)
                .orElse(new Payroll());
        computePayrollValues(p, employee, year, month);
        return toResponse(payrollRepository.save(p));
    }

    // ADMIN — bulk DRAFT → PROCESSED for the month
    @Transactional("oracleTransactionManager")
    public int approveMonthlyPayroll(int year, int month) {
        List<Payroll> drafts = payrollRepository.findByYearAndMonthAndStatus(year, month, PayrollStatus.DRAFT);
        drafts.forEach(p -> {
            p.setStatus(PayrollStatus.PROCESSED);
            p.setProcessedAt(LocalDateTime.now());
        });
        payrollRepository.saveAll(drafts);
        return drafts.size();
    }

    // ADMIN — mark single payroll as PAID
    @Transactional("oracleTransactionManager")
    public PayrollResponse markAsPaid(Long payrollId) {
        Payroll p = payrollRepository.findById(payrollId)
                .orElseThrow(() -> new NotFoundException("Payroll not found: " + payrollId));
        p.setStatus(PayrollStatus.PAID);
        p.setPaidAt(LocalDateTime.now());
        return toResponse(payrollRepository.save(p));
    }

    // Employee — own payroll history for a year
    @Transactional(value = "oracleTransactionManager", readOnly = true)
    public List<PayrollResponse> getMyPayroll(int year) {
        User user = SecurityUtils.getCurrentUser();
        return payrollRepository.findByEmployeeIdAndYearOrderByMonthDesc(user.getId(), year)
                .stream().map(this::toResponse).toList();
    }

    // ADMIN/MANAGER — specific employee's payroll
    @Transactional(value = "oracleTransactionManager", readOnly = true)
    public List<PayrollResponse> getEmployeePayroll(Long employeeId, int year) {
        return payrollRepository.findByEmployeeIdAndYearOrderByMonthDesc(employeeId, year)
                .stream().map(this::toResponse).toList();
    }

    // ADMIN — paginated all payrolls for a month
    @Transactional(value = "oracleTransactionManager", readOnly = true)
    public PageResponse<PayrollResponse> getAllPayroll(int year, int month, int page, int size) {
        Page<Payroll> result = payrollRepository.findByYearAndMonth(
                year, month, PageRequest.of(page, size, Sort.by("employee.lastName")));
        return PageResponse.<PayrollResponse>builder()
                .content(result.getContent().stream().map(this::toResponse).toList())
                .page(result.getNumber())
                .size(result.getSize())
                .totalElements(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .build();
    }

    // MANAGER — own department's payroll for a month
    @Transactional(value = "oracleTransactionManager", readOnly = true)
    public List<PayrollResponse> getDepartmentPayroll(int year, int month) {
        User manager = SecurityUtils.getCurrentUser();
        Long deptId = manager.getDepartment() != null ? manager.getDepartment().getId() : null;
        return payrollRepository.findByDepartmentAndYearAndMonth(deptId, year, month)
                .stream().map(this::toResponse).toList();
    }

    // ——— Payroll computation ———

    private void computePayrollValues(Payroll p, User emp, int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end   = start.withDayOfMonth(start.lengthOfMonth());

        int  workingDays = calculateWorkingDays(year, month);
        long presentDays = attendanceRepository.countPresentDays(emp.getId(), start, end);
        long wfhDays     = attendanceRepository.countWfhDays(emp.getId(), start, end);
        long halfDays    = attendanceRepository.countHalfDays(emp.getId(), start, end);
        int  leaveDays   = leaveRequestRepository.countApprovedLeaveInPeriod(emp.getId(), start, end);

        // WFH counts full; half-day counts 0.5; leave days are paid
        double effectiveDays = presentDays + wfhDays + (halfDays * 0.5) + leaveDays;
        int paidDays = (int) Math.min(Math.round(effectiveDays), workingDays);

        BigDecimal baseSalary = (emp.getSalary() != null)
                ? emp.getSalary()
                : BigDecimal.valueOf(50_000);   // fallback if not set

        BigDecimal perDay  = baseSalary.divide(BigDecimal.valueOf(workingDays), 4, RoundingMode.HALF_UP);
        BigDecimal earned  = perDay.multiply(BigDecimal.valueOf(paidDays)).setScale(2, RoundingMode.HALF_UP);

        // Allowances: HRA (10%) + transport (5%) + misc (5%) = 20%
        BigDecimal allowances = earned.multiply(new BigDecimal("0.20")).setScale(2, RoundingMode.HALF_UP);

        // Deductions: PF (12% employee share)
        BigDecimal pf = earned.multiply(new BigDecimal("0.12")).setScale(2, RoundingMode.HALF_UP);

        // Simplified income tax: 10% if annual gross > ₹5,00,000
        BigDecimal annualGross = baseSalary.multiply(BigDecimal.valueOf(12));
        BigDecimal tax = (annualGross.compareTo(BigDecimal.valueOf(500_000)) > 0)
                ? earned.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal deductions = pf.add(tax);
        BigDecimal netPay     = earned.add(allowances).subtract(deductions);

        p.setEmployee(emp);
        p.setYear(year);
        p.setMonth(month);
        p.setBasicSalary(earned);
        p.setAllowances(allowances);
        p.setDeductions(deductions);
        p.setNetPay(netPay);
        p.setPresentDays((int) presentDays);
        p.setLeaveDays(leaveDays);
        p.setWorkingDays(workingDays);
        if (p.getStatus() == null) p.setStatus(PayrollStatus.DRAFT);
    }

    private int calculateWorkingDays(int year, int month) {
        LocalDate start = LocalDate.of(year, month, 1);
        LocalDate end   = start.withDayOfMonth(start.lengthOfMonth());
        int count = 0;
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            DayOfWeek dow = d.getDayOfWeek();
            if (dow != DayOfWeek.SATURDAY && dow != DayOfWeek.SUNDAY) count++;
        }
        return count;
    }

    // ——— Async SQL Server summary sync ———

    @Async
    @Transactional("sqlServerTransactionManager")
    public void syncSummariesToSqlServer(int year, int month, List<Payroll> payrolls) {
        try {
            Map<Long, List<Payroll>> byDept = payrolls.stream()
                    .filter(p -> p.getEmployee().getDepartment() != null)
                    .collect(Collectors.groupingBy(p -> p.getEmployee().getDepartment().getId()));

            byDept.forEach((deptId, list) -> {
                String deptName = list.get(0).getEmployee().getDepartment().getName();
                PayrollSummary summary = payrollSummaryRepository
                        .findByDepartmentIdAndYearAndMonth(deptId, year, month)
                        .orElse(PayrollSummary.builder()
                                .departmentId(deptId).year(year).month(month).build());
                summary.setDepartmentName(deptName);
                summary.setTotalEmployees(list.size());
                summary.setTotalBasicSalary(sum(list, Payroll::getBasicSalary));
                summary.setTotalAllowances(sum(list, Payroll::getAllowances));
                summary.setTotalDeductions(sum(list, Payroll::getDeductions));
                summary.setTotalNetPay(sum(list, Payroll::getNetPay));
                summary.setGeneratedAt(LocalDateTime.now());
                payrollSummaryRepository.save(summary);
            });
        } catch (Exception ignored) {
            // never fail the Oracle transaction
        }
    }

    private BigDecimal sum(List<Payroll> list, java.util.function.Function<Payroll, BigDecimal> getter) {
        return list.stream().map(getter).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // ——— Mapper ———

    public PayrollResponse toResponse(Payroll p) {
        User emp = p.getEmployee();
        return PayrollResponse.builder()
                .id(p.getId())
                .employeeId(emp.getId())
                .employeeCode(emp.getEmployeeId())
                .employeeName(emp.getFullName())
                .departmentName(emp.getDepartment() != null ? emp.getDepartment().getName() : null)
                .year(p.getYear())
                .month(p.getMonth())
                .basicSalary(p.getBasicSalary())
                .allowances(p.getAllowances())
                .deductions(p.getDeductions())
                .netPay(p.getNetPay())
                .workingDays(p.getWorkingDays())
                .presentDays(p.getPresentDays())
                .leaveDays(p.getLeaveDays())
                .status(p.getStatus().name())
                .processedAt(p.getProcessedAt())
                .paidAt(p.getPaidAt())
                .build();
    }
}
