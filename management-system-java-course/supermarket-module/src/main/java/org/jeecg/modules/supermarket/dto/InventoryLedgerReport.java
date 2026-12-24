package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class InventoryLedgerReport {
    private String id;
    @Excel(name = "发生时间", format = "yyyy-MM-dd HH:mm:ss", width = 22) private Date occurredTime;
    @Excel(name = "条码", width = 18) private String barcode;
    @Excel(name = "商品名称", width = 24) private String productName;
    @Excel(name = "批次号", width = 18) private String batchNo;
    @Excel(name = "业务类型", width = 14) private String businessType;
    @Excel(name = "业务单号", width = 20) private String businessNo;
    @Excel(name = "数量变化", numFormat = "0.000", width = 14) private BigDecimal quantityChange;
    @Excel(name = "结存数量", numFormat = "0.000", width = 14) private BigDecimal balanceQuantity;
    @Excel(name = "单位成本", numFormat = "0.00", width = 14) private BigDecimal unitCost;
    @Excel(name = "成本变化", numFormat = "0.00", width = 14) private BigDecimal amountChange;
    @Excel(name = "操作人", width = 14) private String operator;
    @Excel(name = "原因/备注", width = 30) private String remark;
}
