-- 任务7增量权限，可在已初始化数据库上重复执行。
SET @member_page = (SELECT id FROM sys_permission WHERE url='/supermarket/member' AND del_flag=0 LIMIT 1);
SET @supplier_page = (SELECT id FROM sys_permission WHERE url='/supermarket/supplier' AND del_flag=0 LIMIT 1);

INSERT INTO sys_permission(id,parent_id,name,is_route,menu_type,perms,perms_type,sort_no,always_show,is_leaf,keep_alive,hidden,del_flag,rule_flag,status,internal_or_external,create_by,create_time)
SELECT MD5(CONCAT('sm:',x.perms)),x.parent_id,x.name,0,2,x.perms,'1',x.sort_no,0,1,0,0,0,0,'1',0,'admin',NOW()
FROM (
 SELECT @member_page parent_id,'会员储值积分调整' name,'supermarket:member:adjust' perms,5 sort_no
 UNION ALL SELECT @supplier_page,'供应商付款登记','supermarket:supplier:payment',6
 UNION ALL SELECT @supplier_page,'供应商付款作废','supermarket:supplier:payment:void',7
) x WHERE x.parent_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM sys_permission p WHERE p.perms=x.perms AND p.del_flag=0);

INSERT INTO sys_role_permission(id,role_id,permission_id,operate_date)
SELECT MD5(CONCAT(r.id,':',p.id)),r.id,p.id,NOW() FROM sys_role r JOIN sys_permission p
 ON p.perms IN ('supermarket:member:adjust','supermarket:supplier:payment','supermarket:supplier:payment:void') AND p.del_flag=0
WHERE r.role_code IN ('admin','sm_manager') AND NOT EXISTS(SELECT 1 FROM sys_role_permission rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);
