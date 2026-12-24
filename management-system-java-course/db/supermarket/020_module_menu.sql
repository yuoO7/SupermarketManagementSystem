-- 小型超市管理系统：菜单骨架（MySQL 8.0，可重复执行）
-- 创建一级菜单和业务页面菜单；角色授权由 022 脚本统一处理。

SET NAMES utf8mb4;

SET @sm_root_id = '20261117000000000000000000000100';

INSERT INTO sys_permission
  (id, parent_id, name, url, component, redirect, is_route, menu_type, sort_no, always_show,
   icon, is_leaf, keep_alive, hidden, del_flag, rule_flag, status,
   internal_or_external, create_by, create_time)
SELECT
  @sm_root_id, NULL, '超市管理', '/supermarket', 'layouts/RouteView', '/supermarket/basic', 1, 0, 10, 0,
  'ant-design:shop-outlined', 0, 0, 0, 0, 0, '1', 0, 'admin', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM sys_permission WHERE url = '/supermarket' AND menu_type = 0
);

SET @sm_root_id = (
  SELECT id FROM sys_permission
  WHERE url = '/supermarket' AND menu_type = 0
  ORDER BY create_time LIMIT 1
);

-- 让重复执行可以修复名称、组件或图标等基础配置偏差。
UPDATE sys_permission
SET name = '超市管理',
    component = 'layouts/RouteView',
    redirect = '/supermarket/basic',
    is_route = 1,
    menu_type = 0,
    sort_no = 10,
    always_show = 0,
    icon = 'ant-design:shop-outlined',
    is_leaf = 0,
    hidden = 0,
    del_flag = 0,
    status = '1'
WHERE id = @sm_root_id;

DROP TEMPORARY TABLE IF EXISTS tmp_sm_module_menu;
CREATE TEMPORARY TABLE tmp_sm_module_menu (
  id varchar(32) NOT NULL,
  name varchar(50) NOT NULL,
  url varchar(120) NOT NULL,
  component varchar(255) NOT NULL,
  sort_no decimal(8,2) NOT NULL,
  icon varchar(100) NOT NULL
);

INSERT INTO tmp_sm_module_menu (id, name, url, component, sort_no, icon) VALUES
  ('20261117000000000000000000000101', '超市工作台', '/supermarket/dashboard', 'supermarket/dashboard/index', 1, 'ant-design:dashboard-outlined'),
  ('20261117000000000000000000000102', '基础资料', '/supermarket/basic', 'supermarket/basic/index', 2, 'ant-design:database-outlined'),
  ('20261117000000000000000000000103', '采购管理', '/supermarket/purchase', 'supermarket/purchase/index', 3, 'ant-design:shopping-outlined'),
  ('20261117000000000000000000000104', '销售出库', '/supermarket/sales', 'supermarket/sales/index', 4, 'ant-design:export-outlined'),
  ('20261117000000000000000000000105', '库存中心', '/supermarket/inventory', 'supermarket/inventory/index', 5, 'ant-design:inbox-outlined'),
  ('20261117000000000000000000000106', '会员管理', '/supermarket/member', 'supermarket/member/index', 6, 'ant-design:team-outlined'),
  ('20261117000000000000000000000107', '供应商管理', '/supermarket/supplier', 'supermarket/supplier/index', 7, 'ant-design:contacts-outlined'),
  ('20261117000000000000000000000108', '经营报表', '/supermarket/report', 'supermarket/report/index', 8, 'ant-design:bar-chart-outlined');

INSERT INTO sys_permission
  (id, parent_id, name, url, component, is_route, menu_type, sort_no, always_show,
   icon, is_leaf, keep_alive, hidden, del_flag, rule_flag, status,
   internal_or_external, create_by, create_time)
SELECT
  m.id, @sm_root_id, m.name, m.url, m.component, 1, 1, m.sort_no, 0,
  m.icon, 1, 1, 0, 0, 0, '1', 0, 'admin', NOW()
FROM tmp_sm_module_menu m
WHERE NOT EXISTS (
  SELECT 1 FROM sys_permission p WHERE p.url = m.url
);

UPDATE sys_permission p
JOIN tmp_sm_module_menu m ON m.url = p.url
SET p.parent_id = @sm_root_id,
    p.name = m.name,
    p.component = m.component,
    p.is_route = 1,
    p.menu_type = 1,
    p.sort_no = m.sort_no,
    p.icon = m.icon,
    p.is_leaf = 1,
    p.keep_alive = 1,
    p.hidden = 0,
    p.del_flag = 0,
    p.status = '1';

DROP TEMPORARY TABLE IF EXISTS tmp_sm_module_menu;
