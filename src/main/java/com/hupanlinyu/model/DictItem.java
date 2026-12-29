package com.hupanlinyu.model;

/**
 * 系统字典项（表 sys_dict）。dict_type：fault_type 故障类型 / building 楼栋。
 */
public class DictItem {

    public Integer id;
    public String dictType;
    public String dictKey;
    public String dictValue;
    public Integer sortNo;
    public Integer enabled;
}