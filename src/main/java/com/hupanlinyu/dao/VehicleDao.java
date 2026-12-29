package com.hupanlinyu.dao;

import com.hupanlinyu.util.Ctx;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 车辆出入数据访问：车位、车辆档案、出入记录、统计（v5）。
 * 列表均按 Ctx 收窄小区；插入写入 Ctx.communityId()。
 */
public class VehicleDao extends BaseDao {

    /** 车牌归一化表达式：忽略大小写、间隔点、空格与连字符，避免“赣G·0154M / 赣G0154M”被当成两块车牌。 */
    private static final String NORM_PLATE_SQL = "UPPER(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE(REPLACE("
            + "plate_no, '·', ''), '•', ''), '．', ''), '.', ''), '-', ''), ' ', ''))";

    private void appendScope(StringBuilder sql, List<Object> params, String alias) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(alias).append(".community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    private Integer nullableInt(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }

    // ==================== 车位 ====================

    private Map<String, Object> mapSpace(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("code", rs.getString("code"));
        m.put("area", rs.getString("area"));
        m.put("type", rs.getString("type"));
        m.put("status", rs.getString("status"));
        m.put("plateNo", rs.getString("plate_no"));
        m.put("ownerName", rs.getString("owner_name"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listSpaces(String area, String status) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM parking_space s WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (area != null && !area.isEmpty()) {
            sql.append(" AND s.area = ?");
            params.add(area);
        }
        if (status != null && !status.isEmpty()) {
            sql.append(" AND s.status = ?");
            params.add(status);
        }
        appendScope(sql, params, "s");
        sql.append(" ORDER BY s.code ASC, s.id ASC");
        return queryList(sql.toString(), params, this::mapSpace);
    }

    public Map<String, Object> findSpaceById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM parking_space s WHERE s.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "s");
        return queryOne(sql.toString(), params, this::mapSpace);
    }

    public Map<String, Object> findSpaceByCode(String code, Integer excludeId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM parking_space s WHERE s.code = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(code));
        if (excludeId != null) {
            sql.append(" AND s.id <> ?");
            params.add(excludeId);
        }
        appendScope(sql, params, "s");
        sql.append(" ORDER BY s.id ASC LIMIT 1");
        return queryOne(sql.toString(), params, this::mapSpace);
    }

    public int insertSpace(String code, String area, String type, String status, String plateNo,
                           String ownerName) throws SQLException {
        String sql = "INSERT INTO parking_space(code, area, type, status, plate_no, owner_name, community_id)"
                + " VALUES(?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                code, area, type, status, plateNo, ownerName, Ctx.communityId())));
    }

    public int updateSpace(int id, String code, String area, String type, String status, String plateNo,
                           String ownerName) throws SQLException {
        String sql = "UPDATE parking_space SET code = ?, area = ?, type = ?, status = ?, plate_no = ?, owner_name = ?"
                + " WHERE id = ?";
        return execute(sql, new ArrayList<>(Arrays.asList(
                code, area, type, status, plateNo, ownerName, id)));
    }

    public int deleteSpace(int id) throws SQLException {
        return execute("DELETE FROM parking_space WHERE id = ?", new ArrayList<>(Arrays.asList(id)));
    }

