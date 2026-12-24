package org.jeecg.modules.supermarket.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.supermarket.dto.PurchaseOrderDetail;
import org.jeecg.modules.supermarket.dto.PurchaseOrderRequest;
import org.jeecg.modules.supermarket.dto.StockInRequest;
import org.jeecg.modules.supermarket.entity.PurchaseOrder;
import org.jeecg.modules.supermarket.entity.StockIn;

public interface PurchaseService extends IService<PurchaseOrder> {
    IPage<PurchaseOrder> pageOrders(Page<PurchaseOrder> page, PurchaseOrder filter);
    PurchaseOrderDetail detail(String id);
    String saveDraft(PurchaseOrderRequest request);
    void submit(String id);
    void cancel(String id);
    StockIn receive(StockInRequest request, String operator);
    void auditStockIn(String stockInId, String operator);
}
