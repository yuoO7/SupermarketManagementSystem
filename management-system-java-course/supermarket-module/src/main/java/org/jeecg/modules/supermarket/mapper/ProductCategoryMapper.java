package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.supermarket.entity.ProductCategory;
@Mapper
public interface ProductCategoryMapper extends BaseMapper<ProductCategory> {
 @Select("select coalesce(max(category_code), 'FL000') from sm_product_category where category_code like 'FL%'") String maxCategoryCode();
}
