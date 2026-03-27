package com.shop.billing.service;

import com.shop.billing.dto.response.SalesReportResponse;
import com.shop.billing.repository.BillRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportService {

    private final BillRepository billRepository;
    private final ShopService shopService;

    public SalesReportResponse getDailyReport(Long shopId, LocalDate date) {
        return getReport(shopId, date, date);
    }

    public SalesReportResponse getWeeklyReport(Long shopId, LocalDate weekStart) {
        return getReport(shopId, weekStart, weekStart.plusDays(6));
    }

    public SalesReportResponse getMonthlyReport(Long shopId, int year, int month) {
        LocalDate from = LocalDate.of(year, month, 1);
        LocalDate to = from.withDayOfMonth(from.lengthOfMonth());
        return getReport(shopId, from, to);
    }

    public SalesReportResponse getCustomRangeReport(Long shopId, LocalDate from, LocalDate to) {
        return getReport(shopId, from, to);
    }

    private SalesReportResponse getReport(Long shopId, LocalDate from, LocalDate to) {
        shopService.findById(shopId);
        LocalDateTime fromDt = from.atStartOfDay();
        LocalDateTime toDt = to.atTime(LocalTime.MAX);

        long totalBills = billRepository.countActiveBillsByShopIdAndDateRange(shopId, fromDt, toDt);
        long cancelledBills = billRepository.countCancelledBillsByShopIdAndDateRange(shopId, fromDt, toDt);
        BigDecimal totalRevenue = billRepository.sumRevenueByShopIdAndDateRange(shopId, fromDt, toDt);
        BigDecimal totalDiscount = billRepository.sumDiscountByShopIdAndDateRange(shopId, fromDt, toDt);
        BigDecimal totalPaid = billRepository.sumPaidByShopIdAndDateRange(shopId, fromDt, toDt);
        BigDecimal totalOutstanding = billRepository.sumOutstandingByShopIdAndDateRange(shopId, fromDt, toDt);

        return SalesReportResponse.builder()
                .fromDate(from)
                .toDate(to)
                .totalBills(totalBills)
                .cancelledBills(cancelledBills)
                .totalRevenue(totalRevenue)
                .totalDiscount(totalDiscount)
                .totalPaid(totalPaid)
                .totalOutstanding(totalOutstanding)
                .build();
    }
}
