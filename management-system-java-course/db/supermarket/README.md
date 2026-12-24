# 小型超市数据库初始化

目标数据库：`jeecg_supermarket`（MySQL 8.0，`utf8mb4_general_ci`）。

## 执行顺序

1. `000_create_database.sql`：创建开发数据库。
2. `001_jeecg_system.sql`：从原 Jeecg 底座导出的系统表及基础数据。该脚本包含 `DROP TABLE`，仅用于全新数据库初始化。
3. `010_business_schema.sql`：创建全部 `sm_` 业务表和索引。
4. `020_module_menu.sql`：创建超市模块菜单。
5. `021_module_dict.sql`：创建业务字典。
6. `022_permissions_accounts.sql`：创建按钮权限、角色及测试账号。
7. `030_demo_data.sql`：创建少量基础资料、会员期初流水和期初库存。

功能补丁按需继续执行：`040_*` 至 `080_ai_assistant.sql`。其中 `080_ai_assistant.sql` 创建侧边栏“AI助手”菜单，并授权给系统管理员、店长和店员。

PowerShell 示例（密码通过进程环境变量传递，不写入命令历史或脚本）：

```powershell
$env:MYSQL_PWD = '<本机 MySQL 密码>'
$mysql = 'D:\MySQL\MySQL Server 8.0\bin\mysql.exe'
& $mysql -uroot -h 127.0.0.1 --default-character-set=utf8mb4 -e 'source db/supermarket/000_create_database.sql'
& $mysql -uroot -h 127.0.0.1 --default-character-set=utf8mb4 jeecg_supermarket -e 'source db/supermarket/001_jeecg_system.sql'
& $mysql -uroot -h 127.0.0.1 --default-character-set=utf8mb4 jeecg_supermarket -e 'source db/supermarket/010_business_schema.sql'
& $mysql -uroot -h 127.0.0.1 --default-character-set=utf8mb4 jeecg_supermarket -e 'source db/supermarket/020_module_menu.sql'
& $mysql -uroot -h 127.0.0.1 --default-character-set=utf8mb4 jeecg_supermarket -e 'source db/supermarket/021_module_dict.sql'
& $mysql -uroot -h 127.0.0.1 --default-character-set=utf8mb4 jeecg_supermarket -e 'source db/supermarket/022_permissions_accounts.sql'
& $mysql -uroot -h 127.0.0.1 --default-character-set=utf8mb4 jeecg_supermarket -e 'source db/supermarket/030_demo_data.sql'
Remove-Item Env:MYSQL_PWD
```

## 本地测试账号

| 账号 | 初始密码 | 角色 | 权限说明 |
| --- | --- | --- | --- |
| `sm_manager` | `123456` | 超市店长 | 超市模块全部菜单和按钮权限 |
| `sm_clerk` | `123456` | 超市店员 | 商品/会员/销售查询和创建销售出库单；不能编辑价格、审核、退回、作废、调整库存、采购或查看经营报表 |

测试账号只用于本地开发，禁止直接用于生产环境。

## 数据说明

- Jeecg 底座保留 `sys_*`、`qrtz_*`、`oauth2_registered_client` 和 `oss_file`，不迁移旧 WMS 及示例业务表。
- 业务层不使用物理外键，关联字段均有普通索引；这样更适合 Jeecg 的软删除和历史单据保留方式。
- 金额及单价统一使用 `decimal(12,2)`，数量统一使用 `decimal(12,3)`；批次库存数量有数据库非负约束。
- 业务单据完成时才应更新批次库存并写入库存流水；业务实现需在同一数据库事务内完成。
- 演示期初库存通过一张已完成的库存调整单、五个批次和五条库存流水建立，账实可追溯。

