-- 超市工作台聚合查询权限（MySQL 8.0，可重复执行）
SET NAMES utf8mb4;
SET @dashboard_page=(SELECT id FROM sys_permission WHERE url='/supermarket/dashboard' AND del_flag=0 LIMIT 1);
SET @dashboard_perm='supermarket:dashboard:view';

INSERT INTO sys_permission(id,parent_id,name,is_route,menu_type,perms,perms_type,sort_no,always_show,is_leaf,keep_alive,hidden,del_flag,rule_flag,status,internal_or_external,create_by,create_time)
SELECT MD5(CONCAT('sm:',@dashboard_perm)),@dashboard_page,'工作台查看',0,2,@dashboard_perm,'1',1,0,1,0,1,0,0,'1',0,'admin',NOW()
WHERE @dashboard_page IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_permission WHERE perms=@dashboard_perm AND del_flag=0);

INSERT INTO sys_role_permission(id,role_id,permission_id,operate_date)
SELECT MD5(CONCAT(r.id,':',p.id)),r.id,p.id,NOW()
FROM sys_role r JOIN sys_permission p ON p.perms=@dashboard_perm AND p.del_flag=0
WHERE r.role_code IN ('sm_clerk','sm_manager')
  AND NOT EXISTS(SELECT 1 FROM sys_role_permission rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);
