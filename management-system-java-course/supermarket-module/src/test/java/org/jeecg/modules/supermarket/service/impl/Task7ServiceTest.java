package org.jeecg.modules.supermarket.service.impl;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.MemberAdjustmentRequest;
import org.jeecg.modules.supermarket.dto.SupplierPaymentRequest;
import org.jeecg.modules.supermarket.entity.*;
import org.jeecg.modules.supermarket.mapper.*;
import org.jeecg.modules.supermarket.service.ReferenceGuard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Task7ServiceTest {
    @Mock
    private ReferenceGuard guard;
    @Mock
    private MemberMapper memberMapper;
    @Mock
    private SaleOutOrderMapper saleMapper;
    @Mock
    private SaleReturnOrderMapper returnMapper;
    @Mock
    private MemberBalanceFlowMapper balanceFlowMapper;
    @Mock
    private MemberPointsFlowMapper pointsFlowMapper;
    @Mock
    private SupplierMapper supplierMapper;
    @Mock
    private SupplierPayableMapper payableMapper;
    @Mock
    private SupplierPaymentMapper paymentMapper;
    private MemberServiceImpl memberService;
    private SupplierServiceImpl supplierService;

    @BeforeEach
    void setUp() {
        memberService =
                new MemberServiceImpl(guard, saleMapper, returnMapper, balanceFlowMapper, pointsFlowMapper);
        ReflectionTestUtils.setField(memberService, "baseMapper", memberMapper);
        supplierService = new SupplierServiceImpl(guard, payableMapper, paymentMapper);
        ReflectionTestUtils.setField(supplierService, "baseMapper", supplierMapper);
    }

    @Test
    void memberAdjustmentWritesImmutableBalanceAndPointsFlows() {
        Member member = member("M1", "100.00", 20);
        when(memberMapper.selectForUpdate("M1")).thenReturn(member);
        MemberAdjustmentRequest request = adjustment("M1", "-30.00", 5, "处理线下登记差错");

        memberService.adjust(request, "manager");

        assertThat(member.getBalance()).isEqualByComparingTo("70.00");
        assertThat(member.getPoints()).isEqualTo(25);
        ArgumentCaptor<MemberBalanceFlow> balance = ArgumentCaptor.forClass(MemberBalanceFlow.class);
        ArgumentCaptor<MemberPointsFlow> points = ArgumentCaptor.forClass(MemberPointsFlow.class);
        verify(balanceFlowMapper).insert(balance.capture());
        verify(pointsFlowMapper).insert(points.capture());
        assertThat(balance.getValue().getAmountChange()).isEqualByComparingTo("-30.00");
        assertThat(balance.getValue().getBalanceAfter()).isEqualByComparingTo("70.00");
        assertThat(points.getValue().getPointsAfter()).isEqualTo(25);
        assertThat(balance.getValue().getRemark()).isEqualTo("处理线下登记差错");
        assertThat(balance.getValue().getOperator()).isEqualTo("manager");
        verify(memberMapper).updateById(member);
    }

    @Test
    void memberAdjustmentRejectsMissingReasonAndNegativeResult() {
        assertThatThrownBy(() -> memberService.adjust(adjustment("M1", "1.00", 0, " "), "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("原因");
        when(memberMapper.selectForUpdate("M1")).thenReturn(member("M1", "10.00", 2));
        assertThatThrownBy(() -> memberService.adjust(adjustment("M1", "-11.00", 0, "扣减"), "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("余额不能为负数");
        verifyNoInteractions(balanceFlowMapper, pointsFlowMapper);
    }

    @Test
    void paymentRegistrationUpdatesPaidAndOutstandingAmounts() {
        SupplierPayable payable = payable("AP1", "100.00", "20.00", "80.00");
        when(payableMapper.selectForUpdate("AP1")).thenReturn(payable);

        supplierService.registerPayment(payment("AP1", "30.00"), "manager");

        assertThat(payable.getPaidAmount()).isEqualByComparingTo("50.00");
        assertThat(payable.getOutstandingAmount()).isEqualByComparingTo("50.00");
        assertThat(payable.getStatus()).isEqualTo("PARTIAL");
        verify(paymentMapper).insert(any(SupplierPayment.class));
        verify(payableMapper).updateById(payable);
    }

    @Test
    void paymentRegistrationRejectsOverpayment() {
        when(payableMapper.selectForUpdate("AP1")).thenReturn(payable("AP1", "100.00", "20.00", "80.00"));
        assertThatThrownBy(() -> supplierService.registerPayment(payment("AP1", "80.01"), "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("不能超过未付金额");
        verify(paymentMapper, never()).insert(any(SupplierPayment.class));
    }

    @Test
    void voidPaymentKeepsHistoricalAmountAndRestoresOutstanding() {
        SupplierPayment payment = new SupplierPayment();
        payment.setId("P1");
        payment.setPayableId("AP1");
        payment.setPaymentAmount(new BigDecimal("30.00"));
        payment.setStatus("COMPLETED");
        when(paymentMapper.selectById("P1")).thenReturn(payment);
        when(paymentMapper.selectForUpdate("P1")).thenReturn(payment);
        SupplierPayable payable = payable("AP1", "100.00", "50.00", "50.00");
        when(payableMapper.selectForUpdate("AP1")).thenReturn(payable);

        supplierService.voidPayment("P1", "凭证录入错误", "manager");

        assertThat(payment.getPaymentAmount()).isEqualByComparingTo("30.00");
        assertThat(payment.getStatus()).isEqualTo("VOIDED");
        assertThat(payment.getRemark()).contains("凭证录入错误").contains("manager");
        assertThat(payable.getPaidAmount()).isEqualByComparingTo("20.00");
        assertThat(payable.getOutstandingAmount()).isEqualByComparingTo("80.00");
    }

    @Test
    void voidPaymentCannotBeRepeated() {
        SupplierPayment payment = new SupplierPayment();
        payment.setId("P1");
        payment.setPayableId("AP1");
        payment.setStatus("VOIDED");
        when(paymentMapper.selectById("P1")).thenReturn(payment);
        when(payableMapper.selectForUpdate("AP1")).thenReturn(payable("AP1", "100.00", "20.00", "80.00"));
        when(paymentMapper.selectForUpdate("P1")).thenReturn(payment);
        assertThatThrownBy(() -> supplierService.voidPayment("P1", "再次作废", "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("只有已完成付款可以作废");
        verify(payableMapper, never()).updateById(any(SupplierPayable.class));
    }

    private Member member(String id, String balance, int points) {
        Member value = new Member();
        value.setId(id);
        value.setBalance(new BigDecimal(balance));
        value.setPoints(points);
        value.setTenantId(0);
        return value;
    }

    private MemberAdjustmentRequest adjustment(String id, String balance, int points, String reason) {
        MemberAdjustmentRequest value = new MemberAdjustmentRequest();
        value.setMemberId(id);
        value.setBalanceChange(new BigDecimal(balance));
        value.setPointsChange(points);
        value.setReason(reason);
        return value;
    }

    private SupplierPayable payable(String id, String total, String paid, String outstanding) {
        SupplierPayable value = new SupplierPayable();
        value.setId(id);
        value.setSupplierId("S1");
        value.setPayableAmount(new BigDecimal(total));
        value.setPaidAmount(new BigDecimal(paid));
        value.setOutstandingAmount(new BigDecimal(outstanding));
        value.setStatus("UNPAID");
        value.setTenantId(0);
        return value;
    }

    private SupplierPaymentRequest payment(String id, String amount) {
        SupplierPaymentRequest value = new SupplierPaymentRequest();
        value.setPayableId(id);
        value.setPaymentAmount(new BigDecimal(amount));
        value.setPaymentMethod("BANK");
        return value;
    }
}
