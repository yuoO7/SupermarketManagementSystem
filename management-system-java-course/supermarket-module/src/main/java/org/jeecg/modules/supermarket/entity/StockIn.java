package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

@Data
@TableName("sm_stock_in")
@EqualsAndHashCode(callSuper = true)
public class StockIn extends JeecgEntity {
    private String stockInNo;
    private String purchaseOrderId;
    private String supplierId;
    private Date stockInDate;
    private BigDecimal totalQuantity;
    private BigDecimal totalAmount;
    private LocalDate payableDueDate;
    private String status;
    private String completedBy;
    private Date completedTime;
    private String remark;
    private Integer tenantId;
    @TableLogic private Integer delFlag;
}
