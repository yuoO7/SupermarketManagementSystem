package org.jeecg.modules.supermarket.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.dto.ProductSalesReport;
import org.jeecg.modules.supermarket.mapper.ReportMapper;
import org.junit.jupiter.api.Test;
import java.time.LocalDate;
import java.util.List;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class Task8ReportServiceTest {
    private final ReportMapper mapper=mock(ReportMapper.class);
    private final ReportServiceImpl service=new ReportServiceImpl(mapper);

    @Test void rejectsInvalidAndExcessiveDateRanges(){
        assertThatThrownBy(()->service.daily(LocalDate.of(2026,2,2),LocalDate.of(2026,2,1))).isInstanceOf(JeecgBootException.class).hasMessageContaining("开始日期");
        assertThatThrownBy(()->service.grossProfit(LocalDate.of(2020,1,1),LocalDate.of(2026,1,2))).isInstanceOf(JeecgBootException.class).hasMessageContaining("5年");
        verifyNoInteractions(mapper);
    }

    @Test void normalizesRankingParameters(){
        when(mapper.bestSelling(any(),any(),anyString(),anyInt())).thenReturn(List.of(new ProductSalesReport()));
        List<ProductSalesReport> result=service.bestSelling(LocalDate.of(2026,1,1),LocalDate.of(2026,1,31),"invalid",9999);
        assertThat(result).hasSize(1);
        verify(mapper).bestSelling(LocalDate.of(2026,1,1),LocalDate.of(2026,1,31),"QUANTITY",500);
    }

    @Test void capsSlowMovingDaysAndDelegatesLedgerPaging(){
        service.slowMoving(9999);
        verify(mapper).slowMoving(3650);
        Page page=new Page(1,10);
        service.ledger(page,null,null,null,null);
        verify(mapper).ledger(page,null,null,null,null);
    }
}
