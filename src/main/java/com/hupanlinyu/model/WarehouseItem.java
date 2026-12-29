package com.hupanlinyu.model;

/**
 * 仓库物资实体（表 warehouse_item）。列映射：updated_at->updatedAt。
 */
public class WarehouseItem {

    public Integer id;
    public String code;
    public String name;
    public String category;
    public String spec;
    public String unit;
    public Integer stock;
    public Integer threshold;
    public Double price;
    public String updatedAt;
}