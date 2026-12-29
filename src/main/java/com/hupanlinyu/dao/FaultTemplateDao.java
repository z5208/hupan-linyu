package com.hupanlinyu.dao;

import com.hupanlinyu.model.FaultTemplate;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

/**
 * 报修模板/常见故障知识库（表 fault_template）。
 */
public class FaultTemplateDao extends BaseDao {

    private FaultTemplate map(ResultSet rs) throws SQLException {
        FaultTemplate t = new FaultTemplate();
        t.id = rs.getInt("id");
        t.faultType = rs.getString("fault_type");
        t.title = rs.getString("title");
        t.content = rs.getString("content");
        t.sortNo = rs.getInt("sort_no");
        t.enabled = rs.getInt("enabled");
        return t;
    }

    public List<FaultTemplate> listEnabled() throws SQLException {
        return queryList("SELECT * FROM fault_template WHERE enabled = 1 ORDER BY sort_no, id", null, this::map);
    }

    public List<FaultTemplate> listByType(String faultType) throws SQLException {
        return queryList("SELECT * FROM fault_template WHERE fault_type = ? AND enabled = 1 ORDER BY sort_no, id",
                Arrays.asList(faultType), this::map);
    }
}