package org.jeecg.modules.supermarket.common.constant;

/**
 * 超市业务单据通用状态编码。
 *
 * <p>各业务只能使用适合自身流程的状态子集，数据库字典编码为
 * {@code sm_document_status}。</p>
 */
public enum SupermarketDocumentStatus {

    DRAFT("DRAFT", "草稿"),
    SUBMITTED("SUBMITTED", "待审核"),
    COMPLETED("COMPLETED", "已完成"),
    REJECTED("REJECTED", "已驳回"),
    CANCELLED("CANCELLED", "已取消"),
    STOCKTAKING("STOCKTAKING", "盘点中"),
    VOIDED("VOIDED", "已作废");

    private final String code;
    private final String description;

    SupermarketDocumentStatus(String code, String description) {
        this.code = code;
        this.description = description;
    }

    public String getCode() {
        return code;
    }

    public String getDescription() {
        return description;
    }
}
