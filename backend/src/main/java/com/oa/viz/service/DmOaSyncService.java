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
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 达梦数据库 OA 同步服务
 * 适配泛微 E9 达梦数据库
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Slf4j
@Service("dmOaSyncService")
@RequiredArgsConstructor
public class DmOaSyncService {

    @Qualifier("oaJdbcTemplate")
    private final JdbcTemplate dmJdbcTemplate;

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final WorkflowLogRepository workflowLogRepository;
    private final CollaborationRepository collaborationRepository;

    @Value("${oa.sync.enabled:true}")
    private Boolean syncEnabled;

    @Value("${oa.sync.min-status:0,1,2,7}")
    private String minStatusConfig;

    /**
     * 全量同步（每天凌晨2点）
     */
    @Scheduled(cron = "${schedule.full-sync-cron:0 0 2 * * ?}")
    public void fullSync() {
        if (!syncEnabled) {
            log.info("OA同步已禁用，跳过全量同步");
            return;
        }

        log.info("开始全量同步达梦数据库OA数据...");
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

        log.info("开始增量同步达梦数据库OA数据...");
        long startTime = System.currentTimeMillis();

        try {
            LocalDateTime lastSyncTime = getLastSyncTime();
            syncIncrementalWorkflowLogs(lastSyncTime);
            calculateCollaborations();
            updateCollaborationScores();

            long duration = System.currentTimeMillis() - startTime;
            log.info("增量同步完成，耗时: {}ms", duration);
        } catch (Exception e) {
            log.error("增量同步失败", e);
        }
    }

    /**
     * 同步部门数据
     * 达梦表: ECOLOGY_TARGET.HRMDEPARTMENT
     */
    @Transactional
    public void syncDepartments() {
        log.info("开始同步部门数据...");

        String sql = "SELECT ID, DEPARTMENTNAME, SUPDEPID, SHOWORDER, CANCELED, TLEVEL " +
                     "FROM ECOLOGY_TARGET.HRMDEPARTMENT WHERE CANCELED = '0' OR CANCELED IS NULL";

        List<Map<String, Object>> rows = dmJdbcTemplate.queryForList(sql);

        int count = 0;
        for (Map<String, Object> row : rows) {
            Integer oaDeptId = getNumberValue(row.get("ID"));
            String deptName = getStringValue(row.get("DEPARTMENTNAME"));
            Integer parentId = getNumberValue(row.get("SUPDEPID"));
            Integer sortOrder = getNumberValue(row.get("SHOWORDER"));
            Integer level = getNumberValue(row.get("TLEVEL"));

            Department dept = departmentRepository.findByOaDeptId(oaDeptId);
            if (dept == null) {
                dept = new Department();
                dept.setOaDeptId(oaDeptId);
            }

            dept.setDepartmentName(deptName);
            dept.setParentId(parentId);
            dept.setSortOrder(sortOrder);
            dept.setLevel(level);
            dept.setCanceled(0);
            departmentRepository.save(dept);
            count++;
        }

        log.info("部门数据同步完成，共同步 {} 个部门", count);
    }

    /**
     * 同步员工数据
     * 达梦表: ECOLOGY_TARGET.HRMRESOURCE
     */
    @Transactional
    public void syncEmployees() {
        log.info("开始同步员工数据...");

        // 只同步在职员工: 0=试用, 1=正式, 2=临时, 7=无效
        Set<Integer> validStatuses = Arrays.stream(minStatusConfig.split(","))
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toSet());

        String inClause = validStatuses.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        String sql = "SELECT ID, LASTNAME, WORKCODE, DEPARTMENTID, MANAGERID, STATUS, " +
                     "MOBILE, EMAIL, CREATEDATE, STARTDATE " +
                     "FROM ECOLOGY_TARGET.HRMRESOURCE " +
                     "WHERE STATUS IN (" + inClause + ")";

        List<Map<String, Object>> rows = dmJdbcTemplate.queryForList(sql);

        Map<Integer, String> deptMap = getDepartmentMap();

