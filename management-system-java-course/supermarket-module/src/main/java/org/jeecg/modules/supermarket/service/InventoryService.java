package org.jeecg.modules.supermarket.service;
import com.baomidou.mybatisplus.core.metadata.IPage; import com.baomidou.mybatisplus.extension.plugins.pagination.Page; import org.jeecg.modules.supermarket.dto.*; import org.jeecg.modules.supermarket.entity.*; import java.util.List;
public interface InventoryService {
 IPage<InventorySummary> summaries(Page<InventorySummary> page,String keyword,String categoryId,String warningType,int expiryDays);
 List<InventoryBatchView> batches(String productId,String keyword,String warningType,int expiryDays);
 IPage<LossOrder> losses(Page<LossOrder> page,String status); LossOrderDetail lossDetail(String id); String saveLoss(LossOrderRequest request); void submitLoss(String id); void auditLoss(String id,String operator); void rejectLoss(String id,String operator,String reason);
 IPage<Stocktake> stocktakes(Page<Stocktake> page,String status); StocktakeDetail stocktakeDetail(String id); String createStocktake(StocktakeRequest request,String operator); void saveCounts(String id,StocktakeRequest request,String operator); void submitStocktake(String id); void auditStocktake(String id,String operator); void cancelStocktake(String id);
}
