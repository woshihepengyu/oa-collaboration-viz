package com.oa.viz.service;

import com.oa.viz.dto.CollaborationGraphDTO;
import com.oa.viz.entity.Collaboration;
import com.oa.viz.entity.Employee;
import com.oa.viz.repository.CollaborationRepository;
import com.oa.viz.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 协作关系图服务
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CollaborationGraphService {

    private final EmployeeRepository employeeRepository;
    private final CollaborationRepository collaborationRepository;

    /**
     * 构建协作关系图
     *
     * @param departmentId 部门ID（可选，null表示全部）
     * @param minStrength 最小协作强度
     */
    public CollaborationGraphDTO buildCollaborationGraph(Integer departmentId, Integer minStrength) {
        log.info("构建协作关系图，部门ID: {}, 最小强度: {}", departmentId, minStrength);

        // 获取所有员工
        List<Employee> employees = employeeRepository.findAll();
        if (departmentId != null) {
            employees = employees.stream()
                    .filter(emp -> departmentId.equals(emp.getDepartmentId()))
                    .collect(Collectors.toList());
        }

        // 获取协作关系
        List<Collaboration> collaborations;
        if (minStrength != null && minStrength > 0) {
            collaborations = collaborationRepository.findByCollaborationStrengthGreaterThan(minStrength);
        } else {
            collaborations = collaborationRepository.findAll();
        }

        // 过滤相关协作
        Set<Integer> empIds = employees.stream()
                .map(Employee::getOaResourceId)
                .collect(Collectors.toSet());

        collaborations = collaborations.stream()
                .filter(c -> empIds.contains(c.getEmployeeAId()) && empIds.contains(c.getEmployeeBId()))
                .collect(Collectors.toList());

        // 构建节点
        List<CollaborationGraphDTO.Node> nodes = buildNodes(employees);

        // 构建边
        List<CollaborationGraphDTO.Link> links = buildLinks(collaborations);

        CollaborationGraphDTO graph = new CollaborationGraphDTO();
        graph.setNodes(nodes);
        graph.setLinks(links);

        log.info("协作关系图构建完成，节点数: {}, 边数: {}", nodes.size(), links.size());
        return graph;
    }

    /**
     * 构建单个员工的协作关系图
     */
    public CollaborationGraphDTO buildEmployeeCollaborationGraph(Integer employeeId) {
        log.info("构建员工协作关系图，员工ID: {}", employeeId);

        // 获取员工协作关系
        List<Collaboration> collaborations = collaborationRepository
                .findByEmployeeAIdOrEmployeeBId(employeeId, employeeId);

        // 收集相关员工ID
        Set<Integer> relatedEmpIds = new HashSet<>();
        relatedEmpIds.add(employeeId);
        collaborations.forEach(c -> {
            relatedEmpIds.add(c.getEmployeeAId());
            relatedEmpIds.add(c.getEmployeeBId());
        });

        // 获取相关员工
        List<Employee> employees = employeeRepository.findAll().stream()
                .filter(emp -> relatedEmpIds.contains(emp.getOaResourceId()))
                .collect(Collectors.toList());

        // 构建节点和边
        List<CollaborationGraphDTO.Node> nodes = buildNodes(employees);
        List<CollaborationGraphDTO.Link> links = buildLinks(collaborations);

        CollaborationGraphDTO graph = new CollaborationGraphDTO();
        graph.setNodes(nodes);
        graph.setLinks(links);

        return graph;
    }

    /**
     * 获取Top协作关系
     */
    public List<CollaborationGraphDTO.Link> getTopCollaborations(Integer limit) {
        List<Collaboration> collaborations = collaborationRepository.findByCollaborationStrengthGreaterThan(0);

        return collaborations.stream()
                .sorted((a, b) -> b.getCollaborationStrength().compareTo(a.getCollaborationStrength()))
                .limit(limit)
                .map(this::collaborationToLink)
                .collect(Collectors.toList());
    }

    // ==================== 私有方法 ====================

    private List<CollaborationGraphDTO.Node> buildNodes(List<Employee> employees) {
        // 获取协作分数的最大值，用于归一化节点大小
        int maxScore = employees.stream()
                .mapToInt(emp -> emp.getCollaborationScore() != null ? emp.getCollaborationScore() : 0)
                .max()
                .orElse(1);

        return employees.stream()
                .map(emp -> {
                    CollaborationGraphDTO.Node node = new CollaborationGraphDTO.Node();
                    node.setId(emp.getOaResourceId().toString());
                    node.setName(emp.getName());
                    node.setDepartment(emp.getDepartmentName());
                    node.setCategory(emp.getDepartmentName()); // 使用部门名称作为分组类别
                    node.setWorkCode(emp.getWorkCode());
                    node.setStatus(emp.getStatusDesc());

                    // 计算节点大小（10-50之间）
                    int score = emp.getCollaborationScore() != null ? emp.getCollaborationScore() : 0;
                    int symbolSize = 10 + (int) (score * 40.0 / maxScore);
                    node.setSymbolSize(symbolSize);
                    node.setCollaborationScore(score);

                    node.setMobile(emp.getMobile());
                    node.setEmail(emp.getEmail());

                    return node;
                })
                .collect(Collectors.toList());
    }

    private List<CollaborationGraphDTO.Link> buildLinks(List<Collaboration> collaborations) {
        // 获取协作强度的最大值，用于归一化边的粗细
        int maxStrength = collaborations.stream()
                .mapToInt(Collaboration::getCollaborationStrength)
                .max()
                .orElse(1);

        return collaborations.stream()
                .map(c -> {
                    CollaborationGraphDTO.Link link = collaborationToLink(c);

                    // 计算线条粗细（1-10之间）
                    int lineWidth = 1 + (int) (c.getCollaborationStrength() * 9.0 / maxStrength);
                    link.setLineStyle(String.format("width:%d", lineWidth));

                    // 设置标签（协作强度）
                    link.setLabel(c.getCollaborationStrength().toString());

                    return link;
                })
                .collect(Collectors.toList());
    }

    private CollaborationGraphDTO.Link collaborationToLink(Collaboration c) {
        CollaborationGraphDTO.Link link = new CollaborationGraphDTO.Link();
        link.setSource(c.getEmployeeAId().toString());
        link.setTarget(c.getEmployeeBId().toString());
        link.setValue(c.getCollaborationStrength());
        return link;
    }
}
