-- T1: 统一状态字典与单据编码底座（MySQL 8，可重复执行）
-- 执行前：mysqldump -uroot -p123456 xingchenwms > backup.sql
-- 执行顺序：本文件只包含 CREATE 与字典数据；不修改全量 dump。

CREATE TABLE IF NOT EXISTS `wms_code_sequence` (
  `id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `code_prefix` varchar(8) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '单据前缀',
  `sequence_date` date NOT NULL COMMENT '序列日期',
  `current_value` bigint NOT NULL DEFAULT 0 COMMENT '当前序号',
  `create_by` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `create_time` datetime DEFAULT NULL,
  `update_by` varchar(32) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `update_time` datetime DEFAULT NULL,
  `sys_org_code` varchar(64) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `tenant_id` int NOT NULL DEFAULT 0,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_wms_code_sequence` (`tenant_id`, `code_prefix`, `sequence_date`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='WMS单据编码序列表';

-- 固定字典ID；若系统中已存在同 dict_code（如 shipment_status），保留原ID并补齐字典项。
INSERT INTO `sys_dict` (`id`,`dict_name`,`dict_code`,`description`,`del_flag`,`create_by`,`create_time`,`type`,`tenant_id`)
SELECT 'wms_sales_order_status_t1','销售订单状态','sales_order_status','WMS统一销售订单状态',0,'admin',NOW(),0,0
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code`='sales_order_status');
INSERT INTO `sys_dict` (`id`,`dict_name`,`dict_code`,`description`,`del_flag`,`create_by`,`create_time`,`type`,`tenant_id`)
SELECT 'wms_shipment_status_t1','发货状态','shipment_status','WMS统一发货状态',0,'admin',NOW(),0,0
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code`='shipment_status');
INSERT INTO `sys_dict` (`id`,`dict_name`,`dict_code`,`description`,`del_flag`,`create_by`,`create_time`,`type`,`tenant_id`)
SELECT 'wms_return_status_t1','退货单状态','return_status','WMS统一退货单状态',0,'admin',NOW(),0,0
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code`='return_status');
INSERT INTO `sys_dict` (`id`,`dict_name`,`dict_code`,`description`,`del_flag`,`create_by`,`create_time`,`type`,`tenant_id`)
SELECT 'wms_adjust_status_t1','库存调整单状态','adjust_status','WMS统一库存调整单状态',0,'admin',NOW(),0,0
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code`='adjust_status');
INSERT INTO `sys_dict` (`id`,`dict_name`,`dict_code`,`description`,`del_flag`,`create_by`,`create_time`,`type`,`tenant_id`)
SELECT 'wms_trans_biz_type_t1','库存流水业务类型','trans_biz_type','WMS统一库存流水业务类型',0,'admin',NOW(),0,0
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code`='trans_biz_type');
INSERT INTO `sys_dict` (`id`,`dict_name`,`dict_code`,`description`,`del_flag`,`create_by`,`create_time`,`type`,`tenant_id`)
SELECT 'wms_qc_result_t1','质检结果','qc_result','WMS统一质检结果',0,'admin',NOW(),0,0
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code`='qc_result');

-- 字典项使用固定ID；通过 dict_code 取实际 dict_id，兼容数据库中已存在的字典。
INSERT INTO `sys_dict_item` (`id`,`dict_id`,`item_text`,`item_value`,`sort_order`,`status`,`create_by`,`create_time`)
SELECT v.id,d.id,v.item_text,v.item_value,v.sort_order,1,'admin',NOW()
FROM `sys_dict` d JOIN (
 SELECT 'wms_so_draft_t1' id,'草稿' item_text,'DRAFT' item_value,1 sort_order UNION ALL
 SELECT 'wms_so_pending_audit_t1','待审核','PENDING_AUDIT',2 UNION ALL
 SELECT 'wms_so_allocated_t1','待分配','ALLOCATED',3 UNION ALL
 SELECT 'wms_so_pending_pick_t1','待拣货','PENDING_PICK',4 UNION ALL
 SELECT 'wms_so_pending_ship_t1','待发货','PENDING_SHIP',5 UNION ALL
 SELECT 'wms_so_shipped_t1','已发货','SHIPPED',6 UNION ALL
 SELECT 'wms_so_completed_t1','已完成','COMPLETED',7 UNION ALL
 SELECT 'wms_so_canceled_t1','已取消','CANCELED',8 UNION ALL
 SELECT 'wms_so_after_sale_t1','售后中','AFTER_SALE',9
) v ON d.dict_code='sales_order_status'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` i WHERE i.dict_id=d.id AND i.item_value=v.item_value);

INSERT INTO `sys_dict_item` (`id`,`dict_id`,`item_text`,`item_value`,`sort_order`,`status`,`create_by`,`create_time`)
SELECT v.id,d.id,v.item_text,v.item_value,v.sort_order,1,'admin',NOW()
FROM `sys_dict` d JOIN (
 SELECT 'wms_ship_waiting_t1' id,'待发货' item_text,'WAITING' item_value,1 sort_order UNION ALL
 SELECT 'wms_ship_shipped_t1','已发货','SHIPPED',2 UNION ALL
 SELECT 'wms_ship_in_transit_t1','运输中','IN_TRANSIT',3 UNION ALL
 SELECT 'wms_ship_delivered_t1','已妥投','DELIVERED',4 UNION ALL
 SELECT 'wms_ship_exception_t1','异常','EXCEPTION',5
) v ON d.dict_code='shipment_status'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` i WHERE i.dict_id=d.id AND i.item_value=v.item_value);

