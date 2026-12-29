package com.hupanlinyu.service;

import com.hupanlinyu.dao.ArchiveDao;
import com.hupanlinyu.dao.EvaluationDao;
import com.hupanlinyu.dao.OrderDao;
import com.hupanlinyu.dao.OwnerDao;
import com.hupanlinyu.dao.UploadFileDao;
import com.hupanlinyu.dao.WarehouseDao;
import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.Evaluation;
import com.hupanlinyu.model.Owner;
import com.hupanlinyu.model.RepairArchive;
import com.hupanlinyu.model.RepairOrder;
import com.hupanlinyu.model.StockFlow;
import com.hupanlinyu.model.UploadFile;
import com.hupanlinyu.model.WarehouseItem;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.Ctx;
import com.hupanlinyu.util.DBUtil;
import com.hupanlinyu.util.JsonUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 报修工单业务。
 * v2 增强：分页与总数、按角色收窄数据范围、草稿编辑/提交、取消、转派、派单推荐、
 * 批量装配（消除 N+1）、站内消息通知、附件关联、CSV 导出数据。
 */
public class OrderService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(OrderService.class);

    private final OrderDao orderDao = new OrderDao();
    private final ArchiveDao archiveDao = new ArchiveDao();
    private final WarehouseDao warehouseDao = new WarehouseDao();
    private final EvaluationDao evaluationDao = new EvaluationDao();
    private final WorkerDao workerDao = new WorkerDao();
    private final OwnerDao ownerDao = new OwnerDao();
    private final UploadFileDao uploadFileDao = new UploadFileDao();
    private final MessageService messageService = new MessageService();
    private final com.hupanlinyu.dao.ScheduleDao scheduleDao = new com.hupanlinyu.dao.ScheduleDao();

    // ---------------- 查询 ----------------

    /** 分页列表：按角色收窄数据范围（维修人员只看自己的、业主只看自己的） */
    public Map<String, Object> list(Integer status, String building, Integer priority, String keyword,
                                    Integer ownerId, Boolean onlyDraft, int page, int pageSize) {
        Integer effOwner = ownerId;
        Integer effWorker = null;
        String role = Ctx.role();
        if (Constants.ROLE_WORKER.equals(role)) {
            Worker me = workerProfile();
            effWorker = me == null ? -1 : me.id;
        } else if (Constants.ROLE_OWNER.equals(role)) {
            Owner me = ownerProfile();
            effOwner = me == null ? -1 : me.id;
        }
        try {
            List<RepairOrder> orders = orderDao.list(status, building, priority, keyword,
                    effOwner, onlyDraft, effWorker, page, pageSize);
            int total = orderDao.count(status, building, priority, keyword, effOwner, onlyDraft, effWorker);
            List<Map<String, Object>> rows = toMaps(orders);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("list", rows);
            result.put("total", total);
            result.put("page", page);
            result.put("pageSize", pageSize);
            return result;
        } catch (SQLException e) {
            log.error("工单分页查询失败", e);
            throw new BizException(500, "工单查询失败");
        }
    }

    /** 导出用：同条件、不分页 */
    public List<Map<String, Object>> listForExport(Integer status, String building, Integer priority,
                                                   String keyword, Boolean onlyDraft) {
        Integer effOwner = null;
        Integer effWorker = null;
        String role = Ctx.role();
        if (Constants.ROLE_WORKER.equals(role)) {
            Worker me = workerProfile();
            effWorker = me == null ? -1 : me.id;
        } else if (Constants.ROLE_OWNER.equals(role)) {
            Owner me = ownerProfile();
            effOwner = me == null ? -1 : me.id;
        }
        try {
            return toMaps(orderDao.listForExport(status, building, priority, keyword, effOwner, onlyDraft, effWorker));
        } catch (SQLException e) {
            log.error("工单导出查询失败", e);
            throw new BizException(500, "工单导出失败");
        }
    }

    /** 批量装配：一次查询留档与评价，避免逐单 N+1 */
    private List<Map<String, Object>> toMaps(List<RepairOrder> orders) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        for (RepairOrder o : orders) {
            ids.add(o.id);
        }
        Map<Integer, RepairArchive> archiveMap = archiveDao.mapByOrderIds(ids);
        Map<Integer, Evaluation> evalMap = evaluationDao.mapByOrderIds(ids);
        List<Map<String, Object>> list = new ArrayList<>();
        for (RepairOrder o : orders) {
            list.add(toMap(o, archiveMap.get(o.id), evalMap.get(o.id), null));
        }
        return list;
    }

    private Map<String, Object> toMap(RepairOrder o, RepairArchive archive, Evaluation evaluation,
                                      List<UploadFile> attachments) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", o.id);
        map.put("orderNo", o.orderNo);
        map.put("ownerId", o.ownerId);
        map.put("ownerName", o.ownerName);
        map.put("building", o.building);
        map.put("room", o.room);
        map.put("faultType", o.faultType);
        map.put("description", o.description);
        map.put("photos", parseJsonArray(o.photos));
        map.put("priority", o.priority);
        map.put("status", o.status);
        map.put("draft", o.draft != null && o.draft == 1);
        map.put("assignedWorkerId", o.assignedWorkerId);
        map.put("assignedWorkerName", o.assignedWorkerName);
        map.put("acceptedAt", o.acceptedAt);
        map.put("dispatchedAt", o.dispatchedAt);
        map.put("startedAt", o.startedAt);
        map.put("finishedAt", o.finishedAt);
        map.put("archiveId", o.archiveId);
        map.put("log", parseJsonArray(o.log));
        map.put("createdAt", o.createdAt);
        map.put("communityId", o.communityId);
        map.put("cancelAt", o.cancelAt);
        map.put("cancelReason", o.cancelReason);
        map.put("cancelBy", o.cancelBy);
        map.put("ownerAccepted", o.ownerAccepted == null ? 0 : o.ownerAccepted);
        map.put("acceptedTime", o.acceptedTime);
        map.put("acceptNote", o.acceptNote);
        map.put("parentOrderId", o.parentOrderId);
        map.put("archive", archive == null ? null : archiveToMap(archive));
        map.put("evaluation", evaluation == null ? null : evaluationToMap(evaluation));
        map.put("attachments", attachmentsToMaps(attachments == null ? new ArrayList<UploadFile>() : attachments));
        return map;
    }

    /** 详情：含留档、评价、附件 */
    public Map<String, Object> detail(int id) {
        try {
            RepairOrder o = orderDao.findById(id);
            if (o == null) {
                throw new BizException(404, "工单不存在");
            }
            // 数据权限：维修人员/业主只能看自己相关工单
            checkOrderScope(o);
            RepairArchive archive = o.archiveId != null ? archiveDao.findById(o.archiveId) : null;
            Evaluation evaluation = evaluationDao.findByOrderId(o.id);
            List<UploadFile> files = uploadFileDao.listByBiz(Constants.BIZ_ORDER, o.id);
            return toMap(o, archive, evaluation, files);
        } catch (SQLException e) {
            log.error("工单详情查询失败 id={}", id, e);
            throw new BizException(500, "工单查询失败");
        }
    }

    /** 按角色校验工单归属（防止越权查看他人工单） */
    private void checkOrderScope(RepairOrder o) {
        String role = Ctx.role();
        if (Constants.ROLE_WORKER.equals(role)) {
            Worker me = workerProfile();
            if (me == null || o.assignedWorkerId == null || !o.assignedWorkerId.equals(me.id)) {
                throw new BizException(403, "无权查看该工单");
            }
        } else if (Constants.ROLE_OWNER.equals(role)) {
            Owner me = ownerProfile();
            if (me == null || !me.id.equals(o.ownerId)) {
                throw new BizException(403, "无权查看该工单");
            }
        }
    }

    private Map<String, Object> archiveToMap(RepairArchive a) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", a.id);
        map.put("orderId", a.orderId);
        map.put("orderNo", a.orderNo);
        map.put("workerId", a.workerId);
        map.put("workerName", a.workerName);
        map.put("content", a.content);
        map.put("materials", parseJsonArray(a.materials));
        map.put("repairTime", a.repairTime);
        map.put("photos", parseJsonArray(a.photos));
        return map;
    }

    private Map<String, Object> evaluationToMap(Evaluation e) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", e.id);
        map.put("orderId", e.orderId);
        map.put("orderNo", e.orderNo);
        map.put("ownerName", e.ownerName);
        map.put("score", e.score);
        map.put("content", e.content);
        map.put("time", e.time);
        map.put("followUp", e.followUp != null && e.followUp == 1);
        map.put("followUpNote", e.followUpNote);
        return map;
    }

    private List<Map<String, Object>> attachmentsToMaps(List<UploadFile> files) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (UploadFile f : files) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", f.id);
            row.put("fileName", f.fileName);
            row.put("url", f.filePath);
            row.put("fileSize", f.fileSize);
            row.put("contentType", f.contentType);
            list.add(row);
        }
        return list;
    }

    private List<Object> parseJsonArray(String json) {
        if (json == null || json.isEmpty()) {
            return new ArrayList<>();
        }
        try {
            JsonElement el = JsonUtil.gson().fromJson(json, JsonElement.class);
            if (el.isJsonArray()) {
                JsonArray arr = el.getAsJsonArray();
                List<Object> list = new ArrayList<>();
                for (JsonElement item : arr) {
                    list.add(JsonUtil.gson().fromJson(item, Object.class));
                }
                return list;
            }
        } catch (Exception ignored) {
            // 非法 JSON 按空数组处理
        }
        return new ArrayList<>();
    }

    // ---------------- 业主提交 / 草稿 ----------------

    public Map<String, Object> submit(Owner owner, String room, String faultType, String description,
                                      List<String> photos, int priority, boolean draft, List<Integer> fileIds) {
        if (owner == null) {
            throw new BizException("业主信息不存在，请重新登录");
        }
        if (!draft) {
            if (faultType == null || faultType.isEmpty()) {
                throw new BizException("请填写故障类型");
            }
            if (description == null || description.trim().isEmpty()) {
                throw new BizException("请填写故障描述");
            }
            if (photos == null || photos.isEmpty()) {
                throw new BizException("请至少上传 1 张故障现场照片");
            }
        }
        try {
            RepairOrder o = new RepairOrder();
            o.orderNo = genOrderNo();
            o.ownerId = owner.id;
            o.ownerName = owner.name;
            o.building = owner.building;
            o.room = room == null || room.isEmpty() ? owner.room : room;
            o.faultType = faultType == null ? "" : faultType;
            o.description = description == null ? "" : description.trim();
            o.photos = photos == null ? "[]" : JsonUtil.gson().toJson(photos);
            o.priority = priority;
            o.status = Constants.STATUS_PENDING;
            o.draft = draft ? 1 : 0;
            o.communityId = Ctx.communityId();
            o.log = buildInitialLog(owner.name, draft);
            int id = orderDao.insert(o);
            bindFiles(fileIds, id);
            return detail(id);
        } catch (SQLException e) {
            log.error("提交报修失败", e);
            throw new BizException(500, "提交报修失败");
        }
    }

    private String buildInitialLog(String operator, boolean draft) {
        List<Map<String, Object>> log = new ArrayList<>();
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("time", now());
        entry.put("action", draft ? "保存草稿" : "提交报修");
        entry.put("by", operator);
        entry.put("note", "系统自动记录");
        log.add(entry);
        return JsonUtil.gson().toJson(log);
    }

    /** 编辑草稿（仅本人、仅草稿） */
    public Map<String, Object> updateDraft(int id, int ownerId, String room, String faultType,
                                           String description, List<String> photos, int priority,
                                           List<Integer> fileIds) {
        if (faultType == null || faultType.isEmpty() || description == null || description.trim().isEmpty()) {
            throw new BizException("请填写故障类型与描述");
        }
        try {
            int rows = orderDao.updateDraft(id, ownerId, room,
                    faultType, description.trim(),
                    photos == null ? "[]" : JsonUtil.gson().toJson(photos), priority);
            if (rows == 0) {
                throw new BizException(409, "仅可编辑本人未提交的草稿");
            }
            appendLog(id, "编辑草稿", Ctx.name(), "更新故障信息");
            bindFiles(fileIds, id);
            return detail(id);
        } catch (SQLException e) {
            log.error("编辑草稿失败 id={}", id, e);
            throw new BizException(500, "编辑草稿失败");
        }
    }

    /** 草稿转正式提交 */
    public Map<String, Object> submitDraft(int id, int ownerId) {
        try {
            RepairOrder draft = orderDao.findById(id);
            if (draft != null && draft.ownerId != null && draft.ownerId != ownerId) {
                throw new BizException(403, "无权操作他人工单");
            }
            if (draft != null) {
                List<Object> existingPhotos = parseJsonArray(draft.photos);
                if (existingPhotos.isEmpty()) {
                    throw new BizException("请至少上传 1 张故障现场照片后再提交");
                }
            }
            int rows = orderDao.submitDraft(id, ownerId);
            if (rows == 0) {
                throw new BizException(409, "仅可提交本人未提交的草稿");
            }
            appendLog(id, "提交报修", Ctx.name(), "草稿转为正式工单");
            return detail(id);
        } catch (SQLException e) {
            log.error("提交草稿失败 id={}", id, e);
            throw new BizException(500, "提交草稿失败");
        }
    }

    private void bindFiles(List<Integer> fileIds, int orderId) throws SQLException {
        if (fileIds == null) {
            return;
        }
        for (Integer fid : fileIds) {
            if (fid != null) {
                uploadFileDao.bindBiz(fid, orderId);
            }
        }
    }

    // ---------------- 后勤流转 ----------------

    public String accept(int id) {
        try {
            int rows = orderDao.accept(id);
            if (rows == 0) {
                throw new BizException(409, "仅待处理工单可接单（可能已被接单）");
            }
            appendLog(id, "接单", Ctx.name(), "后勤管理员接单");
            return "接单成功";
        } catch (SQLException e) {
            log.error("接单失败 id={}", id, e);
            throw new BizException(500, "接单失败");
        }
    }

    /** 派单：指派维修人员，并给该维修人员发站内消息 */
    public String dispatch(int id, int workerId, String workerName) {
        try {
            int rows = orderDao.dispatch(id, workerId, workerName);
            if (rows == 0) {
                throw new BizException(409, "仅待处理工单可派单（请先接单）");
            }
            appendLog(id, "派单", Ctx.name(), "指派维修人员：" + workerName);
            RepairOrder o = orderDao.findById(id);
            Worker w = workerDao.findById(workerId);
            if (w != null && o != null) {
                messageService.notifyUser(w.userId, Constants.ROLE_WORKER, Constants.MSG_DISPATCH,
                        "您有新的派单", "工单 " + o.orderNo + "（" + o.faultType + "，" + o.room + "）已指派给您，请及时上门。",
                        Constants.BIZ_ORDER, id);
            }
            return "派单成功";
        } catch (SQLException e) {
            log.error("派单失败 id={}", id, e);
            throw new BizException(500, "派单失败");
        }
    }

    /** 转派：处理中工单更换维修人员，通知新旧双方 */
    public String reassign(int id, int workerId, String workerName, String reason) {
        try {
            RepairOrder before = orderDao.findById(id);
            if (before == null) {
                throw new BizException(404, "工单不存在");
            }
            int rows = orderDao.reassign(id, workerId, workerName);
            if (rows == 0) {
                throw new BizException(409, "仅处理中工单可转派");
            }
            appendLog(id, "转派", Ctx.name(), "转派给 " + workerName + (reason == null || reason.isEmpty() ? "" : "（" + reason + "）"));
            Worker newWorker = workerDao.findById(workerId);
            if (newWorker != null) {
                messageService.notifyUser(newWorker.userId, Constants.ROLE_WORKER, Constants.MSG_DISPATCH,
                        "工单已转派给您", "工单 " + before.orderNo + " 已转派给您，请接手处理。", Constants.BIZ_ORDER, id);
            }
            if (before.assignedWorkerId != null && before.assignedWorkerId != workerId) {
                Worker oldWorker = workerDao.findById(before.assignedWorkerId);
                if (oldWorker != null) {
                    messageService.notifyUser(oldWorker.userId, Constants.ROLE_WORKER, Constants.MSG_SYSTEM,
                            "工单已转派他人", "工单 " + before.orderNo + " 已转派给 " + workerName + "，无需继续处理。",
                            Constants.BIZ_ORDER, id);
                }
            }
            return "转派成功";
        } catch (SQLException e) {
            log.error("转派失败 id={}", id, e);
            throw new BizException(500, "转派失败");
        }
    }

    /** 取消工单：业主仅可取消自己的待处理/处理中工单；后勤可取消任意未完成工单 */
    public String cancel(int id, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new BizException("请填写取消原因");
        }
        try {
            RepairOrder o = orderDao.findById(id);
            if (o == null) {
                throw new BizException(404, "工单不存在");
            }
            String role = Ctx.role();
            if (Constants.ROLE_OWNER.equals(role)) {
                Owner me = ownerProfile();
                if (me == null || !me.id.equals(o.ownerId)) {
                    throw new BizException(403, "无权取消该工单");
                }
            }
            int rows = orderDao.cancel(id, reason.trim(), Ctx.name());
            if (rows == 0) {
                throw new BizException(409, "仅待处理或处理中的工单可取消");
            }
            appendLog(id, "取消工单", Ctx.name(), reason.trim());
            if (o.assignedWorkerId != null) {
                Worker w = workerDao.findById(o.assignedWorkerId);
                if (w != null) {
                    messageService.notifyUser(w.userId, Constants.ROLE_WORKER, Constants.MSG_SYSTEM,
                            "工单已取消", "工单 " + o.orderNo + " 已被取消，原因：" + reason.trim(),
                            Constants.BIZ_ORDER, id);
                }
            }
            return "工单已取消";
        } catch (SQLException e) {
            log.error("取消工单失败 id={}", id, e);
            throw new BizException(500, "取消失败");
        }
    }

    public String startWork(int id) {
        try {
            int rows = orderDao.startWork(id);
            if (rows == 0) {
                throw new BizException(409, "仅处理中工单可开始维修");
            }
            appendLog(id, "开始处理", Ctx.name(), "上门维修");
            return "已开始处理";
        } catch (SQLException e) {
            log.error("开始处理失败 id={}", id, e);
            throw new BizException(500, "操作失败");
        }
    }

    /**
     * 完成维修：事务内 1)校验并扣减领用物资库存(行锁) 2)生成留档 3)写领用流水 4)工单流转为已完成 5)通知业主。
     */
    public Map<String, Object> complete(int id, int workerId, String workerName,
                                        String content, List<Map<String, Object>> materials,
                                        List<Integer> archiveFileIds) {
        if (content == null || content.trim().isEmpty()) {
            throw new BizException("请填写维修内容");
        }
        if (archiveFileIds == null || archiveFileIds.isEmpty()) {
            throw new BizException("请至少上传 1 张完工现场照片（随维修留档归档）");
        }
        try {
            DBUtil.beginTx();
            try {
                RepairOrder order = orderDao.findById(id);
                if (order == null) {
                    throw new BizException(404, "工单不存在");
                }
                if (order.status != Constants.STATUS_PROCESSING) {
                    throw new BizException(409, "仅处理中工单可完成维修");
                }
                if (order.startedAt == null) {
                    throw new BizException(409, "请先「开始处理」后再提交维修完成");
                }
                List<Map<String, Object>> flowList = new ArrayList<>();
                List<Map<String, Object>> matList = materials == null
                        ? new ArrayList<Map<String, Object>>() : materials;
                for (Map<String, Object> m : matList) {
                    int itemId = ((Number) m.get("itemId")).intValue();
                    int qty = ((Number) m.get("qty")).intValue();
                    if (qty <= 0) {
                        continue;
                    }
                    WarehouseItem item = warehouseDao.findByIdForUpdate(itemId);
                    if (item == null) {
                        throw new BizException("领用物资「" + m.get("name") + "」不存在");
                    }
                    if (item.stock < qty) {
                        throw new BizException(409, "物资「" + item.name + "」库存不足（当前 " + item.stock + item.unit + "）");
                    }
                    warehouseDao.updateStock(itemId, item.stock - qty);
                    StockFlow flow = new StockFlow();
                    flow.itemId = itemId;
                    flow.itemName = item.name;
                    flow.type = "out";
                    flow.qty = -qty;
                    flow.operatorName = workerName;
                    flow.relatedOrderNo = order.orderNo;
                    flow.note = "工单领用出库";
                    warehouseDao.insertFlow(flow);
                    Map<String, Object> f = new LinkedHashMap<>();
                    f.put("itemId", itemId);
                    f.put("itemName", item.name);
                    f.put("qty", -qty);
                    flowList.add(f);
                }
                RepairArchive archive = new RepairArchive();
                archive.orderId = order.id;
                archive.orderNo = order.orderNo;
                archive.workerId = workerId;
                archive.workerName = workerName;
                archive.content = content.trim();
                archive.materials = JsonUtil.gson().toJson(materials == null ? new ArrayList<>() : materials);
                List<String> finishPhotoPaths = new ArrayList<>();
                for (Integer fid : archiveFileIds) {
                    if (fid == null) {
                        continue;
                    }
                    com.hupanlinyu.model.UploadFile uf = uploadFileDao.findById(fid);
                    if (uf != null && uf.filePath != null) {
                        finishPhotoPaths.add(uf.filePath);
                    }
                }
                archive.photos = JsonUtil.gson().toJson(finishPhotoPaths);
                int archiveId = archiveDao.insert(archive);
                int rows = orderDao.finish(id, archiveId);
                if (rows == 0) {
                    throw new BizException(409, "工单状态已变化，请刷新后重试");
                }
                appendLog(id, "完成维修", workerName, "维修结果已归档");
                // 归档附件绑定到留档
                if (archiveFileIds != null) {
                    for (Integer fid : archiveFileIds) {
                        if (fid != null) {
                            uploadFileDao.bindBiz(fid, archiveId);
                        }
                    }
                }
                DBUtil.commitTx();

                // 事务外发通知（失败不影响已完成结果）
                Owner owner = ownerDao.findById(order.ownerId);
                if (owner != null) {
                    messageService.notifyUser(owner.userId, Constants.ROLE_OWNER, Constants.MSG_COMPLETE,
                            "您的报修已完工", "工单 " + order.orderNo + " 已维修完成，可查看维修留档并评价。",
                            Constants.BIZ_ORDER, order.id);
                }
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("message", "维修完成，已生成留档并扣减物资库存");
                result.put("flows", flowList);
                return result;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            log.error("完成维修失败 id={}", id, e);
            throw new BizException(500, "完成维修失败");
        }
    }

    private void appendLog(int id, String action, String by, String note) throws SQLException {
        RepairOrder o = orderDao.findById(id);
        java.lang.reflect.Type type = new com.google.gson.reflect.TypeToken<List<Map<String, Object>>>() {
        }.getType();
        List<Map<String, Object>> logs = o.log == null || o.log.isEmpty()
                ? new ArrayList<>() : JsonUtil.gson().fromJson(o.log, type);
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("time", now());
        entry.put("action", action);
        entry.put("by", by);
        entry.put("note", note);
        logs.add(entry);
        orderDao.updateLog(id, JsonUtil.gson().toJson(logs));
    }

    private String genOrderNo() {
        return "WO" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", (int) (Math.random() * 1000));
    }

    private String now() {
        return LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    // ---------------- 辅助查询 ----------------

    // ---------------- 自动接单 / 自动派单（v3） ----------------

    /**
     * 接线员代报：按业主档案生成工单，可选立即自动接单+派单。
     * 返回 { order, dispatch? }，dispatch 含自动派单结果（维修人员与策略说明）。
     */
    public Map<String, Object> submitByDispatcher(int ownerId, String room, String faultType, String description,
                                                  List<String> photos, int priority, boolean auto,
                                                  List<Integer> fileIds) {
        if (faultType == null || faultType.isEmpty() || description == null || description.trim().isEmpty()) {
            throw new BizException("请填写故障类型与故障描述");
        }
        if (photos == null || photos.isEmpty()) {
            throw new BizException("请至少上传 1 张故障现场照片");
        }
        Owner owner;
        try {
            owner = ownerDao.findById(ownerId);
        } catch (SQLException e) {
            throw new BizException(500, "业主查询失败");
        }
        if (owner == null) {
            throw new BizException(404, "业主不存在，请先检索并选择业主");
        }
        try {
            RepairOrder o = new RepairOrder();
            o.orderNo = genOrderNo();
            o.ownerId = owner.id;
            o.ownerName = owner.name;
            o.building = owner.building;
            o.room = room == null || room.isEmpty() ? owner.room : room;
            o.faultType = faultType;
            o.description = description.trim();
            o.photos = photos == null ? "[]" : JsonUtil.gson().toJson(photos);
            o.priority = priority;
            o.status = Constants.STATUS_PENDING;
            o.draft = 0;
            o.communityId = Ctx.communityId();

            List<Map<String, Object>> logs = new ArrayList<>();
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("time", now());
            entry.put("action", "接线员代报");
            entry.put("by", Ctx.name() == null ? "接线员" : Ctx.name());
            entry.put("note", "来源：业主电话报修（接线员录入）");
            logs.add(entry);
            o.log = JsonUtil.gson().toJson(logs);

            int id = orderDao.insert(o);
            bindFiles(fileIds, id);

            Map<String, Object> result = new LinkedHashMap<>();
            Map<String, Object> dispatchResult = null;
            if (auto) {
                dispatchResult = autoDispatch(id);
            }
            result.put("order", detail(id));
            if (dispatchResult != null) {
                result.put("dispatch", dispatchResult);
            }
            return result;
        } catch (SQLException e) {
            log.error("接线员代报失败 ownerId={}", ownerId, e);
            throw new BizException(500, "生成工单失败");
        }
    }

    /**
     * 自动接单 + 自动派单：事务内完成"接单（若未接）→ 选人 → 派单 → 写日志"。
     * 选人策略：工种匹配优先 → 今日当班优先 → 在手工单最少 → 技能等级高 → 工号小。
     */
    public Map<String, Object> autoDispatch(int orderId) {
        try {
            DBUtil.beginTx();
            try {
                RepairOrder order = orderDao.findById(orderId);
                if (order == null) {
                    throw new BizException(404, "工单不存在");
                }
                if (order.draft != null && order.draft == 1) {
                    throw new BizException(409, "草稿工单不可派单");
                }
                if (order.status != Constants.STATUS_PENDING) {
                    throw new BizException(409, "仅待处理工单可自动派单");
                }
                String operator = Ctx.name() == null ? "系统" : Ctx.name();
                // 1) 自动接单（幂等：已接单则跳过）
                if (order.acceptedAt == null) {
                    orderDao.accept(orderId);
                    appendLog(orderId, "自动接单", operator, "系统自动接单");
                }
                // 2) 选人
                Worker chosen = chooseWorker(order.faultType);
                if (chosen == null) {
                    throw new BizException(409, "暂无可用维修人员，请手动派单");
                }
                // 3) 派单
                int rows = orderDao.dispatch(orderId, chosen.id, chosen.name);
                if (rows == 0) {
                    throw new BizException(409, "派单失败：工单状态已变化，请刷新重试");
                }
                appendLog(orderId, "自动派单", operator,
                        "策略：" + Constants.AUTO_DISPATCH_STRATEGY + " → " + chosen.name);
                DBUtil.commitTx();

                // 事务外通知（失败不影响已完成的派单）
                messageService.notifyUser(chosen.userId, Constants.ROLE_WORKER, Constants.MSG_DISPATCH,
                        "自动派单：您有新的工单",
                        "工单 " + order.orderNo + "（" + order.faultType + "，" + order.room + "）已自动指派给您，请及时上门。",
                        Constants.BIZ_ORDER, orderId);

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("orderId", orderId);
                result.put("orderNo", order.orderNo);
                result.put("workerId", chosen.id);
                result.put("workerName", chosen.name);
                result.put("trade", chosen.trade);
                result.put("strategy", Constants.AUTO_DISPATCH_STRATEGY);
                return result;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            log.error("自动派单失败 orderId={}", orderId, e);
            throw new BizException(500, "自动派单失败");
        }
    }

    /** 一键自动派单：把所有待处理工单按策略批量派单 */
    public Map<String, Object> autoDispatchAll() {
        List<Map<String, Object>> details = new ArrayList<>();
        int ok = 0;
        int fail = 0;
        try {
            List<RepairOrder> pending = orderDao.list(Constants.STATUS_PENDING, null, null, null,
                    null, false, null, 1, 200);
            for (RepairOrder o : pending) {
                try {
                    Map<String, Object> r = autoDispatch(o.id);
                    ok++;
                    details.add(r);
                } catch (Exception e) {
                    fail++;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("orderId", o.id);
                    row.put("orderNo", o.orderNo);
                    row.put("error", e.getMessage());
                    details.add(row);
                }
            }
        } catch (SQLException e) {
            log.error("批量自动派单失败", e);
            throw new BizException(500, "批量自动派单失败");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("total", ok + fail);
        result.put("dispatched", ok);
        result.put("failed", fail);
        result.put("details", details);
        return result;
    }

    /** 选人：工种匹配 → 当班 → 在手工业单少 → 技能等级 → 工号 */
    private Worker chooseWorker(String faultType) throws SQLException {
        List<Worker> workers = workerDao.list();
        if (workers.isEmpty()) {
            return null;
        }
        Map<Integer, Integer> inHand = orderDao.inHandCountByWorker();
        Set<String> onDuty = new HashSet<>();
        for (com.hupanlinyu.model.Schedule s : scheduleDao.dutyByDate(LocalDate.now().toString())) {
            onDuty.add(s.workerName);
        }
        Worker best = null;
        int bestScore = Integer.MIN_VALUE;
        for (Worker w : workers) {
            int score = 0;
            if (isTradeMatch(faultType, w.trade)) {
                score += 100;
            }
            if (onDuty.contains(w.name)) {
                score += 20;
            }
            if ("高级工".equals(w.skillLevel)) {
                score += 3;
            } else if ("中级工".equals(w.skillLevel)) {
                score += 2;
            } else {
                score += 1;
            }
            score -= inHand.getOrDefault(w.id, 0) * 5;
            if (score > bestScore) {
                bestScore = score;
                best = w;
            }
        }
        return best;
    }

    /** 业主检索（接线员代报时使用） */
    public List<Owner> searchOwners(String keyword) {
        try {
            return ownerDao.search(keyword, 20);
        } catch (SQLException e) {
            log.error("业主检索失败 keyword={}", keyword, e);
            throw new BizException(500, "业主检索失败");
        }
    }
    /**
     * 派单推荐（v5 扩展）：在原有「工种匹配 + 在工数」基础上，提供：
     * onDuty 当班、shifts 今日班次、inHand 在工数、available 可派、
     * state/stateLabel 状态徽章、earliestReady 最早就绪时间、nextShift 下一班次、
     * certs 证书摘要、staffNo/hireDate 档案摘要、近 7 天排班近景。
     */
    public List<Map<String, Object>> workersForDispatch(String faultType) {
        try {
            List<Worker> workers = workerDao.list();
            Map<Integer, Integer> inHand = orderDao.inHandCountByWorker();
            LocalDate today = LocalDate.now();
            Map<Integer, List<com.hupanlinyu.model.Schedule>> todayMap = new LinkedHashMap<>();
            for (com.hupanlinyu.model.Schedule s : scheduleDao.dutyByDate(today.toString())) {
                todayMap.computeIfAbsent(s.workerId, k -> new ArrayList<>()).add(s);
            }
            Map<Integer, String> nextShiftMap = new LinkedHashMap<>();
            Map<Integer, List<Map<String, Object>>> weekMap = new LinkedHashMap<>();
            for (int i = 0; i < 7; i++) {
                String date = today.plusDays(i).toString();
                for (com.hupanlinyu.model.Schedule s : scheduleDao.dutyByDate(date)) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("date", date);
                    row.put("shift", s.shift);
                    row.put("shiftLabel", shiftName(s.shift));
                    row.put("shiftTime", shiftTime(s.shift));
                    weekMap.computeIfAbsent(s.workerId, k -> new ArrayList<>()).add(row);
                    if (i > 0 && !nextShiftMap.containsKey(s.workerId)) {
                        nextShiftMap.put(s.workerId, date.substring(5) + " " + shiftName(s.shift) + " " + shiftTime(s.shift));
                    }
                }
            }
            StaffService staffService = new StaffService();
            List<Map<String, Object>> list = new ArrayList<>();
            for (Worker w : workers) {
                boolean match = isTradeMatch(faultType, w.trade);
                List<com.hupanlinyu.model.Schedule> ts = todayMap.get(w.id);
                boolean onDuty = ts != null && !ts.isEmpty();
                int hand = inHand.getOrDefault(w.id, 0);
                StringBuilder shiftCodes = new StringBuilder();
                StringBuilder shiftLabels = new StringBuilder();
                if (ts != null) {
                    for (com.hupanlinyu.model.Schedule x : ts) {
                        if (shiftCodes.length() > 0) { shiftCodes.append(","); shiftLabels.append(" / "); }
                        shiftCodes.append(x.shift);
                        shiftLabels.append(shiftName(x.shift)).append(" ").append(shiftTime(x.shift));
                    }
                }
                boolean available = onDuty && hand < 3;
                String state = onDuty ? (hand >= 3 ? "busy" : "onDuty") : "rest";
                String stateLabel = onDuty ? (hand >= 3 ? "当班 · 在工已满" : "当班") : "休息";
                String earliestReady = onDuty ? "当班中 · 可立即上门" : (nextShiftMap.containsKey(w.id) ? "下一班次 " + nextShiftMap.get(w.id) : "近 7 天无排班");

                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", w.id);
                row.put("name", w.name);
                row.put("trade", w.trade);
                row.put("skillLevel", w.skillLevel);
                row.put("phone", w.phone);
                row.put("inHand", hand);
                row.put("match", match);
                row.put("onDuty", onDuty);
                row.put("shift", shiftCodes.toString());
                row.put("shiftLabel", shiftLabels.toString());
                row.put("shiftTime", ts == null || ts.isEmpty() ? "" : shiftTime(ts.get(0).shift));
                row.put("available", available);
                row.put("state", state);
                row.put("stateLabel", stateLabel);
                row.put("overloaded", hand >= 3);
                row.put("earliestReady", earliestReady);
                row.put("nextShift", nextShiftMap.getOrDefault(w.id, ""));
                row.put("weekSchedule", weekMap.getOrDefault(w.id, new ArrayList<>()));
                row.put("certs", staffService.workerCertSummary(w.id));
                Map<String, Object> brief = staffService.workerBrief(w.id);
                row.put("staffNo", brief.get("staffNo"));
                row.put("hireDate", brief.get("hireDate"));
                list.add(row);
            }
            list.sort((x, y) -> {
                int mx = Boolean.TRUE.equals(x.get("match")) ? 0 : 1;
                int my = Boolean.TRUE.equals(y.get("match")) ? 0 : 1;
                if (mx != my) {
                    return mx - my;
                }
                int dx = Boolean.TRUE.equals(x.get("onDuty")) ? 0 : 1;
                int dy = Boolean.TRUE.equals(y.get("onDuty")) ? 0 : 1;
                if (dx != dy) {
                    return dx - dy;
                }
                int hx = ((Integer) x.get("inHand")) - ((Integer) y.get("inHand"));
                if (hx != 0) {
                    return hx;
                }
                return ((Integer) x.get("id")) - ((Integer) y.get("id"));
            });
            return list;
        } catch (SQLException e) {
            log.error("派单推荐查询失败", e);
            throw new BizException(500, "维修人员查询失败");
        }
    }

    /** 故障类型与工种粗略匹配（水电/电工/木工等关键字） */
    private boolean isTradeMatch(String faultType, String trade) {
        if (faultType == null || trade == null || trade.isEmpty()) {
            return false;
        }
        String t = faultType;
        String w = trade;
        if ((t.contains("水") || t.contains("管")) && (w.contains("水") || w.contains("管"))) {
            return true;
        }
        if ((t.contains("电") || t.contains("照明")) && (w.contains("电") || w.contains("灯"))) {
            return true;
        }
        if ((t.contains("门") || t.contains("锁") || t.contains("窗")) && (w.contains("木") || w.contains("门"))) {
            return true;
        }
        if (t.contains("电梯") && w.contains("电")) {
            return true;
        }
        return "综合维修".equals(w);
    }

    /** 待处理紧急工单（看板/首页置顶） */
    public List<Map<String, Object>> urgentPending() {
        try {
            StringBuilder ignore = new StringBuilder();
            List<RepairOrder> orders = orderDao.list(Constants.STATUS_PENDING, null, null, null,
                    null, false, null, 1, 100);
            List<Map<String, Object>> list = new ArrayList<>();
            for (RepairOrder o : orders) {
                if (o.priority != null && o.priority >= 1) {
                    list.add(toMap(o, null, null, null));
                }
            }
            return list;
        } catch (SQLException e) {
            log.error("紧急工单查询失败", e);
            throw new BizException(500, "紧急工单查询失败");
        }
    }

    public Map<String, Integer> statsByBuilding() {
        try {
            return orderDao.statsByBuilding();
        } catch (SQLException e) {
            log.error("楼栋统计失败", e);
            throw new BizException(500, "统计失败");
        }
    }

    private Worker workerProfile() {
        try {
            return workerDao.findByUserId(Ctx.userId());
        } catch (SQLException e) {
            return null;
        }
    }

    private Owner ownerProfile() {
        try {
            return ownerDao.findByUserId(Ctx.userId());
        } catch (SQLException e) {
            return null;
        }
    }

    // ---------------- 业主验收 / 申请返修（v5） ----------------

    /** 业主确认验收：已完成工单置 owner_accepted=1 */
    public Map<String, Object> acceptComplete(int id, String note) {
        Owner me = ownerProfile();
        if (me == null) {
            throw new BizException(403, "仅业主本人可验收工单");
        }
        try {
            RepairOrder o = orderDao.findById(id);
            if (o == null) {
                throw new BizException(404, "工单不存在");
            }
            if (!me.id.equals(o.ownerId)) {
                throw new BizException(403, "无权操作他人工单");
            }
            if (o.status != Constants.STATUS_DONE) {
                throw new BizException(409, "仅已完成工单可验收");
            }
            if (o.ownerAccepted != null && o.ownerAccepted == 1) {
                throw new BizException(409, "该工单已验收，无需重复操作");
            }
            int rows = orderDao.ownerAccept(id, me.id, note);
            if (rows == 0) {
                throw new BizException(409, "工单状态已变化，请刷新后重试");
            }
            appendLog(id, "业主验收", Ctx.name(), note == null || note.isEmpty() ? "业主确认验收通过" : note);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("id", id);
            result.put("ownerAccepted", 1);
            result.put("message", "已确认验收，感谢您的评价");
            return result;
        } catch (SQLException e) {
            log.error("业主验收失败 id={}", id, e);
            throw new BizException(500, "验收操作失败");
        }
    }

    /** 业主申请返修：原单标记返修，并生成关联的新工单（待处理） */
    public Map<String, Object> requestRework(int id, String note) {
        Owner me = ownerProfile();
        if (me == null) {
            throw new BizException(403, "仅业主本人可申请返修");
        }
        if (note == null || note.trim().isEmpty()) {
            throw new BizException("请填写返修原因");
        }
        try {
            DBUtil.beginTx();
            try {
                RepairOrder o = orderDao.findById(id);
                if (o == null) {
                    throw new BizException(404, "工单不存在");
                }
                if (!me.id.equals(o.ownerId)) {
                    throw new BizException(403, "无权操作他人工单");
                }
                if (o.status != Constants.STATUS_DONE) {
                    throw new BizException(409, "仅已完成工单可申请返修");
                }
                if (o.ownerAccepted != null && o.ownerAccepted == 2) {
                    throw new BizException(409, "该工单已申请返修，请等待处理");
                }
                int rows = orderDao.ownerRework(id, me.id, note.trim());
                if (rows == 0) {
                    throw new BizException(409, "工单状态已变化，请刷新后重试");
                }
                appendLog(id, "申请返修", Ctx.name(), note.trim());
                // 生成返修工单
                RepairOrder rework = new RepairOrder();
                rework.orderNo = genOrderNo();
                rework.ownerId = o.ownerId;
                rework.ownerName = o.ownerName;
                rework.building = o.building;
                rework.room = o.room;
                rework.faultType = o.faultType;
                rework.description = "【返修】" + note.trim() + "（原工单 " + o.orderNo + "）";
                rework.photos = o.photos;
                rework.priority = o.priority;
                rework.status = Constants.STATUS_PENDING;
                rework.draft = 0;
                rework.parentOrderId = o.id;
                rework.communityId = o.communityId == null ? Ctx.communityId() : o.communityId;
                List<Map<String, Object>> logs = new ArrayList<>();
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("time", now());
                entry.put("action", "提交报修");
                entry.put("by", o.ownerName);
                entry.put("note", "返修申请（关联原工单 " + o.orderNo + "）");
                logs.add(entry);
                rework.log = JsonUtil.gson().toJson(logs);
                int newId = orderDao.insert(rework);
                DBUtil.commitTx();
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("id", id);
                result.put("ownerAccepted", 2);
                result.put("reworkOrderId", newId);
                result.put("reworkOrderNo", rework.orderNo);
                result.put("message", "返修申请已提交，已生成新工单 " + rework.orderNo + "，后勤将尽快安排上门");
                return result;
            } catch (Exception e) {
                DBUtil.rollbackTx();
                throw e;
            }
        } catch (SQLException e) {
            log.error("申请返修失败 id={}", id, e);
            throw new BizException(500, "返修申请失败");
        }
    }

    // ---------------- 派单在岗提示（v5） ----------------

    /** 今日/近 7 天排班快照，供派单弹窗与人员档案使用 */
    public List<Map<String, Object>> workerScheduleSnapshot(int workerId, int days) {
        List<Map<String, Object>> list = new ArrayList<>();
        try {
            LocalDate today = LocalDate.now();
            for (int i = 0; i < days; i++) {
                String date = today.plusDays(i).toString();
                for (com.hupanlinyu.model.Schedule s : scheduleDao.dutyByDate(date)) {
                    if (s.workerId == null || s.workerId != workerId) {
                        continue;
                    }
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("date", date);
                    row.put("shift", s.shift);
                    row.put("shiftLabel", shiftName(s.shift));
                    row.put("shiftTime", shiftTime(s.shift));
                    list.add(row);
                }
            }
        } catch (SQLException e) {
            log.warn("排班快照查询失败 workerId={}", workerId, e);
        }
        return list;
    }

    private String shiftName(String shift) {
        if ("MORNING".equals(shift)) {
            return "早班";
        }
        if ("EVENING".equals(shift)) {
            return "晚班";
        }
        if ("NIGHT".equals(shift)) {
            return "夜班";
        }
        return shift == null ? "" : shift;
    }

    private String shiftTime(String shift) {
        if ("MORNING".equals(shift)) {
            return "08:00-16:00";
        }
        if ("EVENING".equals(shift)) {
            return "16:00-00:00";
        }
        if ("NIGHT".equals(shift)) {
            return "00:00-08:00";
        }
        return "";
    }
}
