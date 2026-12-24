-- 小型超市管理系统：按钮权限、角色及测试账号（MySQL 8.0，可重复执行）
-- 测试账号初始密码统一为 123456，仅供本地开发，首次登录后应修改。

SET NAMES utf8mb4;

DROP TEMPORARY TABLE IF EXISTS tmp_sm_button;
CREATE TEMPORARY TABLE tmp_sm_button (
  parent_url varchar(255) NOT NULL,
  permission_name varchar(100) NOT NULL,
  perms varchar(100) NOT NULL,
  sort_no decimal(8,2) NOT NULL,
  PRIMARY KEY (perms)
);

INSERT INTO tmp_sm_button VALUES
  ('/supermarket/basic', '商品查询', 'supermarket:product:list', 1),
  ('/supermarket/basic', '商品新增', 'supermarket:product:add', 2),
  ('/supermarket/basic', '商品编辑', 'supermarket:product:edit', 3),
  ('/supermarket/basic', '商品删除', 'supermarket:product:delete', 4),
  ('/supermarket/basic', '分类查询', 'supermarket:category:list', 5),
  ('/supermarket/basic', '分类新增', 'supermarket:category:add', 6),
  ('/supermarket/basic', '分类编辑', 'supermarket:category:edit', 7),
  ('/supermarket/basic', '分类删除', 'supermarket:category:delete', 8),
  ('/supermarket/supplier', '供应商查询', 'supermarket:supplier:list', 1),
  ('/supermarket/supplier', '供应商新增', 'supermarket:supplier:add', 2),
  ('/supermarket/supplier', '供应商编辑', 'supermarket:supplier:edit', 3),
  ('/supermarket/supplier', '供应商删除', 'supermarket:supplier:delete', 4),
  ('/supermarket/member', '会员查询', 'supermarket:member:list', 1),
  ('/supermarket/member', '会员新增', 'supermarket:member:add', 2),
  ('/supermarket/member', '会员编辑', 'supermarket:member:edit', 3),
  ('/supermarket/member', '会员删除', 'supermarket:member:delete', 4),
  ('/supermarket/member', '会员储值积分调整', 'supermarket:member:adjust', 5),
  ('/supermarket/purchase', '采购查询', 'supermarket:purchase:list', 1),
  ('/supermarket/purchase', '采购新增', 'supermarket:purchase:add', 2),
  ('/supermarket/purchase', '采购编辑', 'supermarket:purchase:edit', 3),
  ('/supermarket/purchase', '采购提交', 'supermarket:purchase:submit', 4),
  ('/supermarket/purchase', '采购取消', 'supermarket:purchase:cancel', 5),
  ('/supermarket/purchase', '采购入库', 'supermarket:purchase:stockIn', 6),
  ('/supermarket/purchase', '入库审核', 'supermarket:purchase:audit', 7),
  ('/supermarket/purchase', '供应商应付查询', 'supermarket:payable:list', 8),
  ('/supermarket/sales', '销售出库查询', 'supermarket:sales:list', 1),
  ('/supermarket/sales', '销售出库新增', 'supermarket:sales:add', 2),
  ('/supermarket/sales', '销售出库编辑', 'supermarket:sales:edit', 3),
  ('/supermarket/sales', '销售出库审核', 'supermarket:sales:audit', 4),
  ('/supermarket/sales', '销售退回', 'supermarket:sales:return', 5),
  ('/supermarket/sales', '销售改价', 'supermarket:sales:price', 6),
  ('/supermarket/inventory', '库存查询', 'supermarket:inventory:list', 1),
  ('/supermarket/inventory', '商品报损', 'supermarket:inventory:loss', 2),
  ('/supermarket/inventory', '库存盘点', 'supermarket:inventory:stocktake', 3),
  ('/supermarket/inventory', '库存审核', 'supermarket:inventory:audit', 4),
  ('/supermarket/report', '经营报表查看', 'supermarket:report:view', 1),
  ('/supermarket/report', '经营报表导出', 'supermarket:report:export', 2);

INSERT INTO sys_permission
  (id, parent_id, name, url, component, is_route, menu_type, perms, perms_type,
   sort_no, always_show, is_leaf, keep_alive, hidden, del_flag, rule_flag,
   status, internal_or_external, create_by, create_time)
SELECT MD5(CONCAT('sm:permission:', b.perms)), p.id, b.permission_name, NULL, NULL,
       0, 2, b.perms, '1', b.sort_no, 0, 1, 0, 1, 0, 0, '1', 0, 'admin', NOW()
FROM tmp_sm_button b
JOIN sys_permission p ON p.url = b.parent_url AND p.menu_type = 1
WHERE NOT EXISTS (SELECT 1 FROM sys_permission x WHERE x.perms = b.perms);

