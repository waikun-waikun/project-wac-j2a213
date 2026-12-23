package com.study.j2a213.webportal.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.study.j2a213.webportal.bean.Ddata;
import com.study.j2a213.webportal.bean.TokenGenerator;
import com.study.j2a213.webportal.bean.UserData;
import com.study.j2a213.webportal.repository.UserRepository;

import jakarta.servlet.http.HttpSession;

@Transactional
@Service
public class LoginService {

    // 認証状態の基準は userId に統一する
    private static final String SESSION_USER_ID_KEY = "userId";
    private static final String LEGACY_SESSION_USER_DATA_KEY = "userData";

    private static final String PENDING_ANSWER_FILE_IDS_KEY = "pendingAnswerFileIds";
    private static final String PENDING_UPLOAD_TEMP_ID_KEY = "pendingUploadTempId";
    private static final String PENDING_TASK_REGISTRATION_KEY = "pendingTaskRegistration";

    /** セッションオブジェクト */
    @Autowired
    private HttpSession session;

    /** ユーザーリポジトリ */
    @Autowired
    private UserRepository userRepository;

    /** トークン生成器 */
    @Autowired
    private TokenGenerator tokenGenerator;

    /**
     * ログイン処理を行います。
     *
     * @param user_id  ユーザーID
     * @param password パスワード
     * @return ログイン成功時はtrue、失敗時はfalse
     */
    public boolean login(String user_id, String password) {
        UserData userData = userRepository.login(user_id, password);

        if (userData == null) {
            return false;
        }

        // 古い基準（userData丸ごと保存）が残っていれば削除し、userId のみを基準として保存する
        session.removeAttribute(LEGACY_SESSION_USER_DATA_KEY);
        session.setAttribute(SESSION_USER_ID_KEY, userData.user_id());

        return true;
    }

    /**
     * ログアウト処理を行います
     */
    public void logout() {
        if (session != null) {
            session.invalidate();
        }
    }

    /**
     * 【中核メソッド】セッションの userId をもとに、DBから「現在有効な」最新ユーザー情報を取得します。
     * アカウントが停止（enabled = false）または削除されていた場合は、即座にセッションを破棄します。
     *
     * @return 有効なログインユーザーのUserData。未ログインまたはアカウント停止済みの場合はnull
     */
    public UserData getLoginUserData() {
        if (session == null) {
            return null;
        }

        Object rawUserId = session.getAttribute(SESSION_USER_ID_KEY);
        if (!(rawUserId instanceof String userId) || userId.isBlank()) {
            return null;
        }

        // DBから最新の有効ユーザー（enabled = true）を取得
        Optional<UserData> validUserOpt = userRepository.findEnabledUserByUserId(userId);

        if (validUserOpt.isEmpty()) {
            // ユーザーが存在しない、またはアカウント停止（enabled = false）されている場合
            // セッションを破棄して強制ログアウト状態にする
            logout();
            return null;
        }

        return validUserOpt.get();
    }

    /**
     * ログイン中（かつアカウントが有効）かどうかを確認します。
     *
     * @return 有効な状態でログイン中の場合true
     */
    public boolean isLogin() {
        return getLoginUserData() != null;
    }

    /**
     * ログイン中の有効なユーザーのユーザーIDを取得します。
     *
     * @return ログイン中のユーザーID。未ログイン・停止済みの場合はnull
     */
    public String getLoginUserId() {
        UserData userData = getLoginUserData();
        return userData == null ? null : userData.user_id();
    }

    /**
     * ログイン中の有効なユーザーの権限を取得します。
     *
     * @return ログイン中のユーザーの権限。未ログイン・停止済みの場合はnull
     */
    public String getLoginUserRole() {
        UserData userData = getLoginUserData();
        return userData == null ? null : userData.role();
    }

    public void setPendingAnswerFileIds(List<Integer> answerFileIds) {
        session.setAttribute(
                PENDING_ANSWER_FILE_IDS_KEY,
                List.copyOf(answerFileIds));
    }

    public List<Integer> getPendingAnswerFileIds() {
        Object answerFileIds = session.getAttribute(PENDING_ANSWER_FILE_IDS_KEY);
        if (answerFileIds == null) {
            return List.of();
        }
        if (!(answerFileIds instanceof List<?> values)
                || values.stream().anyMatch(value -> !(value instanceof Integer))) {
            throw new IllegalStateException("保留中の課題登録情報が正しくありません。");
        }
        return values.stream().map(Integer.class::cast).toList();
    }

    public void clearPendingAnswerFileIds() {
        session.removeAttribute(PENDING_ANSWER_FILE_IDS_KEY);
    }

    public void setPendingUploadTempId(String tempId) {
        session.setAttribute(PENDING_UPLOAD_TEMP_ID_KEY, tempId);
    }

    public boolean isPendingUploadTempId(String tempId) {
        return tempId != null && tempId.equals(
                session.getAttribute(PENDING_UPLOAD_TEMP_ID_KEY));
    }

    public void clearPendingUploadTempId() {
        session.removeAttribute(PENDING_UPLOAD_TEMP_ID_KEY);
    }

    public void setPendingTaskRegistration(
            String tempId,
            List<PendingTaskClass> classes,
            Map<String, String> fileSubjects) {
        session.setAttribute(
                PENDING_TASK_REGISTRATION_KEY,
                new PendingTaskRegistration(
                        tempId,
                        List.copyOf(classes),
                        Map.copyOf(fileSubjects)));
    }

    public PendingTaskRegistration getPendingTaskRegistration() {
        Object value = session.getAttribute(PENDING_TASK_REGISTRATION_KEY);
        return value instanceof PendingTaskRegistration registration
                ? registration
                : null;
    }

    public void clearPendingTaskRegistration() {
        session.removeAttribute(PENDING_TASK_REGISTRATION_KEY);
    }

    /**
     * トークンを生成してDBに保存します。
     *
     * @return トークンの生成に成功した場合はtrue、失敗した場合はfalse
     */
    public boolean addToken() {
        String loginUserId = getLoginUserId();
        if (loginUserId == null) {
            return false;
        }
        String rawToken = tokenGenerator.generateRawToken();
        return userRepository.setToken(loginUserId, rawToken);
    }

    public boolean user_add(UserData userData, Ddata ddata) {
        boolean result = userRepository.user_mAdd(userData);

        if (result) {
            result = userRepository.user_dAdd(ddata);
        }

        return result;
    }

    public record PendingTaskClass(int nendo, String classId) {
    }

    public record PendingTaskRegistration(
            String tempId,
            List<PendingTaskClass> classes,
            Map<String, String> fileSubjects) {
    }
}
