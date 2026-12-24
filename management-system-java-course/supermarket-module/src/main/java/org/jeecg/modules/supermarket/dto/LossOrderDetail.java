package org.jeecg.modules.supermarket.dto;
import lombok.*; import org.jeecg.modules.supermarket.entity.*; import java.util.List;
@Data @AllArgsConstructor public class LossOrderDetail { private LossOrder order; private List<LossOrderItem> items; }
