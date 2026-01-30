package com.oa.viz.service;

import com.oa.viz.entity.Collaboration;
import com.oa.viz.entity.Department;
import com.oa.viz.entity.Employee;
import com.oa.viz.entity.WorkflowLog;
import com.oa.viz.repository.CollaborationRepository;
import com.oa.viz.repository.DepartmentRepository;
import com.oa.viz.repository.EmployeeRepository;
import com.oa.viz.repository.WorkflowLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Mock 数据生成服务（Demo 模式）
 * 用于本地演示和测试，无需真实 OA 数据库
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class MockDataService implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final WorkflowLogRepository workflowLogRepository;
    private final CollaborationRepository collaborationRepository;

    @Override
    public void run(String... args) {
        if (!isDemoMode()) {
            log.info("非 Demo 模式，跳过 Mock 数据生成");
            return;
        }

        log.info("开始生成 Mock 演示数据...");

        // 检查是否已有数据
        if (employeeRepository.count() > 0) {
            log.info("数据库已有数据，跳过 Mock 数据生成");
            return;
        }

        try {
            generateMockData();
            log.info("Mock 数据生成完成！");
        } catch (Exception e) {
            log.error("Mock 数据生成失败", e);
        }
    }

    /**
     * 检查是否为 Demo 模式
     */
    private boolean isDemoMode() {
        return "true".equals(System.getProperty("demo.mode")) ||
               "true".equals(System.getenv("DEMO_MODE"));
    }

    /**
     * 生成完整的 Mock 数据
     */
    private void generateMockData() {
        // 1. 生成部门
        List<Department> departments = generateDepartments();
        departmentRepository.saveAll(departments);

        // 2. 生成员工
        List<Employee> employees = generateEmployees(departments);
        employeeRepository.saveAll(employees);

        // 3. 生成工作流日志
        List<WorkflowLog> workflowLogs = generateWorkflowLogs(employees, departments);
        workflowLogRepository.saveAll(workflowLogs);

        // 4. 生成协作关系
        List<Collaboration> collaborations = generateCollaborations(employees);
        collaborationRepository.saveAll(collaborations);
    }

    /**
     * 生成部门数据
     */
    private List<Department> generateDepartments() {
        List<Department> departments = new ArrayList<>();

        departments.add(createDept(1, "信息技术部", null, 0));
        departments.add(createDept(2, "研发中心", 1, 1));
        departments.add(createDept(3, "运维中心", 1, 1));
        departments.add(createDept(4, "业务部", null, 0));
        departments.add(createDept(5, "交易部", 4, 1));
        departments.add(createDept(6, "风控部", 4, 1));
        departments.add(createDept(7, "市场部", null, 0));
        departments.add(createDept(8, "销售部", 7, 1));
        departments.add(createDept(9, "运营部", null, 0));

        return departments;
    }

    private Department createDept(Integer id, String name, Integer parentId, int level) {
        Department dept = new Department();
        dept.setOaDeptId(id);
        dept.setDepartmentName(name);
        dept.setParentId(parentId);
        dept.setLevel(level);
        dept.setEmployeeCount(ThreadLocalRandom.current().nextInt(5, 20));
        dept.setCanceled(0);
        return dept;
    }

    /**
     * 生成员工数据
     */
    private List<Employee> generateEmployees(List<Department> departments) {
        List<Employee> employees = new ArrayList<>();

        // 信息技术部
        employees.addAll(createEmployees(1, "信息技术部", 2, Arrays.asList("张伟", "王芳", "李明", "刘洋", "陈静", "杨帆", "赵磊", "黄婷")));

        // 研发中心
        employees.addAll(createEmployees(2, "研发中心", 2, Arrays.asList("周杰", "吴敏", "徐强", "孙丽", "马超")));

        // 运维中心
        employees.addAll(createEmployees(3, "运维中心", 2, Arrays.asList("朱伟", "胡静", "高强", "林芳")));

        // 业务部
        employees.addAll(createEmployees(4, "业务部", 2, Arrays.asList("王磊", "李娜", "张敏", "刘强", "陈杰")));

        // 交易部
        employees.addAll(createEmployees(5, "交易部", 3, Arrays.asList("黄伟", "周静", "吴强", "徐敏")));

        // 风控部
        employees.addAll(createEmployees(6, "风控部", 3, Arrays.asList("孙磊", "胡芳", "马丽")));

        // 市场部
        employees.addAll(createEmployees(7, "市场部", 2, Arrays.asList("朱强", "高敏", "林杰")));

        // 销售部
        employees.addAll(createEmployees(8, "销售部", 3, Arrays.asList("王芳", "李明", "张伟", "刘芳")));

        // 运营部
        employees.addAll(createEmployees(9, "运营部", 2, Arrays.asList("陈敏", "杨强", "赵芳", "黄杰", "周敏", "吴芳", "徐强", "孙丽")));

        return employees;
    }

    private List<Employee> createEmployees(Integer deptId, String deptName, int count, List<String> names) {
        List<Employee> employees = new ArrayList<>();
        int idBase = deptId * 1000;

        for (int i = 0; i < names.size(); i++) {
            Employee emp = new Employee();
            emp.setOaResourceId(idBase + i + 1);
            emp.setName(names.get(i));
            emp.setWorkCode("EMP" + String.format("%05d", idBase + i + 1));
            emp.setDepartmentId(deptId);
            emp.setDepartmentName(deptName);
            emp.setManagerId(idBase + 1); // 第一个人是经理
            emp.setStatus(1); // 正式员工
            emp.setStatusDesc("正式");
            emp.setMobile("138" + String.format("%08d", ThreadLocalRandom.current().nextInt(10000000, 99999999)));
            emp.setEmail(String.format("%s.%s@company.com", names.get(i).charAt(0), names.get(i).substring(1)));
            emp.setHireDate(LocalDateTime.now().minusDays(ThreadLocalRandom.current().nextInt(30, 365)));
            emp.setCollaborationScore(ThreadLocalRandom.current().nextInt(10, 100));
            emp.setCollaborationCount(ThreadLocalRandom.current().nextInt(2, 15));
            employees.add(emp);
        }

        return employees;
    }

    /**
     * 生成工作流日志
     */
    private List<WorkflowLog> generateWorkflowLogs(List<Employee> employees, List<Department> departments) {
        List<WorkflowLog> logs = new ArrayList<>();
        Random random = ThreadLocalRandom.current();

        List<String> workflowTypes = Arrays.asList(
            "请假审批", "报销审批", "用印申请", "会议申请", "项目立项",
            "采购申请", "出差审批", "加班申请", "物品领用", "合同审批"
        );

        // 为每个员工生成 20-50 条工作流记录
        for (Employee emp : employees) {
            int logCount = random.nextInt(30, 51);

            for (int i = 0; i < logCount; i++) {
                WorkflowLog log = new WorkflowLog();
                log.setOaRequestId(random.nextInt(100000, 999999));
                log.setWorkflowId(random.nextInt(1, 50));
                log.setWorkflowName(workflowTypes.get(random.nextInt(workflowTypes.size())));
                log.setRequestTitle(emp.getName() + " - " + log.getWorkflowName());

                // 随机选择提交人和接收人
                Employee receiver = employees.get(random.nextInt(employees.size()));
                log.setSubmitorId(emp.getOaResourceId());
                log.setSubmitorName(emp.getName());
                log.setReceiverId(receiver.getOaResourceId());
                log.setReceiverName(receiver.getName());

                // 随机节点类型
                int nodeType = random.nextInt(4);
                log.setNodeType(nodeType);
                log.setOperateType(getOperateType(nodeType));
                log.setRemark(random.nextBoolean() ? "同意" : "已查看");

                // 随机时间（最近30天）
                LocalDateTime submitDate = LocalDateTime.now()
                    .minusDays(random.nextInt(1, 30))
                    .minusHours(random.nextInt(0, 24));
                log.setSubmitDate(submitDate);
                log.setOperateDate(submitDate.plusMinutes(random.nextInt(5, 60)));

                logs.add(log);
            }
        }

        return logs;
    }

    private String getOperateType(int nodeType) {
        switch (nodeType) {
            case 0: return "提交";
            case 1: return "审批";
            case 2: return "抄送";
            case 3: return "归档";
            default: return "查看";
        }
    }

    /**
     * 生成协作关系
     */
    private List<Collaboration> generateCollaborations(List<Employee> employees) {
        List<Collaboration> collaborations = new ArrayList<>();
        Random random = ThreadLocalRandom.current();

        // 为前 20 个员工生成协作关系
        for (int i = 0; i < Math.min(20, employees.size()); i++) {
            Employee empA = employees.get(i);

            // 每个人与 3-8 个人有协作关系
            int collabCount = random.nextInt(3, 9);

            for (int j = 0; j < collabCount; j++) {
                int empBIndex = random.nextInt(employees.size());
                if (empBIndex == i) continue;

                Employee empB = employees.get(empBIndex);

                // 确保 idA < idB 避免重复
                int idA = Math.min(empA.getOaResourceId(), empB.getOaResourceId());
                int idB = Math.max(empA.getOaResourceId(), empB.getOaResourceId());

                // 检查是否已存在
                if (collaborations.stream().anyMatch(c ->
                    c.getEmployeeAId().equals(idA) && c.getEmployeeBId().equals(idB))) {
                    continue;
                }

                Collaboration collab = new Collaboration();
                collab.setEmployeeAId(idA);
                collab.setEmployeeAName(employees.stream()
                    .filter(e -> e.getOaResourceId().equals(idA))
                    .findFirst().map(Employee::getName)
                    .orElse(""));
                collab.setEmployeeADept(employees.stream()
                    .filter(e -> e.getOaResourceId().equals(idA))
                    .findFirst().map(Employee::getDepartmentName)
                    .orElse(""));

                collab.setEmployeeBId(idB);
                collab.setEmployeeBName(employees.stream()
                    .filter(e -> e.getOaResourceId().equals(idB))
                    .findFirst().map(Employee::getName)
                    .orElse(""));
                collab.setEmployeeBDept(employees.stream()
                    .filter(e -> e.getOaResourceId().equals(idB))
                    .findFirst().map(Employee::getDepartmentName)
                    .orElse(""));

                collab.setCollaborationStrength(random.nextInt(10, 100));
                collab.setInteractionCount(random.nextInt(5, 30));
                collab.setCollaborationType(Arrays.asList(
                    "请假审批", "报销审批", "项目协作", "会议审批", "流程协作"
                ).get(random.nextInt(5)));

                LocalDateTime now = LocalDateTime.now();
                collab.setFirstInteractionDate(now.minusDays(random.nextInt(1, 30)));
                collab.setLastInteractionDate(now.minusDays(random.nextInt(0, 7)));

                collaborations.add(collab);
            }
        }

        return collaborations;
    }
}
