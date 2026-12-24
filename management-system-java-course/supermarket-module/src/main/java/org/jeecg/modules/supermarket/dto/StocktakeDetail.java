package org.jeecg.modules.supermarket.dto;
import lombok.*; import org.jeecg.modules.supermarket.entity.*; import java.util.List;
@Data @AllArgsConstructor public class StocktakeDetail { private Stocktake stocktake; private List<StocktakeItem> items; private StockAdjustment adjustment; private List<StockAdjustmentItem> adjustmentItems; }
