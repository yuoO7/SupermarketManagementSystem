package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import org.jeecg.modules.supermarket.entity.PurchaseOrder;
import org.jeecg.modules.supermarket.entity.PurchaseOrderItem;

import java.util.List;

@Data
public class PurchaseOrderRequest {
    private PurchaseOrder order;
    private List<PurchaseOrderItem> items;
}
