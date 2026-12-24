package org.jeecg.modules.supermarket.service;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.supermarket.entity.ProductCategory;
public interface ProductCategoryService extends IService<ProductCategory> { void saveChecked(ProductCategory value); void updateChecked(ProductCategory value); void deleteSafely(String id); }
