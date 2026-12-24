package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

@Data
@TableName("sm_product_category")
@EqualsAndHashCode(callSuper = true)
public class ProductCategory extends JeecgEntity {
    private String parentId;
    private String categoryCode;
    private String categoryName;
    private Integer sortNo;
    private Integer status;
    private String remark;
    private Integer tenantId;
    @TableLogic
    private Integer delFlag;
}
