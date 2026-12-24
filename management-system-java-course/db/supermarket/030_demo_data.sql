-- 小型超市管理系统：少量演示数据与期初库存（MySQL 8.0，可重复执行）
-- 数据仅用于本地开发环境。

SET NAMES utf8mb4;

INSERT INTO sm_product_category
  (id, parent_id, category_code, category_name, sort_no, status, remark, create_by, tenant_id, del_flag)
VALUES
  ('10000000000000000000000000000001', NULL, 'FOOD', '食品', 1, 1, '演示分类', 'admin', 0, 0),
  ('10000000000000000000000000000002', NULL, 'DRINK', '饮料乳品', 2, 1, '演示分类', 'admin', 0, 0),
  ('10000000000000000000000000000003', NULL, 'DAILY', '日用百货', 3, 1, '演示分类', 'admin', 0, 0)
ON DUPLICATE KEY UPDATE category_name=VALUES(category_name), sort_no=VALUES(sort_no), status=1, del_flag=0;

INSERT INTO sm_supplier
  (id, supplier_code, supplier_name, contact_name, contact_phone, address, credit_days,
   status, remark, create_by, tenant_id, del_flag)
VALUES
  ('20000000000000000000000000000001', 'SUP001', '华东食品供应商', '张经理', '13800001001', '上海市', 30, 1, '演示供应商', 'admin', 0, 0),
  ('20000000000000000000000000000002', 'SUP002', '本地日用品供应商', '李经理', '13800001002', '本市开发区', 15, 1, '演示供应商', 'admin', 0, 0)
ON DUPLICATE KEY UPDATE supplier_name=VALUES(supplier_name), contact_name=VALUES(contact_name),
  contact_phone=VALUES(contact_phone), credit_days=VALUES(credit_days), status=1, del_flag=0;

INSERT INTO sm_product
  (id, product_code, barcode, product_name, category_id, default_supplier_id,
   specification, unit, purchase_price, sale_price, member_price, shelf_life_days,
   warning_stock, status, remark, create_by, tenant_id, del_flag)
VALUES
  ('30000000000000000000000000000001', 'SP0001', '6900000000011', '瓶装饮用水', '10000000000000000000000000000002', '20000000000000000000000000000001', '550ml', '瓶', 1.0000, 2.0000, 1.8000, 365, 24.000, 1, '演示商品', 'admin', 0, 0),
  ('30000000000000000000000000000002', 'SP0002', '6900000000028', '纯牛奶', '10000000000000000000000000000002', '20000000000000000000000000000001', '250ml', '盒', 2.8000, 4.0000, 3.6000, 180, 20.000, 1, '演示商品', 'admin', 0, 0),
  ('30000000000000000000000000000003', 'SP0003', '6900000000035', '东北大米', '10000000000000000000000000000001', '20000000000000000000000000000001', '5kg', '袋', 42.0000, 55.0000, 52.0000, 365, 8.000, 1, '演示商品', 'admin', 0, 0),
  ('30000000000000000000000000000004', 'SP0004', '6900000000042', '抽取式纸巾', '10000000000000000000000000000003', '20000000000000000000000000000002', '3包/提', '提', 12.5000, 18.0000, 16.5000, NULL, 15.000, 1, '演示商品', 'admin', 0, 0),
  ('30000000000000000000000000000005', 'SP0005', '6900000000059', '清新牙膏', '10000000000000000000000000000003', '20000000000000000000000000000002', '120g', '支', 8.5000, 13.0000, 12.0000, 1095, 10.000, 1, '演示商品', 'admin', 0, 0)
ON DUPLICATE KEY UPDATE product_name=VALUES(product_name), category_id=VALUES(category_id),
  default_supplier_id=VALUES(default_supplier_id), specification=VALUES(specification), unit=VALUES(unit),
  purchase_price=VALUES(purchase_price), sale_price=VALUES(sale_price), member_price=VALUES(member_price),
  shelf_life_days=VALUES(shelf_life_days), warning_stock=VALUES(warning_stock), status=1, del_flag=0;

