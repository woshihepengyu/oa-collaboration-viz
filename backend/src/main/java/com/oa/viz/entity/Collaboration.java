package com.oa.viz.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 协作关系实体（通过工作流日志计算得出）
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Data
@Entity
@Table(name = "collaborations")
@TableName("collaborations")
public class Collaboration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 员工A ID
     */
    @Column(name = "employee_a_id")
    private Integer employeeAId;

    /**
     * 员工A 姓名
     */
    @Column(name = "employee_a_name")
    private String employeeAName;

    /**
     * 员工A 部门
     */
    @Column(name = "employee_a_dept")
    private String employeeADept;

    /**
     * 员工B ID
     */
    @Column(name = "employee_b_id")
    private Integer employeeBId;

    /**
     * 员工B 姓名
     */
    @Column(name = "employee_b_name")
    private String employeeBName;

    /**
     * 员工B 部门
     */
    @Column(name = "employee_b_dept")
    private String employeeBDept;

    /**
     * 协作强度（基于工作流交互次数和权重计算）
     */
    @Column(name = "collaboration_strength")
    private Integer collaborationStrength;

    /**
     * 交互次数
     */
    @Column(name = "interaction_count")
    private Integer interactionCount;

    /**
     * 最后交互时间
     */
    @Column(name = "last_interaction_date")
    private LocalDateTime lastInteractionDate;

    /**
     * 首次交互时间
     */
    @Column(name = "first_interaction_date")
    private LocalDateTime firstInteractionDate;

    /**
     * 协作类型（主要工作流类型）
     */
    @Column(name = "collaboration_type")
    private String collaborationType;

    /**
     * 创建时间
     */
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    /**
     * 更新时间
     */
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
