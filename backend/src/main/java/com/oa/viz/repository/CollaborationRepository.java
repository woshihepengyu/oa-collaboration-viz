package com.oa.viz.repository;

import com.oa.viz.entity.Collaboration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 协作关系数据访问接口
 *
 * @author OA Team
 * @since 2024-01-28
 */
@Repository
public interface CollaborationRepository extends JpaRepository<Collaboration, Long> {

    /**
     * 根据员工A和员工B的ID查找协作关系
     */
    Collaboration findByEmployeeAIdAndEmployeeBId(Integer employeeAId, Integer employeeBId);

    /**
     * 根据员工ID查找所有涉及该员工的协作关系
     */
    List<Collaboration> findByEmployeeAIdOrEmployeeBId(Integer employeeAId, Integer employeeBId);

    /**
     * 查找协作强度大于指定值的协作关系
     */
    List<Collaboration> findByCollaborationStrengthGreaterThan(Integer strength);

    /**
     * 查找同一部门的协作关系
     */
    List<Collaboration> findByEmployeeADept(String dept);
}