INSERT INTO sm_member
  (id, member_no, member_name, mobile, gender, balance, points, total_consumption,
   status, remark, create_by, tenant_id, del_flag)
VALUES
  ('40000000000000000000000000000001', 'HY0001', '王女士', '13900002001', 2, 100.00, 200, 0.00, 1, '演示会员', 'admin', 0, 0),
  ('40000000000000000000000000000002', 'HY0002', '陈先生', '13900002002', 1, 0.00, 0, 0.00, 1, '演示会员', 'admin', 0, 0)
ON DUPLICATE KEY UPDATE member_name=VALUES(member_name), gender=VALUES(gender),
  status=1, del_flag=0;

INSERT INTO sm_stock_adjustment
  (id, adjustment_no, source_type, source_id, adjustment_time, total_quantity_change,
   total_amount_change, status, completed_by, completed_time, remark, create_by, tenant_id, del_flag)
VALUES
  ('50000000000000000000000000000001', 'TZ20261117000001', 'OPENING', NULL,
   '2026-11-17 09:00:00', 330.000, 2694.00, 'COMPLETED', 'admin',
   '2026-11-17 09:00:00', '开发环境期初库存', 'admin', 0, 0)
ON DUPLICATE KEY UPDATE status='COMPLETED', remark=VALUES(remark), del_flag=0;

INSERT INTO sm_inventory_batch
  (id, product_id, batch_no, production_date, expiry_date, unit_cost, initial_quantity,
   available_quantity, locked_quantity, source_type, source_id, tenant_id)
VALUES
  ('70000000000000000000000000000001', '30000000000000000000000000000001', 'QC2026111701', '2026-11-01', '2027-11-01', 1.0000, 120.000, 120.000, 0, 'ADJUSTMENT', '50000000000000000000000000000001', 0),
  ('70000000000000000000000000000002', '30000000000000000000000000000002', 'QC2026111702', '2026-11-10', '2027-05-09', 2.8000, 80.000, 80.000, 0, 'ADJUSTMENT', '50000000000000000000000000000001', 0),
  ('70000000000000000000000000000003', '30000000000000000000000000000003', 'QC2026111703', '2026-10-20', '2027-10-20', 42.0000, 30.000, 30.000, 0, 'ADJUSTMENT', '50000000000000000000000000000001', 0),
  ('70000000000000000000000000000004', '30000000000000000000000000000004', 'QC2026111704', NULL, NULL, 12.5000, 60.000, 60.000, 0, 'ADJUSTMENT', '50000000000000000000000000000001', 0),
  ('70000000000000000000000000000005', '30000000000000000000000000000005', 'QC2026111705', '2026-10-01', '2029-09-30', 8.5000, 40.000, 40.000, 0, 'ADJUSTMENT', '50000000000000000000000000000001', 0)
ON DUPLICATE KEY UPDATE production_date=VALUES(production_date), expiry_date=VALUES(expiry_date),
  unit_cost=VALUES(unit_cost), initial_quantity=VALUES(initial_quantity),
  available_quantity=VALUES(available_quantity), locked_quantity=0;

INSERT INTO sm_stock_adjustment_item
  (id, adjustment_id, line_no, product_id, batch_id, batch_no, quantity_change,
   unit_cost, amount_change, reason)
VALUES
  ('60000000000000000000000000000001', '50000000000000000000000000000001', 1, '30000000000000000000000000000001', '70000000000000000000000000000001', 'QC2026111701', 120.000, 1.0000, 120.00, '开发环境期初库存'),
  ('60000000000000000000000000000002', '50000000000000000000000000000001', 2, '30000000000000000000000000000002', '70000000000000000000000000000002', 'QC2026111702', 80.000, 2.8000, 224.00, '开发环境期初库存'),
  ('60000000000000000000000000000003', '50000000000000000000000000000001', 3, '30000000000000000000000000000003', '70000000000000000000000000000003', 'QC2026111703', 30.000, 42.0000, 1260.00, '开发环境期初库存'),
  ('60000000000000000000000000000004', '50000000000000000000000000000001', 4, '30000000000000000000000000000004', '70000000000000000000000000000004', 'QC2026111704', 60.000, 12.5000, 750.00, '开发环境期初库存'),
  ('60000000000000000000000000000005', '50000000000000000000000000000001', 5, '30000000000000000000000000000005', '70000000000000000000000000000005', 'QC2026111705', 40.000, 8.5000, 340.00, '开发环境期初库存')
