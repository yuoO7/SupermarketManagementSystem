package org.jeecg.modules.supermarket.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.*; import org.jeecg.common.system.base.entity.JeecgEntity; import java.math.BigDecimal;
@Data @TableName("sm_stock_adjustment_item") @EqualsAndHashCode(callSuper=true)
public class StockAdjustmentItem extends JeecgEntity { private String adjustmentId; private Integer lineNo; private String productId; private String batchId; private String batchNo; private BigDecimal quantityChange; private BigDecimal unitCost; private BigDecimal amountChange; private String reason; private Integer tenantId; @TableLogic private Integer delFlag; }
