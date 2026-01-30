package com.oa.viz.repository;

import com.oa.viz.entity.WorkflowLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 工作流日志数据访问接口
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Repository
public interface WorkflowLogRepository extends JpaRepository<WorkflowLog, Long> {

    /**
     * 根据OA请求ID查找日志列表
     */
    List<WorkflowLog> findByOaRequestId(Integer oaRequestId);

    /**
     * 根据提交人ID查找日志列表
     */
    List<WorkflowLog> findBySubmitorId(Integer submitorId);

    /**
     * 根据接收人ID查找日志列表
     */
    List<WorkflowLog> findByReceiverId(Integer receiverId);

    /**
     * 查找指定时间范围之后的日志
     */
    List<WorkflowLog> findBySubmitDateAfter(LocalDateTime date);

    /**
     * 查找两个员工之间的协作日志
     */
    List<WorkflowLog> findBySubmitorIdAndReceiverId(Integer submitorId, Integer receiverId);
}
