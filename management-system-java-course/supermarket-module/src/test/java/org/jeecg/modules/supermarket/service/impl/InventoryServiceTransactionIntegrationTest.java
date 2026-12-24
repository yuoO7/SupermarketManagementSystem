package org.jeecg.modules.supermarket.service.impl;

import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import org.apache.ibatis.session.SqlSessionFactory;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.supermarket.mapper.*;
import org.jeecg.modules.supermarket.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringJUnitConfig(InventoryServiceTransactionIntegrationTest.Config.class)
class InventoryServiceTransactionIntegrationTest {
    @Configuration
    @EnableTransactionManagement
    @MapperScan(basePackages = "org.jeecg.modules.supermarket.mapper")
    static class Config {
        @Bean
        DataSource dataSource() {
            return new DriverManagerDataSource(
                    "jdbc:h2:mem:inventory;MODE=MySQL;DB_CLOSE_DELAY=-1", "sa", "");
        }
        @Bean
        SqlSessionFactory sqlSessionFactory(DataSource dataSource) throws Exception {
            MybatisSqlSessionFactoryBean bean = new MybatisSqlSessionFactoryBean();
            bean.setDataSource(dataSource);
            return bean.getObject();
        }
        @Bean
        PlatformTransactionManager transactionManager(DataSource dataSource) {
            return new DataSourceTransactionManager(dataSource);
        }
        @Bean
        InventoryService inventoryService(ProductMapper products,
                InventoryBatchMapper batches,
                InventoryLedgerMapper ledgers,
                LossOrderMapper losses,
                LossOrderItemMapper lossItems,
                StocktakeMapper stocktakes,
                StocktakeItemMapper stocktakeItems,
                StockAdjustmentMapper adjustments,
                StockAdjustmentItemMapper adjustmentItems) {
            return new InventoryServiceImpl(products, batches, ledgers, losses, lossItems, stocktakes,
                    stocktakeItems, adjustments, adjustmentItems);
        }
        @Bean
        JdbcTemplate jdbcTemplate(DataSource dataSource) {
            return new JdbcTemplate(dataSource);
        }
    }

    @Autowired
    private InventoryService service;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void createSchema() {
        jdbc.execute("DROP ALL OBJECTS");
        jdbc.execute(
                "CREATE TABLE sm_inventory_batch (id varchar(32) primary key, product_id varchar(32), batch_no varchar(64), production_date date, expiry_date date, unit_cost decimal(12,2), initial_quantity decimal(12,3), available_quantity decimal(12,3), locked_quantity decimal(12,3), source_type varchar(30), source_id varchar(32), create_time timestamp, update_time timestamp, tenant_id int, create_by varchar(50), update_by varchar(50), del_flag tinyint default 0)");
        jdbc.execute(
                "CREATE TABLE sm_inventory_ledger (id varchar(32) primary key, flow_no varchar(40), product_id varchar(32), batch_id varchar(32), batch_no varchar(64), business_type varchar(30), business_id varchar(32), business_no varchar(40), quantity_change decimal(12,3), balance_quantity decimal(12,3), unit_cost decimal(12,2), amount_change decimal(12,2), occurred_time timestamp, operator varchar(50), remark varchar(255), tenant_id int, create_by varchar(50), create_time timestamp, update_by varchar(50), update_time timestamp, del_flag tinyint default 0)");
        jdbc.execute(
                "CREATE TABLE sm_loss_order (id varchar(32) primary key, loss_no varchar(32), loss_date timestamp, reason_type varchar(20), total_quantity decimal(12,3), total_cost decimal(12,2), status varchar(20), approved_by varchar(50), approved_time timestamp, remark varchar(500), create_by varchar(50), create_time timestamp, update_by varchar(50), update_time timestamp, tenant_id int, del_flag tinyint default 0)");
        jdbc.execute(
                "CREATE TABLE sm_loss_order_item (id varchar(32) primary key, loss_order_id varchar(32), line_no int, product_id varchar(32), batch_id varchar(32), quantity decimal(12,3), unit_cost decimal(12,2), cost_amount decimal(12,2), remark varchar(255), create_by varchar(50), create_time timestamp, update_by varchar(50), update_time timestamp, tenant_id int, del_flag tinyint default 0)");
        jdbc.execute(
                "CREATE TABLE sm_stocktake (id varchar(32) primary key, stocktake_no varchar(32), stocktake_date date, scope_type varchar(20), scope_value varchar(255), status varchar(20), counted_by varchar(50), approved_by varchar(50), approved_time timestamp, remark varchar(500), create_by varchar(50), create_time timestamp, update_by varchar(50), update_time timestamp, tenant_id int, del_flag tinyint default 0)");
        jdbc.execute(
                "CREATE TABLE sm_stocktake_item (id varchar(32) primary key, stocktake_id varchar(32), line_no int, product_id varchar(32), batch_id varchar(32), book_quantity decimal(12,3), actual_quantity decimal(12,3), difference_quantity decimal(12,3), unit_cost decimal(12,2), difference_amount decimal(12,2), remark varchar(255), create_by varchar(50), create_time timestamp, update_by varchar(50), update_time timestamp, tenant_id int, del_flag tinyint default 0)");
        jdbc.execute(
                "CREATE TABLE sm_stock_adjustment (id varchar(32) primary key, adjustment_no varchar(32), source_type varchar(20), source_id varchar(32), adjustment_time timestamp, total_quantity_change decimal(12,3), total_amount_change decimal(12,2), status varchar(20), completed_by varchar(50), completed_time timestamp, remark varchar(500), create_by varchar(50), create_time timestamp, update_by varchar(50), update_time timestamp, tenant_id int, del_flag tinyint default 0)");
        jdbc.execute(
                "CREATE TABLE sm_stock_adjustment_item (id varchar(32) primary key, adjustment_id varchar(32), line_no int, product_id varchar(32), batch_id varchar(32), batch_no varchar(64), quantity_change decimal(12,3), unit_cost decimal(12,2), amount_change decimal(12,2), reason varchar(255), create_by varchar(50), create_time timestamp, update_by varchar(50), update_time timestamp, tenant_id int, del_flag tinyint default 0)");
    }

