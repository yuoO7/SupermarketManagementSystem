package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import org.jeecg.modules.supermarket.entity.StockInItem;

import java.time.LocalDate;
import java.util.List;

@Data
public class StockInRequest {
    private String purchaseOrderId;
    private LocalDate dueDate;
    private String remark;
    private List<StockInItem> items;
}
