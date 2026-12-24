package org.jeecg.modules.supermarket.service.impl;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.entity.Product;
import org.jeecg.modules.supermarket.mapper.ProductMapper;
import org.jeecg.modules.supermarket.service.ProductService;
import org.jeecg.modules.supermarket.service.ReferenceGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.math.BigDecimal;
@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {
    private final ReferenceGuard guard;

    public ProductServiceImpl(ReferenceGuard guard) {
        this.guard = guard;
    }

    @Override
    @Transactional
    public void saveChecked(Product value) {
        validate(value);
        ensureBarcode(value);
        value.setProductCode(nextProductCode());
        save(value);
    }

    @Override
    @Transactional
    public void updateChecked(Product value) {
        validate(value);
        ensureBarcode(value);
        Product current = getById(value.getId());
        if (current == null)
            throw new JeecgBootException("商品不存在或已删除");
        value.setProductCode(current.getProductCode());
        if (!updateById(value))
            throw new JeecgBootException("商品不存在或已删除");
    }

    @Override
    public void deleteSafely(String id) {
        if (guard.productUsed(id))
            throw new JeecgBootException("商品已被业务单据使用，请停用，不能删除");
        if (!removeById(id))
            throw new JeecgBootException("商品不存在或已删除");
    }

    private void ensureBarcode(Product value) {
        long count = lambdaQuery()
                             .eq(Product::getBarcode, value.getBarcode())
                             .ne(StringUtils.hasText(value.getId()), Product::getId, value.getId())
                             .count();
        if (count > 0)
            throw new JeecgBootException("商品条码已存在");
    }

    private void validate(Product v) {
        if (!StringUtils.hasText(v.getBarcode()))
            throw new JeecgBootException("商品条码不能为空");
        nonNegative(v.getPurchasePrice(), "参考进价");
        nonNegative(v.getSalePrice(), "零售价");
        nonNegative(v.getMemberPrice(), "会员价");
        nonNegative(v.getWarningStock(), "预警库存");
        if (v.getShelfLifeDays() != null && v.getShelfLifeDays() < 0)
            throw new JeecgBootException("保质期天数不能为负数");
    }

    private void nonNegative(BigDecimal v, String name) {
        if (v != null && v.signum() < 0)
            throw new JeecgBootException(name + "不能为负数");
    }

    private String nextProductCode() {
        String max = baseMapper.maxProductCode();
        int next = 1;
        if (max != null && max.matches("SP\\d+")) {
            try {
                next = Integer.parseInt(max.substring(2)) + 1;
            } catch (NumberFormatException ignored) {
            }
        }
        return String.format("SP%04d", next);
    }
}
