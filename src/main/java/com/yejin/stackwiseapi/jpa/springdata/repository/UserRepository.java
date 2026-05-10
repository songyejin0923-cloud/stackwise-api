package com.yejin.stackwiseapi.jpa.springdata.repository;

import com.yejin.stackwiseapi.jpa.springdata.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmail(String email);

    // JPQL (엔티티 기반 쿼리)
    @Query("SELECT u FROM User u WHERE u.age >= :age ORDER BY u.name")
    List<User> findAdultsSortByName(@Param("age") Integer age);

    // Native SQL (DB에 종속적)
    @Query(value = "SELECT AVG(age) FROM users", nativeQuery = true)
    Double getAverageAge();

}
