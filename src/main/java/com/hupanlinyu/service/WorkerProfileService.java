package com.hupanlinyu.service;

import com.hupanlinyu.dao.WorkerDao;
import com.hupanlinyu.model.Worker;
import com.hupanlinyu.util.BizException;
import java.sql.SQLException;

/**
 * 维修人员档案辅助业务：按用户取档案 / 按 ID 取姓名。
 */
public class WorkerProfileService {

    private final WorkerDao dao = new WorkerDao();

    public Worker profile(int userId) {
        try {
            return dao.findByUserId(userId);
        } catch (SQLException e) {
            throw new BizException(500, "查询维修人员档案失败");
        }
    }

    /** 按维修人员 ID 取姓名（派单时冗余名称） */
    public String fetch(int workerId) {
        try {
            Worker w = dao.findById(workerId);
            return w == null ? "" : w.name;
        } catch (SQLException e) {
            throw new BizException(500, "查询维修人员失败");
        }
    }
}