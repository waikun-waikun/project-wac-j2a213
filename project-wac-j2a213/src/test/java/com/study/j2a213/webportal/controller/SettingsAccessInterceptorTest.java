package com.study.j2a213.webportal.controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import com.study.j2a213.webportal.repository.UserRepository;

/**
 * SettingsAccessInterceptorのテストクラス。
 * このクラスは、SettingsAccessInterceptorの動作を検証するためのユニットテストを提供します。
 */
class SettingsAccessInterceptorTest {
    @Mock
    private UserRepository user_repository;

    private SettingsAccessInterceptor interceptor;

    /**
     * 各テストの前に実行されるセットアップメソッド。
     * Mockitoのモックを初期化し、SettingsAccessInterceptorのインスタンスを作成します。
     */
    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        interceptor = new SettingsAccessInterceptor(user_repository);
    }

    /**
     * 学生ユーザーが教師および管理者のルートにアクセスできないことを確認するテスト。
     * モックされたUserRepositoryを使用して、学生ユーザーのロールを返すように設定します。
     * その後、assertDeniedメソッドを使用して、指定されたパスへのアクセスが拒否されることを確認します。
     */
    @Test
    void studentIsDeniedTeacherAndAdminRoutesBasedOnSessionRole() throws Exception {
        when(user_repository.findEnabledRole("student01")).thenReturn("STUDENT");

        assertDenied("/settings/teacher/classes", "student01", null);
        assertDenied("/admin/users", "student01", null);
    }

    /**
     * 指定されたパスに対して、指定されたセッションユーザーIDおよびリクエストユーザーIDでアクセスが拒否されることを確認するヘルパーメソッド。
     * このメソッドは、MockHttpServletRequestとMockHttpServletResponseを作成し、SettingsAccessInterceptorのpreHandleメソッドを呼び出します。
     * アクセスが拒否された場合、HTTPステータスコード403が返されることを確認します。
     *
     * @param path            アクセスするパス
     * @param session_user_id セッションに設定されるユーザーID
     * @param request_user_id リクエストパラメータとして送信されるユーザーID（nullの場合は送信しない）
     * @throws Exception 例外が発生した場合
     */
    @Test
    void requestUserIdCannotOverrideSessionIdentity() throws Exception {
        when(user_repository.findEnabledRole("student01")).thenReturn("STUDENT");

        assertDenied("/admin/users", "student01", "admin01");
    }

    /**
     * 無効なユーザーがアクセスを拒否され、かつ有効なセッションがCSRFトークンを取得できることを確認するテスト。
     * モックされたUserRepositoryを使用して、無効なユーザーのロールを返すように設定します。
     * その後、assertDeniedメソッドを使用して、指定されたパスへのアクセスが拒否されることを確認します。
     * また、有効なセッションでGETリクエストを送信し、CSRFトークンが生成されることを確認します。
     * さらに、POSTリクエストで正しいCSRFトークンを送信した場合にアクセスが許可されること、および不正なCSRFトークンの場合にアクセスが拒否されることを確認します。
     */
    @Test
    void disabledUserIsDeniedAndValidSessionGetsCsrfToken() throws Exception {
        when(user_repository.findEnabledRole("disabled01")).thenReturn(null);
        assertDenied("/settings", "disabled01", null);

        when(user_repository.findEnabledRole("student01")).thenReturn("STUDENT");
        MockHttpServletRequest get_request = request("/settings", "GET", "student01");
        MockHttpServletResponse get_response = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(get_request, get_response, new Object()));
        String csrf_token = (String) get_request.getAttribute(
                SettingsAccessInterceptor.CSRF_REQUEST_ATTRIBUTE);
        assertNotNull(csrf_token);

        MockHttpServletRequest post_request = request("/settings", "POST", "student01");
        post_request.setSession((MockHttpSession) get_request.getSession(false));
        post_request.addParameter("_csrf", csrf_token);
        assertTrue(interceptor.preHandle(post_request, new MockHttpServletResponse(), new Object()));

        MockHttpServletRequest bad_post = request("/settings", "POST", "student01");
        bad_post.setSession((MockHttpSession) get_request.getSession(false));
        assertFalse(interceptor.preHandle(bad_post, new MockHttpServletResponse(), new Object()));
    }

    /**
     * 指定されたパスに対して、指定されたセッションユーザーIDおよびリクエストユーザーIDでアクセスが拒否されることを確認するヘルパーメソッド。
     * このメソッドは、MockHttpServletRequestとMockHttpServletResponseを作成し、SettingsAccessInterceptorのpreHandleメソッドを呼び出します。
     * アクセスが拒否された場合、HTTPステータスコード403が返されることを確認します。
     *
     * @param path            アクセスするパス
     * @param session_user_id セッションに設定されるユーザーID
     * @param request_user_id リクエストパラメータとして送信されるユーザーID（nullの場合は送信しない）
     * @throws Exception 例外が発生した場合
     */
    private void assertDenied(String path, String session_user_id, String request_user_id)
            throws Exception {
        MockHttpServletRequest request = request(path, "GET", session_user_id);
        if (request_user_id != null) {
            request.addParameter("user_id", request_user_id);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request, response, new Object()));
        org.junit.jupiter.api.Assertions.assertEquals(403, response.getStatus());
    }

    /**
     * 指定されたパス、HTTPメソッド、およびユーザーIDでMockHttpServletRequestを作成するヘルパーメソッド。
     * このメソッドは、指定されたパスとメソッドでMockHttpServletRequestを作成し、セッションにユーザーIDを設定します。
     *
     * @param path    アクセスするパス
     * @param method  HTTPメソッド（GETまたはPOST）
     * @param user_id セッションに設定されるユーザーID
     * @return 作成されたMockHttpServletRequest
     */
    private MockHttpServletRequest request(String path, String method, String user_id) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, path);
        request.setServletPath(path);
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("userId", user_id);
        request.setSession(session);
        return request;
    }
}
