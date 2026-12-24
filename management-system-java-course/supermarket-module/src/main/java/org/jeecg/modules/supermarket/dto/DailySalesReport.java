package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class DailySalesReport {
    @Excel(name = "日期", format = "yyyy-MM-dd", width = 14) private LocalDate reportDate;
    @Excel(name = "销售额", numFormat = "0.00", width = 14) private BigDecimal salesAmount;
    @Excel(name = "退回额", numFormat = "0.00", width = 14) private BigDecimal returnAmount;
    @Excel(name = "净销售额", numFormat = "0.00", width = 14) private BigDecimal netSalesAmount;
    @Excel(name = "销售单据数", width = 12) private Long documentCount;
    @Excel(name = "平均单据金额", numFormat = "0.00", width = 16) private BigDecimal averageDocumentAmount;
}
