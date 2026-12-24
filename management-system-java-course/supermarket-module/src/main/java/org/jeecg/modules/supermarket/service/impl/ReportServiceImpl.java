package org.jeecg.modules.supermarket.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.*;
import org.jeecg.modules.supermarket.mapper.ReportMapper;
import org.jeecg.modules.supermarket.service.ReportService;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.List;

@Service
public class ReportServiceImpl implements ReportService {
    private final ReportMapper mapper;

    public ReportServiceImpl(ReportMapper mapper) {
        this.mapper = mapper;
    }

    public List<DailySalesReport> daily(LocalDate startDate, LocalDate endDate) {
        range(startDate, endDate);
        return mapper.daily(startDate, endDate);
    }

    public List<ProductSalesReport> bestSelling(
            LocalDate startDate, LocalDate endDate, String sortBy, int limit) {
        range(startDate, endDate);
        return mapper.bestSelling(startDate, endDate,
                "AMOUNT".equalsIgnoreCase(sortBy) ? "AMOUNT" : "QUANTITY",
                Math.min(Math.max(limit, 1), 500));
    }

    public List<ProductSalesReport> slowMoving(int days) {
        return mapper.slowMoving(Math.min(Math.max(days, 1), 3650));
    }

    public List<GrossProfitReport> grossProfit(LocalDate startDate, LocalDate endDate) {
        range(startDate, endDate);
        return mapper.grossProfit(startDate, endDate);
    }

    public IPage<InventoryLedgerReport> ledger(Page<InventoryLedgerReport> page,
            String productId,
            String businessType,
            LocalDate startDate,
            LocalDate endDate) {
        if (startDate != null && endDate != null)
            range(startDate, endDate);
        return mapper.ledger(page, productId, businessType, startDate, endDate);
    }

    private void range(LocalDate start, LocalDate end) {
        if (start == null || end == null)
            throw new JeecgBootException("开始日期和结束日期不能为空");
        if (start.isAfter(end))
            throw new JeecgBootException("开始日期不能晚于结束日期");
        if (start.plusYears(5).isBefore(end))
            throw new JeecgBootException("查询跨度不能超过5年");
    }
}
