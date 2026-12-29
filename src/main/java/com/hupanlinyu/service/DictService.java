package com.hupanlinyu.service;

import com.hupanlinyu.dao.DictDao;
import com.hupanlinyu.dao.FaultTemplateDao;
import com.hupanlinyu.model.DictItem;
import com.hupanlinyu.model.FaultTemplate;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 字典与报修模板业务：故障类型/楼栋等基础数据不再写死在前端 DICT，可由系统管理员维护。
 */
public class DictService {

    private final DictDao dictDao = new DictDao();
    private final FaultTemplateDao templateDao = new FaultTemplateDao();

    /** 全量字典（按类型分组） */
    public Map<String, Object> all() {
        try {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("faultTypes", toValues(dictDao.listByType(Constants.DICT_FAULT_TYPE)));
            result.put("buildings", toBuildings(dictDao.listByType(Constants.DICT_BUILDING)));
            result.put("items", dictDao.listAll());
            return result;
        } catch (SQLException e) {
            throw new BizException(500, "字典查询失败");
        }
    }

    private List<String> toValues(List<DictItem> items) {
        List<String> list = new ArrayList<>();
        for (DictItem d : items) {
            list.add(d.dictValue);
        }
        return list;
    }

    private List<Map<String, Object>> toBuildings(List<DictItem> items) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (DictItem d : items) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", d.dictKey);
            row.put("name", d.dictValue);
            list.add(row);
        }
        return list;
    }

    /** 报修模板（业主端按故障类型取模板） */
    public List<FaultTemplate> templates(String faultType) {
        try {
            return faultType == null || faultType.isEmpty()
                    ? templateDao.listEnabled() : templateDao.listByType(faultType);
        } catch (SQLException e) {
            throw new BizException(500, "报修模板查询失败");
        }
    }

    /** 新增/修改字典项（系统管理员） */
    public DictItem save(DictItem item) {
        if (item.dictType == null || item.dictKey == null || item.dictValue == null) {
            throw new BizException("字典类型、键、值均不能为空");
        }
        try {
            if (item.id == null || item.id == 0) {
                if (dictDao.exists(item.dictType, item.dictKey)) {
                    throw new BizException(409, "该字典键已存在");
                }
                item.id = dictDao.insert(item);
            } else {
                dictDao.update(item);
            }
            return item;
        } catch (SQLException e) {
            throw new BizException(500, "字典保存失败");
        }
    }

    public void delete(int id) {
        try {
            dictDao.delete(id);
        } catch (SQLException e) {
            throw new BizException(500, "字典删除失败");
        }
    }

    /** 故障类型列表（业主端提交报修校验用） */
    public List<String> faultTypes() {
        try {
            return toValues(dictDao.listByType(Constants.DICT_FAULT_TYPE));
        } catch (SQLException e) {
            throw new BizException(500, "故障类型查询失败");
        }
    }
}