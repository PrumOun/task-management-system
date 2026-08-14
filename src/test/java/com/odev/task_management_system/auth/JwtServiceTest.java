package com.odev.task_management_system.auth;

import com.odev.task_management_system.security.JwtService;
import com.odev.task_management_system.user.entity.Role;
import com.odev.task_management_system.user.entity.User;
import io.jsonwebtoken.ExpiredJwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

public class JwtServiceTest {
    private static final String TEST_SECRET =
            "this-is-a-test-secret-key-that-is-long-enough-for-hs256-algorithm";

    private final JwtService jwtService = new JwtService(TEST_SECRET, 3_600_000L); // 1 hour

    private User buildUser() {
        User user = new User();
        user.setUsername("mario");
        user.setRole(Role.USER);
        return user;
    }

    @Test
    void generateToken_producesNonNullThreePartToken() {
        String token = jwtService.generateToken(buildUser());

        assertThat(token).isNotNull();
        assertThat(token.split("\\.")).hasSize(3); // header.payload.signature
    }

    @Test
    void extractUsername_returnsOriginalUsername() {
        String token = jwtService.generateToken(buildUser());

        assertThat(jwtService.extractUsername(token)).isEqualTo("mario");
    }

    @Test
    void isTokenValid_returnsTrue_forCorrectUsername() {
        String token = jwtService.generateToken(buildUser());

        assertThat(jwtService.isTokenValid(token, "mario")).isTrue();
    }

    @Test
    void isTokenValid_returnsFalse_forWrongUsername() {
        String token = jwtService.generateToken(buildUser());

        assertThat(jwtService.isTokenValid(token, "someone-else")).isFalse();
    }

    @Test
    void expiredToken_throwsExpiredJwtException() throws InterruptedException {
        // 1ms expiration — token is already expired by the time we check it
        JwtService shortLivedJwtService = new JwtService(TEST_SECRET, 1L);
        String token = shortLivedJwtService.generateToken(buildUser());

        Thread.sleep(50); // guarantee we're past expiration

        assertThatThrownBy(() -> shortLivedJwtService.isTokenValid(token, "mario"))
                .isInstanceOf(ExpiredJwtException.class);
    }
}