        int count = 0;
        for (Map<String, Object> row : rows) {
            Integer oaResourceId = getNumberValue(row.get("ID"));
            String name = getStringValue(row.get("LASTNAME"));
            String workCode = getStringValue(row.get("WORKCODE"));
            Integer deptId = getNumberValue(row.get("DEPARTMENTID"));
            Integer managerId = getNumberValue(row.get("MANAGERID"));
            Integer status = getNumberValue(row.get("STATUS"));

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
            emp.setMobile(getStringValue(row.get("MOBILE")));
            emp.setEmail(getStringValue(row.get("EMAIL")));

            // 解析入职日期（优先使用 STARTDATE，其次 CREATEDATE）
            String startDateStr = getStringValue(row.get("STARTDATE"));
            if (startDateStr == null || startDateStr.isEmpty()) {
                startDateStr = getStringValue(row.get("CREATEDATE"));
            }
            emp.setHireDate(parseDmDate(startDateStr));

            employeeRepository.save(emp);
            count++;
        }

        log.info("员工数据同步完成，共同步 {} 个员工", count);
    }

    /**
     * 同步工作流日志
     * 达梦表: ECOLOGY_TARGET.WORKFLOW_REQUESTLOG
     *         ECOLOGY_TARGET.WORKFLOW_REQUESTBASE
     *         ECOLOGY_TARGET.WORKFLOW_BASE
     */
    @Transactional
    public void syncWorkflowLogs() {
        log.info("开始同步工作流日志...");

        // 同步最近30天的数据
        String sql = "SELECT wr.REQUESTID, wr.WORKFLOWID, wb.WORKFLOWNAME, " +
                     "wr.CREATEDATE, wr.CREATETIME, " +
                     "wrl.LOGID, wrl.REQUESTLOGID, wrl.NODEID, wrl.OPERATOR, " +
                     "wrl.OPERATORTYPE, wrl.OPERATEDATE, wrl.OPERATETIME, " +
                     "wrl.RECEIVEDPERSONIDS, wrl.REMARK, " +
                     "wr.REQUESTNAME " +
                     "FROM ECOLOGY_TARGET.WORKFLOW_REQUESTLOG wrl " +
                     "JOIN ECOLOGY_TARGET.WORKFLOW_REQUESTBASE wr ON wrl.REQUESTID = wr.REQUESTID " +
                     "LEFT JOIN ECOLOGY_TARGET.WORKFLOW_BASE wb ON wr.WORKFLOWID = wb.ID " +
                     "WHERE wrl.OPERATEDATE >= ? " +
                     "AND wrl.OPERATOR IS NOT NULL";

        // 30天前的日期（达梦格式: yyyy-MM-dd）
        LocalDateTime thirtyDaysAgo = LocalDateTime.now().minusDays(30);
        String dateStr = thirtyDaysAgo.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        List<Map<String, Object>> rows = dmJdbcTemplate.queryForList(sql, dateStr);

        Map<Integer, String> empMap = getEmployeeMap();

        int count = 0;
        for (Map<String, Object> row : rows) {
            WorkflowLog log = new WorkflowLog();

            log.setOaRequestId(getNumberValue(row.get("REQUESTID")));
            log.setWorkflowId(getNumberValue(row.get("WORKFLOWID")));
            log.setWorkflowName(getStringValue(row.get("WORKFLOWNAME")));
            log.setRequestTitle(getStringValue(row.get("REQUESTNAME")));

            log.setSubmitorId(getNumberValue(row.get("OPERATOR")));
            log.setSubmitorName(empMap.get(log.getSubmitorId()));

            // 解析接收人ID
            String receivedPersonIds = getClobValue(row.get("RECEIVEDPERSONIDS"));
            if (receivedPersonIds != null && !receivedPersonIds.isEmpty()) {
                // 取第一个接收人
                String[] ids = receivedPersonIds.split(",");
                Integer receiverId = parseInteger(ids[0]);
                log.setReceiverId(receiverId);
                log.setReceiverName(empMap.get(receiverId));
            }

            // 解析节点类型（从 LOGTYPE 或 NODEID 推断）
            Integer nodeType = parseNodeType(getStringValue(row.get("NODEID")));
            log.setNodeType(nodeType);

            log.setRemark(getStringValue(row.get("REMARK")));
            log.setOperateType(getLogType(getStringValue(row.get("LOGTYPE"))));

            // 解析操作时间
            String operateDate = getStringValue(row.get("OPERATEDATE"));
            String operateTime = getStringValue(row.get("OPERATETIME"));
            String fullDateTime = operateDate + " " + operateTime;
            log.setSubmitDate(parseDmDateTime(fullDateTime));
            log.setOperateDate(parseDmDateTime(fullDateTime));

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

        String sql = "SELECT wr.REQUESTID, wr.WORKFLOWID, wb.WORKFLOWNAME, " +
                     "wrl.LOGID, wrl.REQUESTLOGID, wrl.NODEID, wrl.OPERATOR, " +
                     "wrl.OPERATORTYPE, wrl.OPERATEDATE, wrl.OPERATETIME, " +
                     "wrl.RECEIVEDPERSONIDS, wrl.REMARK, " +
                     "wr.REQUESTNAME " +
                     "FROM ECOLOGY_TARGET.WORKFLOW_REQUESTLOG wrl " +
                     "JOIN ECOLOGY_TARGET.WORKFLOW_REQUESTBASE wr ON wrl.REQUESTID = wr.REQUESTID " +
                     "LEFT JOIN ECOLOGY_TARGET.WORKFLOW_BASE wb ON wr.WORKFLOWID = wb.ID " +
                     "WHERE wrl.OPERATEDATE >= ? " +
                     "AND wrl.OPERATOR IS NOT NULL";

        String dateStr = lastSyncTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));

        List<Map<String, Object>> rows = dmJdbcTemplate.queryForList(sql, dateStr);

        Map<Integer, String> empMap = getEmployeeMap();

        int count = 0;
        for (Map<String, Object> row : rows) {
            WorkflowLog log = new WorkflowLog();

            log.setOaRequestId(getNumberValue(row.get("REQUESTID")));
            log.setWorkflowId(getNumberValue(row.get("WORKFLOWID")));
            log.setWorkflowName(getStringValue(row.get("WORKFLOWNAME")));
            log.setRequestTitle(getStringValue(row.get("REQUESTNAME")));

            log.setSubmitorId(getNumberValue(row.get("OPERATOR")));
            log.setSubmitorName(empMap.get(log.getSubmitorId()));

            String receivedPersonIds = getClobValue(row.get("RECEIVEDPERSONIDS"));
            if (receivedPersonIds != null && !receivedPersonIds.isEmpty()) {
                String[] ids = receivedPersonIds.split(",");
                Integer receiverId = parseInteger(ids[0]);
                log.setReceiverId(receiverId);
                log.setReceiverName(empMap.get(receiverId));
            }

            Integer nodeType = parseNodeType(getStringValue(row.get("NODEID")));
            log.setNodeType(nodeType);

            log.setRemark(getStringValue(row.get("REMARK")));
            log.setOperateType(getLogType(getStringValue(row.get("LOGTYPE"))));

            String operateDate = getStringValue(row.get("OPERATEDATE"));
            String operateTime = getStringValue(row.get("OPERATETIME"));
            String fullDateTime = operateDate + " " + operateTime;
            log.setSubmitDate(parseDmDateTime(fullDateTime));
            log.setOperateDate(parseDmDateTime(fullDateTime));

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

            Collaboration collab = collaborationRepository
                    .findByEmployeeAIdAndEmployeeBId(empAId, empBId);

            if (collab == null) {
                collab = new Collaboration();
                collab.setEmployeeAId(empAId);
                collab.setEmployeeBId(empBId);
                collab.setFirstInteractionDate(firstLog.getSubmitDate());
            }

            Employee empA = employeeRepository.findByOaResourceId(empAId);
            Employee empB = employeeRepository.findByOaResourceId(empBId);

            if (empA != null && empB != null) {
                collab.setEmployeeAName(empA.getName());
                collab.setEmployeeADept(empA.getDepartmentName());
                collab.setEmployeeBName(empB.getName());
                collab.setEmployeeBDept(empB.getDepartmentName());
            }

            int totalStrength = collaborationLogs.stream()
                    .mapToInt(WorkflowLog::getCollaborationWeight)
                    .sum();

            collab.setCollaborationStrength(totalStrength);
            collab.setInteractionCount(collaborationLogs.size());

            LocalDateTime lastInteraction = collaborationLogs.stream()
                    .map(WorkflowLog::getSubmitDate)
                    .filter(Objects::nonNull)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            collab.setLastInteractionDate(lastInteraction);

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
        String sql = "SELECT ID, DEPARTMENTNAME FROM ECOLOGY_TARGET.HRMDEPARTMENT " +
                     "WHERE CANCELED = '0' OR CANCELED IS NULL";
        return dmJdbcTemplate.queryForList(sql).stream()
                .collect(Collectors.toMap(
                        row -> getNumberValue(row.get("ID")),
                        row -> getStringValue(row.get("DEPARTMENTNAME"))
                ));
    }

    private Map<Integer, String> getEmployeeMap() {
        Set<Integer> validStatuses = Arrays.stream(minStatusConfig.split(","))
                .map(String::trim)
                .map(Integer::parseInt)
                .collect(Collectors.toSet());

        String inClause = validStatuses.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));

        String sql = "SELECT ID, LASTNAME FROM ECOLOGY_TARGET.HRMRESOURCE " +
                     "WHERE STATUS IN (" + inClause + ")";
        return dmJdbcTemplate.queryForList(sql).stream()
                .collect(Collectors.toMap(
                        row -> getNumberValue(row.get("ID")),
                        row -> getStringValue(row.get("LASTNAME"))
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

    private String getLogType(String logType) {
        if (logType == null) return "未知";
        switch (logType) {
            case "0": return "批准";      // 批准
            case "1": return "保存";      // 保存
            case "2": return "提交";      // 提交
            case "3": return "退回";      // 退回
            case "4": return "重新打开";   // 重新打开
            case "5": return "删除";      // 删除
            case "6": return "激活";      // 激活
            case "7": return "转发";      // 转发
            case "9": return "批注";      // 批注
            case "a":
            case "A": return "意见征询";   // 意见征询
            case "b":
            case "B": return "意见征询回复"; // 意见征询回复
            case "e":
            case "E": return "强制归档";   // 强制归档
            case "h":
            case "H": return "转办";      // 转办
            case "i":
            case "I": return "干预";      // 干预
            case "j":
            case "J": return "转办反馈";   // 转办反馈
            case "s":
            case "S": return "督办";      // 督办
            case "t":
            case "T": return "抄送";      // 抄送
            default: return "操作";
        }
    }

    private Integer parseNodeType(String nodeIdStr) {
        if (nodeIdStr == null || nodeIdStr.isEmpty()) return 2;
        try {
            int nodeId = Integer.parseInt(nodeIdStr);
            // 根据节点ID推断节点类型（简化逻辑）
            if (nodeId < 1000) return 0; // 提交节点
            else return 1; // 审批节点
        } catch (NumberFormatException e) {
            return 2; // 抄送
        }
    }

    private LocalDateTime parseDmDate(String dateStr) {
        if (dateStr == null || dateStr.isEmpty()) return null;
        try {
            // 达梦日期格式: yyyy-MM-dd
            return LocalDateTime.parse(dateStr + " 00:00:00",
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            log.warn("解析达梦日期失败: {}", dateStr);
            return null;
        }
    }

    private LocalDateTime parseDmDateTime(String dateTimeStr) {
        if (dateTimeStr == null || dateTimeStr.isEmpty()) return null;
        try {
            // 达梦日期时间格式: yyyy-MM-dd HH:mm:ss
            return LocalDateTime.parse(dateTimeStr,
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            log.warn("解析达梦日期时间失败: {}", dateTimeStr);
            return null;
        }
    }

    private Integer getNumberValue(Object value) {
        if (value == null) return null;
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseInteger(String str) {
        if (str == null || str.isEmpty()) return null;
        try {
            return Integer.parseInt(str.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String getStringValue(Object value) {
        if (value == null) return null;
        return value.toString().trim();
    }

    private String getClobValue(Object value) {
        if (value == null) return null;
        return value.toString();
    }

    private LocalDateTime getLastSyncTime() {
        String sql = "SELECT MAX(submit_date) FROM workflow_logs";
        LocalDateTime lastTime = dmJdbcTemplate.queryForObject(sql, LocalDateTime.class);
        return lastTime != null ? lastTime : LocalDateTime.now().minusDays(1);
    }
}
