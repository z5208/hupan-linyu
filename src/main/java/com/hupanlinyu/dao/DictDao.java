package com.hupanlinyu.dao;

import com.hupanlinyu.model.DictItem;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

/**
 * 系统字典数据访问（表 sys_dict）：故障类型、楼栋等可维护基础数据。
 */
public class DictDao extends BaseDao {

    private DictItem map(ResultSet rs) throws SQLException {
        DictItem d = new DictItem();
        d.id = rs.getInt("id");
        d.dictType = rs.getString("dict_type");
        d.dictKey = rs.getString("dict_key");
        d.dictValue = rs.getString("dict_value");
        d.sortNo = rs.getInt("sort_no");
        d.enabled = rs.getInt("enabled");
        return d;
    }

    public List<DictItem> listAll() throws SQLException {
        return queryList("SELECT * FROM sys_dict ORDER BY dict_type, sort_no, id", null, this::map);
    }

    public List<DictItem> listByType(String dictType) throws SQLException {
        return queryList("SELECT * FROM sys_dict WHERE dict_type = ? AND enabled = 1 ORDER BY sort_no, id",
                Arrays.asList(dictType), this::map);
    }

    public int insert(DictItem d) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO sys_dict(dict_type, dict_key, dict_value, sort_no, enabled) VALUES(?,?,?,?,?)",
                Arrays.asList(d.dictType, d.dictKey, d.dictValue,
                        d.sortNo == null ? 0 : d.sortNo, d.enabled == null ? 1 : d.enabled));
    }

    public int update(DictItem d) throws SQLException {
        return execute("UPDATE sys_dict SET dict_value = ?, sort_no = ?, enabled = ? WHERE id = ?",
                Arrays.asList(d.dictValue, d.sortNo == null ? 0 : d.sortNo,
                        d.enabled == null ? 1 : d.enabled, d.id));
    }

    public int delete(int id) throws SQLException {
        return execute("DELETE FROM sys_dict WHERE id = ?", Arrays.asList(id));
    }

    public boolean exists(String dictType, String dictKey) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM sys_dict WHERE dict_type = ? AND dict_key = ?",
                Arrays.asList(dictType, dictKey)) > 0;
    }
}