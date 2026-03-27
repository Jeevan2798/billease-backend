package com.shop.billing.service;

import com.shop.billing.dto.request.AttendanceRequest;
import com.shop.billing.dto.response.AttendanceResponse;
import com.shop.billing.dto.response.AttendanceSummaryResponse;
import com.shop.billing.entity.Attendance;
import com.shop.billing.entity.Employee;
import com.shop.billing.entity.Shop;
import com.shop.billing.entity.User;
import com.shop.billing.repository.AttendanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeService      employeeService;
    private final ShopService          shopService;
    private final RoleGuard            roleGuard;

    /**
     * Bulk mark attendance for a day.
     * Calling again on the same date updates existing records (upsert).
     */
    @Transactional
    public List<AttendanceResponse> markAttendance(AttendanceRequest req) {
        log.info("markAttendance: shopId={} date={} records={}", req.getShopId(), req.getAttendanceDate(), req.getRecords().size());
        log.info("markAttendance: shopId={} date={} records={}",
                req.getShopId(), req.getAttendanceDate(), req.getRecords().size());
        User marker = roleGuard.requireAdmin(req.getMarkedByUserId());
        Shop shop   = shopService.findById(req.getShopId());

        return req.getRecords().stream().map(record -> {
            Employee emp = employeeService.findById(record.getEmployeeId());

            // Upsert — update if already marked for this day
            Optional<Attendance> existing = attendanceRepository
                    .findByEmployeeIdAndAttendanceDate(emp.getId(), req.getAttendanceDate());

            Attendance att = existing.orElseGet(() -> Attendance.builder()
                    .employee(emp).shop(shop)
                    .attendanceDate(req.getAttendanceDate()).build());

            att.setStatus(record.getStatus() != null ? record.getStatus() : "PRESENT");
            att.setNotes(record.getNotes());
            att.setMarkedBy(marker);

            return toResponse(attendanceRepository.save(att));
        }).collect(Collectors.toList());
    }

    /** Get all attendance for a shop on a specific date */
    public List<AttendanceResponse> getAttendanceByDate(Long shopId, LocalDate date) {
        return attendanceRepository.findByShopIdAndDate(shopId, date)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Monthly summary for a single employee */
    public AttendanceSummaryResponse getEmployeeSummary(Long employeeId, LocalDate from, LocalDate to) {
        Employee emp = employeeService.findById(employeeId);
        List<Attendance> records = attendanceRepository.findByEmployeeAndDateRange(employeeId, from, to);

        long totalDays    = ChronoUnit.DAYS.between(from, to) + 1;
        long presentDays  = records.stream().filter(a -> "PRESENT".equals(a.getStatus())).count();
        long halfDays     = records.stream().filter(a -> "HALF_DAY".equals(a.getStatus())).count();
        long absentDays   = records.stream().filter(a -> "ABSENT".equals(a.getStatus())).count();
        long paidLeave    = records.stream().filter(a -> "PAID_LEAVE".equals(a.getStatus())).count();
        long unpaidLeave  = records.stream().filter(a -> "UNPAID_LEAVE".equals(a.getStatus())).count();
        long effectiveDays = presentDays + halfDays / 2 + paidLeave;
        double percent = totalDays > 0 ? (effectiveDays * 100.0 / totalDays) : 0;

        return AttendanceSummaryResponse.builder()
                .employeeId(employeeId).employeeName(emp.getName())
                .fromDate(from).toDate(to)
                .totalDays(totalDays).presentDays(presentDays).absentDays(absentDays)
                .halfDays(halfDays).paidLeaveDays(paidLeave).unpaidLeaveDays(unpaidLeave)
                .attendancePercent(Math.round(percent * 10.0) / 10.0)
                .records(records.stream().map(this::toResponse).collect(Collectors.toList()))
                .build();
    }

    /** Shop-wide attendance for a date range */
    public List<AttendanceResponse> getShopAttendance(Long shopId, LocalDate from, LocalDate to) {
        return attendanceRepository.findByShopAndDateRange(shopId, from, to)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    /** Used by controller to validate shop ownership before fetching summary */
    public com.shop.billing.entity.Employee getEmployeeForValidation(Long employeeId) {
        return employeeService.findById(employeeId);
    }

    /** Used by controller for shop ownership check */
    public com.shop.billing.entity.Employee getEmployeeForCheck(Long employeeId) {
        return employeeService.findById(employeeId);
    }

    private AttendanceResponse toResponse(Attendance a) {
        return AttendanceResponse.builder()
                .id(a.getId())
                .employeeId(a.getEmployee().getId())
                .employeeName(a.getEmployee().getName())
                .employeeRole(a.getEmployee().getRole())
                .attendanceDate(a.getAttendanceDate())
                .status(a.getStatus()).notes(a.getNotes())
                .shopId(a.getShop().getId())
                .createdAt(a.getCreatedAt()).build();
    }
}
