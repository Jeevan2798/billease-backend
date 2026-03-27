package com.shop.billing.repository;

import com.shop.billing.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {

    Optional<Attendance> findByEmployeeIdAndAttendanceDate(Long employeeId, LocalDate date);

    @Query("SELECT a FROM Attendance a WHERE a.shop.id = :shopId AND a.attendanceDate = :date ORDER BY a.employee.name")
    List<Attendance> findByShopIdAndDate(@Param("shopId") Long shopId, @Param("date") LocalDate date);

    @Query("SELECT a FROM Attendance a WHERE a.shop.id = :shopId " +
           "AND a.attendanceDate BETWEEN :from AND :to ORDER BY a.attendanceDate, a.employee.name")
    List<Attendance> findByShopAndDateRange(@Param("shopId") Long shopId,
                                             @Param("from") LocalDate from,
                                             @Param("to") LocalDate to);

    @Query("SELECT a FROM Attendance a WHERE a.employee.id = :empId " +
           "AND a.attendanceDate BETWEEN :from AND :to ORDER BY a.attendanceDate")
    List<Attendance> findByEmployeeAndDateRange(@Param("empId") Long empId,
                                                 @Param("from") LocalDate from,
                                                 @Param("to") LocalDate to);

    long countByEmployeeIdAndAttendanceDateBetweenAndStatus(
            Long employeeId, LocalDate from, LocalDate to, String status);
}
