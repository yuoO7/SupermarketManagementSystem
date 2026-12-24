package org.jeecg.modules.supermarket.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.supermarket.dto.DailySalesReport;
import org.jeecg.modules.supermarket.mapper.AiInventoryMapper;
import org.jeecg.modules.supermarket.mapper.AiInventoryMapper.Demand;
import org.jeecg.modules.supermarket.service.ReportService;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static java.math.BigDecimal.ZERO;
import static java.time.temporal.ChronoUnit.DAYS;

@Slf4j
@Service
@RequiredArgsConstructor
public class ChatToolService {
    private final ObjectMapper json;
    private final AiInventoryMapper inventory;
    private final ReportService reports;

    public Map<String, Object> execute(String name, String arguments, Set<ChatTool> allowed, LocalDate today) {
        ChatTool tool = Arrays.stream(ChatTool.values()).filter(t -> t.name.equals(name)).findFirst().orElse(null);
        if (tool == null) return error("UNKNOWN_TOOL", "未定义的工具");
        if (!allowed.contains(tool)) return error("FORBIDDEN", "当前用户没有此查询权限");
        JsonNode args;
        try {
            args = json.reader().with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                    DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY).readTree(arguments);
            tool.validate(args, today);
        } catch (JsonProcessingException e) {
            return error("INVALID_ARGUMENTS", "请传入合法的 JSON 对象");
        } catch (IllegalArgumentException e) {
            return error("INVALID_ARGUMENTS", e.getMessage());
        }

