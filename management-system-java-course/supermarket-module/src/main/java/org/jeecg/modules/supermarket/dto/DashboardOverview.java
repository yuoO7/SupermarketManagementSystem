package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class DashboardOverview {
    private BigDecimal todaySalesAmount = BigDecimal.ZERO;
    private BigDecimal todayReturnAmount = BigDecimal.ZERO;
    private BigDecimal todayNetSalesAmount = BigDecimal.ZERO;
    private Long todayDocumentCount = 0L;
    private long lowStockCount;
    private int expiringBatchCount;
    private List<DailySalesReport> salesTrend;
    private List<ProductSalesReport> bestSelling;
    private List<InventorySummary> lowStockItems;
    private List<InventoryBatchView> expiringBatches;
}
