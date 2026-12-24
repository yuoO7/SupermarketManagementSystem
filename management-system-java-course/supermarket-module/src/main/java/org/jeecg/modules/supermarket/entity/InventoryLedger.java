package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

import java.math.BigDecimal;
import java.util.Date;

@Data
@TableName("sm_inventory_ledger")
@EqualsAndHashCode(callSuper = true)
public class InventoryLedger extends JeecgEntity {
    private String flowNo;
    private String productId;
    private String batchId;
    private String batchNo;
    private String businessType;
    private String businessId;
    private String businessNo;
    private BigDecimal quantityChange;
    private BigDecimal balanceQuantity;
    private BigDecimal unitCost;
    private BigDecimal amountChange;
    private Date occurredTime;
    private String operator;
    private String remark;
    private Integer tenantId;
    @TableLogic private Integer delFlag;
}
