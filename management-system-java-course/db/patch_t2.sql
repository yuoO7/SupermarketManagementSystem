-- T2 商品主数据与SKU模型增量脚本（MySQL 8，可重复执行）
-- 执行前：mysqldump -uroot -p123456 xingchenwms > backup.sql

DROP PROCEDURE IF EXISTS `patch_t2_add_product_columns`;
DELIMITER $$
CREATE PROCEDURE `patch_t2_add_product_columns`()
BEGIN
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='wms_products' AND COLUMN_NAME='spu_id') THEN
    ALTER TABLE `wms_products` ADD COLUMN `spu_id` varchar(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT 'SPU主档ID' AFTER `tenant_id`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='wms_products' AND COLUMN_NAME='safety_stock') THEN
    ALTER TABLE `wms_products` ADD COLUMN `safety_stock` int NOT NULL DEFAULT 0 COMMENT '安全库存' AFTER `spu_id`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='wms_products' AND COLUMN_NAME='up_down_status') THEN
    ALTER TABLE `wms_products` ADD COLUMN `up_down_status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ENABLED' COMMENT '上下架状态' AFTER `safety_stock`;
  END IF;
  IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA=DATABASE() AND TABLE_NAME='wms_products' AND INDEX_NAME='idx_wms_products_spu') THEN
    ALTER TABLE `wms_products` ADD INDEX `idx_wms_products_spu` (`spu_id`);
  END IF;
END$$
DELIMITER ;
CALL `patch_t2_add_product_columns`();
DROP PROCEDURE IF EXISTS `patch_t2_add_product_columns`;

CREATE TABLE IF NOT EXISTS `wms_spu` (
  `id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `spu_code` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'SPU编码',
  `spu_name` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT 'SPU名称',
  `category_id` varchar(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `brand_id` varchar(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ENABLED',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `sys_org_code` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tenant_id` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wms_spu_code` (`tenant_id`,`spu_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='商品SPU主档';

CREATE TABLE IF NOT EXISTS `wms_product_platform_map` (
  `id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `product_id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '本系统SKU ID',
  `platform_code` varchar(32) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '平台编码',
  `shop_id` varchar(64) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '平台店铺ID',
  `platform_spu_id` varchar(128) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '平台SPU ID',
  `platform_sku_id` varchar(128) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '平台SKU ID',
  `status` varchar(16) COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT 'ENABLED',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `sys_org_code` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tenant_id` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wms_platform_sku` (`tenant_id`,`platform_code`,`shop_id`,`platform_sku_id`),
  UNIQUE KEY `uk_wms_platform_product` (`tenant_id`,`platform_code`,`shop_id`,`product_id`),
  KEY `idx_wms_platform_product_id` (`product_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='平台商品SKU映射';

-- SKU上下架状态同步统一枚举 WarehouseDictEnum.SKU_ENABLED/SKU_DISABLED。
INSERT INTO `sys_dict` (`id`,`dict_name`,`dict_code`,`description`,`del_flag`,`create_by`,`create_time`,`type`,`tenant_id`)
SELECT 'wms_product_updown_t2','SKU上下架状态','product_up_down_status','商品SKU启用停用状态',0,'admin',NOW(),0,0
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code`='product_up_down_status');
INSERT INTO `sys_dict_item` (`id`,`dict_id`,`item_text`,`item_value`,`sort_order`,`status`,`create_by`,`create_time`)
SELECT 'wms_sku_enabled_t2',d.id,'启用','ENABLED',1,1,'admin',NOW() FROM `sys_dict` d
WHERE d.dict_code='product_up_down_status' AND NOT EXISTS (SELECT 1 FROM `sys_dict_item` i WHERE i.dict_id=d.id AND i.item_value='ENABLED');
INSERT INTO `sys_dict_item` (`id`,`dict_id`,`item_text`,`item_value`,`sort_order`,`status`,`create_by`,`create_time`)
SELECT 'wms_sku_disabled_t2',d.id,'停用','DISABLED',2,1,'admin',NOW() FROM `sys_dict` d
WHERE d.dict_code='product_up_down_status' AND NOT EXISTS (SELECT 1 FROM `sys_dict_item` i WHERE i.dict_id=d.id AND i.item_value='DISABLED');

-- product_barcode 及其唯一索引 wms_products_uindex02 已存在，直接复用，未重复创建 barcode 字段。
