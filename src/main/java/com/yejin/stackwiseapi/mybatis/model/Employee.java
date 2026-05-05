package com.yejin.stackwiseapi.mybatis.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.sql.Timestamp;

@Getter
@Setter
@ToString
@NoArgsConstructor
public class Employee {
    private Long id;
    private String name;
    private Long departmentId;
    private Long managerId;
    private Integer salary;
    private Timestamp createdAt;

    // JOIN 결과 매핑용
    private String departmentName;
    private String managerName;

    public Employee(Long id, String name, Long departmentId, Long managerId, Integer salary, Timestamp createdAt) {
        this.id = id;
        this.name = name;
        this.departmentId = departmentId;
        this.managerId = managerId;
        this.salary = salary;
        this.createdAt = createdAt;
    }
}
