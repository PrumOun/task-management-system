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

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(JpaAuditingConfig.class)
public class UserRepositoryTest {
    @Autowired
    private UserRepository userRepository;

    @Test
    void findByUsername_and_findByEmail_returnSavedUser() {
        User user = new User();
        user.setUsername("repotestuser");
        user.setEmail("repotest@example.com");
        user.setPassword("hashed-placeholder");
        user.setFullName("Repo Test User");
        user.setRole(Role.USER);
        userRepository.saveAndFlush(user);

        Optional<User> byUsername = userRepository.findByUsername("repotestuser");
        Optional<User> byEmail = userRepository.findByEmail("repotest@example.com");
        Optional<User> byUsernameOrEmail = userRepository.findByUsernameOrEmail("repotestuser", "repotest@example.com");

        assertThat(byUsername).isPresent();
        assertThat(byUsername.get().getEmail()).isEqualTo("repotest@example.com");

        assertThat(byEmail).isPresent();
        assertThat(byEmail.get().getUsername()).isEqualTo("repotestuser");

        assertThat(byUsernameOrEmail).isPresent();
        assertThat(byUsernameOrEmail.get().getUsername()).isEqualTo("repotestuser");
        assertThat(byUsernameOrEmail.get().getEmail()).isEqualTo("repotest@example.com");
    }

    @Test
    void existsByUsername_and_existsByEmail_workCorrectly() {
        User user = new User();
        user.setUsername("existstestuser");
        user.setEmail("existstest@example.com");
        user.setPassword("hashed-placeholder");
        user.setFullName("Exists Test User");
        user.setRole(Role.USER);
        userRepository.saveAndFlush(user);

        assertThat(userRepository.existsByUsername("existstestuser")).isTrue();
        assertThat(userRepository.existsByEmail("existstest@example.com")).isTrue();

        assertThat(userRepository.existsByUsername("nonexistent")).isFalse();
        assertThat(userRepository.existsByEmail("nonexistent@example.com")).isFalse();
    }

    @Test
    void findByUsername_returnsEmpty_whenNotFound() {
        Optional<User> result = userRepository.findByUsername("doesnotexist");

        assertThat(result).isEmpty();
    }
}
