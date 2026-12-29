package com.hupanlinyu.controller;

import com.hupanlinyu.service.CommunityService;
import com.hupanlinyu.util.BizException;
import com.hupanlinyu.util.Constants;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 小区总览 / 楼栋档案接口：/api/community/*
 *
 * <ul>
 *   <li>GET overview：小区总览聚合（楼栋/户数/业主/车辆/人员/工单/评价/设备/巡检/消防/收费/装修/投票）</li>
 *   <li>GET buildings：楼栋列表 + 每栋汇总（业主数/工单数/待处理/设备/消防/电梯）</li>
 *   <li>GET building?id=B1 或 building?id=1：楼栋详情（也可用 code=B1）</li>
 *   <li>GET zoneStats：A/B/C 分区聚合（可选）</li>
 * </ul>
 *
 * 访问角色：仅 logistics / sysadmin；数据范围由 Ctx 当前小区隔离。
 */
@WebServlet("/api/community/*")
public class CommunityServlet extends BaseServlet {

    private final CommunityService service = new CommunityService();

    @Override
    protected Object doAction(HttpServletRequest req, HttpServletResponse resp) throws Exception {
        requireRole(req, Constants.ROLE_LOGISTICS, Constants.ROLE_SYSADMIN);
        String action = action(req);
        switch (action) {
            case "overview":
                return service.overview();

            case "buildings":
                return service.listBuildings();

            case "building": {
                String id = param(req, "id");
                if (id == null || id.isEmpty()) {
                    id = param(req, "code");
                }
                return service.buildingDetail(id);
            }

            case "zoneStats":
                return service.zoneStats();

            default:
                throw new BizException(404, "接口不存在");
        }
    }
}
