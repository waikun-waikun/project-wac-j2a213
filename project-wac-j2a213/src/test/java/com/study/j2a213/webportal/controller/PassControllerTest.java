package com.study.j2a213.webportal.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;

import com.study.j2a213.webportal.repository.UserRepository.PasswordResetTokenRecord;
import com.study.j2a213.webportal.repository.UserRepository;
import com.study.j2a213.webportal.service.PasswordResetService;

@WebMvcTest(PassController.class)
class PassControllerTest {
    @Autowired
    private MockMvc mock_mvc;

    @MockitoBean
    private PasswordResetService password_reset_service;

    @MockitoBean
    private UserRepository user_repository;

    @Test
    void loginPasswordResetPageKeepsExistingAppearance() throws Exception {
        mock_mvc.perform(get("/pass"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("パスワードを忘れた場合")))
                .andExpect(content().string(containsString("name=\"user_id\"")))
                .andExpect(content().string(containsString("ログイン画面へ戻る")));
    }

    @Test
    void managementPageHidesUserIdAndUsesSettingsReturnLink() throws Exception {
        when(password_reset_service.isEnabledUser("student01")).thenReturn(true);

        mock_mvc.perform(get("/pass")
                        .param("from", "management")
                        .sessionAttr("userId", "student01")
                        .sessionAttr("settingsCsrfToken", "csrf-token"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("パスワード変更")))
                .andExpect(content().string(containsString(
                        "登録されているメールアドレスに確認用URLを送信します")))
                .andExpect(content().string(not(containsString("name=\"user_id\""))))
                .andExpect(content().string(containsString("href=\"/settings\"")));
    }

    @Test
    void managementEntryRequiresLoggedInEnabledUser() throws Exception {
        mock_mvc.perform(get("/pass").param("from", "management"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void managementRequestIgnoresSubmittedUserId() throws Exception {
        when(password_reset_service.isEnabledUser("student01")).thenReturn(true);

        mock_mvc.perform(post("/pass")
                        .param("from", "management")
                        .param("user_id", "victim01")
                        .param("_csrf", "csrf-token")
                        .sessionAttr("userId", "student01")
                        .sessionAttr("settingsCsrfToken", "csrf-token"))
                .andExpect(status().isOk())
                .andExpect(view().name("resetpass"))
                .andExpect(content().string(containsString(
                        "該当するアカウントがある場合、登録メールアドレス宛に再設定用URLを送信しました。")));

        verify(password_reset_service)
                .requestPasswordResetByUserId("student01", "management");
    }

    @Test
    void managementTokenPurposeOverridesTamperedHiddenFromAndInvalidatesSession()
            throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", "student01");
        session.setAttribute("settingsCsrfToken", "csrf-token");
        when(password_reset_service.findValidToken("raw-token"))
                .thenReturn(Optional.of(new PasswordResetTokenRecord(
                        "student01",
                        "hash",
                        LocalDateTime.now().plusMinutes(10),
                        false,
                        "management")));
        when(password_reset_service.resetPassword(
                "raw-token", "new-pass", "management", "student01", "old-pass"))
                .thenReturn(true);

        mock_mvc.perform(post("/reset")
                        .session(session)
                        .param("token", "raw-token")
                        .param("from", "login")
                        .param("now", "old-pass")
                        .param("new", "new-pass")
                        .param("check", "new-pass")
                        .param("_csrf", "csrf-token"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("パスワードを更新しました")));

        verify(password_reset_service).resetPassword(
                "raw-token", "new-pass", "management", "student01", "old-pass");
        org.junit.jupiter.api.Assertions.assertTrue(session.isInvalid());
    }

    @Test
    void managementPostRequiresNonemptyCurrentPassword() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", "student01");
        session.setAttribute("settingsCsrfToken", "csrf-token");
        when(password_reset_service.findValidToken("raw-token"))
                .thenReturn(Optional.of(new PasswordResetTokenRecord(
                        "student01",
                        "hash",
                        LocalDateTime.now().plusMinutes(10),
                        false,
                        "management")));

        mock_mvc.perform(post("/reset")
                        .session(session)
                        .param("token", "raw-token")
                        .param("from", "login")
                        .param("now", "")
                        .param("new", "new-pass")
                        .param("check", "new-pass")
                        .param("_csrf", "csrf-token"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("現在のパスワードを入力してください")));

        org.mockito.Mockito.verify(password_reset_service, org.mockito.Mockito.never())
                .resetPassword(
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.anyString(),
                        org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any());
    }

    @Test
    void resetFormUsesSavedTokenPurposeRatherThanRequestParameter() throws Exception {
        when(password_reset_service.findValidToken("raw-token"))
                .thenReturn(Optional.of(new PasswordResetTokenRecord(
                        "student01",
                        "hash",
                        LocalDateTime.now().plusMinutes(10),
                        false,
                        "management")));

        mock_mvc.perform(get("/reset").param("token", "raw-token"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"now\"")))
                .andExpect(content().string(containsString("type=\"hidden\" name=\"from\" value=\"management\"")));
    }
}
