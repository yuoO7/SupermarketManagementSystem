package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;

@Data
@TableName("sm_supplier")
@EqualsAndHashCode(callSuper = true)
public class Supplier extends JeecgEntity {
    private String supplierCode;
    private String supplierName;
    private String contactName;
    private String contactPhone;
    private String address;
    private String bankName;
    private String bankAccount;
    private Integer creditDays;
    private Integer status;
    private String remark;
    private Integer tenantId;
    @TableLogic
    private Integer delFlag;
}
