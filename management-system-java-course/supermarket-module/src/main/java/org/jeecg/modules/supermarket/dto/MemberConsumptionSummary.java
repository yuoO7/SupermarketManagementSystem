package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class MemberConsumptionSummary {
    private Long orderCount; private BigDecimal grossConsumption; private BigDecimal returnAmount; private BigDecimal netConsumption;
}
