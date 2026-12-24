-- 任务4补充：将到货登记与入库审核拆分为独立步骤（MySQL 8.0）
USE jeecg_supermarket;

ALTER TABLE sm_stock_in
  ADD COLUMN IF NOT EXISTS payable_due_date date DEFAULT NULL COMMENT '供应商应付到期日' AFTER total_amount;
