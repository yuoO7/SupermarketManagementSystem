package org.jeecg.modules.supermarket.service.impl;

import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.SaleOrderRequest;
import org.jeecg.modules.supermarket.entity.*;
import org.jeecg.modules.supermarket.mapper.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SalesServiceImplTest {
    private SaleOutOrderMapper orderMapper;
    private SaleOutOrderItemMapper itemMapper;
    private InventoryBatchMapper batchMapper;
    private InventoryLedgerMapper ledgerMapper;
    private ProductMapper productMapper;
    private MemberMapper memberMapper;
    private SalesServiceImpl service;

    @BeforeEach
    void setUp() {
        orderMapper = mock(SaleOutOrderMapper.class);
        itemMapper = mock(SaleOutOrderItemMapper.class);
        batchMapper = mock(InventoryBatchMapper.class);
        ledgerMapper = mock(InventoryLedgerMapper.class);
        productMapper = mock(ProductMapper.class);
        memberMapper = mock(MemberMapper.class);
        service = new SalesServiceImpl(itemMapper, mock(SaleReturnOrderMapper.class),
                mock(SaleReturnOrderItemMapper.class), productMapper, memberMapper, batchMapper,
                ledgerMapper);
        ReflectionTestUtils.setField(service, "baseMapper", orderMapper);
    }

    @Test
    void shortageMustFailBeforeAnyBatchIsChanged() {
        SaleOutOrder order = order("SUBMITTED");
        SaleOutOrderItem first = line("I1", "P1", "2");
        SaleOutOrderItem second = line("I2", "P2", "3");
        when(orderMapper.selectForUpdate("SO1")).thenReturn(order);
        when(itemMapper.selectList(any())).thenReturn(List.of(first, second));
        when(batchMapper.selectFefoForUpdate(0, "P1"))
                .thenReturn(List.of(batch("B1", "P1", "10", "2026-12-01")));
        when(batchMapper.selectFefoForUpdate(0, "P2"))
                .thenReturn(List.of(batch("B2", "P2", "1", "2026-12-02")));
        when(productMapper.selectById("P2")).thenReturn(product("P2", "缺货商品", "10", "8"));

        assertThatThrownBy(() -> service.audit("SO1", "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("库存不足");
        verify(batchMapper, never()).updateById(any(InventoryBatch.class));
        verify(ledgerMapper, never()).insert(any(InventoryLedger.class));
        verify(orderMapper, never()).updateById(any(SaleOutOrder.class));
    }

    @Test
    void auditMustDeductFefoBatchesAndCreateLedger() {
        SaleOutOrder order = order("SUBMITTED");
        SaleOutOrderItem line = line("I1", "P1", "5");
        InventoryBatch early = batch("B1", "P1", "2", "2026-12-01"),
                       later = batch("B2", "P1", "10", "2027-01-01");
        when(orderMapper.selectForUpdate("SO1")).thenReturn(order);
        when(itemMapper.selectList(any())).thenReturn(List.of(line));
        when(batchMapper.selectFefoForUpdate(0, "P1")).thenReturn(List.of(early, later));
        when(batchMapper.sumAvailable(0, "P1")).thenReturn(new BigDecimal("7"));

        service.audit("SO1", "manager");

        assertThat(early.getAvailableQuantity()).isEqualByComparingTo("0");
        assertThat(later.getAvailableQuantity()).isEqualByComparingTo("7");
        verify(batchMapper, times(2)).updateById(any(InventoryBatch.class));
        verify(ledgerMapper, times(2)).insert(any(InventoryLedger.class));
        assertThat(order.getStatus()).isEqualTo("COMPLETED");
    }

    @Test
    void completedOrderMustNotBeAuditedTwice() {
        when(orderMapper.selectForUpdate("SO1")).thenReturn(order("COMPLETED"));
        assertThatThrownBy(() -> service.audit("SO1", "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("不能重复审核");
        verifyNoInteractions(batchMapper, ledgerMapper);
    }

    @Test
    void clerkCannotSubmitAChangedPriceThroughApi() {
        Product product = product("P1", "商品", "10", "8");
        when(productMapper.selectById("P1")).thenReturn(product);
        SaleOrderRequest request = request(null, "P1", "9");
        assertThatThrownBy(() -> service.saveDraft(request, false, "clerk"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("无改价权限");
        verify(orderMapper, never()).insert(any(SaleOutOrder.class));
        verify(itemMapper, never()).insert(any(SaleOutOrderItem.class));
    }

    @Test
    void linkedMemberUsesMemberPriceWhenPriceIsOmitted() {
        Product product = product("P1", "商品", "10", "8");
        when(productMapper.selectById("P1")).thenReturn(product);
        Member member = new Member();
        member.setId("M1");
        member.setStatus(1);
        when(memberMapper.selectById("M1")).thenReturn(member);
        SaleOrderRequest request = request("M1", "P1", null);
        service.saveDraft(request, false, "clerk");
        ArgumentCaptor<SaleOutOrderItem> captor = ArgumentCaptor.forClass(SaleOutOrderItem.class);
        verify(itemMapper).insert(captor.capture());
        assertThat(captor.getValue().getUnitPrice()).isEqualByComparingTo("8");
    }

    private SaleOutOrder order(String status) {
        SaleOutOrder o = new SaleOutOrder();
        o.setId("SO1");
        o.setOrderNo("SO20261118001");
        o.setStatus(status);
        o.setTenantId(0);
        o.setTotalAmount(new BigDecimal("50"));
        return o;
    }

    private SaleOutOrderItem line(String id, String productId, String qty) {
        SaleOutOrderItem i = new SaleOutOrderItem();
        i.setId(id);
        i.setProductId(productId);
        i.setQuantity(new BigDecimal(qty));
        return i;
    }

    private InventoryBatch batch(String id, String productId, String qty, String expiry) {
        InventoryBatch b = new InventoryBatch();
        b.setId(id);
        b.setProductId(productId);
        b.setBatchNo(id);
        b.setAvailableQuantity(new BigDecimal(qty));
        b.setUnitCost(new BigDecimal("4"));
        b.setExpiryDate(LocalDate.parse(expiry));
        return b;
    }

    private Product product(String id, String name, String salePrice, String memberPrice) {
        Product p = new Product();
        p.setId(id);
        p.setProductName(name);
        p.setStatus(1);
        p.setSalePrice(new BigDecimal(salePrice));
        p.setMemberPrice(new BigDecimal(memberPrice));
        return p;
    }

    private SaleOrderRequest request(String memberId, String productId, String price) {
        SaleOutOrder o = new SaleOutOrder();
        o.setMemberId(memberId);
        SaleOutOrderItem i = new SaleOutOrderItem();
        i.setProductId(productId);
        i.setQuantity(BigDecimal.ONE);
        if (price != null)
            i.setUnitPrice(new BigDecimal(price));
        SaleOrderRequest r = new SaleOrderRequest();
        r.setOrder(o);
        r.setItems(List.of(i));
        return r;
    }
}
