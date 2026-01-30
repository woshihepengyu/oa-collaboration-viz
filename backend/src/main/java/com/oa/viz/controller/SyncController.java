package com.oa.viz.controller;

import com.oa.viz.dto.ApiResponse;
import com.oa.viz.service.OaSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 数据同步 API 控制器
 *
 * @author OA Team
 * @since 2024-01-28
 */
@RestController
@RequestMapping("/sync")
@RequiredArgsConstructor
@CrossOrigin
public class SyncController {

    private final OaSyncService oaSyncService;

    /**
     * 手动触发全量同步
     */
    @PostMapping("/full")
    public ApiResponse<String> triggerFullSync() {
        try {
            oaSyncService.fullSync();
            return ApiResponse.success("全量同步已完成");
        } catch (Exception e) {
            return ApiResponse.error("同步失败: " + e.getMessage());
        }
    }

    /**
     * 手动触发增量同步
     */
    @PostMapping("/incremental")
    public ApiResponse<String> triggerIncrementalSync() {
        try {
            oaSyncService.incrementalSync();
            return ApiResponse.success("增量同步已完成");
        } catch (Exception e) {
            return ApiResponse.error("同步失败: " + e.getMessage());
        }
    }

    /**
     * 同步部门数据
     */
    @PostMapping("/departments")
    public ApiResponse<String> syncDepartments() {
        try {
            oaSyncService.syncDepartments();
            return ApiResponse.success("部门数据同步已完成");
        } catch (Exception e) {
            return ApiResponse.error("同步失败: " + e.getMessage());
        }
    }

    /**
     * 同步员工数据
     */
    @PostMapping("/employees")
    public ApiResponse<String> syncEmployees() {
        try {
            oaSyncService.syncEmployees();
            return ApiResponse.success("员工数据同步已完成");
        } catch (Exception e) {
            return ApiResponse.error("同步失败: " + e.getMessage());
        }
    }

    /**
     * 同步工作流日志
     */
    @PostMapping("/workflow-logs")
    public ApiResponse<String> syncWorkflowLogs() {
        try {
            oaSyncService.syncWorkflowLogs();
            return ApiResponse.success("工作流日志同步已完成");
        } catch (Exception e) {
            return ApiResponse.error("同步失败: " + e.getMessage());
        }
    }

    /**
     * 计算协作关系
     */
    @PostMapping("/calculate-collaborations")
    public ApiResponse<String> calculateCollaborations() {
        try {
            oaSyncService.calculateCollaborations();
            return ApiResponse.success("协作关系计算已完成");
        } catch (Exception e) {
            return ApiResponse.error("计算失败: " + e.getMessage());
        }
    }
}
