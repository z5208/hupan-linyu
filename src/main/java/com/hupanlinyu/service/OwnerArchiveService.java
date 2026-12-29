package com.hupanlinyu.service;

import com.google.gson.JsonObject;
import com.hupanlinyu.dao.OwnerArchiveDao;
import com.hupanlinyu.model.User;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.DBUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 业主档案业务：列表/详情、业主基础信息维护（变更留痕）、家庭成员与宠物维护、
 * 变更记录、业主本人档案与联系方式自助更新。
 *
 * 业主状态：1 在住 / 0 迁出；owner.building 为楼栋编码（B1~B35），页面映射为“X号楼”。
 * 编辑业主时仅对发生变化的字段写 owner_change_log（field_name 用中文字段名，operator 为当前操作人）。
 */
public class OwnerArchiveService {

    private static final BigDecimal AREA_MIN = BigDecimal.ZERO;
    private static final BigDecimal AREA_MAX = new BigDecimal("999999.99");

    private final OwnerArchiveDao dao = new OwnerArchiveDao();

    // ==================== 列表 / 详情 ====================

    public List<Map<String, Object>> list(String keyword, String building, String status) {
        Integer st = parseStatus(status);
        String b = trimToNull(building);
        if (b != null) {
            b = b.toUpperCase(Locale.ROOT);
        }
        try {
            return dao.listOwners(trimToNull(keyword), b, st);
        } catch (SQLException e) {
            throw new BizException(500, "业主档案查询失败");
        }
    }

    public Map<String, Object> detail(int id) {
        try {
            if (id <= 0) {
                throw new BizException("缺少业主编号");
            }
            Map<String, Object> owner = dao.findOwnerById(id);
            if (owner == null) {
                throw new BizException(404, "业主档案不存在");
            }
            return buildDetail(owner);
        } catch (SQLException e) {
            throw new BizException(500, "业主档案加载失败");
        }
    }

    private Map<String, Object> buildDetail(Map<String, Object> owner) throws SQLException {
        int ownerId = asInt(owner.get("id"), 0);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("owner", owner);
        out.put("members", dao.listMembers(ownerId));
        out.put("pets", dao.listPets(ownerId));
        out.put("changeLogs", dao.listChangeLogs(ownerId));
        out.put("vehicles", dao.listVehicles(ownerId));
        Map<String, Object> repair = dao.repairStats(ownerId);
        out.put("repairCount", repair.get("count"));
        out.put("lastRepairAt", repair.get("lastAt"));
        return out;
    }

    // ==================== 新增 / 编辑业主 ====================

