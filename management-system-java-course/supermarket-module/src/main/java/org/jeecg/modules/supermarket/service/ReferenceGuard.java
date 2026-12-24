package org.jeecg.modules.supermarket.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ReferenceGuard {
    private final JdbcTemplate jdbc;

    public ReferenceGuard(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean categoryUsed(String id) {
        return exists("sm_product_category", "parent_id", id) || exists("sm_product", "category_id", id);
    }

    public boolean supplierUsed(String id) {
        return exists("sm_product", "default_supplier_id", id)
                || exists("sm_purchase_order", "supplier_id", id) || exists("sm_stock_in", "supplier_id", id)
                || exists("sm_supplier_payable", "supplier_id", id)
                || exists("sm_supplier_payment", "supplier_id", id);
    }

    public boolean memberUsed(String id) {
        return exists("sm_sale_out_order", "member_id", id) || exists("sm_sale_return_order", "member_id", id)
                || exists("sm_member_balance_flow", "member_id", id)
                || exists("sm_member_points_flow", "member_id", id);
    }

    public boolean productUsed(String id) {
        List<String> tables = List.of("sm_purchase_order_item", "sm_stock_in_item", "sm_sale_out_order_item",
                "sm_sale_return_order_item", "sm_inventory_batch", "sm_inventory_ledger",
                "sm_loss_order_item", "sm_stocktake_item", "sm_stock_adjustment_item");
        return tables.stream().anyMatch(table -> exists(table, "product_id", id));
    }

    private boolean exists(String table, String column, String id) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(1) FROM " + table + " WHERE " + column + " = ? AND del_flag = 0", Integer.class,
                id);
        return count != null && count > 0;
    }
}
