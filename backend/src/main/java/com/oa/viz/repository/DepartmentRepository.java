package com.oa.viz.repository;

import com.oa.viz.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 部门数据访问接口
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Repository
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    /**
     * 根据OA部门ID查找部门
     */
    Department findByOaDeptId(Integer oaDeptId);

    /**
     * 根据父部门ID查找子部门列表
     */
    List<Department> findByParentId(Integer parentId);

    /**
     * 查找所有一级部门（parent_id IS NULL 或 = 0）
     */
    List<Department> findByParentIdNullOrParentId(Integer parentId);

    /**
     * 检查OA部门ID是否存在
     */
    boolean existsByOaDeptId(Integer oaDeptId);
}
