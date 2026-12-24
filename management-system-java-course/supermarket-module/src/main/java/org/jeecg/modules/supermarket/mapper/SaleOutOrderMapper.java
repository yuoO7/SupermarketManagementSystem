package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.SaleOutOrder;
public interface SaleOutOrderMapper extends BaseMapper<SaleOutOrder> {
 @Select("select * from sm_sale_out_order where id=#{id} and del_flag=0 for update") SaleOutOrder selectForUpdate(@Param("id") String id);
}
