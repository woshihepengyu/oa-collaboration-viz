package com.oa.viz.dto;

import lombok.Data;

/**
 * 员工 DTO
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Data
public class EmployeeDTO {
    private Long id;
    private Integer oaResourceId;
    private String name;
    private String workCode;
    private Integer departmentId;
    private String departmentName;
    private Integer managerId;
    private Integer status;
    private String statusDesc;
    private String mobile;
    private String email;
    private Integer collaborationScore;
    private Integer collaborationCount;
}
