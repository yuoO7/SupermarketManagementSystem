-- 小型超市管理系统：基础字典（MySQL 8.0，可重复执行）
-- 业务状态统一使用英文编码，中文名称只用于展示。

SET NAMES utf8mb4;

SET @sm_status_dict_id = '20261117000000000000000000000200';

INSERT INTO sys_dict
  (id, dict_name, dict_code, description, del_flag, create_by, create_time, update_by, update_time, type)
SELECT
  @sm_status_dict_id, '超市业务单据状态', 'sm_document_status', '超市业务单据通用状态', 0,
  'admin', NOW(), NULL, NULL, 0
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict WHERE dict_code = 'sm_document_status'
);

SET @sm_status_dict_id = (
  SELECT id FROM sys_dict WHERE dict_code = 'sm_document_status' ORDER BY create_time LIMIT 1
);

UPDATE sys_dict
SET dict_name = '超市业务单据状态',
    description = '超市业务单据通用状态',
    del_flag = 0,
    type = 0
WHERE id = @sm_status_dict_id;

DROP TEMPORARY TABLE IF EXISTS tmp_sm_status_dict_item;

-- 其他业务字典。
DROP TEMPORARY TABLE IF EXISTS tmp_sm_dict;
CREATE TEMPORARY TABLE tmp_sm_dict (
  dict_name varchar(100) NOT NULL,
  dict_code varchar(100) NOT NULL,
  description varchar(255) DEFAULT NULL,
  PRIMARY KEY (dict_code)
);

INSERT INTO tmp_sm_dict VALUES
  ('商品状态', 'sm_product_status', '商品启停状态'),
  ('收付款方式', 'sm_payment_method', '销售收款、退款及供应商付款方式'),
  ('报损原因', 'sm_loss_reason', '商品报损原因'),
  ('库存业务类型', 'sm_inventory_business_type', '库存流水业务来源'),
  ('会员流水类型', 'sm_member_flow_type', '会员储值和积分流水类型'),
  ('应付状态', 'sm_payable_status', '供应商应付账款状态');

INSERT INTO sys_dict
  (id, dict_name, dict_code, description, del_flag, create_by, create_time, type)
SELECT MD5(CONCAT('sm:dict:', d.dict_code)), d.dict_name, d.dict_code, d.description,
       0, 'admin', NOW(), 0
FROM tmp_sm_dict d
WHERE NOT EXISTS (SELECT 1 FROM sys_dict s WHERE s.dict_code = d.dict_code);

UPDATE sys_dict s
JOIN tmp_sm_dict d ON d.dict_code = s.dict_code
SET s.dict_name = d.dict_name, s.description = d.description, s.del_flag = 0, s.type = 0;

DROP TEMPORARY TABLE IF EXISTS tmp_sm_dict_item;
CREATE TEMPORARY TABLE tmp_sm_dict_item (
  dict_code varchar(100) NOT NULL,
  item_text varchar(100) NOT NULL,
  item_value varchar(100) NOT NULL,
  sort_order int NOT NULL,
  PRIMARY KEY (dict_code, item_value)
);

