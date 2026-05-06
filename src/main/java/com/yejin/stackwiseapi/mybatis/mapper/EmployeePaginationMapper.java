package com.yejin.stackwiseapi.mybatis.mapper;

import com.yejin.stackwiseapi.mybatis.model.Employee;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface EmployeePaginationMapper {

    List<Employee> findAll();

    long countAll();

    List<Employee> findAllWithOffset(@Param("limit") int limit, @Param("offset") int offset);

    List<Employee> findAllWithCursorFirst(@Param("limit") int limit);

    List<Employee> findAllWithCursor(@Param("cursor") Long cursor, @Param("limit") int limit);

    // ===== Hybrid Pagination =====
    List<Employee> findAllWithHybridFirst(@Param("offset") int offset, @Param("limit") int limit);

    List<Employee> findAllWithHybrid(@Param("cursor") Long cursor,
                                     @Param("offset") int offset,
                                     @Param("limit") int limit);

    // ===== Seek Method (복합 정렬: salary DESC, id ASC) =====
    List<Employee> findAllWithSeekFirst(@Param("limit") int limit);

    List<Employee> findAllWithSeek(@Param("lastSalary") Integer lastSalary,
                                   @Param("lastId") Long lastId,
                                   @Param("limit") int limit);

}
