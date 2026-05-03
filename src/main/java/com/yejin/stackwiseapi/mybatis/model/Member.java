package com.yejin.stackwiseapi.mybatis.model;

import lombok.*;

import java.sql.Timestamp;

@Builder
@ToString
@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
public class Member {

    private Long id;
    private String name;
    private String email;
    private Integer age;
    private Timestamp createdAt;

}