INSERT INTO `sys_dict_item` (`id`,`dict_id`,`item_text`,`item_value`,`sort_order`,`status`,`create_by`,`create_time`)
SELECT v.id,d.id,v.item_text,v.item_value,v.sort_order,1,'admin',NOW()
FROM `sys_dict` d JOIN (
 SELECT 'wms_ret_wait_receive_t1' id,'待收货' item_text,'WAITING_RECEIVE' item_value,1 sort_order UNION ALL
 SELECT 'wms_ret_wait_qc_t1','待质检','WAITING_QC',2 UNION ALL
 SELECT 'wms_ret_pending_process_t1','待处理','PENDING_PROCESS',3 UNION ALL
 SELECT 'wms_ret_completed_t1','已完成','COMPLETED',4 UNION ALL
 SELECT 'wms_ret_void_t1','已作废','VOID',5
) v ON d.dict_code='return_status'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` i WHERE i.dict_id=d.id AND i.item_value=v.item_value);

INSERT INTO `sys_dict_item` (`id`,`dict_id`,`item_text`,`item_value`,`sort_order`,`status`,`create_by`,`create_time`)
SELECT v.id,d.id,v.item_text,v.item_value,v.sort_order,1,'admin',NOW()
FROM `sys_dict` d JOIN (
 SELECT 'wms_adj_draft_t1' id,'草稿' item_text,'DRAFT' item_value,1 sort_order UNION ALL
 SELECT 'wms_adj_pending_audit_t1','待审核','PENDING_AUDIT',2 UNION ALL
 SELECT 'wms_adj_effective_t1','已生效','EFFECTIVE',3 UNION ALL
 SELECT 'wms_adj_void_t1','已作废','VOID',4
) v ON d.dict_code='adjust_status'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` i WHERE i.dict_id=d.id AND i.item_value=v.item_value);

INSERT INTO `sys_dict_item` (`id`,`dict_id`,`item_text`,`item_value`,`sort_order`,`status`,`create_by`,`create_time`)
SELECT v.id,d.id,v.item_text,v.item_value,v.sort_order,1,'admin',NOW()
FROM `sys_dict` d JOIN (
 SELECT 'wms_trans_stock_in_t1' id,'入库上架' item_text,'STOCK_IN' item_value,1 sort_order UNION ALL
 SELECT 'wms_trans_stock_out_t1','出库扣减','STOCK_OUT',2 UNION ALL
 SELECT 'wms_trans_allocate_t1','分配锁定','ALLOCATE',3 UNION ALL
 SELECT 'wms_trans_release_t1','锁定释放','RELEASE',4 UNION ALL
 SELECT 'wms_trans_adjust_t1','调整','ADJUST',5 UNION ALL
 SELECT 'wms_trans_return_in_t1','退货入库','RETURN_IN',6 UNION ALL
 SELECT 'wms_trans_check_t1','盘点','CHECK',7
) v ON d.dict_code='trans_biz_type'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` i WHERE i.dict_id=d.id AND i.item_value=v.item_value);

INSERT INTO `sys_dict_item` (`id`,`dict_id`,`item_text`,`item_value`,`sort_order`,`status`,`create_by`,`create_time`)
SELECT v.id,d.id,v.item_text,v.item_value,v.sort_order,1,'admin',NOW()
FROM `sys_dict` d JOIN (
 SELECT 'wms_qc_qualified_t1' id,'合格' item_text,'QUALIFIED' item_value,1 sort_order UNION ALL
 SELECT 'wms_qc_unqualified_t1','不合格','UNQUALIFIED',2
) v ON d.dict_code='qc_result'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` i WHERE i.dict_id=d.id AND i.item_value=v.item_value);

-- 兼容说明：现有入库主流程继续生成 ASN+yyyyMMdd+4位，不修改历史单号。
-- 新模块使用 RK/CK/SO/TH/TZ/FH；迁移入库生成器时调用 generateLegacyAsnCode() 可保持 ASN 格式。