    /**
     * 新增或编辑业主。
     * 校验：姓名、楼栋、房号必填；同楼栋房号重复返回 409；编辑时逐字段写变更记录。
     */
    public Map<String, Object> save(JsonObject body, User operator) {
        try {
            int id = toInt(body, "id", 0);
            Map<String, Object> old = null;
            if (id > 0) {
                old = dao.findOwnerById(id);
                if (old == null) {
                    throw new BizException(404, "业主档案不存在");
                }
            }
            OwnerForm f = readOwnerForm(body, old);
            validateOwnerForm(f);
            if (dao.existsRoom(f.building, f.room, id)) {
                throw new BizException(409, "该楼栋房号已登记业主档案，请勿重复登记");
            }
            String op = operator == null || operator.name == null || operator.name.isEmpty() ? "系统" : operator.name;

            if (id > 0) {
                List<Change> changes = diff(old, f);
                int communityId = asInt(old.get("communityId"), Ctx.communityId());
                DBUtil.beginTx();
                try {
                    dao.updateOwner(id, f.name, f.building, f.room, f.phone, f.area, f.houseType,
                            f.idCard, f.moveInDate, f.status, f.emergencyContact);
                    for (Change c : changes) {
                        dao.insertChangeLog(id, c.field, c.oldValue, c.newValue, "编辑业主档案", op, communityId);
                    }
                    DBUtil.commitTx();
                } catch (Exception e) {
                    DBUtil.rollbackTx();
                    throw e;
                }
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("id", id);
                out.put("message", "业主档案已保存");
                out.put("changedFields", changes.size());
                return out;
            }

            int communityId = Ctx.communityId();
            DBUtil.beginTx();
            try {
                int newId = dao.insertOwner(f.name, f.building, f.room, f.phone, f.area, f.houseType,
                        f.idCard, f.moveInDate, f.status, f.emergencyContact);
                dao.insertChangeLog(newId, "新增建档", "", "新建业主档案", "新增业主", op, communityId);
                DBUtil.commitTx();
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("id", newId);
                out.put("message", "业主档案已新增");
                return out;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            throw new BizException(500, "保存业主档案失败");
        }
    }

    private OwnerForm readOwnerForm(JsonObject body, Map<String, Object> old) {
        OwnerForm f = new OwnerForm();
        f.name = text(body, "name", old == null ? "" : asStr(old.get("name")));
        f.building = text(body, "building", old == null ? "" : asStr(old.get("building"))).toUpperCase(Locale.ROOT);
        f.room = text(body, "room", old == null ? "" : asStr(old.get("room")));
        f.phone = text(body, "phone", old == null ? "" : asStr(old.get("phone")));
        BigDecimal defArea = old == null ? BigDecimal.ZERO : BigDecimal.valueOf(asDouble(old.get("area")));
        f.area = decimal(body, "area", defArea, "房屋面积", AREA_MIN, AREA_MAX, 2);
        f.houseType = text(body, "houseType", old == null ? "" : asStr(old.get("houseType")));
        f.idCard = text(body, "idCard", old == null ? "" : asStr(old.get("idCard")));
        f.moveInDate = dateVal(body, "moveInDate", old == null ? null : (String) old.get("moveInDate"), "入住日期");
        if (has(body, "status")) {
            int s = toInt(body, "status", -1);
            if (s != 0 && s != 1) {
                throw new BizException("在住状态只能是：在住 / 迁出");
            }
            f.status = s;
        } else {
            f.status = old == null ? 1 : asInt(old.get("status"), 1);
        }
        f.emergencyContact = text(body, "emergencyContact", old == null ? "" : asStr(old.get("emergencyContact")));
        return f;
    }

    private void validateOwnerForm(OwnerForm f) {
        if (f.name.isEmpty()) {
            throw new BizException("请填写业主姓名");
        }
        if (f.name.length() > 50) {
            throw new BizException("业主姓名不能超过 50 个字");
        }
        if (f.building.isEmpty()) {
            throw new BizException("请选择楼栋");
        }
        if (f.building.length() > 10) {
            throw new BizException("楼栋编码不能超过 10 个字符");
        }
        if (f.room.isEmpty()) {
            throw new BizException("请填写房号");
        }
        if (f.room.length() > 50) {
            throw new BizException("房号不能超过 50 个字");
        }
        if (f.phone.length() > 20) {
            throw new BizException("手机号不能超过 20 个字符");
        }
        if (f.houseType.length() > 30) {
            throw new BizException("户型不能超过 30 个字");
        }
        if (f.idCard.length() > 30) {
            throw new BizException("证件号码不能超过 30 个字符");
        }
        if (f.emergencyContact.length() > 80) {
            throw new BizException("紧急联系人不能超过 80 个字");
        }
    }

    /** 对比编辑前后的字段，仅返回发生变化的项（field 为中文名，值用于变更记录展示） */
    private List<Change> diff(Map<String, Object> old, OwnerForm f) {
        List<Change> list = new ArrayList<>();
        addDiff(list, "姓名", asStr(old.get("name")), f.name);
        addDiff(list, "楼栋", asStr(old.get("building")), f.building);
        addDiff(list, "房号", asStr(old.get("room")), f.room);
        addDiff(list, "联系电话", asStr(old.get("phone")), f.phone);
        addDiff(list, "房屋面积", fmtArea(asDouble(old.get("area"))), fmtArea(f.area.doubleValue()));
        addDiff(list, "户型", asStr(old.get("houseType")), f.houseType);
        addDiff(list, "证件号码", asStr(old.get("idCard")), f.idCard);
        addDiff(list, "入住日期", asStr(old.get("moveInDate")), f.moveInDate == null ? "" : f.moveInDate);
        addDiff(list, "在住状态", statusLabel(asInt(old.get("status"), 1)), statusLabel(f.status));
        addDiff(list, "紧急联系人", asStr(old.get("emergencyContact")), f.emergencyContact);
        return list;
    }

    private static void addDiff(List<Change> list, String field, String oldValue, String newValue) {
        String o = oldValue == null ? "" : oldValue;
        String n = newValue == null ? "" : newValue;
        if (!o.equals(n)) {
            list.add(new Change(field, o, n));
        }
    }

    // ==================== 家庭成员 ====================

    public Map<String, Object> saveMember(JsonObject body) {
        try {
            int id = toInt(body, "id", 0);
            int ownerId;
            String oldName = "", oldRelation = "家属", oldPhone = "", oldIdLast4 = "", oldMoveIn = null;
            boolean oldTenant = false;
            Map<String, Object> owner;
            if (id > 0) {
                Map<String, Object> old = dao.findMemberById(id);
                if (old == null) {
                    throw new BizException(404, "家庭成员不存在");
                }
                ownerId = asInt(old.get("ownerId"), 0);
                oldName = asStr(old.get("name"));
                oldRelation = asStr(old.get("relation"));
                oldPhone = asStr(old.get("phone"));
                oldIdLast4 = asStr(old.get("idLast4"));
                oldMoveIn = (String) old.get("moveInDate");
                oldTenant = Boolean.TRUE.equals(old.get("isTenant"));
                owner = dao.findOwnerById(ownerId);
                if (owner == null) {
                    throw new BizException(404, "所属业主不存在");
                }
            } else {
                ownerId = toInt(body, "ownerId", 0);
                if (ownerId <= 0) {
                    throw new BizException("请选择所属业主");
                }
                owner = dao.findOwnerById(ownerId);
                if (owner == null) {
                    throw new BizException(404, "所属业主不存在");
                }
            }

            String name = text(body, "name", oldName);
            if (name.isEmpty()) {
                throw new BizException("请填写家庭成员姓名");
            }
            if (name.length() > 50) {
                throw new BizException("成员姓名不能超过 50 个字");
            }
            String relation = text(body, "relation", oldRelation);
            if (relation.isEmpty()) {
                relation = "家属";
            }
            if (relation.length() > 20) {
                throw new BizException("与业主关系不能超过 20 个字");
            }
            String phone = text(body, "phone", oldPhone);
            if (phone.length() > 20) {
                throw new BizException("成员手机号不能超过 20 个字符");
            }
            String idLast4 = text(body, "idLast4", oldIdLast4);
            if (!idLast4.isEmpty() && !idLast4.matches("\\d{4}")) {
                throw new BizException("证件号后四位应为 4 位数字");
            }
            String moveInDate = dateVal(body, "moveInDate", oldMoveIn, "入住日期");
            boolean isTenant = has(body, "isTenant") ? boolVal(body, "isTenant", oldTenant) : oldTenant;
            int communityId = asInt(owner.get("communityId"), Ctx.communityId());

            Map<String, Object> out = new LinkedHashMap<>();
            if (id > 0) {
                dao.updateMember(id, name, relation, phone, idLast4, moveInDate, isTenant);
                out.put("id", id);
                out.put("message", "家庭成员已更新");
            } else {
                int newId = dao.insertMember(ownerId, name, relation, phone, idLast4, moveInDate, isTenant, communityId);
                out.put("id", newId);
                out.put("message", "家庭成员已添加");
            }
            return out;
        } catch (SQLException e) {
            throw new BizException(500, "保存家庭成员失败");
        }
    }

    public String deleteMember(int id) {
        try {
            if (id <= 0) {
                throw new BizException("缺少家庭成员编号");
            }
            Map<String, Object> old = dao.findMemberById(id);
            if (old == null) {
                throw new BizException(404, "家庭成员不存在");
            }
            dao.deleteMember(id);
            return "家庭成员已删除";
        } catch (SQLException e) {
            throw new BizException(500, "删除家庭成员失败");
        }
    }

    // ==================== 宠物 ====================

    public Map<String, Object> savePet(JsonObject body) {
        try {
            int id = toInt(body, "id", 0);
            int ownerId;
            String oldType = "犬", oldName = "", oldBreed = "", oldLicense = "";
            String oldVaccine = null;
            Map<String, Object> owner;
            if (id > 0) {
                Map<String, Object> old = dao.findPetById(id);
                if (old == null) {
                    throw new BizException(404, "宠物信息不存在");
                }
                ownerId = asInt(old.get("ownerId"), 0);
                oldType = asStr(old.get("petType"));
                oldName = asStr(old.get("name"));
                oldBreed = asStr(old.get("breed"));
                oldVaccine = (String) old.get("vaccineDate");
                oldLicense = asStr(old.get("licenseNo"));
                owner = dao.findOwnerById(ownerId);
                if (owner == null) {
                    throw new BizException(404, "所属业主不存在");
                }
            } else {
                ownerId = toInt(body, "ownerId", 0);
                if (ownerId <= 0) {
                    throw new BizException("请选择所属业主");
                }
                owner = dao.findOwnerById(ownerId);
                if (owner == null) {
                    throw new BizException(404, "所属业主不存在");
                }
            }

            String petType = text(body, "petType", oldType);
            if (petType.isEmpty()) {
                petType = "犬";
            }
            if (petType.length() > 20) {
                throw new BizException("宠物类型不能超过 20 个字");
            }
            String name = text(body, "name", oldName);
            if (name.isEmpty()) {
                throw new BizException("请填写宠物名字");
            }
            if (name.length() > 50) {
                throw new BizException("宠物名字不能超过 50 个字");
            }
            String breed = text(body, "breed", oldBreed);
            if (breed.length() > 50) {
                throw new BizException("宠物品种不能超过 50 个字");
            }
            String vaccineDate = dateVal(body, "vaccineDate", oldVaccine, "疫苗日期");
            String licenseNo = text(body, "licenseNo", oldLicense);
            if (licenseNo.length() > 40) {
                throw new BizException("免疫证号不能超过 40 个字符");
            }
            int communityId = asInt(owner.get("communityId"), Ctx.communityId());

            Map<String, Object> out = new LinkedHashMap<>();
            if (id > 0) {
                dao.updatePet(id, petType, name, breed, vaccineDate, licenseNo);
                out.put("id", id);
                out.put("message", "宠物信息已更新");
            } else {
                int newId = dao.insertPet(ownerId, petType, name, breed, vaccineDate, licenseNo, communityId);
                out.put("id", newId);
                out.put("message", "宠物信息已添加");
            }
            return out;
        } catch (SQLException e) {
            throw new BizException(500, "保存宠物信息失败");
        }
    }

    public String deletePet(int id) {
        try {
            if (id <= 0) {
                throw new BizException("缺少宠物编号");
            }
            Map<String, Object> old = dao.findPetById(id);
            if (old == null) {
                throw new BizException(404, "宠物信息不存在");
            }
            dao.deletePet(id);
            return "宠物信息已删除";
        } catch (SQLException e) {
            throw new BizException(500, "删除宠物信息失败");
        }
    }

    // ==================== 变更记录 ====================

    /** 变更记录列表：管理角色可查任意业主；owner 仅可查本人 */
    public List<Map<String, Object>> logs(Integer ownerId, User user) {
        if (user == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        try {
            if ("owner".equals(user.role)) {
                Map<String, Object> own = dao.findOwnerByUserId(user.id);
                if (own == null) {
                    throw new BizException(404, "未找到您的业主档案");
                }
                int ownId = asInt(own.get("id"), 0);
                if (ownerId != null && ownerId > 0 && ownerId != ownId) {
                    throw new BizException(403, "无权查看他人档案变更记录");
                }
                return dao.listChangeLogs(ownId);
            }
            if (ownerId == null || ownerId <= 0) {
                throw new BizException("请指定业主");
            }
            Map<String, Object> owner = dao.findOwnerById(ownerId);
            if (owner == null) {
                throw new BizException(404, "业主档案不存在");
            }
            return dao.listChangeLogs(ownerId);
        } catch (SQLException e) {
            throw new BizException(500, "变更记录查询失败");
        }
    }

    // ==================== 业主本人视角 ====================

    /** 当前登录业主本人档案：{owner, members, pets, vehicles, changeLogs} */
    public Map<String, Object> me(User user) {
        if (user == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        try {
            Map<String, Object> owner = dao.findOwnerByUserId(user.id);
            if (owner == null) {
                throw new BizException(404, "未找到您的业主档案，请联系物业服务中心");
            }
            return buildMe(owner);
        } catch (SQLException e) {
            throw new BizException(500, "业主档案加载失败");
        }
    }

    /**
     * 业主自助更新联系方式：仅允许修改 phone、emergencyContact（其余字段一律忽略），
     * 逐字段写入 owner_change_log（operator = 本人姓名），返回更新后的 me。
     */
    public Map<String, Object> updateMe(JsonObject body, User user) {
        if (user == null) {
            throw new BizException(401, "未登录或登录已过期");
        }
        try {
            Map<String, Object> owner = dao.findOwnerByUserId(user.id);
            if (owner == null) {
                throw new BizException(404, "未找到您的业主档案，请联系物业服务中心");
            }
            int ownerId = asInt(owner.get("id"), 0);
            String oldPhone = asStr(owner.get("phone"));
            String oldEmergency = asStr(owner.get("emergencyContact"));
            // 仅白名单字段可改：phone / emergencyContact；name、楼栋房号等只读字段即使传入也不生效
            String newPhone = text(body, "phone", oldPhone);
            String newEmergency = text(body, "emergencyContact", oldEmergency);
            if (newPhone.length() > 20) {
                throw new BizException("手机号不能超过 20 个字符");
            }
            if (newEmergency.length() > 80) {
                throw new BizException("紧急联系人不能超过 80 个字");
            }

            List<Change> changes = new ArrayList<>();
            if (!newPhone.equals(oldPhone)) {
                changes.add(new Change("联系电话", oldPhone, newPhone));
            }
            if (!newEmergency.equals(oldEmergency)) {
                changes.add(new Change("紧急联系人", oldEmergency, newEmergency));
            }
            if (!changes.isEmpty()) {
                String ownerName = asStr(owner.get("name"));
                String op = ownerName.isEmpty() ? asStr(user.name) : ownerName;
                int communityId = asInt(owner.get("communityId"), Ctx.communityId());
                DBUtil.beginTx();
                try {
                    dao.updateOwnerContact(ownerId, newPhone, newEmergency);
                    for (Change c : changes) {
                        dao.insertChangeLog(ownerId, c.field, c.oldValue, c.newValue,
                                "业主自助更新联系方式", op, communityId);
                    }
                    DBUtil.commitTx();
                } catch (Exception e) {
                    DBUtil.rollbackTx();
                    throw e;
                }
            }
            Map<String, Object> fresh = dao.findOwnerByUserId(user.id);
            return buildMe(fresh == null ? owner : fresh);
        } catch (SQLException e) {
            throw new BizException(500, "更新联系方式失败");
        }
    }

    private Map<String, Object> buildMe(Map<String, Object> owner) throws SQLException {
        int ownerId = asInt(owner.get("id"), 0);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("owner", owner);
        out.put("members", dao.listMembers(ownerId));
        out.put("pets", dao.listPets(ownerId));
        out.put("vehicles", dao.listVehicles(ownerId));
        out.put("changeLogs", dao.listChangeLogs(ownerId));
        return out;
    }

    // ==================== 私有工具 ====================

    private Integer parseStatus(String status) {
        String s = trimToNull(status);
        if (s == null) {
            return null;
        }
        if ("1".equals(s)) {
            return 1;
        }
        if ("0".equals(s)) {
            return 0;
        }
        throw new BizException("在住状态参数不合法");
    }

    private static String statusLabel(int status) {
        return status == 1 ? "在住" : "迁出";
    }

    private static String fmtArea(double v) {
        BigDecimal bd = BigDecimal.valueOf(v).stripTrailingZeros();
        if (bd.compareTo(BigDecimal.ZERO) == 0) {
            return "0";
        }
        return bd.toPlainString();
    }

    private static BigDecimal decimal(JsonObject o, String key, BigDecimal def, String label,
                                      BigDecimal min, BigDecimal max, int scale) {
        if (!has(o, key)) {
            return def;
        }
        String s = o.get(key).getAsString();
        if (s == null || s.trim().isEmpty()) {
            return def;
        }
        BigDecimal v;
        try {
            v = new BigDecimal(s.trim());
        } catch (NumberFormatException e) {
            throw new BizException(label + "格式不正确");
        }
        if (v.compareTo(min) < 0) {
            throw new BizException(label + "不能小于 " + min.toPlainString());
        }
        if (v.compareTo(max) > 0) {
            throw new BizException(label + "不能超过 " + max.toPlainString());
        }
        return v.setScale(scale, RoundingMode.HALF_UP);
    }

    private static String dateVal(JsonObject o, String key, String def, String label) {
        if (!has(o, key)) {
            return def;
        }
        String v = o.get(key).getAsString();
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(v.trim()).toString();
        } catch (Exception e) {
            throw new BizException(label + "格式不正确，应为 yyyy-MM-dd");
        }
    }

    private static boolean has(JsonObject o, String key) {
        return o != null && o.has(key) && !o.get(key).isJsonNull();
    }

    /** 读取文本字段：未传/null 用默认值；传空串表示清空 */
    private static String text(JsonObject o, String key, String def) {
        if (!has(o, key)) {
            return def == null ? "" : def;
        }
        String v = o.get(key).getAsString();
        return v == null ? (def == null ? "" : def) : v.trim();
    }

    private static int toInt(JsonObject o, String key, int def) {
        if (!has(o, key)) {
            return def;
        }
        try {
            return o.get(key).getAsInt();
        } catch (Exception e) {
            return def;
        }
    }

    private static boolean boolVal(JsonObject o, String key, boolean def) {
        if (!has(o, key)) {
            return def;
        }
        try {
            com.google.gson.JsonElement el = o.get(key);
            if (el.getAsJsonPrimitive().isBoolean()) {
                return el.getAsBoolean();
            }
            if (el.getAsJsonPrimitive().isNumber()) {
                return el.getAsInt() != 0;
            }
            String s = el.getAsString();
            return "1".equals(s) || "true".equalsIgnoreCase(s) || "是".equals(s);
        } catch (Exception e) {
            return def;
        }
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        return t.isEmpty() ? null : t;
    }

    private static String asStr(Object v) {
        return v == null ? "" : String.valueOf(v);
    }

    private static int asInt(Object v, int def) {
        if (v instanceof Number) {
            return ((Number) v).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(v));
        } catch (Exception e) {
            return def;
        }
    }

    private static double asDouble(Object v) {
        if (v instanceof Number) {
            return ((Number) v).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(v));
        } catch (Exception e) {
            return 0d;
        }
    }

    /** 业主表单（读入后的规范值） */
    private static final class OwnerForm {
        String name;
        String building;
        String room;
        String phone;
        BigDecimal area;
        String houseType;
        String idCard;
        String moveInDate;
        int status;
        String emergencyContact;
    }

    /** 单字段变更（用于 owner_change_log） */
    private static final class Change {
        final String field;
        final String oldValue;
        final String newValue;

        Change(String field, String oldValue, String newValue) {
            this.field = field;
            this.oldValue = oldValue == null ? "" : oldValue;
            this.newValue = newValue == null ? "" : newValue;
        }
    }
}