        try {
            int limit = args.path("limit").asInt(10);
            String keyword = args.has("keyword") ? args.get("keyword").asText().trim() : null;
            int days = args.path("days").asInt(tool == ChatTool.TREND ? 7 : 30);
            LocalDate start = LocalDate.parse(args.path("startDate").asText(today.minusDays(days - 1).toString()));
            LocalDate end = LocalDate.parse(args.path("endDate").asText(today.toString()));
            Object data = switch (tool) {
                case INVENTORY -> page(inventory.stock(today, keyword, false, limit + 1), limit,
                        "启用商品，账面库存含过期量，可用量已扣过期量，按库存与预警值的差升序");
                case ALERTS -> alerts(today, keyword, args, limit);
                case TREND -> trend(start, end);
                case HOT -> hot(start, end, args.path("sortBy").asText("QUANTITY"), limit);
                case SLOW -> slow(today, days, limit);
                case RESTOCK -> restock(today, keyword, days, args.path("coverageDays").asInt(7), limit);
            };
            return Map.of("ok", true, "asOf", today.toString(), "data", data);
        } catch (RuntimeException e) {
            log.warn("AI 工具查询失败 tool={}, error={}", name, e.getClass().getSimpleName());
            return error("QUERY_FAILED", "系统数据查询失败，请稍后重试");
        }
    }

    private Map<String, Object> error(String code, String message) {
        return Map.of("ok", false, "code", code, "message", message);
    }

    private Map<String, Object> page(List<?> rows, int limit, String basis) {
        return Map.of("basis", basis, "items", rows.subList(0, Math.min(limit, rows.size())),
                "hasMore", rows.size() > limit);
    }

    private Object alerts(LocalDate today, String keyword, JsonNode args, int limit) {
        String type = args.path("type").asText("LOW");
        if ("LOW".equals(type)) {
            return page(inventory.stock(today, keyword, true, limit + 1), limit, "启用商品账面库存 ≤ 预警值");
        }
        LocalDate until = today.plusDays(args.path("expiryDays").asInt(30));
        boolean expired = "EXPIRED".equals(type);
        return page(inventory.batches(today, until, keyword, expired, limit + 1), limit,
                expired ? "有余量且到期日早于今天的批次" : "有余量且今天至" + until + "到期的批次（含首尾）");
    }

    private record Day(LocalDate date, BigDecimal sales, BigDecimal returns, BigDecimal net, long orders) {}

    private Object trend(LocalDate start, LocalDate end) {
        LocalDate previous = start.minusDays(DAYS.between(start, end) + 1);
        var byDate = reports.daily(previous, end).stream()
                .collect(Collectors.toMap(DailySalesReport::getReportDate, Function.identity()));
        BigDecimal previousNet = ZERO;
        BigDecimal sales = ZERO;
        BigDecimal returns = ZERO;
        long orders = 0;
        List<Day> daily = new ArrayList<>();
        for (LocalDate date = previous; !date.isAfter(end); date = date.plusDays(1)) {
            DailySalesReport row = byDate.get(date);
            if (date.isBefore(start)) {
                if (row != null) previousNet = previousNet.add(row.getNetSalesAmount());
                continue;
            }
            Day day = row == null ? new Day(date, ZERO, ZERO, ZERO, 0)
                    : new Day(date, row.getSalesAmount(), row.getReturnAmount(), row.getNetSalesAmount(), row.getDocumentCount());
            daily.add(day);
            sales = sales.add(day.sales());
            returns = returns.add(day.returns());
            orders += day.orders();
        }
        BigDecimal net = sales.subtract(returns);
        BigDecimal change = net.subtract(previousNet);
        return Map.of("basis", "已完成单据，按销售日计销售、退回日计退款，金额单位元。无交易日补零",
                "daily", daily, "sales", sales, "returns", returns, "net", net, "orders", orders,
                "previousStart", previous.toString(), "previousNet", previousNet, "netChange", change,
                "netChangePercent", previousNet.signum() <= 0 ? "上期净额非正，无法计算"
                        : change.movePointRight(2).divide(previousNet, 2, RoundingMode.HALF_UP));
    }

    private Object hot(LocalDate start, LocalDate end, String sort, int limit) {
        var rows = reports.bestSelling(start, end, sort, limit + 1).stream()
                .filter(p -> ("AMOUNT".equals(sort) ? p.getNetSalesAmount() : p.getNetQuantity()).signum() > 0)
                .toList();
        String metric = "AMOUNT".equals(sort) ? "净销售额（元）" : "净销量";
        return page(rows, limit, start + " 至 " + end + " 已完成销售减同期退回，按正" + metric + "降序");
    }

    private Object slow(LocalDate today, int days, int limit) {
        var rows = reports.slowMoving(days);
        var items = rows.stream().limit(limit + 1L).map(p -> Map.of(
                "productName", p.getProductName(), "barcode", p.getBarcode(),
                "stockQuantity", p.getStockQuantity(), "lastSaleTime",
                p.getLastSaleTime() == null ? "从未售出" : p.getLastSaleTime().toString())).toList();
        return page(items, limit, "账面库存大于零，且从" + today.minusDays(days) + "零点起无已完成销售");
    }

    private record Suggestion(Demand inputs, BigDecimal dailyNet, BigDecimal suggestedQuantity) {}

    private Object restock(LocalDate today, String keyword, int days, int coverage, int limit) {
        LocalDate start = today.minusDays(days - 1);
        var items = inventory.demand(today, start, today.plusDays(1), keyword).stream()
                .map(row -> suggest(row, days, coverage))
                .filter(row -> row.suggestedQuantity().signum() > 0)
                .sorted(Comparator.comparing(Suggestion::suggestedQuantity).reversed()
                        .thenComparing(row -> row.inputs().barcode()))
                .limit(limit + 1L).toList();
        return page(items, limit, start + " 至 " + today + "（" + days + "天）已完成销售，"
                + "建议量=向上取整(max(销量-退回量,0)×" + coverage + "/" + days + "+预警值-未过期库存)。"
                + "仅列正缺口，日均展示保留四位。未计在途采购、未来过期和包装规格，零销量仅按预警值补足。");
    }

    private Suggestion suggest(Demand row, int days, int coverage) {
        BigDecimal net = row.salesQuantity().subtract(row.returnQuantity()).max(ZERO);
        BigDecimal period = BigDecimal.valueOf(days);
        // Round only the final shortfall, including fractional stock.
        BigDecimal quantity = net.multiply(BigDecimal.valueOf(coverage))
                .add(row.warningStock().subtract(row.usableQuantity()).multiply(period))
                .divide(period, 0, RoundingMode.CEILING);
        return new Suggestion(row, net.divide(period, 4, RoundingMode.HALF_UP), quantity);
    }
}
