package org.jeecg.modules.supermarket.service.impl;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.entity.ProductCategory;
import org.jeecg.modules.supermarket.mapper.ProductCategoryMapper;
import org.jeecg.modules.supermarket.service.ProductCategoryService;
import org.jeecg.modules.supermarket.service.ReferenceGuard;
import org.springframework.stereotype.Service;
@Service
public class ProductCategoryServiceImpl
        extends ServiceImpl<ProductCategoryMapper, ProductCategory> implements ProductCategoryService {
    private final ReferenceGuard guard;

    public ProductCategoryServiceImpl(ReferenceGuard guard) {
        this.guard = guard;
    }

    @Override
    public void saveChecked(ProductCategory value) {
        value.setCategoryCode(nextCategoryCode());
        save(value);
    }

    @Override
    public void updateChecked(ProductCategory value) {
        ProductCategory current = getById(value.getId());
        if (current == null)
            throw new JeecgBootException("分类不存在或已删除");
        value.setCategoryCode(current.getCategoryCode());
        if (!updateById(value))
            throw new JeecgBootException("分类不存在或已删除");
    }

    @Override
    public void deleteSafely(String id) {
        if (guard.categoryUsed(id))
            throw new JeecgBootException("分类已被商品使用，请停用，不能删除");
        if (!removeById(id))
            throw new JeecgBootException("分类不存在或已删除");
    }

    private String nextCategoryCode() {
        String max = baseMapper.maxCategoryCode();
        int next = 1;
        if (max != null && max.matches("FL\\d+")) {
            try {
                next = Integer.parseInt(max.substring(2)) + 1;
            } catch (NumberFormatException ignored) {
            }
        }
        return String.format("FL%03d", next);
    }
}
