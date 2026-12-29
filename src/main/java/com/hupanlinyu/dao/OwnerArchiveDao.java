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
 * 业主档案数据访问：owner（扩展字段）、owner_member、owner_pet、owner_change_log、
 * vehicle（只读）、repair_order（只读统计）。
 * 所有返回行均为 LinkedHashMap，避免改动既有 Owner 实体；列表按小区收窄，
 * 从属数据（成员/宠物/变更记录）沿用所属业主的 community_id。
 */
public class OwnerArchiveDao extends BaseDao {

    /** 业主查询：附带成员数、宠物数、车辆数、租户成员数（子查询，避免 N+1） */
    private static final String OWNER_SELECT = "SELECT o.*, "
            + "(SELECT COUNT(*) FROM owner_member m WHERE m.owner_id = o.id) AS member_count, "
            + "(SELECT COUNT(*) FROM owner_pet p WHERE p.owner_id = o.id) AS pet_count, "
            + "(SELECT COUNT(*) FROM vehicle v WHERE v.owner_id = o.id) AS vehicle_count, "
            + "(SELECT COUNT(*) FROM owner_member m WHERE m.owner_id = o.id AND m.is_tenant = 1) AS tenant_count "
            + "FROM owner o WHERE 1=1";

    private void appendOwnerCommunity(StringBuilder sql, List<Object> params, String alias) {
        if (!Ctx.allCommunity()) {
            sql.append(" AND ").append(alias).append("community_id = ?");
            params.add(Ctx.communityId());
        }
    }

    // ==================== 业主 ====================

    private Map<String, Object> mapOwner(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("userId", rs.getInt("user_id"));
        m.put("name", rs.getString("name"));
        m.put("building", rs.getString("building"));
        m.put("room", rs.getString("room"));
        m.put("phone", nvl(rs.getString("phone")));
        BigDecimal area = rs.getBigDecimal("area");
        m.put("area", area == null ? 0d : area.doubleValue());
        m.put("houseType", nvl(rs.getString("house_type")));
        m.put("idCard", nvl(rs.getString("id_card")));
        m.put("moveInDate", rs.getString("move_in_date"));
        m.put("status", rs.getInt("status"));
        m.put("emergencyContact", nvl(rs.getString("emergency_contact")));
        m.put("registeredAt", rs.getString("registered_at"));
        m.put("communityId", rs.getInt("community_id"));
        m.put("memberCount", rs.getInt("member_count"));
        m.put("petCount", rs.getInt("pet_count"));
        m.put("vehicleCount", rs.getInt("vehicle_count"));
        m.put("tenantCount", rs.getInt("tenant_count"));
        return m;
    }

    /**
     * 业主列表：keyword 匹配姓名/房号/手机号；building 为楼栋编码（B1~B35）；status 1 在住 / 0 迁出。
     * 排序：楼栋编号数值升序（B2 在 B10 之前）→ 房号。
     */
    public List<Map<String, Object>> listOwners(String keyword, String building, Integer status) throws SQLException {
        StringBuilder sql = new StringBuilder(OWNER_SELECT);
        List<Object> params = new ArrayList<>();
        if (keyword != null && !keyword.isEmpty()) {
            sql.append(" AND (o.name LIKE ? OR o.room LIKE ? OR o.phone LIKE ?)");
            String kw = "%" + keyword + "%";
            params.add(kw);
            params.add(kw);
            params.add(kw);
        }
        if (building != null && !building.isEmpty()) {
            sql.append(" AND o.building = ?");
            params.add(building);
        }
        if (status != null) {
            sql.append(" AND o.status = ?");
            params.add(status);
        }
        appendOwnerCommunity(sql, params, "o.");
        sql.append(" ORDER BY CASE WHEN o.building REGEXP '^B[0-9]+$' THEN CAST(SUBSTRING(o.building, 2) AS UNSIGNED) ELSE 9999 END,")
                .append(" o.building ASC, o.room ASC, o.id ASC");
        return queryList(sql.toString(), params, this::mapOwner);
    }

