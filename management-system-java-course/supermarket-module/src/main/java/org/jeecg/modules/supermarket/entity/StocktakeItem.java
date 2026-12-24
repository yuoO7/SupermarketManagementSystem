package org.jeecg.modules.supermarket.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.*; import org.jeecg.common.system.base.entity.JeecgEntity; import java.math.BigDecimal;
@Data @TableName("sm_stocktake_item") @EqualsAndHashCode(callSuper=true)
public class StocktakeItem extends JeecgEntity { private String stocktakeId; private Integer lineNo; private String productId; private String batchId; private BigDecimal bookQuantity; private BigDecimal actualQuantity; private BigDecimal differenceQuantity; private BigDecimal unitCost; private BigDecimal differenceAmount; private String remark; private Integer tenantId; @TableLogic private Integer delFlag; }
