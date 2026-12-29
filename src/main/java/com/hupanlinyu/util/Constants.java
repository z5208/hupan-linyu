package com.hupanlinyu.util;

/**
 * 业务常量：统一状态/优先级/角色/字典类型，替代散落的魔法数字。
 * 与前端 assets/js/utils.js 的 DICT、数据库注释保持一致。
 */
public final class Constants {

    private Constants() {
    }

    // ---------- 工单状态 ----------
    public static final int STATUS_PENDING = 0;    // 待处理
    public static final int STATUS_PROCESSING = 1; // 处理中
    public static final int STATUS_DONE = 2;       // 已完成
    public static final int STATUS_CANCELLED = 3;  // 已取消

    public static String statusLabel(int status) {
        switch (status) {
            case STATUS_PENDING: return "待处理";
            case STATUS_PROCESSING: return "处理中";
            case STATUS_DONE: return "已完成";
            case STATUS_CANCELLED: return "已取消";
            default: return "未知";
        }
    }

    // ---------- 紧急程度 ----------
    public static final int PRIORITY_NORMAL = 0;
    public static final int PRIORITY_URGENT = 1;
    public static final int PRIORITY_SUPER = 2;

    // ---------- 角色 ----------
    public static final String ROLE_SYSADMIN = "sysadmin";
    public static final String ROLE_LOGISTICS = "logistics";
    public static final String ROLE_WORKER = "worker";
    public static final String ROLE_OWNER = "owner";
    /** 接线员（客服坐席）：接听业主电话，按描述代报工单并可自动派单 */
    public static final String ROLE_DISPATCHER = "dispatcher";
    /** 保安：门岗、巡逻、访客登记、车辆放行、事件上报 */
    public static final String ROLE_SECURITY = "security";
    /** 绿化养护员：绿化台账只读、养护任务执行与打卡 */
    public static final String ROLE_GREENING = "greening";
    /** 设备管理员：设备台账、巡检计划、消防设施、电梯年检、维保工单 */
    public static final String ROLE_EQUIPMENT = "equipment";

    /** 自动派单策略说明（用于日志与前端提示） */
    public static final String AUTO_DISPATCH_STRATEGY = "工种匹配优先 + 当班优先 + 在手工单最少";

    // ---------- 字典类型 ----------
    public static final String DICT_FAULT_TYPE = "fault_type";
    public static final String DICT_BUILDING = "building";

    // ---------- 消息类型 ----------
    public static final String MSG_DISPATCH = "dispatch";
    public static final String MSG_COMPLETE = "complete";
    public static final String MSG_EVALUATION = "evaluation";
    public static final String MSG_OVERDUE = "overdue";
    public static final String MSG_SYSTEM = "system";

    // ---------- 附件业务类型 ----------
    public static final String BIZ_ORDER = "repair_order";
    public static final String BIZ_ARCHIVE = "archive";
    public static final String BIZ_NOTICE = "notice";
}