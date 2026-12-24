package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.SupplierPayable;
@Mapper public interface SupplierPayableMapper extends BaseMapper<SupplierPayable> {
 @Select("select * from sm_supplier_payable where id=#{id} and del_flag=0 for update") SupplierPayable selectForUpdate(@Param("id") String id);
}
