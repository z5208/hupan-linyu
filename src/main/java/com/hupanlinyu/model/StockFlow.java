package com.hupanlinyu.model;

/**
 * 出入库流水实体（表 stock_flow）。列映射：item_id->itemId, item_name->itemName,
 * operator_name->operatorName, related_order_no->relatedOrderNo。
 */
public class StockFlow {

    public Integer id;
    public Integer itemId;
    public String itemName;
    public String type; // in进货 / out领用 / check盘点
    public Integer qty;
    public String operatorName;
    public String relatedOrderNo;
    public String note;
    public String time;
}