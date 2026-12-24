package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("sm_inventory_batch")
@EqualsAndHashCode(callSuper = true)
public class InventoryBatch extends JeecgEntity {
    private String productId;
    private String batchNo;
    private LocalDate productionDate;
    private LocalDate expiryDate;
    private BigDecimal unitCost;
    private BigDecimal initialQuantity;
    private BigDecimal availableQuantity;
    private BigDecimal lockedQuantity;
    private String sourceType;
    private String sourceId;
    private Integer tenantId;
    @TableLogic private Integer delFlag;
}
