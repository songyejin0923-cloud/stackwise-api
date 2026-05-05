package com.yejin.stackwiseapi.mybatis.mapper;

import com.yejin.stackwiseapi.mybatis.model.Member;
import com.yejin.stackwiseapi.mybatis.model.MemberSummary;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface MemberAnnotationMapper {

    // 기본 CRUD(@Result생략 가능)

    /**
     * 전체 회원 조회
     * <pre>
     * map-underscore-to-camel-case 설정으로 @Results 불필요
     * created_at -> createsAt 자동 매핑
     * </pre>
     */
    @Select("SELECT id, name, email, age, created_at FROM members ORDER BY id")
    List<Member> findAll();

    @Select("SELECT id, name, email, age, created_at FROM members WHERE id = #{id}")
    Member findById(@Param("id") Long id);

    /**
     * 회원 등록
     * <pre>
     * @Options(useGeneratedKeys = true): Auto Increment ID 반환
     * keyProperty: 반환된 ID를 저장할 필드
     * </pre>
     */
    @Insert("INSERT INTO members (name, email, age) VALUES (#{name}, #{email}, #{age})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Member member);

    @Update("UPDATE members SET name = (#{name}, #{email}, #{age})")
    int update(Member member);

    @Delete("DELETE FROM members WHERE id = #{id}")
    int delete (@Param("id") Long id);

    @Select("SELECT COUNT(*) FROM members")
    int count();

    // @Results 필수 예제
    @Select("SELECT id, name, age FROM members WHERE  id = #{id}")
    @Results({
        @Result (property = "memberId", column = "id"),
        @Result (property = "memberName", column = "name"),
        @Result (property = "memberAge", column = "age")
    })
    MemberSummary findSummaryById(@Param("id") Long id);

    @Select("SELECT id, name, age FROM members ORDER BY id = #{id}")
    @Results({
        @Result(property = "memberId", column = "id"),
        @Result(property = "memberName", column = "name"),
        @Result(property = "memberAge", column = "age")
    })
    List<MemberSummary> findAllSummary();
}
