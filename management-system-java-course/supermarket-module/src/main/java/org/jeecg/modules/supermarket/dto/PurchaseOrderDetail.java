package org.jeecg.modules.supermarket.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import org.jeecg.modules.supermarket.entity.PurchaseOrder;
import org.jeecg.modules.supermarket.entity.PurchaseOrderItem;

import java.util.List;

@Data
@AllArgsConstructor
public class PurchaseOrderDetail {
    private PurchaseOrder order;
    private List<PurchaseOrderItem> items;
}
