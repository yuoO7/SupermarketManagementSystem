package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class MemberAdjustmentRequest {
    private String memberId;
    private BigDecimal balanceChange;
    private Integer pointsChange;
    private String reason;
}
