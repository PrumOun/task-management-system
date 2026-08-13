package com.odev.task_management_system.auth;

import com.odev.task_management_system.security.JwtService;
import com.odev.task_management_system.user.entity.Role;
import com.odev.task_management_system.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class JwtServiceTest {
    private final JwtService jwtService = new JwtService(
            "this-is-a-test-secret-key-that-is-long-enough-for-hs256-algorithm",
            3600000L // 1 giờ
    );

    @Test
    void generateToken_thenExtractUsername_and_role_matchOriginal() {
        User user = new User();
        user.setUsername("testuser");
        user.setRole(Role.USER);

        String token = jwtService.generateToken(user);

        assertThat(jwtService.extractUsername(token)).isEqualTo("testuser");
        assertThat(jwtService.extractRole(token)).isEqualTo("USER");
        assertThat(jwtService.isTokenValid(token, "testuser")).isTrue();
        assertThat(jwtService.isTokenValid(token, "wronguser")).isFalse();
    }

    @Test
    void token_doesNotContainPassword() {
        User user = new User();
        user.setUsername("testuser");
        user.setPassword("shouldNeverAppearHere");
        user.setRole(Role.USER);

        String token = jwtService.generateToken(user);

        // decode payload thủ công — token có dạng header.payload.signature
        String payload = token.split("\\.")[1];
        String decoded = new String(java.util.Base64.getUrlDecoder().decode(payload));

        assertThat(decoded).doesNotContain("shouldNeverAppearHere");
    }
}
