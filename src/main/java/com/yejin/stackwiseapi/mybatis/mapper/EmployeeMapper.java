package com.yejin.stackwiseapi.mybatis.mapper;

import com.yejin.stackwiseapi.mybatis.model.Department;
import com.yejin.stackwiseapi.mybatis.model.Employee;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 직원/부서 Mapper (JOIN 예제용)
 * <pre>
 * XML 매퍼 위치: resources/mybatis/mapper/EmployeXmleMapper.xml
 *
 * JOIN 종류:
 * - INNER JOIN: 양쪽 테이블에 모두 매칭되는 행만
 * - LEFT JOIN: 왼쪽 테이블 전체 + 오른쪽 매칭 (없으면 NULL)
 * - RIGHT JOIN: 오른쪽 테이블 전체 + 왼쪽 매칭 (없으면 NULL)
 * - SELF JOIN: 같은 테이블을 자기 자신과 조인
 * </pre>
 */
@Mapper
public interface EmployeeMapper {

    // 기본 CRUD
    List<Employee> findAllEmployees();

    List<Department> findAllDepartments();

    // INNER JOIN: 부서가 있는 직원만
    List<Employee> findEmployeesWithDepartment();

    // LEFT JOIN: 모든 직원 + 부서 (부서 없어도 포함)
    List<Employee> findAllEmployeesWithDepartment();

    // RIGHT JOIN: 모든 부서 + 직원 수
    List<Department> findAllDepartmentsWithEmployeeCount();

    // SELF JOIN: 직원 + 매니저 이름
    List<Employee> findEmployeesWithManager();

    // 복합 JOIN: 직원 + 부서 + 매니저
    List<Employee> findEmployeesFullInfo();
}
