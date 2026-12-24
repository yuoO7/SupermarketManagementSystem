package org.jeecg.modules.supermarket.ai;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.ibatis.session.SqlSession;
import org.apache.shiro.subject.Subject;
import org.jeecg.config.mybatis.MybatisPlusSaasConfig;
import org.jeecg.modules.supermarket.dto.ProductSalesReport;
import org.jeecg.modules.supermarket.mapper.AiInventoryMapper;
import org.jeecg.modules.supermarket.mapper.ReportMapper;
import org.jeecg.modules.supermarket.service.ReportService;
import org.jeecg.modules.supermarket.service.impl.ReportServiceImpl;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatToolServiceTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 5, 10);
    private final ObjectMapper json = new ObjectMapper().registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private SqlSession session;
    private ChatToolService tools;

    @BeforeEach
    void fixture() throws Exception {
        var ds = new DriverManagerDataSource("jdbc:h2:mem:chat;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        var db = new JdbcTemplate(ds);
        db.execute("drop all objects");
        db.execute("create table sm_product(id int,product_name varchar,barcode varchar,unit varchar,warning_stock decimal(12,3),status int,del_flag int)");
        db.execute("create table sm_inventory_batch(id int,product_id int,batch_no varchar,expiry_date date,available_quantity decimal(12,3),del_flag int)");
        db.execute("create table sm_sale_out_order(id int,sale_time timestamp,total_amount decimal(12,2),status varchar,del_flag int)");
        db.execute("create table sm_sale_return_order(id int,return_time timestamp,refund_amount decimal(12,2),status varchar,del_flag int)");
        db.execute("create table sm_sale_out_order_item(sale_out_order_id int,product_id int,quantity int,amount decimal(12,2),del_flag int)");
        db.execute("create table sm_sale_return_order_item(sale_return_order_id int,product_id int,return_quantity int,refund_amount decimal(12,2),del_flag int)");
        db.execute("""
                insert into sm_product values (1,'鲜奶','001','瓶',5,1,0),(2,'茶','002','盒',1,1,0),(3,'旧品','003','盒',10,0,0);
                insert into sm_inventory_batch values (1,1,'A','2026-05-09',2,0),(2,1,'B','2026-05-10',3,0),
                  (3,1,'C','2026-05-11',0,0),(4,1,'D',null,20,1);
                insert into sm_sale_out_order values (1,'2026-05-10 19:00:00',20,'COMPLETED',0),
                  (2,'2026-05-07',10,'COMPLETED',0),(3,'2026-05-09',100,'DRAFT',0),(4,'2026-05-10',80,'COMPLETED',1);
                insert into sm_sale_out_order_item values (1,1,10,20,0),(3,1,50,100,0),(4,1,40,80,0);
                insert into sm_sale_return_order values (5,'2026-05-10',4,'COMPLETED',0);
                insert into sm_sale_return_order_item values (5,1,2,4,0);
                """);
        var factory = new MybatisSqlSessionFactoryBean();
        factory.setDataSource(ds);
        factory.setPlugins(new MybatisPlusSaasConfig().mybatisPlusInterceptor());
        var sessions = factory.getObject();
        sessions.getConfiguration().addMapper(AiInventoryMapper.class);
        sessions.getConfiguration().addMapper(ReportMapper.class);
        session = sessions.openSession();
        tools = new ChatToolService(json, session.getMapper(AiInventoryMapper.class),
                new ReportServiceImpl(session.getMapper(ReportMapper.class)));
    }

    @AfterEach
    void close() {
        if (session != null) session.close();
    }

    private JsonNode query(String name, String args) {
        var result = tools.execute(name, args, EnumSet.allOf(ChatTool.class), TODAY);
        assertThat(result).containsEntry("ok", true);
        return json.valueToTree(result.get("data"));
    }

    @Test
    void stockIncludesZeroAndEqualityAndSeparatesExpiredBatches() {
        var stock = query("query_inventory", "{\"keyword\":\"001\"}").at("/items/0");
        assertThat(stock.path("totalQuantity").asInt()).isEqualTo(5);
        assertThat(stock.path("usableQuantity").asInt()).isEqualTo(3);
        var low = query("inventory_alerts", "{\"limit\":1}");
        assertThat(low.at("/items/0/productName").asText()).isEqualTo("茶");
        assertThat(low.path("hasMore").asBoolean()).isTrue();
        assertThat(query("inventory_alerts", "{\"type\":\"EXPIRED\"}").at("/items/0/batchNo").asText()).isEqualTo("A");
        assertThat(query("inventory_alerts", "{\"type\":\"EXPIRING\",\"expiryDays\":0}").at("/items/0/batchNo").asText()).isEqualTo("B");
        assertThat(query("query_inventory", "{\"keyword\":\"%\"}").path("items")).isEmpty();
    }

    @Test
    void restockUsesAllBatchesAndNetDemandWithOneFinalRounding() {
        var rows = query("suggest_restock", "{\"days\":3,\"coverageDays\":2}").path("items");
        assertThat(rows).hasSize(2);
        assertThat(rows.at("/0/inputs/salesQuantity").asInt()).isEqualTo(10);
        assertThat(rows.at("/0/inputs/returnQuantity").asInt()).isEqualTo(2);
        assertThat(rows.at("/0/suggestedQuantity").asInt()).isEqualTo(8);
        assertThat(rows.at("/1/suggestedQuantity").asInt()).isEqualTo(1);
    }

    @Test
    void salesAlignWithReportsAndFillGaps() {
        var trend = query("sales_trend", "{\"days\":2}");
        assertThat(trend.at("/daily/0/net").asInt(-1)).isZero();
        assertThat(trend.at("/daily/1/net").asInt()).isEqualTo(16);
        assertThat(trend.path("orders").asLong()).isEqualTo(1);
        assertThat(trend.path("netChangePercent").asInt()).isEqualTo(60);
        assertThat(query("sales_trend", "{\"days\":1}").path("netChangePercent").isTextual()).isTrue();
        assertThat(query("best_selling", "{\"sortBy\":\"AMOUNT\"}").at("/items/0/netQuantity").asInt()).isEqualTo(8);
    }

    @Test
    void slowMovingUsesReportCutoffAndHidesInternalErrors() {
        var reports = mock(ReportService.class);
        var product = new ProductSalesReport();
        product.setBarcode("100");
        product.setProductName("测试品");
        product.setStockQuantity(BigDecimal.ONE);
        when(reports.slowMoving(30)).thenReturn(List.of(product));
        when(reports.slowMoving(7)).thenThrow(new IllegalStateException("database secret"));
        tools = new ChatToolService(json, null, reports);
        assertThat(query("slow_moving", "{}").at("/items/0/lastSaleTime").asText()).isEqualTo("从未售出");
        var result = tools.execute("slow_moving", "{\"days\":7}", Set.of(ChatTool.SLOW), TODAY);
        assertThat(result).containsEntry("code", "QUERY_FAILED");
        assertThat(result.toString()).doesNotContain("secret");
    }

    @Test
    void rejectsInvalidArgumentsAndChecksEachPermissionBeforeQuerying() {
        Subject user = mock(Subject.class);
        when(user.getPrincipal()).thenReturn("operator");
        when(user.isPermitted("supermarket:inventory:list")).thenReturn(true);
        var allowed = ChatTool.allowed(user);
        assertThat(allowed).containsExactlyInAnyOrder(ChatTool.INVENTORY, ChatTool.ALERTS);
        assertThat(tools.execute("suggest_restock", "{}", allowed, TODAY)).containsEntry("code", "FORBIDDEN");
        assertThat(tools.execute("other", "{}", allowed, TODAY)).containsEntry("code", "UNKNOWN_TOOL");
        when(user.isPermitted("supermarket:report:view")).thenReturn(true);
        for (String args : List.of("{", "[]", "", "{\"days\":0}", "{\"days\":1.2}", "{\"days\":\"2\"}",
                "{\"days\":1,\"days\":2}", "{\"sql\":\"x\"}", "{\"startDate\":\"2026-05-10\"}",
                "{\"startDate\":\"2026-05-10\",\"endDate\":\"2026-05-12\"}")) {
            assertThat(tools.execute("sales_trend", args, ChatTool.allowed(user), TODAY))
                    .as(args).containsEntry("code", "INVALID_ARGUMENTS");
        }
    }
}
