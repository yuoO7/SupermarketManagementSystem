package org.jeecg.modules.supermarket.dto;
import lombok.Data; import java.math.BigDecimal; import java.time.LocalDate;
@Data public class InventorySummary { private String productId; private String productName; private String barcode; private String categoryId; private BigDecimal warningStock; private BigDecimal totalQuantity; private BigDecimal inventoryAmount; private Integer batchCount; private LocalDate nearestExpiryDate; private String warningType; }
