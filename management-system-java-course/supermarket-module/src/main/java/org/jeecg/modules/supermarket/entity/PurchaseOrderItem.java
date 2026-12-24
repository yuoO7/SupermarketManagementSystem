package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

import java.math.BigDecimal;

@Data
@TableName("sm_purchase_order_item")
@EqualsAndHashCode(callSuper = true)
public class PurchaseOrderItem extends JeecgEntity {
    private String purchaseOrderId;
    private Integer lineNo;
    private String productId;
    private BigDecimal quantity;
    private BigDecimal receivedQuantity;
    private BigDecimal unitCost;
    private BigDecimal amount;
    private String remark;
    private Integer tenantId;
    @TableLogic private Integer delFlag;
}
