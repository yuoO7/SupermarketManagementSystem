package org.jeecg.modules.supermarket.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.jeecg.modules.supermarket.dto.*;
import java.time.LocalDate;
import java.util.List;

public interface ReportService {
    List<DailySalesReport> daily(LocalDate startDate,LocalDate endDate);
    List<ProductSalesReport> bestSelling(LocalDate startDate,LocalDate endDate,String sortBy,int limit);
    List<ProductSalesReport> slowMoving(int days);
    List<GrossProfitReport> grossProfit(LocalDate startDate,LocalDate endDate);
    IPage<InventoryLedgerReport> ledger(Page<InventoryLedgerReport> page,String productId,String businessType,LocalDate startDate,LocalDate endDate);
}
