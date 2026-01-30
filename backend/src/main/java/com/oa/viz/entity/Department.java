package com.oa.viz.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * 部门实体
 * 对应泛微OA表: hrmdepartment
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Data
@Entity
@Table(name = "departments")
@TableName("departments")
public class Department {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @TableId(type = IdType.AUTO)
    private Long id;

    /**
     * 泛微OA部门ID
     */
    @Column(name = "oa_dept_id", unique = true)
    private Integer oaDeptId;

    /**
     * 部门名称
     */
    @Column(name = "department_name")
    private String departmentName;

    /**
     * 父部门ID
     */
    @Column(name = "parent_id")
    private Integer parentId;

    /**
     * 部门层级
     */
    @Column(name = "level")
    private Integer level;

    /**
     * 部门描述
     */
    private String description;

    /**
     * 部门人数
     */
    @Column(name = "employee_count")
    private Integer employeeCount = 0;

    /**
     * 部门协作总分
     */
    @Column(name = "collaboration_score")
    private Integer collaborationScore = 0;

    /**
     * 排序
     */
    private Integer sortOrder;

    /**
     * 是否取消（1=是，0=否）
     */
    @Column(name = "canceled")
    private Integer canceled = 0;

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
