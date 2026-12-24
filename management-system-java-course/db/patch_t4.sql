-- T4 入库质检、来源类型及超收审批（MySQL 8.0，可重复执行）
SET @schema_name = DATABASE();

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_stock_in_orders' AND column_name='source_type'),
  'SELECT 1','ALTER TABLE wms_stock_in_orders ADD COLUMN source_type varchar(32) NOT NULL DEFAULT ''PURCHASE_IN'' COMMENT ''来源类型：采购/退货/调拨入库''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_stock_in_orders' AND column_name='over_receive_approved'),
  'SELECT 1','ALTER TABLE wms_stock_in_orders ADD COLUMN over_receive_approved tinyint(1) NOT NULL DEFAULT 0 COMMENT ''超收是否已审批''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_stock_in_order_items' AND column_name='qc_result'),
  'SELECT 1','ALTER TABLE wms_stock_in_order_items ADD COLUMN qc_result varchar(16) NOT NULL DEFAULT ''QUALIFIED'' COMMENT ''质检结果''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @ddl = IF(EXISTS (SELECT 1 FROM information_schema.columns WHERE table_schema=@schema_name AND table_name='wms_stock_in_order_items' AND column_name='qc_quantity'),
  'SELECT 1','ALTER TABLE wms_stock_in_order_items ADD COLUMN qc_quantity int NOT NULL DEFAULT 0 COMMENT ''质检合格数量''');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

UPDATE wms_stock_in_orders SET source_type='PURCHASE_IN' WHERE source_type IS NULL OR source_type='';
UPDATE wms_stock_in_orders SET over_receive_approved=0 WHERE over_receive_approved IS NULL;
UPDATE wms_stock_in_order_items SET qc_result='QUALIFIED' WHERE qc_result IS NULL OR qc_result='';
UPDATE wms_stock_in_order_items SET qc_quantity=COALESCE(received_quantity,0) WHERE qc_quantity IS NULL;

-- 补齐“提交审核”按钮权限，并继承原有入库单编辑角色，避免按钮可见但后端无权限。
SET @submit_audit_permission_id = '20261117000000000000000000000041';
INSERT INTO sys_permission
  (id,parent_id,name,url,component,is_route,menu_type,perms,perms_type,always_show,is_leaf,keep_alive,hidden,del_flag,rule_flag,status,internal_or_external,create_by,create_time)
SELECT @submit_audit_permission_id,'2025041608167830460','提交入库单审核',NULL,NULL,0,2,
       'inorder:wms_stock_in_orders:submitAudit','1',0,1,0,0,0,0,'1',0,'admin',NOW()
WHERE NOT EXISTS (SELECT 1 FROM sys_permission WHERE perms='inorder:wms_stock_in_orders:submitAudit');

INSERT INTO sys_role_permission (id,role_id,permission_id,operate_date)
SELECT MD5(CONCAT(rp.role_id,':t4-submit-audit')),rp.role_id,@submit_audit_permission_id,NOW()
FROM sys_role_permission rp
WHERE rp.permission_id='2025041608167830462'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission x WHERE x.role_id=rp.role_id AND x.permission_id=@submit_audit_permission_id);
