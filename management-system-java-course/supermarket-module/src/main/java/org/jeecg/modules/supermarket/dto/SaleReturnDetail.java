package org.jeecg.modules.supermarket.dto;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.jeecg.modules.supermarket.entity.SaleReturnOrder;
import org.jeecg.modules.supermarket.entity.SaleReturnOrderItem;
import java.util.List;
@Data @AllArgsConstructor public class SaleReturnDetail { private SaleReturnOrder order; private List<SaleReturnOrderItem> items; }
