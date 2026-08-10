package com.odev.task_management_system.user.repository;

import com.odev.task_management_system.user.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;


public interface UserRepository extends JpaRepository<User, Long> {

}
