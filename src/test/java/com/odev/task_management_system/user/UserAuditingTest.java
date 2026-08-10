package com.odev.task_management_system.user;

import com.odev.task_management_system.config.JpaAuditingConfig;
import com.odev.task_management_system.user.entity.Role;
import com.odev.task_management_system.user.entity.User;
import com.odev.task_management_system.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
public class UserAuditingTest {
    @Autowired
    private UserRepository userRepository;

    @Test
    void createdAt_and_updatedAt_are_populated_on_save() {
        User user = new User();
        user.setUsername("testuser");
        user.setEmail("test@example.com");
        user.setPassword("hashed-placeholder");
        user.setFullName("Test User");
        user.setRole(Role.USER);

        User saved = userRepository.saveAndFlush(user);

        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(saved.isDeleted()).isFalse();
    }

    @Test
    void updatedAt_changes_on_update_but_createdAt_does_not() throws InterruptedException {
        User user = new User();
        user.setUsername("testuser2");
        user.setEmail("test2@example.com");
        user.setPassword("hashed-placeholder");
        user.setFullName("Test User Two");
        user.setRole(Role.USER);

        User saved = userRepository.saveAndFlush(user);
        LocalDateTime originalCreatedAt = saved.getCreatedAt();
        LocalDateTime originalUpdatedAt = saved.getUpdatedAt();

        Thread.sleep(1000); // ensure a measurable time difference

        saved.setFullName("Updated Name");
        User updated = userRepository.saveAndFlush(saved);

        assertThat(updated.getCreatedAt()).isEqualTo(originalCreatedAt); // unchanged
        assertThat(updated.getUpdatedAt()).isAfter(originalUpdatedAt);   // changed
    }
}
