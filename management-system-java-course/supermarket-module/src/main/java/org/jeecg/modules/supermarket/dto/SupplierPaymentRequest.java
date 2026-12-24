package org.jeecg.modules.supermarket.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.Date;

@Data
public class SupplierPaymentRequest {
    private String payableId; private BigDecimal paymentAmount; private Date paymentDate;
    private String paymentMethod; private String referenceNo; private String remark;
}
