package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.Supplier;
@Mapper
public interface SupplierMapper extends BaseMapper<Supplier> {
 @Select("select coalesce(max(supplier_code), 'SUP000') from sm_supplier where supplier_code like 'SUP%'") String maxSupplierCode();
}
