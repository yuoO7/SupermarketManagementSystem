package org.jeecg.modules.supermarket.entity;
import com.baomidou.mybatisplus.annotation.*; import lombok.*; import org.jeecg.common.system.base.entity.JeecgEntity; import java.time.LocalDate; import java.util.Date;
@Data @TableName("sm_stocktake") @EqualsAndHashCode(callSuper=true)
public class Stocktake extends JeecgEntity { private String stocktakeNo; private LocalDate stocktakeDate; private String scopeType; private String scopeValue; private String status; private String countedBy; private String approvedBy; private Date approvedTime; private String remark; private Integer tenantId; @TableLogic private Integer delFlag; }
