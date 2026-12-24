package org.jeecg.modules.supermarket.dto;
import lombok.Data;
import org.jeecg.modules.supermarket.entity.SaleOutOrder;
import org.jeecg.modules.supermarket.entity.SaleOutOrderItem;
import java.util.List;
@Data public class SaleOrderRequest {
 private SaleOutOrder order;
 private List<SaleOutOrderItem> items;
 /** 店长手工改价时必填，仅作为审计说明，不参与支付。 */
 private String priceChangeReason;
}
