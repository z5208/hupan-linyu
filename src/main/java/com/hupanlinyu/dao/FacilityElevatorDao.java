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
 * 电梯年检与维保数据访问（表 elevator_check）。
 */
public class FacilityElevatorDao extends BaseDao {

    private static String nvl(String v) {
        return v == null ? "" : v;
    }

    private static void scope(StringBuilder sql, List<Object> params, String column) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(column).append(" = ?");
            params.add(Ctx.communityId());
        }
    }

    private Map<String, Object> mapElevator(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("elevatorCode", rs.getString("elevator_code"));
        m.put("building", nvl(rs.getString("building")));
        m.put("brand", nvl(rs.getString("brand")));
        m.put("maintenanceUnit", nvl(rs.getString("maintenance_unit")));
        m.put("lastCheckDate", rs.getString("last_check_date"));
        m.put("nextCheckDate", rs.getString("next_check_date"));
        m.put("nextMaintenanceDate", rs.getString("next_maintenance_date"));
        m.put("status", nvl(rs.getString("status")));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listElevators() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM elevator_check WHERE 1=1");
        List<Object> params = new ArrayList<>();
        scope(sql, params, "community_id");
        sql.append(" ORDER BY next_check_date IS NULL, next_check_date ASC, id ASC");
        return queryList(sql.toString(), params, this::mapElevator);
    }

    public Map<String, Object> findElevator(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM elevator_check WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return queryOne(sql.toString(), params, this::mapElevator);
    }

    public int insertElevator(String elevatorCode, String building, String brand, String maintenanceUnit,
                              String lastCheckDate, String nextCheckDate, String nextMaintenanceDate,
                              String status, String remark, int communityId) throws SQLException {
        String sql = "INSERT INTO elevator_check(elevator_code, building, brand, maintenance_unit, last_check_date,"
                + " next_check_date, next_maintenance_date, status, remark, community_id) VALUES(?,?,?,?,?,?,?,?,?,?)";
        List<Object> params = Arrays.asList(elevatorCode, building, brand, maintenanceUnit, lastCheckDate,
                nextCheckDate, nextMaintenanceDate, status, remark, communityId);
        return insertAndReturnKey(sql, params);
    }

    public int updateElevator(int id, String elevatorCode, String building, String brand, String maintenanceUnit,
                              String lastCheckDate, String nextCheckDate, String nextMaintenanceDate,
                              String status, String remark) throws SQLException {
        StringBuilder sql = new StringBuilder("UPDATE elevator_check SET elevator_code = ?, building = ?, brand = ?,"
                + " maintenance_unit = ?, last_check_date = ?, next_check_date = ?, next_maintenance_date = ?, status = ?, remark = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(elevatorCode, building, brand, maintenanceUnit,
                lastCheckDate, nextCheckDate, nextMaintenanceDate, status, remark, id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }

    public int deleteElevator(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("DELETE FROM elevator_check WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        scope(sql, params, "community_id");
        return execute(sql.toString(), params);
    }
}
