package com.oa.viz.controller;

import com.oa.viz.dto.ApiResponse;
import com.oa.viz.dto.CollaborationGraphDTO;
import com.oa.viz.service.CollaborationGraphService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 协作关系 API 控制器
 *
 * @author OA Team
 * @since 2024-01-28
 */
@RestController
@RequestMapping("/collaboration")
@RequiredArgsConstructor
@CrossOrigin
public class CollaborationController {

    private final CollaborationGraphService collaborationGraphService;

    /**
     * 获取完整协作关系图
     *
     * @param departmentId 部门ID（可选）
     * @param minStrength 最小协作强度（可选）
     */
    @GetMapping("/graph")
    public ApiResponse<CollaborationGraphDTO> getCollaborationGraph(
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false, defaultValue = "0") Integer minStrength) {

        CollaborationGraphDTO graph = collaborationGraphService.buildCollaborationGraph(departmentId, minStrength);
        return ApiResponse.success(graph);
    }

    /**
     * 获取员工的协作关系
     *
     * @param employeeId 员工ID
     */
    @GetMapping("/employee/{employeeId}")
    public ApiResponse<CollaborationGraphDTO> getEmployeeCollaboration(
            @PathVariable Integer employeeId) {

        CollaborationGraphDTO graph = collaborationGraphService.buildEmployeeCollaborationGraph(employeeId);
        return ApiResponse.success(graph);
    }

    /**
     * 获取协作关系列表
     *
     * @param limit 限制数量
     */
    @GetMapping("/list")
    public ApiResponse<List<CollaborationGraphDTO.Link>> getCollaborationList(
            @RequestParam(required = false, defaultValue = "50") Integer limit) {

        List<CollaborationGraphDTO.Link> links = collaborationGraphService.getTopCollaborations(limit);
        return ApiResponse.success(links);
    }
}
