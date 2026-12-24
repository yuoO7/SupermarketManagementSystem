package org.jeecg.modules.supermarket.ai;

import com.fasterxml.jackson.databind.JsonNode;
import org.apache.shiro.subject.Subject;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.jeecg.modules.supermarket.ai.ChatTool.Parameter.*;

public enum ChatTool {
    INVENTORY("query_inventory", "按名称或条码查启用商品的当前库存、过期量、可用量和预警值。",
            Access.STOCK, KEYWORD, LIMIT),
    ALERTS("inventory_alerts", "查低库存、临期或过期。每次查一种，综合预警请分别调用。",
            Access.STOCK, KEYWORD, TYPE, EXPIRY_DAYS, LIMIT),
    TREND("sales_trend", "全店每日销售、退回、净销售额及等长上期比较。默认近7天，含今天。",
            Access.REPORT, DAYS, START, END),
    HOT("best_selling", "热销商品，默认近30天含今天，按净销量或净销售额降序。",
            Access.REPORT, DAYS, START, END, SORT, LIMIT),
    SLOW("slow_moving", "滞销商品，仍有库存且从指定天数前零点起无已完成销售，默认30天。",
            Access.REPORT, DAYS, LIMIT),
    RESTOCK("suggest_restock", "按近30天（可调）净销量、预警值和未过期库存估算进货缺口，仅给建议。",
            Access.BOTH, KEYWORD, DAYS, COVERAGE, LIMIT);

    private enum Access { STOCK, REPORT, BOTH }

    final String name;
    private final String description;
    private final Access access;
    private final Map<String, Object> properties = new LinkedHashMap<>();

    ChatTool(String name, String description, Access access, Parameter... parameters) {
        this.name = name;
        this.description = description;
        this.access = access;
        for (Parameter parameter : parameters) {
            properties.put(parameter.key, parameter.schema);
        }
    }

    public static Set<ChatTool> allowed(Subject user) {
        if (user.getPrincipal() == null) return Set.of();
        boolean stock = user.isPermitted("supermarket:inventory:list");
        boolean report = user.isPermitted("supermarket:report:view");
        return Arrays.stream(values()).filter(tool -> switch (tool.access) {
            case STOCK -> stock;
            case REPORT -> report;
            case BOTH -> stock && report;
        }).collect(Collectors.toUnmodifiableSet());
    }

    public Map<String, Object> definition() {
        var schema = Map.of("type", "object", "properties", properties, "additionalProperties", false);
        return Map.of("type", "function", "function",
                Map.of("name", name, "description", description, "parameters", schema));
    }

    void validate(JsonNode arguments, LocalDate today) {
        if (!arguments.isObject()) throw new IllegalArgumentException("参数必须是 JSON 对象");
        arguments.fieldNames().forEachRemaining(key -> {
            if (!properties.containsKey(key)) throw new IllegalArgumentException("含未定义的参数");
        });
        for (Parameter parameter : Parameter.values()) {
            if (arguments.has(parameter.key)) parameter.validate(arguments.get(parameter.key));
        }
        if (arguments.has("startDate") || arguments.has("endDate")) {
            if (arguments.has("days") || !arguments.has("startDate") || !arguments.has("endDate")) {
                throw new IllegalArgumentException("请使用 days 或同时指定 startDate、endDate");
            }
            try {
                LocalDate start = LocalDate.parse(arguments.get("startDate").asText());
                LocalDate end = LocalDate.parse(arguments.get("endDate").asText());
                if (start.isAfter(end) || end.isAfter(today) || start.plusDays(89).isBefore(end)
                        || start.getYear() < 1000) {
                    throw new IllegalArgumentException("日期须按先后顺序，最多90天，结束日期不能晚于今天");
                }
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("日期格式应为 yyyy-MM-dd");
            }
        }
    }

    enum Parameter {
        KEYWORD("keyword", Map.of("type", "string", "description", "商品名或条码片段，省略查全部", "maxLength", 64)),
        LIMIT("limit", 1, 30, "最多返回条数，默认10"),
        TYPE("type", Map.of("type", "string", "enum", List.of("LOW", "EXPIRING", "EXPIRED"),
                "description", "默认 LOW 低库存，EXPIRING 临期，EXPIRED 已过期")),
        EXPIRY_DAYS("expiryDays", 0, 365, "临期范围，从今天到未来N天，默认30"),
        DAYS("days", 1, 90, "回溯天数，与起止日期互斥"),
        START("startDate", Map.of("type", "string", "description", "起始日 yyyy-MM-dd，与结束日成对使用，含首尾最多90天")),
        END("endDate", Map.of("type", "string", "description", "结束日 yyyy-MM-dd，最晚今天")),
        SORT("sortBy", Map.of("type", "string", "enum", List.of("QUANTITY", "AMOUNT"),
                "description", "QUANTITY 净销量（默认），AMOUNT 净销售额")),
        COVERAGE("coverageDays", 1, 60, "预计覆盖天数，默认7");

        private final String key;
        private final Map<String, Object> schema;

        Parameter(String key, Map<String, Object> schema) {
            this.key = key;
            this.schema = schema;
        }

        Parameter(String key, int min, int max, String description) {
            this(key, Map.of("type", "integer", "minimum", min, "maximum", max, "description", description));
        }

        void validate(JsonNode value) {
            if (schema.containsKey("minimum")) {
                if (!value.isIntegralNumber() || !value.canConvertToInt()
                        || value.intValue() < (int) schema.get("minimum") || value.intValue() > (int) schema.get("maximum")) {
                    throw new IllegalArgumentException(key + " 应为 " + schema.get("minimum") + " 到 " + schema.get("maximum") + " 的整数");
                }
            } else if (!value.isTextual() || value.asText().isBlank() || value.asText().length() > 64
                    || (schema.get("enum") instanceof List<?> choices && !choices.contains(value.asText()))) {
                throw new IllegalArgumentException(key + " 不符合参数定义");
            }
        }
    }
}