    @Test
    void repeatedLossAndStocktakeAuditAreRejectedWithoutDoubleDeduction() {
        batch("B1", "P1", "10");
        jdbc.update(
                "insert into sm_loss_order(id,loss_no,loss_date,reason_type,total_quantity,total_cost,status,tenant_id) values('L1','LS1',current_timestamp,'DAMAGED',2,8,'SUBMITTED',0)");
        jdbc.update(
                "insert into sm_loss_order_item(id,loss_order_id,line_no,product_id,batch_id,quantity,unit_cost,cost_amount,tenant_id) values('LI1','L1',1,'P1','B1',2,4,8,0)");
        service.auditLoss("L1", "manager");
        assertThatThrownBy(() -> service.auditLoss("L1", "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("不能重复审核");
        assertThat(quantity("B1")).isEqualByComparingTo("8");
        assertThat(
                count("select count(*) from sm_inventory_ledger where business_type='LOSS' and business_id='L1'"))
                .isEqualTo(1);

        batch("B2", "P2", "10");
        jdbc.update(
                "insert into sm_stocktake(id,stocktake_no,stocktake_date,scope_type,status,counted_by,tenant_id) values('S1','ST1',current_date,'ALL','SUBMITTED','clerk',0)");
        jdbc.update(
                "insert into sm_stocktake_item(id,stocktake_id,line_no,product_id,batch_id,book_quantity,actual_quantity,difference_quantity,unit_cost,difference_amount,tenant_id) values('SI1','S1',1,'P2','B2',10,8,-2,4,-8,0)");
        service.auditStocktake("S1", "manager");
        assertThatThrownBy(() -> service.auditStocktake("S1", "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("不能重复审核");
        assertThat(quantity("B2")).isEqualByComparingTo("8");
        assertThat(
                count("select count(*) from sm_inventory_ledger where business_type='STOCKTAKE' and business_id='S1'"))
                .isEqualTo(1);
        assertThat(count("select count(*) from sm_stock_adjustment where source_id='S1'")).isEqualTo(1);
    }

    @Test
    void lossAuditFailureAfterFirstLineRollsBackBatchAndLedgerCompletely() {
        batch("B1", "P1", "10");
        jdbc.update(
                "insert into sm_loss_order(id,loss_no,loss_date,reason_type,total_quantity,total_cost,status,tenant_id) values('L2','LS2',current_timestamp,'DAMAGED',3,12,'SUBMITTED',0)");
        jdbc.update(
                "insert into sm_loss_order_item(id,loss_order_id,line_no,product_id,batch_id,quantity,unit_cost,cost_amount,tenant_id) values('LI21','L2',1,'P1','B1',2,4,8,0)");
        jdbc.update(
                "insert into sm_loss_order_item(id,loss_order_id,line_no,product_id,batch_id,quantity,unit_cost,cost_amount,tenant_id) values('LI22','L2',2,'P1','MISSING',1,4,4,0)");

        assertThatThrownBy(() -> service.auditLoss("L2", "manager"))
                .isInstanceOf(JeecgBootException.class)
                .hasMessageContaining("批次库存不足");

        assertThat(quantity("B1")).isEqualByComparingTo("10");
        assertThat(count("select count(*) from sm_inventory_ledger where business_id='L2'")).isZero();
        assertThat(jdbc.queryForObject("select status from sm_loss_order where id='L2'", String.class))
                .isEqualTo("SUBMITTED");
    }

    private void batch(String id, String product, String quantity) {
        jdbc.update(
                "insert into sm_inventory_batch(id,product_id,batch_no,unit_cost,initial_quantity,available_quantity,locked_quantity,source_type,source_id,tenant_id,del_flag) values(?,?,?,4,?,?,0,'STOCK_IN','IN1',0,0)",
                id, product, id, quantity, quantity);
    }

    private java.math.BigDecimal quantity(String id) {
        return jdbc.queryForObject("select available_quantity from sm_inventory_batch where id=?",
                java.math.BigDecimal.class, id);
    }

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }
}
