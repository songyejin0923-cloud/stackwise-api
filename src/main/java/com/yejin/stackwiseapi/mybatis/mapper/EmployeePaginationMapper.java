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

}
