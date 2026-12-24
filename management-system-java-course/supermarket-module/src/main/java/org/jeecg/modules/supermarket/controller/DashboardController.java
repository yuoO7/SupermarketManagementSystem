package org.jeecg.modules.supermarket.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.apache.shiro.authz.annotation.RequiresPermissions;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.supermarket.dto.*;
import org.jeecg.modules.supermarket.service.InventoryService;
import org.jeecg.modules.supermarket.service.ReportService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/supermarket/dashboard")
public class DashboardController {
    private static final int EXPIRY_DAYS = 30;
    private static final int PREVIEW_SIZE = 5;
    private final ReportService reports;
    private final InventoryService inventory;

    public DashboardController(ReportService reports, InventoryService inventory) {
        this.reports = reports;
        this.inventory = inventory;
    }

    @GetMapping("/overview")
    @RequiresPermissions("supermarket:dashboard:view")
    public Result<DashboardOverview> overview() {
        LocalDate today = LocalDate.now();
        DashboardOverview result = new DashboardOverview();
        List<DailySalesReport> trend = reports.daily(today.minusDays(6), today);
        trend.stream().filter(row -> today.equals(row.getReportDate())).findFirst().ifPresent(row -> {
            result.setTodaySalesAmount(row.getSalesAmount());
            result.setTodayReturnAmount(row.getReturnAmount());
            result.setTodayNetSalesAmount(row.getNetSalesAmount());
            result.setTodayDocumentCount(row.getDocumentCount());
        });
        Page<InventorySummary> lowStock = new Page<>(1, PREVIEW_SIZE);
        inventory.summaries(lowStock, null, null, "LOW", EXPIRY_DAYS);
        List<InventoryBatchView> expiring = inventory.batches(null, null, "EXPIRING", EXPIRY_DAYS);
        result.setSalesTrend(trend);
        result.setBestSelling(reports.bestSelling(today.minusDays(29), today, "QUANTITY", PREVIEW_SIZE));
        result.setLowStockCount(lowStock.getTotal());
        result.setLowStockItems(lowStock.getRecords());
        result.setExpiringBatchCount(expiring.size());
        result.setExpiringBatches(expiring.stream().limit(PREVIEW_SIZE).toList());
        return Result.ok(result);
    }
}
