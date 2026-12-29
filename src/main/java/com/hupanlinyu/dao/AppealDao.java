package com.hupanlinyu.dao;

import com.hupanlinyu.model.EvaluationAppeal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 评价申诉数据访问（表 evaluation_appeal）。
 */
public class AppealDao extends BaseDao {

    private EvaluationAppeal map(ResultSet rs) throws SQLException {
        EvaluationAppeal a = new EvaluationAppeal();
        a.id = rs.getInt("id");
        a.evaluationId = rs.getInt("evaluation_id");
        a.applicantName = rs.getString("applicant_name");
        a.reason = rs.getString("reason");
        a.status = rs.getInt("status");
        a.reply = rs.getString("reply");
        a.createdAt = String.valueOf(rs.getTimestamp("created_at"));
        a.handledAt = rs.getTimestamp("handled_at") == null ? null : String.valueOf(rs.getTimestamp("handled_at"));
        return a;
    }

    public int insert(EvaluationAppeal a) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO evaluation_appeal(evaluation_id, applicant_name, reason, status) VALUES(?,?,?,0)",
                Arrays.asList(a.evaluationId, a.applicantName, a.reason));
    }

    public EvaluationAppeal findById(int id) throws SQLException {
        return queryOne("SELECT * FROM evaluation_appeal WHERE id = ?", Arrays.asList(id), this::map);
    }

    public EvaluationAppeal findByEvaluation(int evaluationId) throws SQLException {
        return queryOne("SELECT * FROM evaluation_appeal WHERE evaluation_id = ? ORDER BY id DESC LIMIT 1",
                Arrays.asList(evaluationId), this::map);
    }

    public List<EvaluationAppeal> list(int status, int page, int pageSize) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM evaluation_appeal WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (status >= 0) {
            sql.append(" AND status = ?");
            params.add(status);
        }
        sql.append(" ORDER BY created_at DESC LIMIT ?, ?");
        params.add((page - 1) * pageSize);
        params.add(pageSize);
        return queryList(sql.toString(), params, this::map);
    }

    public int handle(int id, int status, String reply) throws SQLException {
        return execute("UPDATE evaluation_appeal SET status = ?, reply = ?, handled_at = NOW() WHERE id = ?",
                Arrays.asList(status, reply == null ? "" : reply, id));
    }
}