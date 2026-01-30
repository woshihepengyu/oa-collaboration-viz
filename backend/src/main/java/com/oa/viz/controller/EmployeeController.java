package com.oa.viz.controller;

import com.oa.viz.dto.ApiResponse;
import com.oa.viz.dto.EmployeeDTO;
import com.oa.viz.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 员工 API 控制器
 *
 * @author OA Team
 * @since 2024-01-28
 */
@RestController
@RequestMapping("/employees")
@RequiredArgsConstructor
@CrossOrigin
public class EmployeeController {

    private final EmployeeService employeeService;

    /**
     * 获取所有员工列表
     */
    @GetMapping("/list")
    public ApiResponse<List<EmployeeDTO>> getAllEmployees() {
        List<EmployeeDTO> employees = employeeService.getAllEmployees();
        return ApiResponse.success(employees);
    }

    /**
     * 根据部门ID获取员工
     */
    @GetMapping("/department/{departmentId}")
    public ApiResponse<List<EmployeeDTO>> getEmployeesByDepartment(
            @PathVariable Integer departmentId) {

        List<EmployeeDTO> employees = employeeService.getEmployeesByDepartment(departmentId);
        return ApiResponse.success(employees);
    }

    /**
     * 搜索员工
     */
    @GetMapping("/search")
    public ApiResponse<List<EmployeeDTO>> searchEmployees(
            @RequestParam String keyword) {

        List<EmployeeDTO> employees = employeeService.searchEmployees(keyword);
        return ApiResponse.success(employees);
    }

    /**
     * 获取协作排行榜
     */
    @GetMapping("/top-collaborators")
    public ApiResponse<List<EmployeeDTO>> getTopCollaborators(
            @RequestParam(required = false, defaultValue = "10") Integer limit) {

        List<EmployeeDTO> employees = employeeService.getTopCollaborators(limit);
        return ApiResponse.success(employees);
    }
}
