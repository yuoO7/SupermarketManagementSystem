package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("sm_supplier_payable")
@EqualsAndHashCode(callSuper = true)
public class SupplierPayable extends JeecgEntity {
    private String payableNo;
    private String supplierId;
    private String stockInId;
    private String stockInNo;
    private LocalDate payableDate;
    private LocalDate dueDate;
    private BigDecimal payableAmount;
    private BigDecimal paidAmount;
    private BigDecimal outstandingAmount;
    private String status;
    private String remark;
    private Integer tenantId;
    @TableLogic private Integer delFlag;
}
