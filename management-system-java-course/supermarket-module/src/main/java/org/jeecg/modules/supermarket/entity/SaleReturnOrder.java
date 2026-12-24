package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;
import java.math.BigDecimal;
import java.util.Date;

@Data @TableName("sm_sale_return_order") @EqualsAndHashCode(callSuper = true)
public class SaleReturnOrder extends JeecgEntity {
    private String returnNo; private String saleOutOrderId; private String memberId; private Date returnTime;
    private BigDecimal totalQuantity; private BigDecimal refundAmount; private String status;
    private String completedBy; private Date completedTime; private String remark; private Integer tenantId;
    @TableLogic private Integer delFlag;
}
