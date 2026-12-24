package org.jeecg.modules.supermarket.dto;
import lombok.Data; import org.jeecg.modules.supermarket.entity.LossOrder; import java.math.BigDecimal; import java.util.List;
@Data public class LossOrderRequest { private LossOrder order; private List<Item> items; @Data public static class Item { private String batchId; private BigDecimal quantity; private String remark; } }