    public Map<String, Object> findOwnerById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder(OWNER_SELECT);
        List<Object> params = new ArrayList<>();
        sql.append(" AND o.id = ?");
        params.add(id);
        appendOwnerCommunity(sql, params, "o.");
        return queryOne(sql.toString(), params, this::mapOwner);
    }

    /** 当前登录业主本人档案（按 owner.user_id 关联） */
    public Map<String, Object> findOwnerByUserId(int userId) throws SQLException {
        return queryOne(OWNER_SELECT + " AND o.user_id = ? ORDER BY o.id LIMIT 1",
                Arrays.asList(userId), this::mapOwner);
    }

    /** 同小区同楼栋房号是否已登记（编辑时排除自身） */
    public boolean existsRoom(String building, String room, int excludeId) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM owner WHERE building = ? AND room = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(building, room));
        if (excludeId > 0) {
            sql.append(" AND id <> ?");
            params.add(excludeId);
        }
        appendOwnerCommunity(sql, params, "");
        return queryCount(sql.toString(), params) > 0;
    }

    public int insertOwner(String name, String building, String room, String phone, BigDecimal area,
                           String houseType, String idCard, String moveInDate, int status,
                           String emergencyContact) throws SQLException {
        // 物业代为建档的业主暂无登录账号，user_id 置 0；业主自助注册的账号仍由注册流程创建
        return insertAndReturnKey(
                "INSERT INTO owner(user_id, name, building, room, phone, area, house_type, id_card,"
                        + " move_in_date, status, emergency_contact, community_id) VALUES(0,?,?,?,?,?,?,?,?,?,?,?)",
                Arrays.asList(name, building, room, phone, area, houseType, idCard, moveInDate, status,
                        emergencyContact, Ctx.communityId()));
    }

    public int updateOwner(int id, String name, String building, String room, String phone, BigDecimal area,
                           String houseType, String idCard, String moveInDate, int status,
                           String emergencyContact) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "UPDATE owner SET name = ?, building = ?, room = ?, phone = ?, area = ?, house_type = ?,"
                        + " id_card = ?, move_in_date = ?, status = ?, emergency_contact = ? WHERE id = ?");
        List<Object> params = new ArrayList<>(Arrays.asList(name, building, room, phone, area, houseType,
                idCard, moveInDate, status, emergencyContact, id));
        appendOwnerCommunity(sql, params, "");
        return execute(sql.toString(), params);
    }

    /** 业主自助仅更新联系方式（电话、紧急联系人） */
    public int updateOwnerContact(int id, String phone, String emergencyContact) throws SQLException {
        return execute("UPDATE owner SET phone = ?, emergency_contact = ? WHERE id = ?",
                Arrays.asList(phone, emergencyContact, id));
    }

    // ==================== 家庭成员 ====================

    private Map<String, Object> mapMember(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("ownerId", rs.getInt("owner_id"));
        m.put("name", rs.getString("name"));
        m.put("relation", nvl(rs.getString("relation")));
        m.put("phone", nvl(rs.getString("phone")));
        m.put("idLast4", nvl(rs.getString("id_last4")));
        m.put("moveInDate", rs.getString("move_in_date"));
        m.put("isTenant", rs.getInt("is_tenant") == 1);
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listMembers(int ownerId) throws SQLException {
        return queryList("SELECT * FROM owner_member WHERE owner_id = ? ORDER BY id",
                Arrays.asList(ownerId), this::mapMember);
    }

    /** 按成员 ID 查询（JOIN 业主以校验小区范围） */
    public Map<String, Object> findMemberById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT m.* FROM owner_member m JOIN owner o ON o.id = m.owner_id WHERE m.id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendOwnerCommunity(sql, params, "o.");
        return queryOne(sql.toString(), params, this::mapMember);
    }

    public int insertMember(int ownerId, String name, String relation, String phone, String idLast4,
                            String moveInDate, boolean isTenant, int communityId) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO owner_member(owner_id, name, relation, phone, id_last4, move_in_date, is_tenant, community_id)"
                        + " VALUES(?,?,?,?,?,?,?,?)",
                Arrays.asList(ownerId, name, relation, phone, idLast4, moveInDate, isTenant ? 1 : 0, communityId));
    }

    public int updateMember(int id, String name, String relation, String phone, String idLast4,
                            String moveInDate, boolean isTenant) throws SQLException {
        return execute(
                "UPDATE owner_member SET name = ?, relation = ?, phone = ?, id_last4 = ?, move_in_date = ?,"
                        + " is_tenant = ? WHERE id = ?",
                Arrays.asList(name, relation, phone, idLast4, moveInDate, isTenant ? 1 : 0, id));
    }

    public int deleteMember(int id) throws SQLException {
        return execute("DELETE FROM owner_member WHERE id = ?", Arrays.asList(id));
    }

    // ==================== 宠物 ====================

    private Map<String, Object> mapPet(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("ownerId", rs.getInt("owner_id"));
        m.put("petType", nvl(rs.getString("pet_type")));
        m.put("name", nvl(rs.getString("name")));
        m.put("breed", nvl(rs.getString("breed")));
        m.put("vaccineDate", rs.getString("vaccine_date"));
        m.put("licenseNo", nvl(rs.getString("license_no")));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listPets(int ownerId) throws SQLException {
        return queryList("SELECT * FROM owner_pet WHERE owner_id = ? ORDER BY id",
                Arrays.asList(ownerId), this::mapPet);
    }

    public Map<String, Object> findPetById(int id) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT p.* FROM owner_pet p JOIN owner o ON o.id = p.owner_id WHERE p.id = ?");
        List<Object> params = new ArrayList<>();
        params.add(id);
        appendOwnerCommunity(sql, params, "o.");
        return queryOne(sql.toString(), params, this::mapPet);
    }

    public int insertPet(int ownerId, String petType, String name, String breed, String vaccineDate,
                         String licenseNo, int communityId) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO owner_pet(owner_id, pet_type, name, breed, vaccine_date, license_no, community_id)"
                        + " VALUES(?,?,?,?,?,?,?)",
                Arrays.asList(ownerId, petType, name, breed, vaccineDate, licenseNo, communityId));
    }

    public int updatePet(int id, String petType, String name, String breed, String vaccineDate,
                         String licenseNo) throws SQLException {
        return execute(
                "UPDATE owner_pet SET pet_type = ?, name = ?, breed = ?, vaccine_date = ?, license_no = ? WHERE id = ?",
                Arrays.asList(petType, name, breed, vaccineDate, licenseNo, id));
    }

    public int deletePet(int id) throws SQLException {
        return execute("DELETE FROM owner_pet WHERE id = ?", Arrays.asList(id));
    }

    // ==================== 车辆（只读） ====================

    private Map<String, Object> mapVehicle(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("plateNo", rs.getString("plate_no"));
        Object ownerId = rs.getObject("owner_id");
        m.put("ownerId", ownerId == null ? null : rs.getInt("owner_id"));
        m.put("ownerName", nvl(rs.getString("owner_name")));
        m.put("type", nvl(rs.getString("type")));
        m.put("spaceCode", nvl(rs.getString("space_code")));
        m.put("phone", nvl(rs.getString("phone")));
        m.put("validUntil", rs.getString("valid_until"));
        m.put("status", rs.getString("status"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listVehicles(int ownerId) throws SQLException {
        return queryList("SELECT * FROM vehicle WHERE owner_id = ? ORDER BY id",
                Arrays.asList(ownerId), this::mapVehicle);
    }

    // ==================== 变更记录 ====================

    private Map<String, Object> mapChangeLog(ResultSet rs) throws SQLException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", rs.getInt("id"));
        m.put("ownerId", rs.getInt("owner_id"));
        m.put("fieldName", rs.getString("field_name"));
        m.put("oldValue", nvl(rs.getString("old_value")));
        m.put("newValue", nvl(rs.getString("new_value")));
        m.put("remark", nvl(rs.getString("remark")));
        m.put("operator", nvl(rs.getString("operator")));
        m.put("createdAt", rs.getString("created_at"));
        m.put("communityId", rs.getInt("community_id"));
        return m;
    }

    public List<Map<String, Object>> listChangeLogs(int ownerId) throws SQLException {
        return queryList("SELECT * FROM owner_change_log WHERE owner_id = ? ORDER BY created_at DESC, id DESC",
                Arrays.asList(ownerId), this::mapChangeLog);
    }

    public int insertChangeLog(int ownerId, String fieldName, String oldValue, String newValue,
                               String remark, String operator, int communityId) throws SQLException {
        return insertAndReturnKey(
                "INSERT INTO owner_change_log(owner_id, field_name, old_value, new_value, remark, operator, community_id)"
                        + " VALUES(?,?,?,?,?,?,?)",
                Arrays.asList(ownerId, cut(fieldName, 50), cut(oldValue, 200), cut(newValue, 200),
                        cut(remark, 200), cut(operator, 50), communityId));
    }

    // ==================== 报修统计（只读） ====================

    /** 业主已提交（非草稿）的报修次数与最近报修时间 */
    public Map<String, Object> repairStats(int ownerId) throws SQLException {
        Map<String, Object> out = new LinkedHashMap<>();
        queryOne("SELECT COUNT(*) AS c, MAX(created_at) AS last_at FROM repair_order WHERE owner_id = ? AND draft = 0",
                Arrays.asList(ownerId), rs -> {
                    out.put("count", rs.getInt("c"));
                    out.put("lastAt", rs.getString("last_at"));
                    return null;
                });
        return out;
    }

    // ==================== 工具 ====================

    private static String nvl(String s) {
        return s == null ? "" : s;
    }

    private static String cut(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() > max ? s.substring(0, max) : s;
    }
}