INSERT INTO tmp_sm_dict_item VALUES
  ('sm_product_status', '启用', '1', 1),
  ('sm_product_status', '停用', '0', 2),
  ('sm_payment_method', '现金', 'CASH', 1),
  ('sm_payment_method', '微信', 'WECHAT', 2),
  ('sm_payment_method', '支付宝', 'ALIPAY', 3),
  ('sm_payment_method', '会员余额', 'BALANCE', 4),
  ('sm_payment_method', '银行转账', 'BANK', 5),
  ('sm_payment_method', '混合支付', 'MIXED', 6),
  ('sm_loss_reason', '过期', 'EXPIRED', 1),
  ('sm_loss_reason', '破损', 'DAMAGED', 2),
  ('sm_loss_reason', '其他', 'OTHER', 3),
  ('sm_inventory_business_type', '期初库存', 'OPENING', 1),
  ('sm_inventory_business_type', '采购入库', 'STOCK_IN', 2),
  ('sm_inventory_business_type', '销售出库', 'SALE_OUT', 3),
  ('sm_inventory_business_type', '销售退回', 'SALE_RETURN', 4),
  ('sm_inventory_business_type', '商品报损', 'LOSS', 5),
  ('sm_inventory_business_type', '盘点调整', 'STOCKTAKE', 6),
  ('sm_member_flow_type', '充值', 'RECHARGE', 1),
  ('sm_member_flow_type', '消费', 'CONSUME', 2),
  ('sm_member_flow_type', '退款', 'REFUND', 3),
  ('sm_member_flow_type', '积分获得', 'EARN', 4),
  ('sm_member_flow_type', '积分抵扣', 'REDEEM', 5),
  ('sm_member_flow_type', '人工调整', 'ADJUST', 6),
  ('sm_payable_status', '未付款', 'UNPAID', 1),
  ('sm_payable_status', '部分付款', 'PARTIAL', 2),
  ('sm_payable_status', '已付款', 'PAID', 3),
  ('sm_payable_status', '已作废', 'VOIDED', 4);

INSERT INTO sys_dict_item
  (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
SELECT MD5(CONCAT('sm:item:', i.dict_code, ':', i.item_value)), d.id,
       i.item_text, i.item_value, NULL, i.sort_order, 1, 'admin', NOW()
FROM tmp_sm_dict_item i
JOIN sys_dict d ON d.dict_code = i.dict_code
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_item x
  WHERE x.dict_id = d.id AND x.item_value = i.item_value
);

UPDATE sys_dict_item x
JOIN sys_dict d ON d.id = x.dict_id
JOIN tmp_sm_dict_item i ON i.dict_code = d.dict_code AND i.item_value = x.item_value
SET x.item_text = i.item_text, x.sort_order = i.sort_order, x.status = 1;

DROP TEMPORARY TABLE IF EXISTS tmp_sm_dict_item;
DROP TEMPORARY TABLE IF EXISTS tmp_sm_dict;
CREATE TEMPORARY TABLE tmp_sm_status_dict_item (
  id varchar(32) NOT NULL,
  item_text varchar(100) NOT NULL,
  item_value varchar(100) NOT NULL,
  sort_order int NOT NULL
);

INSERT INTO tmp_sm_status_dict_item (id, item_text, item_value, sort_order) VALUES
  ('20261117000000000000000000000201', '草稿', 'DRAFT', 1),
  ('20261117000000000000000000000202', '待审核', 'SUBMITTED', 2),
  ('20261117000000000000000000000203', '已完成', 'COMPLETED', 3),
  ('20261117000000000000000000000204', '已驳回', 'REJECTED', 4),
  ('20261117000000000000000000000205', '已取消', 'CANCELLED', 5),
  ('20261117000000000000000000000206', '盘点中', 'STOCKTAKING', 6),
  ('20261117000000000000000000000207', '已作废', 'VOIDED', 7);

INSERT INTO sys_dict_item
  (id, dict_id, item_text, item_value, description, sort_order, status,
   create_by, create_time, update_by, update_time)
SELECT
  i.id, @sm_status_dict_id, i.item_text, i.item_value, NULL, i.sort_order, 1,
  'admin', NOW(), NULL, NULL
FROM tmp_sm_status_dict_item i
WHERE NOT EXISTS (
  SELECT 1 FROM sys_dict_item d
  WHERE d.dict_id = @sm_status_dict_id AND d.item_value = i.item_value
);

UPDATE sys_dict_item d
JOIN tmp_sm_status_dict_item i
  ON d.dict_id = @sm_status_dict_id AND d.item_value = i.item_value
SET d.item_text = i.item_text,
    d.sort_order = i.sort_order,
    d.status = 1;

DROP TEMPORARY TABLE IF EXISTS tmp_sm_status_dict_item;
