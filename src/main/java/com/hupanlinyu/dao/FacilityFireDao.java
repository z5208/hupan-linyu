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
 * 消防安全数据访问：消防设施台账（fire_facility）与检查记录（fire_check）。
 */
public class FacilityFireDao extends BaseDao {

    private static String nvl(String v) {
        return v == null ? "" : v;
    }

    private static void scope(StringBuilder sql, List<Object> params, String column) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(column).append(" = ?");
            params.add(Ctx.communityId());
        }
    }

    private Map<String, Object> mapFacility(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("code", rs.getString("code"));
        m.put("name", rs.getString("name"));
        m.put("category", nvl(rs.getString("category")));
        m.put("location", nvl(rs.getString("location")));
        m.put("quantity", rs.getInt("quantity"));
        m.put("expireDate", rs.getString("expire_date"));
        m.put("lastCheckDate", rs.getString("last_check_date"));
        m.put("status", nvl(rs.getString("status")));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    private Map<String, Object> mapCheck(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("facilityId", rs.getInt("facility_id"));
        m.put("facilityName", nvl(rs.getString("facility_name")));
        m.put("checkerName", nvl(rs.getString("checker_name")));
        m.put("checkTime", rs.getString("check_time"));
        m.put("result", rs.getString("result"));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    // ==================== 消防设施 ====================

    public List<Map<String, Object>> listFireFacilities() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM fire_facility WHERE 1=1");
        List<Object> params = new ArrayList<>();
        scope(sql, params, "community_id");
        sql.append(" ORDER BY expire_date IS NULL, expire_date ASC, id ASC");
        return queryList(sql.toString(), params, this::mapFacility);
    }

    public Map<String, Object> findFireFacility(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM fire_facility WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return queryOne(sql.toString(), params, this::mapFacility);
    }

    public int insertFireFacility(String code, String name, String category, String location, int quantity,
                                  String expireDate, String status, String remark, int communityId) throws SQLException {
        String sql = "INSERT INTO fire_facility(code, name, category, location, quantity, expire_date, status, remark, community_id)"
                + " VALUES(?,?,?,?,?,?,?,?,?)";
        List<Object> params = Arrays.asList(code, name, category, location, quantity, expireDate, status, remark, communityId);
        return insertAndReturnKey(sql, params);
    }

    public int updateFireFacility(int id, String code, String name, String category, String location, int quantity,
                                  String expireDate, String status, String remark) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE fire_facility SET code = ?, name = ?, category = ?, location = ?, quantity = ?,"
                + " expire_date = ?, status = ?, remark = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(code, name, category, location, quantity, expireDate, status, remark, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int updateFireCheck(int id, String lastCheckDate, String status) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE fire_facility SET last_check_date = ?, status = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(lastCheckDate, status, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int deleteFireFacility(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM fire_facility WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int deleteFireChecksByFacility(int facilityId) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM fire_check WHERE facility_id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(facilityId));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    // ==================== 消防检查记录 ====================

    public List<Map<String, Object>> listFireChecks(Integer facilityId, int limit) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM fire_check WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (facilityId != null) {
            sql.append(" AND facility_id = ?");
            params.add(facilityId);
        }
        scope(sql, params, "community_id");
        sql.append(" ORDER BY check_time DESC, id DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params, this::mapCheck);
    }

    public int insertFireCheck(int facilityId, String facilityName, String checkerName, String result, String remark,
                               int communityId) throws SQLException {
        String sql = "INSERT INTO fire_check(facility_id, facility_name, checker_name, check_time, result, remark, community_id)"
                + " VALUES(?,?,?,NOW(),?,?,?)";
        List<Object> params = Arrays.asList(facilityId, facilityName, checkerName, result, remark, communityId);
        return insertAndReturnKey(sql, params);
    }
}
