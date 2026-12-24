package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.InventoryLedger;
import java.util.List;
public interface InventoryLedgerMapper extends BaseMapper<InventoryLedger> {
 @Select("select * from sm_inventory_ledger where business_type='SALE_OUT' and business_id=#{orderId} and product_id=#{productId} and del_flag=0 order by occurred_time asc, id asc")
 List<InventoryLedger> selectSaleAllocations(@Param("orderId") String orderId,@Param("productId") String productId);
}
