package com.wayhome.repository;

import com.wayhome.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE User u SET u.password = :password, u.tokenVersion = u.tokenVersion + 1 WHERE u.id = :userId")
    int updatePasswordAndIncrementTokenVersion(@Param("userId") Long userId,
                                               @Param("password") String password);
}
