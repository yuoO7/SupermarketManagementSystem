package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("sm_stock_in_item")
@EqualsAndHashCode(callSuper = true)
public class StockInItem extends JeecgEntity {
    private String stockInId;
    private String purchaseOrderItemId;
    private Integer lineNo;
    private String productId;
    private String batchNo;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    private BigDecimal quantity;
    private BigDecimal unitCost;
    private BigDecimal amount;
    private Integer tenantId;
    @TableLogic private Integer delFlag;
}
