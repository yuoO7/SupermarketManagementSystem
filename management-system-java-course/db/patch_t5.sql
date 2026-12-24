-- 任务五增量补丁：销售草稿编辑与店长改价权限（MySQL 8.0，可重复执行）
SET NAMES utf8mb4;

SET @sm_sales_menu_id = (
  SELECT id FROM sys_permission
  WHERE url = '/supermarket/sales' AND menu_type = 1 AND del_flag = 0
  ORDER BY create_time LIMIT 1
);

INSERT INTO sys_permission
  (id, parent_id, name, url, component, is_route, menu_type, perms, perms_type,
   sort_no, always_show, is_leaf, keep_alive, hidden, del_flag, rule_flag,
   status, internal_or_external, create_by, create_time)
SELECT MD5('sm:permission:supermarket:sales:price'), @sm_sales_menu_id, '销售改价',
       NULL, NULL, 0, 2, 'supermarket:sales:price', '1', 6, 0, 1, 0, 1, 0, 0,
       '1', 0, 'admin', NOW()
WHERE @sm_sales_menu_id IS NOT NULL
  AND NOT EXISTS (SELECT 1 FROM sys_permission WHERE perms = 'supermarket:sales:price');

UPDATE sys_permission
SET parent_id = @sm_sales_menu_id, name = '销售改价', menu_type = 2,
    perms_type = '1', sort_no = 6, hidden = 1, del_flag = 0, status = '1'
WHERE perms = 'supermarket:sales:price';

-- 店长获得改价权限。
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT MD5(CONCAT(r.id, ':', p.id)), r.id, p.id, NOW()
FROM sys_role r JOIN sys_permission p ON p.perms = 'supermarket:sales:price'
WHERE r.role_code = 'sm_manager'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 店员可编辑销售草稿/已驳回单，但仍无改价、审核和退回权限。
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT MD5(CONCAT(r.id, ':', p.id)), r.id, p.id, NOW()
FROM sys_role r JOIN sys_permission p ON p.perms = 'supermarket:sales:edit'
WHERE r.role_code = 'sm_clerk'
  AND NOT EXISTS (SELECT 1 FROM sys_role_permission rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

DELETE rp FROM sys_role_permission rp
JOIN sys_role r ON r.id = rp.role_id
JOIN sys_permission p ON p.id = rp.permission_id
WHERE r.role_code = 'sm_clerk' AND p.perms = 'supermarket:sales:price';
