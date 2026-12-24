package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

import java.math.BigDecimal;

@Data
@TableName("sm_product")
@EqualsAndHashCode(callSuper = true)
public class Product extends JeecgEntity {
    private String productCode;
    private String barcode;
    private String productName;
    private String categoryId;
    private String defaultSupplierId;
    private String specification;
    private String unit;
    private BigDecimal purchasePrice;
    private BigDecimal salePrice;
    private BigDecimal memberPrice;
    private Integer shelfLifeDays;
    private BigDecimal warningStock;
    private Integer status;
    private String remark;
    private Integer tenantId;
    @TableLogic
    private Integer delFlag;
}
