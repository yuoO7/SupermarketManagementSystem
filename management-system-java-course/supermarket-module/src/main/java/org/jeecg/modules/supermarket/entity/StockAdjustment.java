package org.jeecg.modules.supermarket.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.*; import org.jeecg.common.system.base.entity.JeecgEntity; import java.math.BigDecimal; import java.util.Date;
@Data @TableName("sm_stock_adjustment") @EqualsAndHashCode(callSuper=true)
public class StockAdjustment extends JeecgEntity { private String adjustmentNo; private String sourceType; private String sourceId; private Date adjustmentTime; private BigDecimal totalQuantityChange; private BigDecimal totalAmountChange; private String status; private String completedBy; private Date completedTime; private String remark; private Integer tenantId; @TableLogic private Integer delFlag; }
