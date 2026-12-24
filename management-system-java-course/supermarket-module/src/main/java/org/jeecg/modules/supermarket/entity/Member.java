package org.jeecg.modules.supermarket.entity;

import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.jeecg.common.system.base.entity.JeecgEntity;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.util.Date;

@Data
@TableName("sm_member")
@EqualsAndHashCode(callSuper = true)
public class Member extends JeecgEntity {
    private String memberNo;
    private String memberName;
    private String mobile;
    private Integer gender;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private Date birthday;
    private BigDecimal balance;
    private Integer points;
    private BigDecimal totalConsumption;
    private Integer status;
    private String remark;
    private Integer tenantId;
    @TableLogic
    private Integer delFlag;
}
