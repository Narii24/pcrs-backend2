package com.PCRS.pcrs1.repository;

import com.PCRS.pcrs1.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

public interface UserRepository extends JpaRepository<User, String> {
    // This allows the service to find the user logged in via Keycloak
    Optional<User> findByUsername(String username);

    @Modifying
    @Transactional
    @Query(value = "INSERT INTO pcrsone.\"User\" (\"UserID\", first_name, last_name, username, password, role, created_at, is_active) " +
            "VALUES (:userId, :firstName, :lastName, :username, :password, :role, :createdAt, :isActive) " +
            "ON CONFLICT (\"UserID\") DO NOTHING", nativeQuery = true)
    void insertUserNative(@Param("userId") String userId,
                          @Param("firstName") String firstName,
                          @Param("lastName") String lastName,
                          @Param("username") String username,
                          @Param("password") String password,
                          @Param("role") String role,
                          @Param("createdAt") LocalDateTime createdAt,
                          @Param("isActive") Boolean isActive);

    @Query(value = "SELECT count(*) > 0 FROM pcrsone.\"User\" WHERE \"UserID\" = :id", nativeQuery = true)
    boolean existsByIdNative(@Param("id") String id);

    @Query(value = "SELECT * FROM pcrsone.\"User\" WHERE LOWER(username) = LOWER(:username)", nativeQuery = true)
    Optional<User> findByUsernameNative(@Param("username") String username);
}