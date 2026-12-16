package com.study.j2a213.webportal.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.repository.UserRepository.PasswordResetTokenRecord;

@ExtendWith(MockitoExtension.class)
class PasswordResetServiceTest {
    @Mock
    private UserRepository user_repository;

    @InjectMocks
    private PasswordResetService password_reset_service;

    @Test
    void forgedPurposeCannotChangePurposeOfSavedToken() {
        when(user_repository.findValidTokenByRawToken("token"))
                .thenReturn(Optional.of(token("login", "student01")));

        assertFalse(password_reset_service.resetPassword(
                "token", "new-pass", "management", "student01", "old-pass"));

        verify(user_repository, never()).updatePasswordAndConsumeToken(
                "student01", "token", "new-pass", "login", "old-pass");
    }

    @Test
    void managementTokenRequiresMatchingSessionUser() {
        when(user_repository.findValidTokenByRawToken("token"))
                .thenReturn(Optional.of(token("management", "student01")));

        assertFalse(password_reset_service.resetPassword(
                "token", "new-pass", "management", "other01", "old-pass"));

        verify(user_repository, never()).updatePasswordAndConsumeToken(
                "student01", "token", "new-pass", "management", "old-pass");
    }

    @Test
    void managementTokenPassesCurrentPasswordForRepositoryVerification() {
        when(user_repository.findValidTokenByRawToken("token"))
                .thenReturn(Optional.of(token("management", "student01")));
        when(user_repository.updatePasswordAndConsumeToken(
                "student01", "token", "new-pass", "management", "old-pass"))
                .thenReturn(true);

        assertTrue(password_reset_service.resetPassword(
                "token", "new-pass", "management", "student01", "old-pass"));

        verify(user_repository).updatePasswordAndConsumeToken(
                "student01", "token", "new-pass", "management", "old-pass");
    }

    @Test
    void legacyResetUsesLoginPurpose() {
        when(user_repository.findValidTokenByRawToken("token"))
                .thenReturn(Optional.of(token("login", "student01")));
        when(user_repository.updatePasswordAndConsumeToken(
                "student01", "token", "new-pass", "login", null))
                .thenReturn(true);

        assertTrue(password_reset_service.resetPassword("token", "new-pass"));

        verify(user_repository).updatePasswordAndConsumeToken(
                "student01", "token", "new-pass", "login", null);
    }

    private PasswordResetTokenRecord token(String purpose, String user_id) {
        return new PasswordResetTokenRecord(
                user_id, "hash", LocalDateTime.now().plusMinutes(10), false, purpose);
    }
}
