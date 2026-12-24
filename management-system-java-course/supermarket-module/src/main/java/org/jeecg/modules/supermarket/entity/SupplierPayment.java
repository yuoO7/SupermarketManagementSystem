package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;
import java.math.BigDecimal;
import java.util.Date;

@Data @TableName("sm_supplier_payment") @EqualsAndHashCode(callSuper = true)
public class SupplierPayment extends JeecgEntity {
    private String paymentNo; private String supplierId; private String payableId; private Date paymentDate;
    private BigDecimal paymentAmount; private String paymentMethod; private String referenceNo; private String status;
    private String operator; private String remark; private Integer tenantId; @TableLogic private Integer delFlag;
}
