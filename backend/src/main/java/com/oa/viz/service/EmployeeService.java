package com.oa.viz.service;

import com.oa.viz.dto.EmployeeDTO;
import com.oa.viz.entity.Employee;
import com.oa.viz.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * 员工服务
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Service
@RequiredArgsConstructor
public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    /**
     * 获取所有员工
     */
    public List<EmployeeDTO> getAllEmployees() {
        return employeeRepository.findAll().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * 根据部门ID获取员工
     */
    public List<EmployeeDTO> getEmployeesByDepartment(Integer departmentId) {
        return employeeRepository.findByDepartmentId(departmentId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * 搜索员工
     */
    public List<EmployeeDTO> searchEmployees(String keyword) {
        return employeeRepository.findAll().stream()
                .filter(emp ->
                    (emp.getName() != null && emp.getName().contains(keyword)) ||
                    (emp.getWorkCode() != null && emp.getWorkCode().contains(keyword))
                )
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * 获取Top协作者
     */
    public List<EmployeeDTO> getTopCollaborators(Integer limit) {
        return employeeRepository.findAll().stream()
                .sorted((a, b) -> {
                    Integer scoreA = a.getCollaborationScore() != null ? a.getCollaborationScore() : 0;
                    Integer scoreB = b.getCollaborationScore() != null ? b.getCollaborationScore() : 0;
                    return scoreB.compareTo(scoreA);
                })
                .limit(limit)
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    /**
     * 实体转DTO
     */
    private EmployeeDTO toDTO(Employee emp) {
        EmployeeDTO dto = new EmployeeDTO();
        dto.setId(emp.getId());
        dto.setOaResourceId(emp.getOaResourceId());
        dto.setName(emp.getName());
        dto.setWorkCode(emp.getWorkCode());
        dto.setDepartmentId(emp.getDepartmentId());
        dto.setDepartmentName(emp.getDepartmentName());
        dto.setManagerId(emp.getManagerId());
        dto.setStatus(emp.getStatus());
        dto.setStatusDesc(emp.getStatusDesc());
        dto.setMobile(emp.getMobile());
        dto.setEmail(emp.getEmail());
        dto.setCollaborationScore(emp.getCollaborationScore());
        dto.setCollaborationCount(emp.getCollaborationCount());
        return dto;
    }
}
