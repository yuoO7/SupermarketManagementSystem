package org.jeecg.modules.supermarket.service;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.supermarket.entity.Product;
public interface ProductService extends IService<Product> { void saveChecked(Product value); void updateChecked(Product value); void deleteSafely(String id); }
