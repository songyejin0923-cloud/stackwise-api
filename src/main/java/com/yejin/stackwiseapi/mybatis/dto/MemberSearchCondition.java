package com.yejin.stackwiseapi.mybatis.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class MemberSearchCondition {
    private String name;
    private String email;
    private Integer minAge;
    private Integer maxAge;
    private String orderBy;
}
