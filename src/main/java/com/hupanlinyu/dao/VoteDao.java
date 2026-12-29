package com.hupanlinyu.dao;

import com.hupanlinyu.util.Ctx;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 业主议事投票数据访问（v9）：议题、选项、投票记录。
 * 议题与投票记录按 Ctx 收窄小区范围；选项随所属议题一并过滤；插入时写入 Ctx.communityId()。
 */
public class VoteDao extends BaseDao {

    private static final String VOTE_COLUMNS = "v.id, v.title, v.description, v.start_date, v.end_date,"
            + " v.status, v.created_by, v.created_at, v.community_id";

    private static final String BALLOT_COLUMNS = "b.id, b.vote_id, b.option_id, b.owner_id, b.owner_name,"
            + " b.building, b.room, b.created_at, b.community_id";

    private void appendScope(StringBuilder sql, List<Object> params, String alias) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(alias).append(".community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    // ==================== 议题 ====================

    private Map<String, Object> mapVote(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("title", rs.getString("title"));
        m.put("description", rs.getString("description") == null ? "" : rs.getString("description"));
        m.put("startDate", rs.getString("start_date"));
        m.put("endDate", rs.getString("end_date"));
        m.put("status", rs.getInt("status"));
        m.put("createdBy", rs.getString("created_by") == null ? "" : rs.getString("created_by"));
        m.put("createdAt", rs.getString("created_at"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    /** 当前小区范围内的全部议题（按 id 升序返回，展示顺序由 Service 按状态与日期编排）。 */
    public List<Map<String, Object>> listVotes() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT " + VOTE_COLUMNS + " FROM vote v WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "v");
        sql.append(" ORDER BY v.id ASC");
        return queryList(sql.toString(), params, this::mapVote);
    }

    public Map<String, Object> findVote(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT " + VOTE_COLUMNS + " FROM vote v WHERE v.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "v");
        return queryOne(sql.toString(), params, this::mapVote);
    }

    public int insertVote(String title, String description, String startDate, String endDate,
                          int status, String createdBy, int communityId) throws SQLException {
        String sql = "INSERT INTO vote(title, description, start_date, end_date, status, created_by, community_id)"
                + " VALUES(?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                title, description, startDate, endDate, status, createdBy, communityId)));
    }

    /** 结束议题（仅按主键更新；调用方已先做小区范围校验）。 */
    public int updateVoteStatus(int id, int status) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE vote SET status = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(status, id));
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return execute(sql.toString(), params);
    }

    public int deleteVote(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM vote WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        if (!Ctx.allCommunity()) {
            sql.append(" AND community_id = ?");
            params.add(Ctx.communityId());
        }
        return execute(sql.toString(), params);
    }

    // ==================== 选项 ====================

    private Map<String, Object> mapOption(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("voteId", rs.getInt("vote_id"));
        m.put("label", rs.getString("label"));
        m.put("sortNo", rs.getInt("sort_no"));
        m.put("votes", rs.getInt("votes"));
        return m;
    }

    /** 当前小区范围内所有议题的选项及实时票数（按议题、排序号、主键排序）。 */
    public List<Map<String, Object>> listOptions() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT o.id, o.vote_id, o.label, o.sort_no,"
                        + " (SELECT COUNT(*) FROM vote_ballot b WHERE b.vote_id = o.vote_id AND b.option_id = o.id) AS votes"
                        + " FROM vote_option o JOIN vote v ON v.id = o.vote_id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "v");
        sql.append(" ORDER BY o.vote_id ASC, o.sort_no ASC, o.id ASC");
        return queryList(sql.toString(), params, this::mapOption);
    }

    public int insertOption(int voteId, String label, int sortNo) throws SQLException {
        String sql = "INSERT INTO vote_option(vote_id, label, sort_no) VALUES(?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(voteId, label, sortNo)));
    }

    public int deleteOptionsByVote(int voteId) throws SQLException {
        return execute("DELETE FROM vote_option WHERE vote_id = ?", new ArrayList<>(Arrays.asList(voteId)));
    }

    // ==================== 投票记录 ====================

    private Map<String, Object> mapBallot(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("voteId", rs.getInt("vote_id"));
        m.put("optionId", rs.getInt("option_id"));
        m.put("ownerId", rs.getInt("owner_id"));
        m.put("ownerName", rs.getString("owner_name"));
        m.put("building", rs.getString("building"));
        m.put("room", rs.getString("room"));
        m.put("createdAt", rs.getString("created_at"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    /** 当前业主在某一议题的投票记录（没有返回 null）。 */
    public Map<String, Object> findBallot(int voteId, int ownerId) throws SQLException {
        String sql = "SELECT " + BALLOT_COLUMNS + " FROM vote_ballot b WHERE b.vote_id = ? AND b.owner_id = ? LIMIT 1";
        return queryOne(sql, new ArrayList<>(Arrays.asList(voteId, ownerId)), this::mapBallot);
    }

    /** 当前业主在当前小区范围内已投出的全部票（用于列表上标记 myOptionId/voted）。 */
    public List<Map<String, Object>> listBallotsByOwner(int ownerId) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT " + BALLOT_COLUMNS + " FROM vote_ballot b JOIN vote v ON v.id = b.vote_id"
                        + " WHERE b.owner_id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(ownerId));
        if (!Ctx.allCommunity()) {
            sql.append(" AND v.community_id = ?");
            params.add(Ctx.communityId());
        }
        sql.append(" ORDER BY b.vote_id ASC");
        return queryList(sql.toString(), params, this::mapBallot);
    }

    public int insertBallot(int voteId, int optionId, int ownerId, String ownerName,
                            String building, String room, int communityId) throws SQLException {
        String sql = "INSERT INTO vote_ballot(vote_id, option_id, owner_id, owner_name, building, room,"
                + " created_at, community_id) VALUES(?,?,?,?,?,?,NOW(),?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                voteId, optionId, ownerId, ownerName, building, room, communityId)));
    }

    public int deleteBallotsByVote(int voteId) throws SQLException {
        return execute("DELETE FROM vote_ballot WHERE vote_id = ?", new ArrayList<>(Arrays.asList(voteId)));
    }

    /** 当前小区范围内投过票的业主数（按 owner_id 去重）。 */
    public int countDistinctVoters() throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT COUNT(DISTINCT b.owner_id) FROM vote_ballot b JOIN vote v ON v.id = b.vote_id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "v");
        return queryCount(sql.toString(), params);
    }

    // ==================== 业主 ====================

    /** 当前小区范围内的业主档案数（作为参与率分母）。 */
    public int countOwners() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM owner o WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "o");
        return queryCount(sql.toString(), params);
    }
}
