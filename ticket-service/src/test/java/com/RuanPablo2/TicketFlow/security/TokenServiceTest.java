package com.RuanPablo2.TicketFlow.security;

import com.RuanPablo2.TicketFlow.entity.User;
import com.RuanPablo2.TicketFlow.entity.enums.Role;
import io.jsonwebtoken.security.WeakKeyException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TokenServiceTest {

    private final TokenService tokenService = new TokenService("a-secret-used-only-in-these-tests-123", 60000);
    private final User user = new User(1L, "Client", "client@example.com", "first-hash", Role.CLIENT);

    @Test
    @DisplayName("Should not start with a missing or short secret")
    void constructor_ShouldRejectWeakSecret() {
        assertThrows(WeakKeyException.class, () -> new TokenService("", 60000));
        assertThrows(WeakKeyException.class, () -> new TokenService("short-secret", 60000));
    }

    @Test
    @DisplayName("Should accept a login token only for login")
    void loginToken_ShouldNotResetPassword() {
        String token = tokenService.generateToken(user);

        assertEquals("client@example.com", tokenService.validateTokenAndGetSubject(token));
        assertNull(tokenService.validatePasswordResetToken(token));
        assertFalse(tokenService.isPasswordResetTokenUnused(token, user));
    }

    @Test
    @DisplayName("Should accept a password reset token only for the reset")
    void passwordResetToken_ShouldNotLogIn() {
        String token = tokenService.generatePasswordResetToken(user);

        assertEquals("client@example.com", tokenService.validatePasswordResetToken(token));
        assertNull(tokenService.validateTokenAndGetSubject(token));
    }

    @Test
    @DisplayName("Should invalidate the password reset token once the password changes")
    void passwordResetToken_ShouldWorkOnce() {
        String token = tokenService.generatePasswordResetToken(user);
        assertTrue(tokenService.isPasswordResetTokenUnused(token, user));

        user.setPassword("second-hash");

        assertFalse(tokenService.isPasswordResetTokenUnused(token, user));
    }

    @Test
    @DisplayName("Should reject a token signed with another secret")
    void token_ShouldBeRejected_WhenSignedWithAnotherSecret() {
        String token = new TokenService("another-secret-used-only-in-tests-456", 60000).generateToken(user);

        assertNull(tokenService.validateTokenAndGetSubject(token));
    }
}
