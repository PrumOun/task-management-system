package com.odev.task_management_system.comment.repository;

import com.odev.task_management_system.comment.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findAllByTask_IdOrderByCreatedAtAsc(Long taskId);
    Optional<Comment> findByIdAndTask_Id(Long id, Long taskId);
}
