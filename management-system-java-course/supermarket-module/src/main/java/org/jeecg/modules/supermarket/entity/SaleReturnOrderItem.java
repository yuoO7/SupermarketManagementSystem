package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;
import java.math.BigDecimal;

@Data @TableName("sm_sale_return_order_item") @EqualsAndHashCode(callSuper = true)
public class SaleReturnOrderItem extends JeecgEntity {
    private String saleReturnOrderId; private String saleOutOrderItemId; private Integer lineNo; private String productId;
    private BigDecimal returnQuantity; private BigDecimal unitPrice; private BigDecimal unitCost;
    private BigDecimal refundAmount; private String batchNo; private Integer tenantId;
    @TableLogic private Integer delFlag;
}
