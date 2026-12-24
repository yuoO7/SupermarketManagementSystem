-- 本地 Ollama AI 助手菜单（MySQL 8.0，可重复执行）
SET NAMES utf8mb4;

SET @ai_page_id = '20261119000000000000000000000101';

INSERT INTO sys_permission
  (id, parent_id, name, url, component, is_route, menu_type, sort_no, always_show,
   icon, is_leaf, keep_alive, hidden, del_flag, rule_flag, status,
   internal_or_external, create_by, create_time)
SELECT
  @ai_page_id, NULL, 'AI助手', '/ai-assistant', 'super/airag/aiapp/chat/AiChat', 1, 1, 20, 0,
  'ant-design:robot-outlined', 1, 1, 0, 0, 0, '1', 0, 'admin', NOW()
WHERE NOT EXISTS (
  SELECT 1 FROM sys_permission WHERE url = '/ai-assistant' AND menu_type = 1
);

SET @ai_page_id = (
  SELECT id FROM sys_permission
  WHERE url = '/ai-assistant' AND menu_type = 1
  ORDER BY create_time LIMIT 1
);

UPDATE sys_permission
SET parent_id = NULL,
    name = 'AI助手',
    component = 'super/airag/aiapp/chat/AiChat',
    is_route = 1,
    menu_type = 1,
    sort_no = 20,
    icon = 'ant-design:robot-outlined',
    is_leaf = 1,
    keep_alive = 1,
    hidden = 0,
    del_flag = 0,
    status = '1'
WHERE id = @ai_page_id;

-- 系统管理员、店长和店员均可使用本地 AI 助手。
INSERT INTO sys_role_permission (id, role_id, permission_id, operate_date)
SELECT MD5(CONCAT(r.id, ':', @ai_page_id)), r.id, @ai_page_id, NOW()
FROM sys_role r
WHERE r.role_code IN ('admin', 'sm_manager', 'sm_clerk')
  AND @ai_page_id IS NOT NULL
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_permission rp
    WHERE rp.role_id = r.id AND rp.permission_id = @ai_page_id
  );
