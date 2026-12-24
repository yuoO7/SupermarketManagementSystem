package org.jeecg.modules.supermarket.dto;
import lombok.Data; import java.math.BigDecimal; import java.util.List;
@Data public class StocktakeRequest { private String scopeType; private String scopeValue; private String remark; private List<Count> items; @Data public static class Count { private String itemId; private BigDecimal actualQuantity; private String remark; } }
