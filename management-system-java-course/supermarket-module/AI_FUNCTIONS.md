# AI 助手的经营数据函数

`POST /airag/chat/send` 继续接收 `content` 和最多 20 条 `user` / `assistant` 历史消息。后端使用 `jeecg.ai-chat` 配置的模型、地址、API Key 和超时。开发环境从 `OPENAI_API_KEY` 读取密钥。浏览器接收 `MESSAGE`（JSON 的 `content` 字段）和最终的 `DONE`（`[DONE]`）。

后端在请求线程读取 Shiro 权限，向 Qwen 声明获准使用的函数，并在执行时复核白名单。库存权限为 `supermarket:inventory:list`，报表权限为 `supermarket:report:view`。无权限时仍可普通对话。查询按项目单门店口径，服务端把查询结果作为 `role=tool` 的 JSON 字符串连同对应 `tool_call_id` 发回百炼。每次提问最多 4 轮工具调用、合计 8 次查询，随后只生成文字。所有函数只读。

## 参数与结果

所有参数可省略。整数参数不接受字符串或小数。列表的 `limit` 为 1–30，默认 10。`keyword` 为 1–64 字符的商品名或条码片段，省略时查全部。`days` 为 1–90。趋势和热销可用 `startDate` 与 `endDate` 替代 `days`，格式为 `yyyy-MM-dd`，含首尾，跨度最多 90 天，结束日最晚为今天。今天按北京时间确定，当天数据只统计至查询时。

| 函数 | 权限 | 参数及默认值 | 返回内容 |
| --- | --- | --- | --- |
| `query_inventory` | 库存 | `keyword, limit` | 启用商品的名称、条码、单位、预警值、账面总量、已过期量、未过期量、最近到期日。含零库存，按账面量减预警值升序 |
| `inventory_alerts` | 库存 | `keyword, limit, type=LOW, expiryDays=30` | LOW 返回账面量小于等于预警值的启用商品。EXPIRING 返回今天至未来 expiryDays 天内到期的有余量批次（0–365 天，含边界）。EXPIRED 返回今天以前到期的有余量批次。批次结果含名称、条码、单位、批次号、到期日和数量 |
| `sales_trend` | 报表 | `days=7` 或起止日 | `daily` 按日升序，含 date、sales、returns、net、orders。另有本期合计、previousStart、previousNet、netChange、netChangePercent |
| `best_selling` | 报表 | `days=30` 或起止日，`sortBy=QUANTITY, limit` | 返回商品、销售与退回数量及金额、净销量、净销售额、当前库存和期间最后销售时间。QUANTITY 按净销量，AMOUNT 按净销售额，降序且仅列所选指标为正的商品 |
| `slow_moving` | 报表 | `days=30, limit` | 与滞销报表一致，从数据库当前日期减 days 天的零点起无已完成销售且账面有库存。返回名称、条码、库存、最后销售时间或“从未售出” |
| `suggest_restock` | 库存和报表 | `days=30, coverageDays=7, keyword, limit` | 覆盖 1–60 天。按建议量降序列出启用商品的正缺口。每项含 inputs（名称、条码、单位、预警值、未过期库存、销售量、退回量）、dailyNet、suggestedQuantity |

销售与退回只计已完成且未删除的单据，按各自业务日期归集。趋势、热销和进货回溯期含今天。净销售额为销售额减同期退回额，金额单位为元。趋势补齐无交易日，与紧邻的等长上期比较，上期净额小于等于零时返回百分比不可计算的说明。

进货建议量为 `ceil(max(销量 - 退回量, 0) × coverageDays / days + 预警值 - 未过期库存)`。日均展示保留四位，最终缺口按原始精度向上取整。到期日为今天或未设置到期日的余量计入未过期库存。零销量时仅补至预警值。计算未纳入在途采购、未来到期损耗和包装规格。

## 返回约定和失败处理

每轮模型请求遇到连接中断、超时或上游 5xx 等临时故障时，独立重试一次，复用已完成的工具结果。一次提问最多 5 轮、共 10 次模型请求。收到完整的 `finish_reason=tool_calls` 或 `stop` 后校验本轮结果，无需等待额外的 `[DONE]`。

每次新提问先使用流式响应。若连接中断，本次提问的重试及后续轮次使用 `stream=false` 接收完整 JSON，Qwen4 Max 此时关闭思考模式。浏览器继续接收 SSE，若 `MESSAGE` 包含 `replace=true`，前端以该片段替换本次未完成的回答，后续片段继续追加。浏览器断开时停止处理。

模型持续断线时，如本次已有进货建议结果，系统直接展示最近一次计算的表格和口径。若“一周进货建议”快捷问题在首次连接时就失败，系统按近 30 天、覆盖 7 天的参数调用相同的只读函数，仍须同时具备库存和报表权限。

成功结果包含 `ok=true`、`asOf` 和 `data`。所有 data 含计算口径 `basis`，列表另含 `items` 与 `hasMore`。空数组表示查询成功且无匹配项。hasMore 为真时只展示了部分结果，不能据此推算总数。

```json
{"ok":true,"asOf":"2026-05-10","data":{"basis":"启用商品账面库存 ≤ 预警值","items":[],"hasMore":false}}
```

失败结果包含 `ok=false`、`code`、`message`。`INVALID_ARGUMENTS` 可由模型修正后重试。`UNKNOWN_TOOL` 与 `FORBIDDEN` 拒绝执行。`QUERY_FAILED` 表示数据源查询失败。服务端拦截重复字段、未知参数、非法日期和超范围数值。模型流中断时丢弃未完成的工具调用，无法恢复时提示错误。

```json
{"ok":false,"code":"INVALID_ARGUMENTS","message":"days 应为 1 到 90 的整数"}
```
