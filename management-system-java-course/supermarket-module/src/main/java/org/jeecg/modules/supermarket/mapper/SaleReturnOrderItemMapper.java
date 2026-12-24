package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.SaleReturnOrderItem;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
public interface SaleReturnOrderItemMapper extends BaseMapper<SaleReturnOrderItem> {
 @Delete("delete from sm_sale_return_order_item where sale_return_order_id=#{id}") int deleteByOrderIdPhysical(@Param("id") String id);
 @Select("select oi.sale_out_order_id as saleOutOrderId, sum(ri.return_quantity) as returnedQuantity from sm_sale_return_order_item ri join sm_sale_out_order_item oi on oi.id=ri.sale_out_order_item_id join sm_sale_return_order ro on ro.id=ri.sale_return_order_id where ro.status in ('SUBMITTED','COMPLETED') and ro.del_flag=0 group by oi.sale_out_order_id")
 List<Map<String,Object>> sumReturnedBySaleOrder();
}
