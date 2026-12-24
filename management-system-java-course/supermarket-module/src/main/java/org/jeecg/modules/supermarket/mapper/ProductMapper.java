package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.Product;
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
 @Select("select coalesce(max(product_code), 'SP0000') from sm_product where product_code like 'SP%'") String maxProductCode();
}
