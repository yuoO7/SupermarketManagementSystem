package org.jeecg.modules.supermarket.service.impl;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.IdWorker;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.MemberAdjustmentRequest;
import org.jeecg.modules.supermarket.dto.MemberConsumptionSummary;
import org.jeecg.modules.supermarket.entity.*;
import org.jeecg.modules.supermarket.mapper.*;
import org.jeecg.modules.supermarket.service.MemberService;
import org.jeecg.modules.supermarket.service.ReferenceGuard;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
@Service
public class MemberServiceImpl extends ServiceImpl<MemberMapper, Member> implements MemberService {
    private final ReferenceGuard guard;
    private final SaleOutOrderMapper saleMapper;
    private final SaleReturnOrderMapper returnMapper;
    private final MemberBalanceFlowMapper balanceFlowMapper;
    private final MemberPointsFlowMapper pointsFlowMapper;

    public MemberServiceImpl(ReferenceGuard guard,
            SaleOutOrderMapper saleMapper,
            SaleReturnOrderMapper returnMapper,
            MemberBalanceFlowMapper balanceFlowMapper,
            MemberPointsFlowMapper pointsFlowMapper) {
        this.guard = guard;
        this.saleMapper = saleMapper;
        this.returnMapper = returnMapper;
        this.balanceFlowMapper = balanceFlowMapper;
        this.pointsFlowMapper = pointsFlowMapper;
    }

    @Override
    @Transactional
    public void saveChecked(Member value) {
        validate(value);
        ensureMobile(value);
        value.setMemberNo(nextMemberNo());
        value.setBalance(java.math.BigDecimal.ZERO);
        value.setPoints(0);
        value.setTotalConsumption(java.math.BigDecimal.ZERO);
        save(value);
    }

    @Override
    @Transactional
    public void updateChecked(Member value) {
        validate(value);
        ensureMobile(value);
        Member current = getById(value.getId());
        if (current == null)
            throw new JeecgBootException("会员不存在或已删除");
        value.setMemberNo(current.getMemberNo());
        value.setBalance(current.getBalance());
        value.setPoints(current.getPoints());
        value.setTotalConsumption(current.getTotalConsumption());
        if (!updateById(value))
            throw new JeecgBootException("会员不存在或已删除");
    }

    @Override
    public void deleteSafely(String id) {
        if (guard.memberUsed(id))
            throw new JeecgBootException("会员已被业务单据使用，请停用，不能删除");
        if (!removeById(id))
            throw new JeecgBootException("会员不存在或已删除");
    }

    @Override
    public IPage<SaleOutOrder> consumptionRecords(Page<SaleOutOrder> page, String memberId) {
        requireMember(memberId);
        return saleMapper.selectPage(page,
                new LambdaQueryWrapper<SaleOutOrder>()
                        .eq(SaleOutOrder::getMemberId, memberId)
                        .eq(SaleOutOrder::getStatus, "COMPLETED")
                        .orderByDesc(SaleOutOrder::getSaleTime));
    }

