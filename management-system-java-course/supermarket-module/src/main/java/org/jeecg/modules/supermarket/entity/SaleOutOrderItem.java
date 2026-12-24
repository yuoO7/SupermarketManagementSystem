package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;
import java.math.BigDecimal;

@Data @TableName("sm_sale_out_order_item") @EqualsAndHashCode(callSuper = true)
public class SaleOutOrderItem extends JeecgEntity {
    private String saleOutOrderId; private Integer lineNo; private String productId;
    private BigDecimal quantity; private BigDecimal unitPrice; private BigDecimal unitCost;
    private BigDecimal amount; private BigDecimal costAmount; private Integer tenantId;
    @TableLogic private Integer delFlag;
}
