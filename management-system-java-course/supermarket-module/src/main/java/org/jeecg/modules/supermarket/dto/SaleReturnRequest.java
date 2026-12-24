package org.jeecg.modules.supermarket.dto;
import lombok.Data;
import org.jeecg.modules.supermarket.entity.SaleReturnOrder;
import java.math.BigDecimal;
import java.util.List;
@Data public class SaleReturnRequest {
 private SaleReturnOrder order; private List<Item> items;
 @Data public static class Item { private String saleOutOrderItemId; private BigDecimal returnQuantity; }
}