    @Override
    public MemberConsumptionSummary consumptionSummary(String memberId) {
        requireMember(memberId);
        List<SaleOutOrder> sales = saleMapper.selectList(new LambdaQueryWrapper<SaleOutOrder>()
                        .eq(SaleOutOrder::getMemberId, memberId)
                        .eq(SaleOutOrder::getStatus, "COMPLETED"));
        List<SaleReturnOrder> returns = returnMapper.selectList(new LambdaQueryWrapper<SaleReturnOrder>()
                        .eq(SaleReturnOrder::getMemberId, memberId)
                        .eq(SaleReturnOrder::getStatus, "COMPLETED"));
        BigDecimal gross = sales.stream()
                                   .map(SaleOutOrder::getTotalAmount)
                                   .filter(Objects::nonNull)
                                   .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal refunded = returns.stream()
                                      .map(SaleReturnOrder::getRefundAmount)
                                      .filter(Objects::nonNull)
                                      .reduce(BigDecimal.ZERO, BigDecimal::add);
        MemberConsumptionSummary result = new MemberConsumptionSummary();
        result.setOrderCount((long) sales.size());
        result.setGrossConsumption(gross);
        result.setReturnAmount(refunded);
        result.setNetConsumption(gross.subtract(refunded));
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adjust(MemberAdjustmentRequest request, String operator) {
        if (request == null || !StringUtils.hasText(request.getMemberId()))
            throw new JeecgBootException("会员不能为空");
        if (!StringUtils.hasText(request.getReason()))
            throw new JeecgBootException("人工调整必须填写原因");
        BigDecimal balanceChange =
                request.getBalanceChange() == null ? BigDecimal.ZERO : request.getBalanceChange();
        int pointsChange = request.getPointsChange() == null ? 0 : request.getPointsChange();
        if (balanceChange.signum() == 0 && pointsChange == 0)
            throw new JeecgBootException("余额或积分调整值至少一项不能为零");
        Member member = baseMapper.selectForUpdate(request.getMemberId());
        if (member == null)
            throw new JeecgBootException("会员不存在");
        BigDecimal nextBalance = zero(member.getBalance()).add(balanceChange);
        int nextPoints = (member.getPoints() == null ? 0 : member.getPoints()) + pointsChange;
        if (nextBalance.signum() < 0)
            throw new JeecgBootException("调整后余额不能为负数");
        if (nextPoints < 0)
            throw new JeecgBootException("调整后积分不能为负数");
        Date now = new Date();
        if (balanceChange.signum() != 0) {
            MemberBalanceFlow flow = new MemberBalanceFlow();
            flow.setId(IdWorker.getIdStr());
            flow.setFlowNo(number("MB"));
            flow.setMemberId(member.getId());
            flow.setBusinessType("ADJUST");
            flow.setBusinessId(flow.getId());
            flow.setAmountChange(balanceChange);
            flow.setBalanceAfter(nextBalance);
            flow.setOccurredTime(now);
            flow.setOperator(operator);
            flow.setRemark(request.getReason());
            flow.setTenantId(member.getTenantId());
            balanceFlowMapper.insert(flow);
        }
        if (pointsChange != 0) {
            MemberPointsFlow flow = new MemberPointsFlow();
            flow.setId(IdWorker.getIdStr());
            flow.setFlowNo(number("MP"));
            flow.setMemberId(member.getId());
            flow.setBusinessType("ADJUST");
            flow.setBusinessId(flow.getId());
            flow.setPointsChange(pointsChange);
            flow.setPointsAfter(nextPoints);
            flow.setOccurredTime(now);
            flow.setOperator(operator);
            flow.setRemark(request.getReason());
            flow.setTenantId(member.getTenantId());
            pointsFlowMapper.insert(flow);
        }
        member.setBalance(nextBalance);
        member.setPoints(nextPoints);
        baseMapper.updateById(member);
    }

    @Override
    public Map<String, Object> flows(String memberId) {
        requireMember(memberId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("balanceFlows",
                balanceFlowMapper.selectList(new LambdaQueryWrapper<MemberBalanceFlow>()
                                .eq(MemberBalanceFlow::getMemberId, memberId)
                                .orderByDesc(MemberBalanceFlow::getOccurredTime)));
        result.put("pointsFlows",
                pointsFlowMapper.selectList(new LambdaQueryWrapper<MemberPointsFlow>()
                                .eq(MemberPointsFlow::getMemberId, memberId)
                                .orderByDesc(MemberPointsFlow::getOccurredTime)));
        return result;
    }

    private Member requireMember(String id) {
        Member m = getById(id);
        if (m == null)
            throw new JeecgBootException("会员不存在");
        return m;
    }

    private BigDecimal zero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String number(String prefix) {
        return prefix + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)
                + IdWorker.getIdStr().substring(10);
    }

    private String nextMemberNo() {
        String max = baseMapper.maxMemberNo();
        int next = 1;
        if (max != null && max.matches("HY\\d+")) {
            try {
                next = Integer.parseInt(max.substring(2)) + 1;
            } catch (NumberFormatException ignored) {
            }
        }
        return String.format("HY%04d", next);
    }

    private void validate(Member value) {
        if (!StringUtils.hasText(value.getMobile()))
            throw new JeecgBootException("手机号不能为空");
        if (!value.getMobile().matches("^1\\d{10}$"))
            throw new JeecgBootException("手机号格式不正确");
    }

    private void ensureMobile(Member value) {
        long count = lambdaQuery()
                             .eq(Member::getMobile, value.getMobile())
                             .ne(StringUtils.hasText(value.getId()), Member::getId, value.getId())
                             .count();
        if (count > 0)
            throw new JeecgBootException("会员手机号已存在");
    }
}
