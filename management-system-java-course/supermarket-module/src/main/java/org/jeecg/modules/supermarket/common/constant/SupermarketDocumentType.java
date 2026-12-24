package org.jeecg.modules.supermarket.common.constant;

/**
 * 超市业务单据类型及单号前缀。
 *
 * <p>统一单号格式：前缀 + yyyyMMdd + 6 位当日流水号，例如
 * {@code CG20261117000001}。流水号的并发生成将在对应业务任务中实现。</p>
 */
public enum SupermarketDocumentType {

    PURCHASE("CG", "采购单"),
    STOCK_IN("RK", "入库单"),
    SALE_OUT("XSCK", "销售出库单"),
    SALE_RETURN("XSTH", "销售退回单"),
    LOSS("BS", "报损单"),
    STOCKTAKE("PD", "盘点单"),
    STOCK_ADJUSTMENT("TZ", "库存调整单"),
    SUPPLIER_PAYMENT("FK", "供应商付款单");

    public static final String DATE_PATTERN = "yyyyMMdd";
    public static final int SEQUENCE_LENGTH = 6;

    private final String prefix;
    private final String description;

    SupermarketDocumentType(String prefix, String description) {
        this.prefix = prefix;
        this.description = description;
    }

    public String getPrefix() {
        return prefix;
    }

    public String getDescription() {
        return description;
    }
}
