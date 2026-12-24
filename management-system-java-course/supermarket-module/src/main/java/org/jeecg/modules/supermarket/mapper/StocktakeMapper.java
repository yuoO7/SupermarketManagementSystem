package org.jeecg.modules.supermarket.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper; import org.apache.ibatis.annotations.Select; import org.jeecg.modules.supermarket.entity.Stocktake;
public interface StocktakeMapper extends BaseMapper<Stocktake> { @Select("select * from sm_stocktake where id=#{id} and del_flag=0 for update") Stocktake selectForUpdate(String id); }
