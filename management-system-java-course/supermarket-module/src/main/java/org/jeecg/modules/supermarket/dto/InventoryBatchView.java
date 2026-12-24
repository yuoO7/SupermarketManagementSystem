package org.jeecg.modules.supermarket.dto;
import lombok.Data; import java.math.BigDecimal; import java.time.LocalDate;
@Data public class InventoryBatchView { private String id; private String productId; private String productName; private String barcode; private String batchNo; private LocalDate productionDate; private LocalDate expiryDate; private BigDecimal unitCost; private BigDecimal availableQuantity; private BigDecimal inventoryAmount; private Long daysToExpiry; private String warningType; }
