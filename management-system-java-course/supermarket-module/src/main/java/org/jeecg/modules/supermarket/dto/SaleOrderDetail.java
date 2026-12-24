package org.jeecg.modules.supermarket.dto;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.jeecg.modules.supermarket.entity.SaleOutOrder;
import org.jeecg.modules.supermarket.entity.SaleOutOrderItem;
import java.util.List;
@Data @AllArgsConstructor public class SaleOrderDetail { private SaleOutOrder order; private List<SaleOutOrderItem> items; }
