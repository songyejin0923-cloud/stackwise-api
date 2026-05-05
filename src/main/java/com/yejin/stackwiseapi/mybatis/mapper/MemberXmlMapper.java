package com.yejin.stackwiseapi.mybatis.mapper;

import com.yejin.stackwiseapi.mybatis.dto.MemberSearchCondition;
import com.yejin.stackwiseapi.mybatis.model.Member;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface MemberXmlMapper {

    List<Member> findAll();

    Member findById(@Param("id") Long id);

    int insert(Member member);

    int update(Member member);

    int delete(@Param("id") Long id);

    // 동적쿼리

    List<Member> searchWithCondition(MemberSearchCondition condition);

    List<Member> searchWithOrder(MemberSearchCondition condition);

    int updateSelective(Member member);

    List<Member> findByIds(@Param("ids") List<Long> ids);

    int batchInsert(@Param("members") List<Member> members);

}
