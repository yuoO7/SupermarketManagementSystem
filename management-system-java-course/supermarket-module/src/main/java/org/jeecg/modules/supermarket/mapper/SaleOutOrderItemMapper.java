package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.supermarket.entity.SaleOutOrderItem;
public interface SaleOutOrderItemMapper extends BaseMapper<SaleOutOrderItem> {
 @Delete("delete from sm_sale_out_order_item where sale_out_order_id=#{id}") int deleteByOrderIdPhysical(@Param("id") String id);
}
