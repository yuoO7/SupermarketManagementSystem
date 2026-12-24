package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.supermarket.entity.PurchaseOrderItem;
public interface PurchaseOrderItemMapper extends BaseMapper<PurchaseOrderItem> {
    @Delete("delete from sm_purchase_order_item where purchase_order_id=#{purchaseOrderId}")
    int deleteByPurchaseOrderIdPhysical(@Param("purchaseOrderId") String purchaseOrderId);
}
