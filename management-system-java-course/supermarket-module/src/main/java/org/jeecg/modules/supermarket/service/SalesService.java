package org.jeecg.modules.supermarket.service;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.supermarket.dto.*;
import org.jeecg.modules.supermarket.entity.SaleOutOrder;
import org.jeecg.modules.supermarket.entity.SaleReturnOrder;
public interface SalesService extends IService<SaleOutOrder> {
 IPage<SaleOutOrder> pageOrders(Page<SaleOutOrder> page,SaleOutOrder filter);
 SaleOrderDetail detail(String id); String saveDraft(SaleOrderRequest request,boolean canChangePrice,String operator); void submit(String id);
 void audit(String id,String operator); void reject(String id,String operator,String reason);
 IPage<SaleReturnOrder> pageReturns(Page<SaleReturnOrder> page,String saleOutOrderId);
 SaleReturnDetail returnDetail(String id); String saveReturnDraft(SaleReturnRequest request);
 void submitReturn(String id); void auditReturn(String id,String operator); void rejectReturn(String id,String operator,String reason);
}
