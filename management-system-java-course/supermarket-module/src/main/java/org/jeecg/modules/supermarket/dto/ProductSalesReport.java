package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class ProductSalesReport {
    private String productId;
    @Excel(name = "条码", width = 18) private String barcode;
    @Excel(name = "商品名称", width = 24) private String productName;
    @Excel(name = "销售数量", numFormat = "0.000", width = 14) private BigDecimal salesQuantity;
    @Excel(name = "销售额", numFormat = "0.00", width = 14) private BigDecimal salesAmount;
    @Excel(name = "退回数量", numFormat = "0.000", width = 14) private BigDecimal returnQuantity;
    @Excel(name = "退回额", numFormat = "0.00", width = 14) private BigDecimal returnAmount;
    @Excel(name = "净销量", numFormat = "0.000", width = 14) private BigDecimal netQuantity;
    @Excel(name = "净销售额", numFormat = "0.00", width = 14) private BigDecimal netSalesAmount;
    @Excel(name = "当前库存", numFormat = "0.000", width = 14) private BigDecimal stockQuantity;
    @Excel(name = "最后销售时间", format = "yyyy-MM-dd HH:mm:ss", width = 22) private LocalDateTime lastSaleTime;
}
