package com.hupanlinyu.service;

import com.hupanlinyu.dao.AppealDao;
import com.hupanlinyu.dao.EvaluationDao;
import com.hupanlinyu.dao.FollowUpDao;
import com.hupanlinyu.dao.OrderDao;
import com.hupanlinyu.dao.UserDao;
import com.hupanlinyu.model.Evaluation;
import com.hupanlinyu.model.EvaluationAppeal;
import com.hupanlinyu.model.FollowUpRecord;
import com.hupanlinyu.model.RepairOrder;
import com.hupanlinyu.model.User;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import com.hupanlinyu.util.Ctx;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 业主评价业务。
 * v2 增强：一单一评由数据库唯一约束兜底、评价申诉、回访整改记录（多次闭环）、导出数据、低分通知后勤。
 */
public class EvaluationService {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EvaluationService.class);

    private final EvaluationDao dao = new EvaluationDao();
    private final OrderDao orderDao = new OrderDao();
    private final AppealDao appealDao = new AppealDao();
    private final FollowUpDao followUpDao = new FollowUpDao();
    private final UserDao userDao = new UserDao();
    private final MessageService messageService = new MessageService();

    /** 业主提交评价（score 1-5；≤2 自动进入待回访；唯一约束防重复） */
    public Map<String, Object> submit(int orderId, String ownerName, int score, String content) {
        if (score < 1 || score > 5) {
            throw new BizException("评分范围 1-5 星");
        }
        try {
            RepairOrder order = orderDao.findById(orderId);
            if (order == null) {
                throw new BizException(404, "工单不存在");
            }
            if (order.status != Constants.STATUS_DONE) {
                throw new BizException(409, "仅已完成的工单可评价");
            }
            if (dao.existsByOrderId(orderId)) {
                throw new BizException(409, "该工单已评价");
            }
            Evaluation e = new Evaluation();
            e.orderId = orderId;
            e.orderNo = order.orderNo;
            e.ownerName = ownerName;
            e.score = score;
            e.content = content == null ? "" : content;
            e.followUp = score <= 2 ? 1 : 0;
            e.followUpNote = score <= 2 ? "低分评价已自动触发回访整改流程，请后勤管理员跟进" : "";
            try {
                dao.insert(e);
            } catch (SQLException ex) {
                // 唯一约束 uk_eval_order 冲突 → 并发重复提交
                if (ex.getMessage() != null && ex.getMessage().contains("Duplicate")) {
                    throw new BizException(409, "该工单已评价");
                }
                throw ex;
            }
            if (e.followUp == 1) {
                notifyLogistics("低分评价待回访",
                        "工单 " + order.orderNo + " 收到 " + score + " 星评价，已自动进入回访整改。",
                        e.id);
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("message", "评价成功，谢谢您的反馈");
            return result;
        } catch (SQLException ex) {
            log.error("提交评价失败 orderId={}", orderId, ex);
            throw new BizException(500, "提交评价失败");
        }
    }

    private void notifyLogistics(String title, String content, Integer bizId) {
        try {
            List<User> users = userDao.list(Constants.ROLE_LOGISTICS, null, true);
            for (User u : users) {
                messageService.notifyUser(u.id, Constants.ROLE_LOGISTICS, Constants.MSG_EVALUATION,
                        title, content, "evaluation", bizId);
            }
        } catch (SQLException e) {
            log.warn("低分评价通知失败", e);
        }
    }

    public Map<String, Object> list(Integer minScore, String keyword, int page, int pageSize) {
        try {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("list", enrich(dao.list(minScore, keyword, page, pageSize)));
            result.put("total", dao.count(minScore, keyword));
            return result;
        } catch (SQLException e) {
            log.error("评价查询失败", e);
            throw new BizException(500, "评价查询失败");
        }
    }

    public List<Map<String, Object>> listForExport(Integer minScore, String keyword) {
        try {
            return enrich(dao.listForExport(minScore, keyword));
        } catch (SQLException e) {
            log.error("评价导出查询失败", e);
            throw new BizException(500, "评价导出失败");
        }
    }

    /** 附带申诉状态与回访记录数，供后台列表展示 */
    private List<Map<String, Object>> enrich(List<Map<String, Object>> rows) {
        for (Map<String, Object> row : rows) {
            int evalId = ((Number) row.get("id")).intValue();
            try {
                EvaluationAppeal appeal = appealDao.findByEvaluation(evalId);
                row.put("appealStatus", appeal == null ? null : appeal.status);
                row.put("appealReason", appeal == null ? null : appeal.reason);
                row.put("followUpCount", followUpDao.countByEvaluation(evalId));
            } catch (SQLException e) {
                row.put("appealStatus", null);
                row.put("followUpCount", 0);
            }
        }
        return rows;
    }

    public Map<String, Object> stats() {
        try {
            return dao.stats();
        } catch (SQLException e) {
            log.error("评价统计失败", e);
            throw new BizException(500, "评价统计失败");
        }
    }

    public String handleFollowUp(int id, String note) {
        try {
            dao.handleFollowUp(id, note);
            return "已记录整改结果";
        } catch (SQLException e) {
            log.error("回访整改失败 id={}", id, e);
            throw new BizException(500, "处理失败");
        }
    }

    /** 追加一条回访记录（多次闭环） */
    public FollowUpRecord addFollowUp(int evaluationId, String result, String note) {
        if (result == null || result.isEmpty()) {
            throw new BizException("请选择回访结果");
        }
        try {
            if (dao.findById(evaluationId) == null) {
                throw new BizException(404, "评价不存在");
            }
            FollowUpRecord r = new FollowUpRecord();
            r.evaluationId = evaluationId;
            r.operatorName = Ctx.name();
            r.result = result;
            r.note = note == null ? "" : note;
            followUpDao.insert(r);
            // 回访即视为处理完毕，关闭待回访标记并写入整改说明
            dao.handleFollowUp(evaluationId, "[" + result + "] " + (note == null ? "" : note));
            return r;
        } catch (SQLException e) {
            log.error("回访记录写入失败 evalId={}", evaluationId, e);
            throw new BizException(500, "回访记录写入失败");
        }
    }

    public List<FollowUpRecord> followUps(int evaluationId) {
        try {
            return followUpDao.listByEvaluation(evaluationId);
        } catch (SQLException e) {
            throw new BizException(500, "回访记录查询失败");
        }
    }

    // ---------------- 评价申诉 ----------------

    public String appeal(int evaluationId, String reason) {
        if (reason == null || reason.trim().isEmpty()) {
            throw new BizException("请填写申诉理由");
        }
        try {
            Evaluation e = dao.findById(evaluationId);
            if (e == null) {
                throw new BizException(404, "评价不存在");
            }
            EvaluationAppeal exist = appealDao.findByEvaluation(evaluationId);
            if (exist != null && exist.status == 0) {
                throw new BizException(409, "该评价已有待处理申诉");
            }
            EvaluationAppeal a = new EvaluationAppeal();
            a.evaluationId = evaluationId;
            a.applicantName = Ctx.name() == null ? "维修人员" : Ctx.name();
            a.reason = reason.trim();
            appealDao.insert(a);
            notifyLogistics("收到评价申诉",
                    "工单 " + e.orderNo + " 的评价被申诉：" + reason.trim(), e.id);
            return "申诉已提交，等待后勤处理";
        } catch (SQLException ex) {
            log.error("评价申诉失败 evalId={}", evaluationId, ex);
            throw new BizException(500, "申诉提交失败");
        }
    }

    public Map<String, Object> appealList(int status, int page, int pageSize) {
        try {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("list", appealDao.list(status, page, pageSize));
            return result;
        } catch (SQLException e) {
            log.error("申诉列表查询失败", e);
            throw new BizException(500, "申诉查询失败");
        }
    }

    public String handleAppeal(int id, int status, String reply) {
        if (status != 1 && status != 2) {
            throw new BizException("处理结果只能为受理或驳回");
        }
        try {
            if (appealDao.findById(id) == null) {
                throw new BizException(404, "申诉不存在");
            }
            appealDao.handle(id, status, reply);
            return status == 1 ? "申诉已受理" : "申诉已驳回";
        } catch (SQLException e) {
            log.error("申诉处理失败 id={}", id, e);
            throw new BizException(500, "申诉处理失败");
        }
    }

    /** 星级分布（看板） */
    public List<Map<String, Object>> scoreDist() {
        try {
            Map<Integer, Integer> dist = dao.scoreDist();
            List<Map<String, Object>> list = new ArrayList<>();
            for (int i = 1; i <= 5; i++) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("name", i + " 星");
                row.put("value", dist.getOrDefault(i, 0));
                list.add(row);
            }
            return list;
        } catch (SQLException e) {
            log.error("评价分布统计失败", e);
            throw new BizException(500, "评价统计失败");
        }
    }
}