UPDATE sys_permission x
JOIN tmp_sm_button b ON b.perms = x.perms
JOIN sys_permission p ON p.url = b.parent_url AND p.menu_type = 1
SET x.parent_id = p.id, x.name = b.permission_name, x.menu_type = 2,
    x.perms_type = '1', x.sort_no = b.sort_no, x.hidden = 1,
    x.del_flag = 0, x.status = '1';

INSERT INTO sys_role
  (id, role_name, role_code, description, create_by, create_time, tenant_id)
VALUES
  ('20261117000000000000000000000301', '超市店长', 'sm_manager', '超市全部业务管理权限', 'admin', NOW(), 0),
  ('20261117000000000000000000000302', '超市店员', 'sm_clerk', '日常查询、销售出库及基础会员操作权限', 'admin', NOW(), 0)
ON DUPLICATE KEY UPDATE
  role_name = VALUES(role_name), description = VALUES(description), tenant_id = 0;

INSERT INTO sys_user
  (id, username, realname, password, salt, status, del_flag, work_no,
   create_by, create_time, user_identity, login_tenant_id)
VALUES
  ('20261117000000000000000000000401', 'sm_manager', '超市测试店长',
   '0740bba545a32eba57aec9bfdc49ed6a', 'SmMgr001', 1, 0, 'SM0001',
   'admin', NOW(), 1, 0),
  ('20261117000000000000000000000402', 'sm_clerk', '超市测试店员',
   'f41aac443b95f76610f6efe2abbaeb8c', 'SmClk001', 1, 0, 'SM0002',
   'admin', NOW(), 1, 0)
ON DUPLICATE KEY UPDATE
  realname = VALUES(realname), password = VALUES(password), salt = VALUES(salt),
  status = 1, del_flag = 0, login_tenant_id = 0;

INSERT INTO sys_user_role (id, user_id, role_id, tenant_id)
SELECT MD5(CONCAT(u.id, ':', r.id)), u.id, r.id, 0
FROM sys_user u
JOIN sys_role r
  ON (u.username = 'sm_manager' AND r.role_code = 'sm_manager')
  OR (u.username = 'sm_clerk' AND r.role_code = 'sm_clerk')
WHERE NOT EXISTS (
  SELECT 1 FROM sys_user_role ur WHERE ur.user_id = u.id AND ur.role_id = r.id
);

SET @sm_root_id = (
  SELECT id FROM sys_permission
  WHERE url = '/supermarket' AND menu_type = 0 AND del_flag = 0
  ORDER BY create_time LIMIT 1
);

-- 先清理旧版本可能遗留的经营权限：系统管理员默认不承担经营操作，
-- 店员只保留查询、创建销售出库单和会员查询能力。
DELETE rp
FROM sys_role_permission rp
JOIN sys_role r ON r.id = rp.role_id
JOIN sys_permission p ON p.id = rp.permission_id
WHERE r.role_code = 'admin'
  AND (p.id = @sm_root_id
       OR p.parent_id = @sm_root_id
       OR p.parent_id IN (SELECT id FROM sys_permission WHERE parent_id = @sm_root_id));

DELETE rp
FROM sys_role_permission rp
JOIN sys_role r ON r.id = rp.role_id
JOIN sys_permission p ON p.id = rp.permission_id
WHERE r.role_code = 'sm_clerk'
  AND (p.id = @sm_root_id
       OR p.parent_id = @sm_root_id
       OR p.parent_id IN (SELECT id FROM sys_permission WHERE parent_id = @sm_root_id));

-- 店长拥有超市模块全部菜单、页面和按钮权限。
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT MD5(CONCAT(r.id, ':', p.id)), r.id, p.id, NOW()
FROM sys_role r
JOIN sys_permission p ON p.id = @sm_root_id
  OR p.parent_id = @sm_root_id
  OR p.parent_id IN (SELECT id FROM sys_permission WHERE parent_id = @sm_root_id)
WHERE r.role_code = 'sm_manager'
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

-- 店员可维护自己创建的销售草稿及发起销售退回，但不具备会员维护、销售改价、审核、作废、库存、采购和报表权限。
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT MD5(CONCAT(r.id, ':', p.id)), r.id, p.id, NOW()
FROM sys_role r
JOIN sys_permission p ON
     p.id = @sm_root_id
  OR p.url IN ('/supermarket/dashboard', '/supermarket/basic', '/supermarket/sales',
               '/supermarket/member')
  OR p.perms IN ('supermarket:product:list', 'supermarket:member:list',
                 'supermarket:sales:list', 'supermarket:sales:add', 'supermarket:sales:edit',
                 'supermarket:sales:return')
WHERE r.role_code = 'sm_clerk'
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );

DROP TEMPORARY TABLE IF EXISTS tmp_sm_button;