    /** 车位聚合：{total, bound, free}。 */
    public Map<String, Object> spaceCounts() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total,"
                + " COALESCE(SUM(CASE WHEN s.status = '已绑定' THEN 1 ELSE 0 END),0) AS bound,"
                + " COALESCE(SUM(CASE WHEN s.status = '空闲' THEN 1 ELSE 0 END),0) AS free"
                + " FROM parking_space s WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "s");
        return queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("total", rs.getInt("total"));
            m.put("bound", rs.getInt("bound"));
            m.put("free", rs.getInt("free"));
            return m;
        });
    }

    // ==================== 车辆档案 ====================

    private Map<String, Object> mapVehicle(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("plateNo", rs.getString("plate_no"));
        m.put("ownerId", nullableInt(rs, "owner_id"));
        m.put("ownerName", rs.getString("owner_name"));
        m.put("type", rs.getString("type"));
        m.put("spaceCode", rs.getString("space_code"));
        m.put("phone", rs.getString("phone"));
        m.put("validUntil", rs.getString("valid_until"));
        m.put("status", rs.getString("status"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listVehicles(String keyword, String status, String type, Integer ownerId)
            throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM vehicle v WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (v.plate_no LIKE ? OR v.owner_name LIKE ? OR v.phone LIKE ? OR v.space_code LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 4; i++) {
                params.add(kw);
            }
        }
        if (status != null && !status.isEmpty()) {
            sql.append(" AND v.status = ?");
            params.add(status);
        }
        if (type != null && !type.isEmpty()) {
            sql.append(" AND v.type = ?");
            params.add(type);
        }
        if (ownerId != null) {
            sql.append(" AND v.owner_id = ?");
            params.add(ownerId);
        }
        appendScope(sql, params, "v");
        sql.append(" ORDER BY v.id DESC");
        return queryList(sql.toString(), params, this::mapVehicle);
    }

    public Map<String, Object> findVehicleById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM vehicle v WHERE v.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "v");
        return queryOne(sql.toString(), params, this::mapVehicle);
    }

    /**
     * 按车牌查找（忽略间隔点/空格/大小写）。normalizedPlate 应由 Service 归一化为大写去分隔符形式。
     */
    public Map<String, Object> findVehicleByPlate(String normalizedPlate, Integer excludeId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM vehicle v WHERE " + NORM_PLATE_SQL + " = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(normalizedPlate));
        if (excludeId != null) {
            sql.append(" AND v.id <> ?");
            params.add(excludeId);
        }
        appendScope(sql, params, "v");
        sql.append(" ORDER BY v.id ASC LIMIT 1");
        return queryOne(sql.toString(), params, this::mapVehicle);
    }

    public int insertVehicle(String plateNo, Integer ownerId, String ownerName, String type, String spaceCode,
                             String phone, String validUntil, String status) throws SQLException {
        String sql = "INSERT INTO vehicle(plate_no, owner_id, owner_name, type, space_code, phone, valid_until,"
                + " status, community_id) VALUES(?,?,?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                plateNo, ownerId, ownerName, type, spaceCode, phone, validUntil, status, Ctx.communityId())));
    }

    public int updateVehicle(int id, String plateNo, Integer ownerId, String ownerName, String type,
                             String spaceCode, String phone, String validUntil, String status) throws SQLException {
        String sql = "UPDATE vehicle SET plate_no = ?, owner_id = ?, owner_name = ?, type = ?, space_code = ?,"
                + " phone = ?, valid_until = ?, status = ? WHERE id = ?";
        return execute(sql, new ArrayList<>(Arrays.asList(
                plateNo, ownerId, ownerName, type, spaceCode, phone, validUntil, status, id)));
    }

    public int deleteVehicle(int id) throws SQLException {
        return execute("DELETE FROM vehicle WHERE id = ?", new ArrayList<>(Arrays.asList(id)));
    }

    /** 车辆聚合：返回 total / expiring（状态或日期任一命中）/ expiringDate / expiringStatus / expired / blacklist。 */
    public Map<String, Object> vehicleCounts() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS total,"
                + " COALESCE(SUM(CASE WHEN v.valid_until IS NOT NULL AND v.valid_until >= CURDATE()"
                + "   AND v.valid_until <= DATE_ADD(CURDATE(), INTERVAL 30 DAY) THEN 1 ELSE 0 END),0) AS expiring_date,"
                + " COALESCE(SUM(CASE WHEN v.status = '即将到期' THEN 1 ELSE 0 END),0) AS expiring_status,"
                + " COALESCE(SUM(CASE WHEN v.status = '即将到期' OR (v.valid_until IS NOT NULL AND v.valid_until >= CURDATE()"
                + "   AND v.valid_until <= DATE_ADD(CURDATE(), INTERVAL 30 DAY)) THEN 1 ELSE 0 END),0) AS expiring,"
                + " COALESCE(SUM(CASE WHEN v.status = '已过期'"
                + "   OR (v.valid_until IS NOT NULL AND v.valid_until < CURDATE()) THEN 1 ELSE 0 END),0) AS expired,"
                + " COALESCE(SUM(CASE WHEN v.status = '黑名单' THEN 1 ELSE 0 END),0) AS blacklist"
                + " FROM vehicle v WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "v");
        return queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("total", rs.getInt("total"));
            m.put("expiring", rs.getInt("expiring"));
            m.put("expiringDate", rs.getInt("expiring_date"));
            m.put("expiringStatus", rs.getInt("expiring_status"));
            m.put("expired", rs.getInt("expired"));
            m.put("blacklist", rs.getInt("blacklist"));
            return m;
        });
    }

    /** 工作台车牌提示：排除黑名单，其余均可能在人工核实后放行。 */
    public List<Map<String, Object>> listGateVehicles() throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM vehicle v WHERE v.status <> '黑名单'");
        List<Object> params = new ArrayList<>();
        appendScope(sql, params, "v");
        sql.append(" ORDER BY v.plate_no ASC, v.id ASC");
        return queryList(sql.toString(), params, this::mapVehicle);
    }

    // ==================== 出入记录 ====================

    private Map<String, Object> mapAccess(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("plateNo", rs.getString("plate_no"));
        m.put("accessTime", rs.getString("access_time"));
        m.put("direction", rs.getString("direction"));
        m.put("gate", rs.getString("gate"));
        m.put("way", rs.getString("way"));
        BigDecimal fee = rs.getBigDecimal("fee");
        m.put("fee", fee == null ? 0d : fee.doubleValue());
        m.put("remark", rs.getString("remark"));
        m.put("operator", rs.getString("operator"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listAccess(String keyword, String direction, String date, int limit)
            throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM vehicle_access_log a WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (a.plate_no LIKE ? OR a.gate LIKE ? OR a.way LIKE ? OR a.operator LIKE ?"
                    + " OR a.remark LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 5; i++) {
                params.add(kw);
            }
        }
        if (direction != null && !direction.isEmpty()) {
            sql.append(" AND a.direction = ?");
            params.add(direction);
        }
        if (date != null && !date.isEmpty()) {
            sql.append(" AND DATE(a.access_time) = ?");
            params.add(date);
        }
        appendScope(sql, params, "a");
        sql.append(" ORDER BY a.access_time DESC, a.id DESC LIMIT ?");
        params.add(limit);
        return queryList(sql.toString(), params, this::mapAccess);
    }

    public Map<String, Object> findAccessById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT * FROM vehicle_access_log a WHERE a.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "a");
        return queryOne(sql.toString(), params, this::mapAccess);
    }

    public int insertAccess(String plateNo, String direction, String gate, String way, BigDecimal fee,
                            String remark, String operator) throws SQLException {
        String sql = "INSERT INTO vehicle_access_log(plate_no, access_time, direction, gate, way, fee, remark,"
                + " operator, community_id) VALUES(?,NOW(),?,?,?,?,?,?,?)";
        return insertAndReturnKey(sql, new ArrayList<>(Arrays.asList(
                plateNo, direction, gate, way, fee == null ? BigDecimal.ZERO : fee,
                remark, operator, Ctx.communityId())));
    }

    /** 今日出入聚合：{count, inCount, outCount, fee}。 */
    public Map<String, Object> accessTodayStats(String date) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) AS cnt,"
                + " COALESCE(SUM(CASE WHEN a.direction = 'IN' THEN 1 ELSE 0 END),0) AS in_count,"
                + " COALESCE(SUM(CASE WHEN a.direction = 'OUT' THEN 1 ELSE 0 END),0) AS out_count,"
                + " COALESCE(SUM(a.fee),0) AS fee"
                + " FROM vehicle_access_log a WHERE DATE(a.access_time) = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(date));
        appendScope(sql, params, "a");
        return queryOne(sql.toString(), params, rs -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("count", rs.getInt("cnt"));
            m.put("inCount", rs.getInt("in_count"));
            m.put("outCount", rs.getInt("out_count"));
            BigDecimal fee = rs.getBigDecimal("fee");
            m.put("fee", fee == null ? 0d : fee.doubleValue());
            return m;
        });
    }

    // ==================== 业主下拉 / 关联校验（车辆档案辅助） ====================

    private Map<String, Object> mapOwner(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("name", rs.getString("name"));
        m.put("building", rs.getString("building"));
        m.put("room", rs.getString("room"));
        m.put("phone", rs.getString("phone"));
        return m;
    }

    public List<Map<String, Object>> listOwnerOptions(String keyword) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT o.id, o.name, o.building, o.room, o.phone FROM owner o WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (o.name LIKE ? OR o.room LIKE ? OR o.phone LIKE ? OR o.building LIKE ?)");
            String kw = "%" + keyword + "%";
            for (int i = 0; i < 4; i++) {
                params.add(kw);
            }
        }
        appendScope(sql, params, "o");
        sql.append(" ORDER BY o.id ASC LIMIT 200");
        return queryList(sql.toString(), params, this::mapOwner);
    }

    public Map<String, Object> findOwnerBasic(int id) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT o.id, o.name, o.building, o.room, o.phone FROM owner o WHERE o.id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(id));
        appendScope(sql, params, "o");
        return queryOne(sql.toString(), params, this::mapOwner);
    }
}
