package com.yejin.stackwiseapi.mybatis.model;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class MemberSummary {
    private Long memberId;
    private String memberName;
    private Integer memberAge;
}
