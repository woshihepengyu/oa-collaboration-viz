package com.oa.viz.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 员工实体
 * 对应泛微OA表: hrmresource
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Data
@Entity
@Table(name = "employees")
@TableName("employees")
public class Employee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 泛微OA员工ID
     */
    @Column(name = "oa_resource_id", unique = true)
    private Integer oaResourceId;

    /**
     * 姓名
     */
    private String name;

    /**
     * 工号
     */
    @Column(name = "work_code")
    private String workCode;

    /**
     * 部门ID
     */
    @Column(name = "department_id")
    private Integer departmentId;

    /**
     * 部门名称
     */
    @Column(name = "department_name")
    private String departmentName;

    /**
     * 直属上级ID
     */
    @Column(name = "manager_id")
    private Integer managerId;

    /**
     * 状态: 0=试用 1=正式 2=临时 3=试用延期 4=解聘 5=离职 6=退休 7=无效
     */
    private Integer status;

    /**
     * 状态描述
     */
    @Column(name = "status_desc")
    private String statusDesc;

    /**
     * 手机号
     */
    private String mobile;

    /**
     * 邮箱
     */
    private String email;

    /**
     * 入职日期
     */
    @Column(name = "hire_date")
    private LocalDateTime hireDate;

    /**
     * 协作活跃度（基于工作流交互次数）
     */
    @Column(name = "collaboration_score")
    private Integer collaborationScore = 0;

    /**
     * 协作人数
     */
    @Column(name = "collaboration_count")
    private Integer collaborationCount = 0;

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

    /**
     * 逻辑删除标记
     */
    @TableLogic
    private Integer deleted;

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
