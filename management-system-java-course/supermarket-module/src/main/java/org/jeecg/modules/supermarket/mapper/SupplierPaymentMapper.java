package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.SupplierPayment;
@Mapper public interface SupplierPaymentMapper extends BaseMapper<SupplierPayment> {
 @Select("select * from sm_supplier_payment where id=#{id} and del_flag=0 for update") SupplierPayment selectForUpdate(@Param("id") String id);
}