ON DUPLICATE KEY UPDATE product_id=VALUES(product_id), batch_id=VALUES(batch_id),
  quantity_change=VALUES(quantity_change), unit_cost=VALUES(unit_cost), amount_change=VALUES(amount_change);

INSERT INTO sm_inventory_ledger
  (id, flow_no, product_id, batch_id, batch_no, business_type, business_id, business_no,
   quantity_change, balance_quantity, unit_cost, amount_change, occurred_time, operator, remark, tenant_id)
VALUES
  ('80000000000000000000000000000001', 'KC20261117000001', '30000000000000000000000000000001', '70000000000000000000000000000001', 'QC2026111701', 'OPENING', '50000000000000000000000000000001', 'TZ20261117000001', 120.000, 120.000, 1.0000, 120.00, '2026-11-17 09:00:00', 'admin', '期初库存', 0),
  ('80000000000000000000000000000002', 'KC20261117000002', '30000000000000000000000000000002', '70000000000000000000000000000002', 'QC2026111702', 'OPENING', '50000000000000000000000000000001', 'TZ20261117000001', 80.000, 80.000, 2.8000, 224.00, '2026-11-17 09:00:00', 'admin', '期初库存', 0),
  ('80000000000000000000000000000003', 'KC20261117000003', '30000000000000000000000000000003', '70000000000000000000000000000003', 'QC2026111703', 'OPENING', '50000000000000000000000000000001', 'TZ20261117000001', 30.000, 30.000, 42.0000, 1260.00, '2026-11-17 09:00:00', 'admin', '期初库存', 0),
  ('80000000000000000000000000000004', 'KC20261117000004', '30000000000000000000000000000004', '70000000000000000000000000000004', 'QC2026111704', 'OPENING', '50000000000000000000000000000001', 'TZ20261117000001', 60.000, 60.000, 12.5000, 750.00, '2026-11-17 09:00:00', 'admin', '期初库存', 0),
  ('80000000000000000000000000000005', 'KC20261117000005', '30000000000000000000000000000005', '70000000000000000000000000000005', 'QC2026111705', 'OPENING', '50000000000000000000000000000001', 'TZ20261117000001', 40.000, 40.000, 8.5000, 340.00, '2026-11-17 09:00:00', 'admin', '期初库存', 0)
ON DUPLICATE KEY UPDATE product_id=VALUES(product_id), batch_id=VALUES(batch_id),
  quantity_change=VALUES(quantity_change), balance_quantity=VALUES(balance_quantity),
  unit_cost=VALUES(unit_cost), amount_change=VALUES(amount_change);

INSERT INTO sm_member_balance_flow
  (id, flow_no, member_id, business_type, business_id, amount_change, balance_after,
   occurred_time, operator, remark, tenant_id)
VALUES
  ('90000000000000000000000000000001', 'HYJE202611170001', '40000000000000000000000000000001',
   'ADJUST', '90000000000000000000000000000001', 100.00, 100.00, '2026-11-17 09:00:00', 'admin', '演示期初储值', 0)
ON DUPLICATE KEY UPDATE business_id=VALUES(business_id), amount_change=VALUES(amount_change), balance_after=VALUES(balance_after);

INSERT INTO sm_member_points_flow
  (id, flow_no, member_id, business_type, business_id, points_change, points_after,
   occurred_time, operator, remark, tenant_id)
VALUES
  ('90000000000000000000000000000002', 'HYJF202611170001', '40000000000000000000000000000001',
   'ADJUST', '90000000000000000000000000000002', 200, 200, '2026-11-17 09:00:00', 'admin', '演示期初积分', 0)
ON DUPLICATE KEY UPDATE business_id=VALUES(business_id), points_change=VALUES(points_change), points_after=VALUES(points_after);

