package com.oa.viz.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 工作流日志实体
 * 对应泛微OA表: workflow_requestlog
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Data
@Entity
@Table(name = "workflow_logs")
@TableName("workflow_logs")
public class WorkflowLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 泛微OA请求ID
     */
    @Column(name = "oa_request_id")
    private Integer oaRequestId;

    /**
     * 流程类型ID
     */
    @Column(name = "workflow_id")
    private Integer workflowId;

    /**
     * 流程名称
     */
    @Column(name = "workflow_name")
    private String workflowName;

    /**
     * 提交人ID
     */
    @Column(name = "submitor_id")
    private Integer submitorId;

    /**
     * 提交人姓名
     */
    @Column(name = "submitor_name")
    private String submitorName;

    /**
     * 接收人ID
     */
    @Column(name = "receiver_id")
    private Integer receiverId;

    /**
     * 接收人姓名
     */
    @Column(name = "receiver_name")
    private String receiverName;

    /**
     * 节点类型: 0=提交 1=审批 2=抄送 3=归档
     */
    @Column(name = "node_type")
    private Integer nodeType;

    /**
     * 操作类型
     */
    @Column(name = "operate_type")
    private String operateType;

    /**
     * 操作说明
     */
    private String remark;

    /**
     * 提交日期
     */
    @Column(name = "submit_date")
    private LocalDateTime submitDate;

    /**
     * 最后操作时间
     */
    @Column(name = "operate_date")
    private LocalDateTime operateDate;

    /**
     * 请求标题
     */
    @Column(name = "request_title")
    private String requestTitle;

    /**
     * 协作权重（用于计算协作强度）
     */
    @Column(name = "collaboration_weight")
    private Integer collaborationWeight;

    @PrePersist
    protected void onCreate() {
        // 自动计算协作权重
        if (this.nodeType != null) {
            switch (this.nodeType) {
                case 0: // 提交
                    this.collaborationWeight = 3;
                    break;
                case 1: // 审批
                    this.collaborationWeight = 5;
                    break;
                case 2: // 抄送
                    this.collaborationWeight = 1;
                    break;
                case 3: // 归档
                    this.collaborationWeight = 2;
                    break;
                default:
                    this.collaborationWeight = 1;
            }
        }
    }
}
