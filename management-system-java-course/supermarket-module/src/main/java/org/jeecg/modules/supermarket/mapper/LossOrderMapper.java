package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import org.apache.ibatis.annotations.*; import org.jeecg.modules.supermarket.entity.LossOrder;
public interface LossOrderMapper extends BaseMapper<LossOrder> { @Select("select * from sm_loss_order where id=#{id} and del_flag=0 for update") LossOrder selectForUpdate(String id); }
