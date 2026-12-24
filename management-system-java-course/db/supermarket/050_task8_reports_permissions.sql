-- 任务8：经营报表及员工权限增量脚本（MySQL 8.0，可重复执行）
SET NAMES utf8mb4;

-- 确保经营报表按钮权限存在。
SET @report_page=(SELECT id FROM sys_permission WHERE url='/supermarket/report' AND del_flag=0 LIMIT 1);
INSERT INTO sys_permission(id,parent_id,name,is_route,menu_type,perms,perms_type,sort_no,always_show,is_leaf,keep_alive,hidden,del_flag,rule_flag,status,internal_or_external,create_by,create_time)
SELECT MD5(CONCAT('sm:',x.perms)),@report_page,x.name,0,2,x.perms,'1',x.sort_no,0,1,0,1,0,0,'1',0,'admin',NOW()
FROM (SELECT '经营报表查看' name,'supermarket:report:view' perms,1 sort_no UNION ALL SELECT '经营报表导出','supermarket:report:export',2) x
WHERE @report_page IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_permission p WHERE p.perms=x.perms AND p.del_flag=0);

SET @sm_root=(SELECT id FROM sys_permission WHERE url='/supermarket' AND menu_type=0 AND del_flag=0 LIMIT 1);
-- 清理三类角色的超市权限后按职责重建，避免历史增量脚本造成越权。
DELETE rp FROM sys_role_permission rp JOIN sys_role r ON r.id=rp.role_id JOIN sys_permission p ON p.id=rp.permission_id
WHERE r.role_code IN ('sm_clerk','sm_manager','admin') AND (p.id=@sm_root OR p.parent_id=@sm_root OR p.parent_id IN (SELECT id FROM sys_permission WHERE parent_id=@sm_root));

-- 店长：全部经营菜单及按钮。
INSERT INTO sys_role_permission(id,role_id,permission_id,operate_date)
SELECT MD5(CONCAT(r.id,':',p.id)),r.id,p.id,NOW() FROM sys_role r JOIN sys_permission p
 ON p.id=@sm_root OR p.parent_id=@sm_root OR p.parent_id IN (SELECT id FROM sys_permission WHERE parent_id=@sm_root)
WHERE r.role_code='sm_manager' AND p.del_flag=0;

-- 店员：工作台、基础查询、销售制单、销售退回制单和会员查询；无改价、审核、报损、盘点和人工调整。
INSERT INTO sys_role_permission(id,role_id,permission_id,operate_date)
SELECT MD5(CONCAT(r.id,':',p.id)),r.id,p.id,NOW() FROM sys_role r JOIN sys_permission p ON
 p.id=@sm_root OR p.url IN ('/supermarket/dashboard','/supermarket/basic','/supermarket/sales','/supermarket/member') OR
 p.perms IN ('supermarket:product:list','supermarket:category:list','supermarket:member:list','supermarket:sales:list','supermarket:sales:add','supermarket:sales:edit','supermarket:sales:return')
WHERE r.role_code='sm_clerk' AND p.del_flag=0;

-- 系统管理员只负责系统管理，默认不授予超市经营菜单和按钮。
