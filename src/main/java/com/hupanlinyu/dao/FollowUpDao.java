package com.hupanlinyu.dao;

import com.hupanlinyu.model.FollowUpRecord;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

/**
 * 回访整改记录数据访问（表 follow_up_record）。
 */
public class FollowUpDao extends BaseDao {

    private FollowUpRecord map(ResultSet rs) throws SQLException {
        FollowUpRecord r = new FollowUpRecord();
        r.id = rs.getInt("id");
        r.evaluationId = rs.getInt("evaluation_id");
        r.operatorName = rs.getString("operator_name");
        r.result = rs.getString("result");
        r.note = rs.getString("note");
        r.createdAt = String.valueOf(rs.getTimestamp("created_at"));
        return r;
    }

    public int insert(FollowUpRecord r) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO follow_up_record(evaluation_id, operator_name, result, note) VALUES(?,?,?,?)",
                Arrays.asList(r.evaluationId, r.operatorName, r.result, r.note == null ? "" : r.note));
    }

    public List<FollowUpRecord> listByEvaluation(int evaluationId) throws SQLException {
        return queryList("SELECT * FROM follow_up_record WHERE evaluation_id = ? ORDER BY created_at DESC",
                Arrays.asList(evaluationId), this::map);
    }

    public int countByEvaluation(int evaluationId) throws SQLException {
        return queryCount("SELECT COUNT(*) FROM follow_up_record WHERE evaluation_id = ?",
                Arrays.asList(evaluationId));
    }
}