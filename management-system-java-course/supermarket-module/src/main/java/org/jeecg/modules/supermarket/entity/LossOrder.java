package org.jeecg.modules.supermarket.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.*; import org.jeecg.common.system.base.entity.JeecgEntity; import java.math.BigDecimal; import java.util.Date;
@Data @TableName("sm_loss_order") @EqualsAndHashCode(callSuper=true)
public class LossOrder extends JeecgEntity { private String lossNo; private Date lossDate; private String reasonType; private BigDecimal totalQuantity; private BigDecimal totalCost; private String status; private String approvedBy; private Date approvedTime; private String remark; private Integer tenantId; @TableLogic private Integer delFlag; }
