package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import java.math.BigDecimal;

@Data
public class GrossProfitReport {
    private String productId;
    @Excel(name = "条码", width = 18) private String barcode;
    @Excel(name = "商品名称", width = 24) private String productName;
    @Excel(name = "净销售收入", numFormat = "0.00", width = 16) private BigDecimal netRevenue;
    @Excel(name = "净销售成本", numFormat = "0.00", width = 16) private BigDecimal netCost;
    @Excel(name = "毛利", numFormat = "0.00", width = 14) private BigDecimal grossProfit;
    @Excel(name = "毛利率(%)", numFormat = "0.00", width = 14) private BigDecimal grossMarginRate;
}
