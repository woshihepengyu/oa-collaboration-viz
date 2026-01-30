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
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 泛微OA数据同步服务
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OaSyncService {

    private final JdbcTemplate primaryJdbcTemplate;
    private final JdbcTemplate oaJdbcTemplate;

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final WorkflowLogRepository workflowLogRepository;
    private final CollaborationRepository collaborationRepository;

    @Value("${oa.sync.enabled:true}")
    private Boolean syncEnabled;

    /**
     * 全量同步（每天凌晨2点）
     */
    @Scheduled(cron = "${schedule.full-sync-cron:0 0 2 * * ?}")
    public void fullSync() {
        if (!syncEnabled) {
            log.info("OA同步已禁用，跳过全量同步");
            return;
        }

        log.info("开始全量同步OA数据...");
        long startTime = System.currentTimeMillis();

        try {
            syncDepartments();
            syncEmployees();
            syncWorkflowLogs();
            calculateCollaborations();
            updateCollaborationScores();

            long duration = System.currentTimeMillis() - startTime;
            log.info("全量同步完成，耗时: {}ms", duration);
        } catch (Exception e) {
            log.error("全量同步失败", e);
        }
    }

    /**
     * 增量同步（每15分钟）
     */
    @Scheduled(fixedRateString = "${schedule.incremental-sync-interval:15}00000")
    public void incrementalSync() {
        if (!syncEnabled) {
            return;
        }

        log.info("开始增量同步OA数据...");
        long startTime = System.currentTimeMillis();

        try {
            LocalDateTime lastSyncTime = getLastSyncTime();
            syncIncrementalWorkflowLogs(lastSyncTime);
            calculateCollaborations();
            updateCollaborationScores();
            updateLastSyncTime();

            long duration = System.currentTimeMillis() - startTime;
            log.info("增量同步完成，耗时: {}ms", duration);
        } catch (Exception e) {
            log.error("增量同步失败", e);
        }
    }

    /**
     * 同步部门数据
     */
    @Transactional
    public void syncDepartments() {
        log.info("开始同步部门数据...");

        String sql = "SELECT id, departmentname, supdepid, showorder, canceled " +
                     "FROM hrmdepartment WHERE canceled = 0";

        List<Map<String, Object>> rows = oaJdbcTemplate.queryForList(sql);

        int count = 0;
        for (Map<String, Object> row : rows) {
            Integer oaDeptId = (Integer) row.get("id");
            String deptName = (String) row.get("departmentname");
            Integer parentId = (Integer) row.get("supdepid");
            Integer sortOrder = (Integer) row.get("showorder");

            Department dept = departmentRepository.findByOaDeptId(oaDeptId);
            if (dept == null) {
                dept = new Department();
                dept.setOaDeptId(oaDeptId);
            }

            dept.setDepartmentName(deptName);
            dept.setParentId(parentId);
            dept.setSortOrder(sortOrder);
            departmentRepository.save(dept);
            count++;
        }

        log.info("部门数据同步完成，共同步 {} 个部门", count);
    }

    /**
     * 同步员工数据
     */
    @Transactional
    public void syncEmployees() {
        log.info("开始同步员工数据...");

        String sql = "SELECT id, lastname, workcode, departmentid, managerid, status, " +
                     "mobile, email, createdate FROM hrmresource " +
                     "WHERE status IN (0, 1, 2, 7)"; // 只同步在职员工

        List<Map<String, Object>> rows = oaJdbcTemplate.queryForList(sql);

        Map<Integer, String> deptMap = getDepartmentMap();

        int count = 0;
        for (Map<String, Object> row : rows) {
            Integer oaResourceId = (Integer) row.get("id");
            String name = (String) row.get("lastname");
            String workCode = (String) row.get("workcode");
            Integer deptId = (Integer) row.get("departmentid");
            Integer managerId = (Integer) row.get("managerid");
            Integer status = (Integer) row.get("status");

            Employee emp = employeeRepository.findByOaResourceId(oaResourceId);
            if (emp == null) {
                emp = new Employee();
                emp.setOaResourceId(oaResourceId);
            }

            emp.setName(name);
            emp.setWorkCode(workCode);
            emp.setDepartmentId(deptId);
            emp.setDepartmentName(deptMap.get(deptId));
            emp.setManagerId(managerId);
            emp.setStatus(status);
            emp.setStatusDesc(getStatusDesc(status));
            emp.setMobile((String) row.get("mobile"));
            emp.setEmail((String) row.get("email"));

            // 解析入职日期
            Object createDate = row.get("createdate");
            if (createDate != null) {
                emp.setHireDate(parseSqlDateTime(createDate.toString()));
            }

            employeeRepository.save(emp);
            count++;
        }

        log.info("员工数据同步完成，共同步 {} 个员工", count);
    }

    /**
     * 同步工作流日志
     */
    @Transactional
    public void syncWorkflowLogs() {
        log.info("开始同步工作流日志...");

        // 同步最近30天的数据
        String sql = "SELECT wr.requestId, wr.workflowId, wb.workflowName, " +
                     "wr.submitdate, wrl.submitnodetype, wrl.submitor, wrl.submitnodetype, " +
                     "wrl.receivedate, wrl.receivedpersonid, wrl.receivedatetime, " +
                     "wrl.remark, wrl.lastOperateTime, wrl.operateType " +
                     "FROM workflow_requestbase wr " +
                     "JOIN workflow_requestlog wrl ON wr.requestId = wrl.requestId " +
                     "LEFT JOIN workflow_base wb ON wr.workflowId = wb.id " +
                     "WHERE wrl.submitdate >= DATEADD(day, -30, GETDATE()) " +
                     "AND wrl.submitor IS NOT NULL AND wrl.receivedpersonid IS NOT NULL";

        List<Map<String, Object>> rows = oaJdbcTemplate.queryForList(sql);

        Map<Integer, String> empMap = getEmployeeMap();

        int count = 0;
        for (Map<String, Object> row : rows) {
            WorkflowLog log = new WorkflowLog();

            log.setOaRequestId((Integer) row.get("requestId"));
            log.setWorkflowId((Integer) row.get("workflowId"));
            log.setWorkflowName((String) row.get("workflowName"));
            log.setSubmitorId((Integer) row.get("submitor"));
            log.setSubmitorName(empMap.get(log.getSubmitorId()));
            log.setReceiverId((Integer) row.get("receivedpersonid"));
            log.setReceiverName(empMap.get(log.getReceiverId()));
            log.setNodeType(parseNodeType((Integer) row.get("submitnodetype")));
            log.setOperateType((String) row.get("operateType"));
            log.setRemark((String) row.get("remark"));

            // 解析时间
            Object submitDate = row.get("submitdate");
            if (submitDate != null) {
                log.setSubmitDate(parseSqlDateTime(submitDate.toString()));
            }

            Object operateTime = row.get("lastOperateTime");
            if (operateTime != null) {
                log.setOperateDate(parseSqlDateTime(operateTime.toString()));
            }

            workflowLogRepository.save(log);
            count++;
        }

        log.info("工作流日志同步完成，共同步 {} 条记录", count);
    }

    /**
     * 增量同步工作流日志
     */
    @Transactional
    public void syncIncrementalWorkflowLogs(LocalDateTime lastSyncTime) {
        log.info("开始增量同步工作流日志，同步时间: {}", lastSyncTime);

        String sql = "SELECT wr.requestId, wr.workflowId, wb.workflowName, " +
                     "wr.submitdate, wr.requestname, " +
                     "wrl.submitnodetype, wrl.submitor, " +
                     "wrl.receivedpersonid, wrl.remark, wrl.lastOperateTime, wrl.operateType " +
                     "FROM workflow_requestbase wr " +
                     "JOIN workflow_requestlog wrl ON wr.requestId = wrl.requestId " +
                     "LEFT JOIN workflow_base wb ON wr.workflowId = wb.id " +
                     "WHERE wrl.submitdate >= ? " +
                     "AND wrl.submitor IS NOT NULL AND wrl.receivedpersonid IS NOT NULL";

        List<Map<String, Object>> rows = oaJdbcTemplate.queryForList(sql, lastSyncTime);

        Map<Integer, String> empMap = getEmployeeMap();

        int count = 0;
        for (Map<String, Object> row : rows) {
            WorkflowLog log = new WorkflowLog();

            log.setOaRequestId((Integer) row.get("requestId"));
            log.setWorkflowId((Integer) row.get("workflowId"));
            log.setWorkflowName((String) row.get("workflowName"));
            log.setRequestTitle((String) row.get("requestname"));
            log.setSubmitorId((Integer) row.get("submitor"));
            log.setSubmitorName(empMap.get(log.getSubmitorId()));
            log.setReceiverId((Integer) row.get("receivedpersonid"));
            log.setReceiverName(empMap.get(log.getReceiverId()));
            log.setNodeType(parseNodeType((Integer) row.get("submitnodetype")));
            log.setOperateType((String) row.get("operateType"));
            log.setRemark((String) row.get("remark"));

            Object submitDate = row.get("submitdate");
            if (submitDate != null) {
                log.setSubmitDate(parseSqlDateTime(submitDate.toString()));
            }

            Object operateTime = row.get("lastOperateTime");
            if (operateTime != null) {
                log.setOperateDate(parseSqlDateTime(operateTime.toString()));
            }

            workflowLogRepository.save(log);
            count++;
        }

        log.info("增量工作流日志同步完成，共同步 {} 条记录", count);
    }

    /**
     * 计算协作关系
     */
    @Transactional
    public void calculateCollaborations() {
        log.info("开始计算协作关系...");

        // 获取所有工作流日志
        List<WorkflowLog> logs = workflowLogRepository.findAll();

        // 按员工对分组并计算协作强度
        Map<String, List<WorkflowLog>> collaborationMap = logs.stream()
                .filter(log -> log.getSubmitorId() != null && log.getReceiverId() != null)
                .filter(log -> !log.getSubmitorId().equals(log.getReceiverId()))
                .collect(Collectors.groupingBy(log -> {
                    int id1 = Math.min(log.getSubmitorId(), log.getReceiverId());
                    int id2 = Math.max(log.getSubmitorId(), log.getReceiverId());
                    return id1 + "_" + id2;
                }));

        int count = 0;
        for (Map.Entry<String, List<WorkflowLog>> entry : collaborationMap.entrySet()) {
            String key = entry.getKey();
            List<WorkflowLog> collaborationLogs = entry.getValue();

            WorkflowLog firstLog = collaborationLogs.get(0);
            Integer empAId = Math.min(firstLog.getSubmitorId(), firstLog.getReceiverId());
            Integer empBId = Math.max(firstLog.getSubmitorId(), firstLog.getReceiverId());

            // 检查是否已存在协作关系
            Collaboration collab = collaborationRepository
                    .findByEmployeeAIdAndEmployeeBId(empAId, empBId);

            if (collab == null) {
                collab = new Collaboration();
                collab.setEmployeeAId(empAId);
                collab.setEmployeeBId(empBId);
                collab.setFirstInteractionDate(firstLog.getSubmitDate());
            }

            // 获取员工信息
            Employee empA = employeeRepository.findByOaResourceId(empAId);
            Employee empB = employeeRepository.findByOaResourceId(empBId);

            if (empA != null && empB != null) {
                collab.setEmployeeAName(empA.getName());
                collab.setEmployeeADept(empA.getDepartmentName());
                collab.setEmployeeBName(empB.getName());
                collab.setEmployeeBDept(empB.getDepartmentName());
            }

            // 计算协作强度和交互次数
            int totalStrength = collaborationLogs.stream()
                    .mapToInt(WorkflowLog::getCollaborationWeight)
                    .sum();

            collab.setCollaborationStrength(totalStrength);
            collab.setInteractionCount(collaborationLogs.size());

            // 更新最后交互时间
            LocalDateTime lastInteraction = collaborationLogs.stream()
                    .map(WorkflowLog::getSubmitDate)
                    .filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            collab.setLastInteractionDate(lastInteraction);

            // 统计主要协作类型
            String mainType = collaborationLogs.stream()
                    .map(WorkflowLog::getWorkflowName)
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(type -> type, Collectors.counting()))
                    .entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("未知");

            collab.setCollaborationType(mainType);

            collaborationRepository.save(collab);
            count++;
        }

        log.info("协作关系计算完成，共计算 {} 对协作关系", count);
    }

    /**
     * 更新员工协作分数
     */
    @Transactional
    public void updateCollaborationScores() {
        log.info("开始更新员工协作分数...");

        List<Collaboration> collaborations = collaborationRepository.findAll();

        Map<Integer, Integer> strengthMap = new HashMap<>();
        Map<Integer, Integer> countMap = new HashMap<>();

        for (Collaboration collab : collaborations) {
            int empA = collab.getEmployeeAId();
            int empB = collab.getEmployeeBId();

            strengthMap.put(empA, strengthMap.getOrDefault(empA, 0) + collab.getCollaborationStrength());
            strengthMap.put(empB, strengthMap.getOrDefault(empB, 0) + collab.getCollaborationStrength());

            countMap.put(empA, countMap.getOrDefault(empA, 0) + 1);
            countMap.put(empB, countMap.getOrDefault(empB, 0) + 1);
        }

        int count = 0;
        for (Map.Entry<Integer, Integer> entry : strengthMap.entrySet()) {
            Integer empId = entry.getKey();
            Integer score = entry.getValue();

            Employee emp = employeeRepository.findByOaResourceId(empId);
            if (emp != null) {
                emp.setCollaborationScore(score);
                emp.setCollaborationCount(countMap.getOrDefault(empId, 0));
                employeeRepository.save(emp);
                count++;
            }
        }

        log.info("员工协作分数更新完成，共更新 {} 个员工", count);
    }

    // ==================== 辅助方法 ====================

    private Map<Integer, String> getDepartmentMap() {
        String sql = "SELECT id, departmentname FROM hrmdepartment WHERE canceled = 0";
        return oaJdbcTemplate.queryForList(sql).stream()
                .collect(Collectors.toMap(
                        row -> (Integer) row.get("id"),
                        row -> (String) row.get("departmentname")
                ));
    }

    private Map<Integer, String> getEmployeeMap() {
        String sql = "SELECT id, lastname FROM hrmresource WHERE status IN (0, 1, 2, 7)";
        return oaJdbcTemplate.queryForList(sql).stream()
                .collect(Collectors.toMap(
                        row -> (Integer) row.get("id"),
                        row -> (String) row.get("lastname")
                ));
    }

    private String getStatusDesc(Integer status) {
        if (status == null) return "未知";
        switch (status) {
            case 0: return "试用";
            case 1: return "正式";
            case 2: return "临时";
            case 3: return "试用延期";
            case 4: return "解聘";
            case 5: return "离职";
            case 6: return "退休";
            case 7: return "无效";
            default: return "未知";
        }
    }

    private Integer parseNodeType(Object nodeType) {
        if (nodeType == null) return 2; // 默认为抄送
        try {
            return Integer.parseInt(nodeType.toString());
        } catch (NumberFormatException e) {
            return 2;
        }
    }

    private LocalDateTime parseSqlDateTime(String dateTimeStr) {
        try {
            return LocalDateTime.parse(dateTimeStr.substring(0, 19).replace(" ", "T"));
        } catch (Exception e) {
            log.warn("解析日期失败: {}", dateTimeStr);
            return null;
        }
    }

    private LocalDateTime getLastSyncTime() {
        String sql = "SELECT MAX(submit_date) FROM workflow_logs";
        LocalDateTime lastTime = primaryJdbcTemplate.queryForObject(sql, LocalDateTime.class);
        return lastTime != null ? lastTime : LocalDateTime.now().minusDays(1);
    }

    private void updateLastSyncTime() {
        // 可以通过记录到配置表或文件来保存最后同步时间
    }
}
