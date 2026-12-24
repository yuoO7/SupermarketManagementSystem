-- 超市角色登录首页配置（MySQL 8.0，可重复执行）
SET NAMES utf8mb4;

INSERT INTO sys_role_index
  (id, role_code, url, component, is_route, priority, status, create_by, create_time, update_by, update_time)
SELECT
  MD5(CONCAT('sm:homepage:', role_code)), role_code, '/supermarket/dashboard',
  'supermarket/dashboard/index', 1, 1, '1', 'admin', NOW(), 'admin', NOW()
FROM (
  SELECT 'sm_clerk' role_code
  UNION ALL
  SELECT 'sm_manager' role_code
) roles
ON DUPLICATE KEY UPDATE
  url=VALUES(url),
  component=VALUES(component),
  is_route=VALUES(is_route),
  priority=VALUES(priority),
  status=VALUES(status),
  update_by='admin',
  update_time=NOW();

-- 兼容历史库中使用非固定主键创建的同角色配置。
UPDATE sys_role_index
SET url='/supermarket/dashboard',
    component='supermarket/dashboard/index',
    is_route=1,
    priority=1,
    status='1',
    update_by='admin',
    update_time=NOW()
WHERE role_code IN ('sm_clerk', 'sm_manager');
