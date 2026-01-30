package com.oa.viz.repository;

import com.oa.viz.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 员工数据访问接口
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Repository
public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    /**
     * 根据OA资源ID查找员工
     */
    Employee findByOaResourceId(Integer oaResourceId);

    /**
     * 根据部门ID查找员工列表
     */
    List<Employee> findByDepartmentId(Integer departmentId);

    /**
     * 根据状态查找员工列表
     */
    List<Employee> findByStatus(Integer status);

    /**
     * 检查OA资源ID是否存在
     */
    boolean existsByOaResourceId(Integer oaResourceId);
}
