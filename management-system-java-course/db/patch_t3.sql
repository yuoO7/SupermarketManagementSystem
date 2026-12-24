-- T3 库存中心数据库改造（MySQL 8.0，可重复执行）
SET @schema_name = DATABASE();

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_inventory' AND column_name='version'),
  'SELECT 1',
  'ALTER TABLE wms_inventory ADD COLUMN version int NOT NULL DEFAULT 0 COMMENT ''乐观锁版本号'''
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(
  EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_inventory' AND column_name='frozen_quantity'),
  'SELECT 1',
  'ALTER TABLE wms_inventory ADD COLUMN frozen_quantity int NOT NULL DEFAULT 0 COMMENT ''冻结数量'''
);
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND column_name='quantity_before'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD COLUMN quantity_before int NOT NULL DEFAULT 0 COMMENT ''变动前余额''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND column_name='quantity_after'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD COLUMN quantity_after int NOT NULL DEFAULT 0 COMMENT ''变动后余额''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND column_name='operator'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD COLUMN operator varchar(50) DEFAULT NULL COMMENT ''操作人''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND column_name='biz_type'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD COLUMN biz_type varchar(32) NOT NULL DEFAULT '''' COMMENT ''业务类型''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND column_name='biz_no'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD COLUMN biz_no varchar(64) NOT NULL DEFAULT '''' COMMENT ''业务幂等号''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND column_name='reason'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD COLUMN reason varchar(255) DEFAULT NULL COMMENT ''变更原因''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 历史流水没有业务幂等号，先赋稳定唯一值，避免创建唯一索引失败。
UPDATE wms_inventory_trans SET biz_type=COALESCE(NULLIF(biz_type,''), transaction_type), biz_no=COALESCE(NULLIF(biz_no,''), CONCAT('LEGACY-', id));

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND index_name='uk_trans_biz'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD UNIQUE KEY uk_trans_biz (tenant_id,biz_type,biz_no)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND index_name='idx_trans_product_location'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD KEY idx_trans_product_location (product_id,location_code)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;
SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.statistics WHERE table_schema=@schema_name AND table_name='wms_inventory_trans' AND index_name='idx_trans_time'),'SELECT 1','ALTER TABLE wms_inventory_trans ADD KEY idx_trans_time (transaction_time)');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 统一历史可用量口径；后续所有写入均由 InventoryService 维护。
UPDATE wms_inventory
SET allocated_quantity=COALESCE(allocated_quantity,0),
    frozen_quantity=COALESCE(frozen_quantity,0),
    available_quantity=stock_quantity-COALESCE(allocated_quantity,0)-COALESCE(frozen_quantity,0);
