package com.ToDo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ToDoRepository extends JpaRepository<ToDo, Long> {

    List<ToDo> findAllByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<ToDo> findByIdAndUserId(Long id, Long userId);
}

// Kept in this existing repository file to avoid creating another file.
interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
