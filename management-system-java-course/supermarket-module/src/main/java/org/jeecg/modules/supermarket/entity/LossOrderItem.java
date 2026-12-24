package org.jeecg.modules.supermarket.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.*; import org.jeecg.common.system.base.entity.JeecgEntity; import java.math.BigDecimal;
@Data @TableName("sm_loss_order_item") @EqualsAndHashCode(callSuper=true)
public class LossOrderItem extends JeecgEntity { private String lossOrderId; private Integer lineNo; private String productId; private String batchId; private BigDecimal quantity; private BigDecimal unitCost; private BigDecimal costAmount; private String remark; private Integer tenantId; @TableLogic private Integer delFlag; }
