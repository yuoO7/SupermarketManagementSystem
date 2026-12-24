package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("sm_purchase_order")
@EqualsAndHashCode(callSuper = true)
public class PurchaseOrder extends JeecgEntity {
    private String orderNo;
    private String supplierId;
    private LocalDate orderDate;
    private LocalDate expectedDate;
    private BigDecimal totalQuantity;
    private BigDecimal totalAmount;
    private BigDecimal receivedQuantity;
    private String status;
    private String remark;
    private Integer tenantId;
    @TableLogic private Integer delFlag;
}
