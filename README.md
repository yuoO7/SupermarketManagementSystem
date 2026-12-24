# 小型超市管理系统

面向单门店、单仓库的后台管理系统。店员登记销售出库，店长审核单据并核对库存、供应商往来和经营报表。系统基于 JeecgBoot 的用户、角色和菜单权限体系，超市业务集中在独立的 `supermarket-module` 模块中。

## 面试演示路线

1. **查库存**。用店长账号选择一个有库存的商品，记下可用数量和批次。
2. **登记销售**。切换到店员账号，创建该商品的销售出库单并提交。店员可以查询商品和会员，审核由店长完成。
3. **审核并核对**。切回店长账号审核单据，在库存台账中按商品查找出库记录，对照销售数量和库存变化。
4. **查看经营结果**。在日报中选择当天，查看销售情况。配置了 AI 助手后，还可以提问「哪些商品的库存低于预警值？」并对照库存列表。

## 功能与技术栈

| 业务 | 功能 |
| --- | --- |
| 商品与采购 | 商品分类、商品资料、采购入库审核 |
| 库存 | 库存汇总、批次查询、盘点、报损和库存台账 |
| 销售与会员 | 销售出库、销售退回、会员资料和余额流水 |
| 供应商 | 应付款查询、付款登记和付款作废 |
| 经营分析 | 日报、热销与滞销商品、利润报表 |
| AI 助手 | Qwen 根据用户权限调用只读查询，返回库存预警和经营数据 |

- 后端采用 Java 17、Spring Boot、JeecgBoot 3.8.1、MyBatis-Plus 和 Shiro。
- 前端采用 Vue 3、TypeScript、Vite、Pinia 和 Ant Design Vue。
- 数据存储使用 MySQL 8.0 和 Redis。

## 本地运行

准备 JDK 17、Maven、MySQL 8.0、Redis、Node.js 20 和 pnpm。以下命令分别从仓库根目录开始执行。

### 1. 初始化数据库

在全新的本地数据库中，按[初始化说明](management-system-java-course/db/supermarket/README.md)依次执行 `000` 至 `030` 的脚本，再按文件名顺序执行所需的 `040` 至 `080` 功能补丁。演示账号和角色见同一文档。

**请使用空库。** 初始化脚本包含 `DROP TABLE`，会删除已有的同名表。

### 2. 配置并启动后端

启动 Redis，打开[开发环境配置](management-system-java-course/jeecg-module-system/jeecg-system-start/src/main/resources/application-dev.yml)，将 MySQL 数据库设为 `jeecg_supermarket`，填写本地数据库和 Redis 连接信息。

公开配置中的 `CHANGE_ME` 是占位符。先移除两处单独成行的 `CHANGE_ME`，再按需填写各配置项的值。使用上述 SQL 手动初始化时，将 `spring.flyway.enabled` 设为 `false`，避免重复执行迁移。

```bash
cd management-system-java-course
mvn -pl jeecg-module-system/jeecg-system-start -am package -DskipTests
java -jar jeecg-module-system/jeecg-system-start/target/jeecg-system-start-3.8.1.jar
```

后端默认地址为 `http://localhost:8080/jeecg-boot`。如需使用 AI 助手，在启动前设置环境变量 `OPENAI_API_KEY`，并核对 `jeecg.ai-chat` 的模型和服务地址。

### 3. 启动前端

在另一个终端执行以下命令。

```bash
cd management-system-vue-course
pnpm install --frozen-lockfile
pnpm dev
```

打开 [http://localhost:3100](http://localhost:3100)。开发服务器会将 `/jeecgboot` 请求转发到后端的 `/jeecg-boot`。

## 项目入口

- [后端业务模块](management-system-java-course/supermarket-module/src/main/java/org/jeecg/modules/supermarket) · [前端业务页面](management-system-vue-course/src/views/supermarket)
- [数据库脚本](management-system-java-course/db/supermarket) · [AI 助手查询函数与权限](management-system-java-course/supermarket-module/AI_FUNCTIONS.md)
- [项目范围和角色设计](PROJECT_SCOPE.md)
