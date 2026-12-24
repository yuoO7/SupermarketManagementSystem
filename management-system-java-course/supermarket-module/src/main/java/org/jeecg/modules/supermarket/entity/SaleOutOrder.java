package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;
import java.math.BigDecimal;
import java.util.Date;

@Data @TableName("sm_sale_out_order") @EqualsAndHashCode(callSuper = true)
public class SaleOutOrder extends JeecgEntity {
    private String orderNo; private String memberId; private Date saleTime;
    private BigDecimal totalQuantity; private BigDecimal totalAmount; private String status;
    private String completedBy; private Date completedTime; private String remark; private Integer tenantId;
    @TableField(exist = false) private String returnStatus;
    @TableLogic private Integer delFlag;
}
