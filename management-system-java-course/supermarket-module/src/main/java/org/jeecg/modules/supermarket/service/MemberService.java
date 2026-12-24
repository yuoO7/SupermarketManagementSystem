package org.jeecg.modules.supermarket.service;
import com.baomidou.mybatisplus.extension.service.IService;
import org.jeecg.modules.supermarket.entity.Member;
import org.jeecg.modules.supermarket.dto.MemberAdjustmentRequest;
import org.jeecg.modules.supermarket.dto.MemberConsumptionSummary;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.jeecg.modules.supermarket.entity.SaleOutOrder;
import java.util.Map;
public interface MemberService extends IService<Member> {
 void saveChecked(Member value); void updateChecked(Member value); void deleteSafely(String id);
 IPage<SaleOutOrder> consumptionRecords(Page<SaleOutOrder> page,String memberId);
 MemberConsumptionSummary consumptionSummary(String memberId);
 void adjust(MemberAdjustmentRequest request,String operator);
 Map<String,Object> flows(String memberId);
}
