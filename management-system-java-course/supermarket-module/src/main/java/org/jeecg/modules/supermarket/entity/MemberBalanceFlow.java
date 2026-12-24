package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;
import java.math.BigDecimal;
import java.util.Date;

@Data @TableName("sm_member_balance_flow") @EqualsAndHashCode(callSuper = true)
public class MemberBalanceFlow extends JeecgEntity {
    private String flowNo; private String memberId; private String businessType; private String businessId;
    private BigDecimal amountChange; private BigDecimal balanceAfter; private Date occurredTime;
    private String operator; private String remark; private Integer tenantId; @TableLogic private Integer delFlag;
}
