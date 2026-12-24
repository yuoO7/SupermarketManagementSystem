-- T6 电商销售订单模块（MySQL 8.0，可重复执行）
-- 执行前请备份数据库；正式订单表不复用 jeecg_order_* / test_order_* 演示表。
CREATE TABLE IF NOT EXISTS `wms_sales_orders` (
 `id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
 `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL, `create_time` datetime DEFAULT NULL,
 `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL, `update_time` datetime DEFAULT NULL,
 `sys_org_code` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
 `order_no` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '系统销售订单号',
 `platform_order_no` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '平台订单号',
 `platform_code` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL, `shop_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
 `owner_id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL, `warehouse_id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
 `consignee` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL, `contact` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL,
 `province` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL, `city` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL,
 `district` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL, `address` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
 `status` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL, `shortage_flag` tinyint(1) NOT NULL DEFAULT 0,
 `total_quantity` int NOT NULL DEFAULT 0, `total_sku` int NOT NULL DEFAULT 0,
 `outbound_order_id` varchar(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL, `outbound_order_no` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
 `tracking_no` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL, `parent_order_id` varchar(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
 `merge_group_no` varchar(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL, `remark` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
 `tenant_id` int NOT NULL DEFAULT 0,
 PRIMARY KEY (`id`), UNIQUE KEY `uk_sales_order_no` (`tenant_id`,`order_no`),
 UNIQUE KEY `uk_sales_platform_order` (`tenant_id`,`platform_code`,`shop_id`,`platform_order_no`),
 KEY `idx_sales_status_time` (`tenant_id`,`status`,`create_time`), KEY `idx_sales_outbound` (`outbound_order_no`),
 KEY `idx_sales_receiver` (`tenant_id`,`contact`,`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='电商销售订单';

CREATE TABLE IF NOT EXISTS `wms_sales_order_items` (
 `id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
 `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL, `create_time` datetime DEFAULT NULL,
 `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL, `update_time` datetime DEFAULT NULL,
 `sys_org_code` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
 `order_id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL, `product_id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
 `quantity` int NOT NULL, `allocated_quantity` int NOT NULL DEFAULT 0,
 `warehouse_id` varchar(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL, `product_type` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
 `tenant_id` int NOT NULL DEFAULT 0,
 PRIMARY KEY (`id`), UNIQUE KEY `uk_sales_order_sku` (`tenant_id`,`order_id`,`product_id`),
 KEY `idx_sales_item_product` (`tenant_id`,`product_id`), CONSTRAINT `chk_sales_item_qty` CHECK (`quantity` > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='电商销售订单明细';

SET @order_root='20261117000000000000000000000060';
SET @order_page='20261117000000000000000000000061';
INSERT INTO sys_permission(id,parent_id,name,url,component,is_route,menu_type,sort_no,always_show,icon,is_leaf,keep_alive,hidden,del_flag,rule_flag,status,internal_or_external,create_by,create_time)
SELECT @order_root,NULL,'订单管理','/order','layouts/RouteView',1,0,5,1,'ant-design:shopping-cart-outlined',0,0,0,0,0,'1',0,'admin',NOW()
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE url='/order' AND menu_type=0);
SET @order_root=(SELECT id FROM sys_permission WHERE url='/order' AND menu_type=0 ORDER BY create_time LIMIT 1);
INSERT INTO sys_permission(id,parent_id,name,url,component,is_route,menu_type,sort_no,always_show,icon,is_leaf,keep_alive,hidden,del_flag,rule_flag,status,internal_or_external,create_by,create_time)
SELECT @order_page,@order_root,'销售订单','/order/wmsSalesOrdersList','order/WmsSalesOrdersList',1,1,1,0,'ant-design:profile-outlined',1,1,0,0,0,'1',0,'admin',NOW()
WHERE NOT EXISTS(SELECT 1 FROM sys_permission WHERE url='/order/wmsSalesOrdersList');
SET @order_page=(SELECT id FROM sys_permission WHERE url='/order/wmsSalesOrdersList' ORDER BY create_time LIMIT 1);

DROP TEMPORARY TABLE IF EXISTS t6_order_buttons;
CREATE TEMPORARY TABLE t6_order_buttons(id varchar(32),name varchar(50),perms varchar(100));
INSERT INTO t6_order_buttons VALUES
('20261117000000000000000000000062','新增订单','order:wms_sales_orders:add'),('20261117000000000000000000000063','编辑订单','order:wms_sales_orders:edit'),
('20261117000000000000000000000064','导入订单','order:wms_sales_orders:import'),('20261117000000000000000000000065','审核订单','order:wms_sales_orders:audit'),
('20261117000000000000000000000066','拆单','order:wms_sales_orders:split'),('20261117000000000000000000000067','合单','order:wms_sales_orders:merge'),
('20261117000000000000000000000068','分配库存','order:wms_sales_orders:allocate'),('20261117000000000000000000000069','取消订单','order:wms_sales_orders:cancel');
INSERT INTO sys_permission(id,parent_id,name,is_route,menu_type,perms,perms_type,always_show,is_leaf,keep_alive,hidden,del_flag,rule_flag,status,internal_or_external,create_by,create_time)
SELECT b.id,@order_page,b.name,0,2,b.perms,'1',0,1,0,0,0,0,'1',0,'admin',NOW() FROM t6_order_buttons b
WHERE NOT EXISTS(SELECT 1 FROM sys_permission p WHERE p.perms=b.perms);
INSERT INTO sys_role_permission(id,role_id,permission_id,operate_date)
SELECT MD5(CONCAT(r.id,':',p.id)),r.id,p.id,NOW() FROM sys_role r JOIN sys_permission p ON p.id IN (@order_root,@order_page) OR p.parent_id=@order_page
WHERE r.role_code='admin' AND NOT EXISTS(SELECT 1 FROM sys_role_permission rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);
DROP TEMPORARY TABLE IF EXISTS t6_order_buttons;
